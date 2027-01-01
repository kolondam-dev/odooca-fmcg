from datetime import date, datetime, timedelta
from unittest.mock import patch
from uuid import uuid4

from odoo import Command, fields
from odoo.exceptions import AccessError, UserError
from odoo.tests import TransactionCase, tagged


@tagged("post_install", "-at_install")
class TestAttendanceReport(TransactionCase):
    @classmethod
    def setUpClass(cls):
        super().setUpClass()
        cls.day = date(2026, 11, 25)
        cls.closed_clock = datetime(2026, 11, 28, 4)
        cls.company = cls.env.company
        cls.calendar = cls._calendar("WITA Split Day", 17)
        cls.location = cls.env["hr.work.location"].create({
            "name": "Manado Pilot",
            "address_id": cls.company.partner_id.id,
            "company_id": cls.company.id,
        })
        cls.employee = cls.env["hr.employee"].create({
            "name": "Attendance Report Fixture",
            "tz": "Asia/Makassar",
            "company_id": cls.company.id,
            "resource_calendar_id": cls.calendar.id,
            "work_location_id": cls.location.id,
            "pwa_attendance_report_from": cls.day,
        })
        cls.employee.version_id.write({
            "date_version": cls.day - timedelta(days=2),
            "contract_date_start": cls.day - timedelta(days=2),
        })

    @classmethod
    def _calendar(cls, name, end):
        return cls.env["resource.calendar"].create({
            "name": name,
            "company_id": cls.company.id,
            "tz": "Asia/Makassar",
            "attendance_ids": [Command.create({
                "name": period, "dayofweek": str(day), "day_period": period,
                "hour_from": low, "hour_to": high,
            }) for day in range(5) for period, low, high in (
                ("morning", 8, 12), ("lunch", 12, 13), ("afternoon", 13, end),
            )],
        })

    def _attendance(self, day=None, completed=True, *, full_shift=False):
        day = day or self.day

        # Reporting fixtures need valid model links, not actual photo contents.
        photo = "dGVzdA=="
        user = self.env.user
        evidence_model = self.env["id.mobile.evidence"].sudo()

        def evidence(event):
            return evidence_model.create({
                "client_uuid": str(uuid4()),
                "user_id": user.id,
                "company_id": self.company.id,
                **({
                    "attendance_employee_id": self.employee.id,
                    "attendance_office_id": self.employee.pwa_attendance_office_id.id,
                    "attendance_event": event,
                } if self.employee.pwa_attendance_office_id else {}),
                "fingerprint": "report-fixture",
                "receipt_json": "{}",
                "original": photo,
                "watermarked": photo,
            })

        in_evidence = evidence("check_in")
        out_evidence = evidence("check_out") if completed else None
        return self.env["hr.attendance"].sudo().create({
            "employee_id": self.employee.id,
            "pwa_business_date": day,
            "check_in": datetime.combine(day, datetime.min.time()) + timedelta(minutes=0 if full_shift else 17),
            "check_out": datetime.combine(day, datetime.min.time()) + timedelta(minutes=540 if full_shift else 520),
            "in_mode": "pwa",
            "out_mode": "pwa" if completed else "auto_check_out",
            "pwa_check_in_evidence_id": in_evidence.id,
            "pwa_check_out_evidence_id": out_evidence.id if completed else False,
        })

    def _generate(self, start=None, end=None, grace=0):
        report = self.env["id.attendance.report"].create({
            "company_id": self.company.id,
            "date_from": start or self.day,
            "date_to": end or self.day,
            "grace_minutes": grace,
            "employee_ids": [Command.set(self.employee.ids)],
        })
        with patch.object(fields.Datetime, "now", return_value=self.closed_clock):
            action = report.action_generate()
        self.assertEqual(action["res_id"], report.id)
        domain = report.action_open_details()["domain"]
        return report, {line.business_date: line for line in self.env["id.attendance.report.line"].search(domain)}

    def _holiday(self, kind, **values):
        return self.env["id.attendance.holiday"].create({
            "name": kind,
            "date_from": self.day,
            "date_to": self.day,
            "kind": kind,
            "source": "Fixture reference",
            "company_id": self.company.id,
            **values,
        })

    def test_split_calendar_minutes_coverage_and_totals(self):
        attendance = self._attendance()
        before = self.day - timedelta(days=1)
        missing = self.day + timedelta(days=1)
        report, rows = self._generate(before, missing)
        row = rows[self.day]
        self.assertEqual(row.attendance_id, attendance)
        self.assertEqual((row.planned_minutes, row.scheduled_minutes), (480, 443))
        self.assertEqual((row.late_minutes, row.early_minutes, row.outside_minutes), (17, 20, 60))
        self.assertEqual(rows[before].status, "not_covered")
        self.assertEqual(rows[missing].status, "absent")
        self.assertEqual((report.required_day_total, report.present_day_total, report.attendance_rate), (2, 1, 50))
        self.assertEqual(report.planned_minute_total, sum(row.planned_minutes for row in rows.values()))
        self.assertEqual(report.scheduled_minute_total, sum(row.scheduled_minutes for row in rows.values()))
        grouped = self.env["id.attendance.report.line"]._read_group(
            report.action_open_details()["domain"],
            ["employee_id"], ["planned_minutes:sum", "scheduled_minutes:sum", "absent_days:sum"],
        )
        self.assertEqual(grouped, [(self.employee, 1440, 443, 1)])
        _report, tolerated = self._generate(grace=17)
        self.assertEqual((tolerated[self.day].late_minutes, tolerated[self.day].early_minutes), (0, 20))

    def test_effective_schedule_and_overlapping_scoped_holidays(self):
        next_day = self.day + timedelta(days=1)
        other_location = self.location.copy({"name": "Other Branch"})
        self.employee.create_version({
            "date_version": next_day,
            "resource_calendar_id": self._calendar("Short Day", 16).id,
            "work_location_id": other_location.id,
        })
        self._holiday("national")
        self._holiday("regional", work_location_id=self.location.id)
        self._holiday("regional", date_from=next_day, date_to=next_day, work_location_id=self.location.id)
        self._attendance()
        _report, rows = self._generate(self.day, next_day)
        self.assertEqual((rows[self.day].status, rows[self.day].planned_minutes), ("unscheduled", 0))
        self.assertIn("national", rows[self.day].holiday_notes)
        self.assertIn("regional", rows[self.day].holiday_notes)
        self.assertEqual(rows[next_day].work_location_id, other_location)
        self.assertEqual(rows[next_day].planned_minutes, 420)

    def test_auto_checkout_does_not_supply_pwa_work_minutes(self):
        punch = self._attendance(completed=False)
        report, rows = self._generate()
        self.assertTrue(punch.check_in and punch.pwa_check_in_evidence_id)
        self.assertEqual(punch.out_mode, "auto_check_out")
        self.assertEqual((report.present_day_total, report.required_day_total,
                          report.attendance_rate, report.incomplete_day_total), (1, 1, 100, 1))
        row = rows[self.day]
        self.assertEqual(row.status, "incomplete")
        self.assertFalse(row.check_out)
        self.assertEqual((row.actual_minutes, row.scheduled_minutes, row.incomplete_days), (0, 0, 1))

    def test_report_requires_hr_manager_and_own_company(self):
        ordinary = self.env["res.users"].create({
            "name": "Ordinary Report Test User", "login": "pwa_report_ordinary",
            "company_id": self.company.id, "company_ids": [Command.set(self.company.ids)],
            "group_ids": [Command.set([self.env.ref("base.group_user").id])],
        })
        with self.assertRaises(AccessError):
            self.env["id.attendance.report"].with_user(ordinary).create({})
        other = self.env["res.company"].create({"name": "Other Attendance Company"})
        report = self.env["id.attendance.report"].create({
            "company_id": self.company.id, "date_from": self.day, "date_to": self.day,
        })
        manager = self.env["res.users"].create({
            "name": "Attendance Manager", "login": "pwa_report_manager",
            "company_id": other.id, "company_ids": [Command.set(other.ids)],
            "group_ids": [Command.set([self.env.ref("hr.group_hr_manager").id])],
        })
        with self.assertRaises(AccessError):
            report.with_user(manager).with_context(allowed_company_ids=other.ids).action_generate()

    def test_native_partial_holiday_and_time_off_adjust_required_minutes(self):
        self.env["resource.calendar.leaves"].create({
            "name": "Native Partial Holiday",
            "company_id": self.company.id,
            "calendar_id": self.calendar.id,
            "date_from": datetime(2026, 11, 25, 8),
            "date_to": datetime(2026, 11, 25, 9),
        })
        sick_type = self.env["hr.leave.type"].create({
            "name": "Pilot Sick Leave", "company_id": self.company.id,
            "requires_allocation": False, "request_unit": "hour",
            "leave_validation_type": "hr", "pwa_report_category": "sick",
        })
        pending_type = self.env["hr.leave.type"].create({
            "name": "Pilot Permission", "company_id": self.company.id,
            "requires_allocation": False, "request_unit": "hour",
            "leave_validation_type": "hr", "pwa_report_category": "permission",
        })
        values = {
            "employee_id": self.employee.id,
            "request_date_from": self.day,
            "request_date_to": self.day,
            "request_unit_hours": True,
        }
        approved = self.env["hr.leave"].create({
            **values, "holiday_status_id": sick_type.id, "request_hour_from": 13, "request_hour_to": 14,
        })
        pending = self.env["hr.leave"].create({
            **values, "holiday_status_id": pending_type.id, "request_hour_from": 14, "request_hour_to": 15,
        })
        self.assertEqual((approved.date_from, approved.date_to), (
            datetime(2026, 11, 25, 5), datetime(2026, 11, 25, 6),
        ))
        self.assertGreater(approved.number_of_days, 0, (
            approved.resource_calendar_id, self.employee.resource_id.tz, self.employee.tz,
        ))
        approved.action_approve()
        self.assertEqual((approved.state, pending.state), ("validate", "confirm"))
        report, rows = self._generate()
        row = rows[self.day]
        self.assertEqual((row.planned_minutes, row.required_minutes), (420, 360))
        self.assertEqual((row.sick_minutes, row.permission_minutes, row.pending_minutes), (60, 0, 60))
        self.assertEqual((row.status, report.required_day_total, report.absent_day_total), ("pending", 0, 0))

    def test_wita_closure_excludes_open_day_from_absence(self):
        self.closed_clock = datetime(2026, 11, 25, 15, 59)
        report, rows = self._generate()
        self.assertEqual((rows[self.day].status, report.required_day_total), ("open", 0))
        self.closed_clock = datetime(2026, 11, 25, 16)
        report, rows = self._generate()
        self.assertEqual((rows[self.day].status, report.required_day_total), ("absent", 1))

    def test_manager_can_generate_and_colleague_cannot_read_report_lines(self):
        manager_group = self.env.ref("hr.group_hr_manager")
        managers = self.env["res.users"].create([{
            "name": name, "login": login,
            "company_id": self.company.id, "company_ids": [Command.set(self.company.ids)],
            "group_ids": [Command.set(manager_group.ids)],
        } for name, login in [
            ("Report Owner", "pwa_report_owner"),
            ("Other HR Manager", "pwa_report_colleague"),
        ]])
        owner, colleague = managers
        report = self.env["id.attendance.report"].with_user(owner).create({
            "company_id": self.company.id, "date_from": self.day, "date_to": self.day,
            "employee_ids": [Command.set(self.employee.ids)],
        })
        with patch.object(fields.Datetime, "now", return_value=self.closed_clock):
            report.action_generate()
        domain = report.action_open_details()["domain"]
        line = self.env["id.attendance.report.line"].with_user(owner).search(domain)
        self.assertEqual(line.status, "absent")
        self.assertFalse(line.with_user(colleague).search(domain))

    def test_attendance_correction_requires_each_tier_and_preserves_evidence(self):
        internal = self.env.ref("base.group_user")
        director = self.env.ref("id_approval.group_fmcg_approval_director")
        requester, supervisor, manager, owner, outsider = self.env["res.users"].create([{
            "name": role, "login": f"report_correction_{role}",
            "company_id": self.company.id, "company_ids": [Command.set(self.company.ids)],
            "group_ids": [Command.set((internal | director).ids if role == "Owner" else internal.ids)],
        } for role in ["Requester", "Supervisor", "Manager", "Owner", "Outsider"]])
        managers = self.env["hr.employee"].create([{
            "name": user.name, "company_id": self.company.id, "user_id": user.id,
        } for user in (supervisor, manager)])
        managers[0].parent_id = managers[1]
        self.employee.write({"user_id": requester.id, "parent_id": managers[0].id})
        attendance = self._attendance(completed=False)
        original = (attendance.check_in, attendance.check_out, attendance.pwa_check_in_evidence_id)
        with patch.object(fields.Datetime, "now", return_value=self.closed_clock):
            correction = self.env["id.attendance.correction"].with_user(requester).create({
                "business_date": self.day, "start_hour": 8, "end_hour": 17,
                "reason": "Forgot to check out",
            })
        correction.action_submit()
        request = correction.approval_id
        self.assertFalse(request.with_user(outsider).search([("id", "=", request.id)]))
        with self.assertRaises(AccessError):
            request.with_user(requester).action_approve()
        with self.assertRaises(AccessError):
            request.with_user(owner).action_approve()
        with self.assertRaises(AccessError):
            request.with_user(supervisor).write({"state": "approved"})
        self.assertFalse(self._generate()[1][self.day].correction_applied)

        # More than two inbox pages and more than the former mixed-endpoint cap.
        model = request.env[request._name].sudo().with_context(tracking_disable=True)
        common = {
            "category_id": request.category_id.id, "res_model": request.res_model,
            "res_id": request.res_id, "company_id": self.company.id,
            "requested_by": requester.id, "reference_document": "Queue fixture", "reason": "Queue fixture",
            "attendance_participant_ids": [Command.set((requester | supervisor | manager | owner).ids)],
        }

        def pending(approver):
            return {**common, "state": "pending", "line_ids": [Command.create({
                "tier_sequence": 1, "tier_name": "Fixture active tier", "state": "pending",
                "approver_type": "user", "user_id": approver.id,
            })]}

        model.create([{"state": "approved", **common} for _ in range(101)])
        model.create([pending(manager)])
        inbox = model.with_user(supervisor)
        page, cursor = inbox._attendance_correction_page("actionable", None)
        self.assertEqual((page.ids, cursor), ([request.id], None))
        history, cursor = inbox._attendance_correction_page("history", None)
        self.assertEqual(len(history), 50)
        self.assertTrue(cursor)
        self.assertNotIn(request.id, history.ids)

        active = model.create([pending(supervisor) for _ in range(101)])
        foreign = self.env["res.company"].sudo().create({"name": "Foreign approval fixture"})
        model.create([{**pending(supervisor), "company_id": foreign.id}])
        self.assertFalse(model.with_user(outsider)._attendance_correction_page("actionable", None)[0])
        seen = []
        cursor = None
        for expected_count in (50, 50, 2):
            page, cursor = inbox._attendance_correction_page("actionable", cursor)
            self.assertEqual(len(page), expected_count)
            seen.extend(page.ids)
        self.assertIsNone(cursor)
        self.assertEqual(seen, sorted([request.id, *active.ids], reverse=True))

        request.with_user(supervisor).action_approve(expected_tier=1)
        with self.assertRaises(UserError):
            request.with_user(manager).action_approve(expected_tier=1)
        self.assertFalse(self._generate()[1][self.day].correction_applied)
        request.with_user(manager).action_approve(expected_tier=2)
        decision = request.with_user(owner).action_open_correction_decision()
        self.env[decision["res_model"]].with_user(owner).with_context(**decision["context"]).create({
            "notes": "Reviewed original capture",
        }).action_approve()
        self.assertEqual(request.line_ids[-1].notes, "Reviewed original capture")
        self.assertEqual(request.state, "approved")
        self.assertEqual(request.line_ids.actual_approver_id, supervisor | manager | owner)
        row = self._generate()[1][self.day]
        self.assertTrue(row.correction_applied)
        self.assertEqual((row.status, row.required_minutes, row.scheduled_minutes), ("present", 480, 480))
        self.assertEqual((attendance.check_in, attendance.check_out, attendance.pwa_check_in_evidence_id), original)

    def test_verified_checkout_same_rate_with_work_minutes(self):
        punch = self._attendance()
        report, rows = self._generate()
        self.assertTrue(punch.pwa_check_out_evidence_id)
        self.assertEqual((report.present_day_total, report.required_day_total,
                          report.attendance_rate, report.incomplete_day_total), (1, 1, 100, 0))
        row = rows[self.day]
        self.assertEqual((row.status, row.check_out, row.scheduled_minutes), ("present", punch.check_out, 443))

    def test_pending_then_refused_pair(self):
        self._check_pair(approve=False)

    def test_pending_then_partially_excused_pair(self):
        self._check_pair(approve=True)

    def _check_pair(self, approve):
        day_b = self.day + timedelta(days=1)
        punch = self._attendance(full_shift=True)
        keys = ["check_in", "check_out", "pwa_check_in_evidence_id", "pwa_check_out_evidence_id"]
        original = punch.read(keys)
        self.env.user.tz = "Asia/Makassar"
        holiday = self.env["resource.calendar.leaves"].create({
            "name": "Early closure", "company_id": self.company.id, "calendar_id": self.calendar.id,
            "date_from": datetime(2026, 11, 26, 8), "date_to": datetime(2026, 11, 26, 9),
        })
        self.assertEqual((holiday.date_from, holiday.date_to), (datetime(2026, 11, 26, 8), datetime(2026, 11, 26, 9)))
        kind = self.env["hr.leave.type"].create({
            "name": "Hourly leave", "company_id": self.company.id, "requires_allocation": False,
            "request_unit": "hour", "leave_validation_type": "hr", "pwa_report_category": "leave",
        })
        accepted, pending = self.env["hr.leave"].create([{
            "employee_id": self.employee.id, "holiday_status_id": kind.id,
            "request_date_from": day_b, "request_date_to": day_b, "request_unit_hours": True,
            "request_hour_from": hour, "request_hour_to": hour + 1,
        } for hour in (8, 13)])
        accepted.action_approve()
        self.assertEqual((accepted.state, pending.state), ("validate", "confirm"))

        def check_summary(resolved):
            report, rows = self._generate(self.day, day_b)
            a, b = rows[self.day], rows[day_b]
            self.assertEqual((a.status, a.attendance_id, a.scheduled_minutes), ("present", punch, 480))
            self.assertFalse(b.attendance_id)
            self.assertEqual(b.status, "absent" if resolved else "pending")
            self.assertEqual((b.planned_minutes, b.pending_minutes), (420, 0 if resolved else 60))
            self.assertEqual((b.required_minutes, b.leave_minutes),
                             (300, 120) if resolved and approve else (360, 60))
            self.assertEqual((report.present_day_total, report.required_day_total, report.absent_day_total,
                              report.attendance_rate), (1, 2, 1, 50) if resolved else (1, 1, 0, 100))
            single, only = self._generate(day_b, day_b)
            self.assertEqual(only[day_b].status, b.status)
            # Zero stored with no denominator is unavailable, unlike a genuine 0/1.
            self.assertEqual((single.present_day_total, single.required_day_total, single.absent_day_total,
                              single.attendance_rate), (0, 1, 1, 0) if resolved else (0, 0, 0, 0))
            punch.invalidate_recordset(keys)
            self.assertEqual(punch.read(keys), original)

        check_summary(False)
        if approve:
            pending.action_approve()
        else:
            pending.action_refuse()
        self.assertEqual(pending.state, "validate" if approve else "refuse")
        check_summary(True)

    def test_effective_location_with_one_office_and_calendar(self):
        day_b = self.day + timedelta(days=1)
        office = self.env["id.mobile.office"].create({
            "name": "Shared verified office", "company_id": self.company.id,
            "latitude": 1.493, "longitude": 124.841,
            "coordinate_status": "verified", "coordinate_note": "Report fixture",
        })
        self.employee.pwa_attendance_office_id = office
        location_b = self.location.copy({"name": "Location B"})
        self.employee.create_version({
            "date_version": day_b, "resource_calendar_id": self.calendar.id, "work_location_id": location_b.id,
        })
        before = self._generate(self.day, day_b)[1]
        self.assertEqual([before[d].planned_minutes for d in (self.day, day_b)], [480, 480])
        self._holiday("regional", date_to=day_b, work_location_id=self.location.id)
        for punched in (False, True):
            if punched:
                punches = self._attendance(full_shift=True) | self._attendance(day_b, full_shift=True)
                keys = ["check_in", "check_out", "pwa_check_in_evidence_id", "pwa_check_out_evidence_id"]
                original = punches.read(keys)
            report, rows = self._generate(self.day, day_b)
            a, b = rows[self.day], rows[day_b]
            self.assertEqual((a.calendar_id, b.calendar_id), (self.calendar, self.calendar))
            self.assertEqual(self.employee.pwa_attendance_office_id, office)
            self.assertEqual((a.work_location_id, b.work_location_id), (self.location, location_b))
            self.assertIn("regional", a.holiday_notes)
            self.assertFalse(b.holiday_notes)
            self.assertEqual((a.planned_minutes, a.required_minutes, b.planned_minutes, b.required_minutes),
                             (0, 0, 480, 480))
            self.assertEqual((a.status, b.status), ("unscheduled", "present") if punched else ("holiday", "absent"))
            self.assertEqual((report.required_day_total, report.present_day_total), (1, int(punched)))
            if punched:
                self.assertEqual((a.attendance_id, b.attendance_id), tuple(punches))
                self.assertEqual((a.scheduled_minutes, b.scheduled_minutes), (0, 480))
                for punch in punches:
                    for proof in (punch.pwa_check_in_evidence_id, punch.pwa_check_out_evidence_id):
                        self.assertEqual(proof.attendance_office_id, office)
                punches.invalidate_recordset(keys)
                self.assertEqual(punches.read(keys), original)
