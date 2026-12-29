from datetime import datetime, time, timedelta
import json
from unittest.mock import patch

from freezegun import freeze_time

from odoo import Command
from odoo.exceptions import AccessError, UserError, ValidationError
from odoo.tests import HttpCase, TransactionCase, tagged
from odoo.tests.common import new_test_user

from ..models import mobile_workday
from ..models.mobile_workday import MobileReadConflict


# Monday, 09:00 WITA. Keep fixture timestamps and the real business clock aligned.
MOBILE_TEST_UTC = "2026-11-16 01:00:00"


def business_date():
    return mobile_workday.business_date()


def sunday_business_date():
    return business_date() - timedelta(days=1)


class MobileFixture:
    @classmethod
    def setUpClass(cls):
        super().setUpClass()
        clock = freeze_time(MOBILE_TEST_UTC, tick=True)
        clock.start()
        cls.addClassCleanup(clock.stop)
        currency = cls.env.ref("base.IDR")
        currency.active = True
        cls.company = cls.env["res.company"].create({"name": "Mobile API Company", "currency_id": currency.id})
        cls.foreign = cls.env["res.company"].create({"name": "Mobile API Foreign", "currency_id": currency.id})
        cls.warehouse = cls.env["stock.warehouse"].search([("company_id", "=", cls.company.id)], limit=1)
        if not cls.warehouse:
            cls.warehouse = cls.env["stock.warehouse"].create({
                "name": "Mobile Stock", "code": "MBL", "company_id": cls.company.id,
            })
        cls.other_warehouse = cls.env["stock.warehouse"].create({
            "name": "Not Assigned", "code": "MBLX", "company_id": cls.company.id,
        })
        cls.foreign_warehouse = cls.env["stock.warehouse"].search([("company_id", "=", cls.foreign.id)], limit=1)
        if not cls.foreign_warehouse:
            cls.foreign_warehouse = cls.env["stock.warehouse"].create({
                "name": "Foreign Stock", "code": "FRGN", "company_id": cls.foreign.id,
            })
        cls.pricelist = cls.env["product.pricelist"].create({
            "name": "Mobile IDR", "currency_id": currency.id, "company_id": cls.company.id,
        })
        cls.mobile = new_test_user(
            cls.env, login="mobile-api-sales", password="mobile-api-test", groups="id_mobile_api.group_mobile_sales",
            company_id=cls.company.id,
        )
        cls.other = new_test_user(
            cls.env, login="mobile-api-other", groups="id_mobile_api.group_mobile_sales", company_id=cls.company.id,
        )
        cls.internal = new_test_user(cls.env, login="mobile-api-denied", company_id=cls.company.id)
        cls.portal = new_test_user(cls.env, login="mobile-api-portal", groups="base.group_portal")
        cls.principal = cls.env["id.principal"].create({"name": "API Principal", "code": "API-TEST"})
        unit = cls.env.ref("uom.product_uom_unit")
        cls.product = cls.env["product.product"].create({
            "name": "API Product", "default_code": "API-SKU", "principal_id": cls.principal.id,
            "company_id": False, "uom_id": unit.id, "list_price": 1000,
            "carton_qty": 24, "inner_qty": 6, "type": "consu", "is_storable": True,
            "taxes_id": [Command.clear()],
        })
        cls.outlet = cls.env["res.partner"].create({
            "name": "API Scheduled Outlet", "company_id": cls.company.id, "user_id": cls.mobile.id,
            "partner_latitude": 1.465, "partner_longitude": 124.833, "street": "Test Street",
        })
        cls.assignment = cls.env["id.mobile.workday"].create({
            "user_id": cls.mobile.id, "company_id": cls.company.id, "business_date": business_date(),
            "warehouse_id": cls.warehouse.id, "pricelist_id": cls.pricelist.id,
            "outlet_ids": [Command.set(cls.outlet.ids)], "product_ids": [Command.set(cls.product.ids)],
        })
        # Native quant update API: no inventory posting and no invoice/payment creation.
        Quant = cls.env["stock.quant"].with_company(cls.company)
        Quant._update_available_quantity(cls.product, cls.warehouse.lot_stock_id, 48)
        Quant._update_reserved_quantity(cls.product, cls.warehouse.lot_stock_id, 12)
        Quant._update_available_quantity(cls.product, cls.other_warehouse.lot_stock_id, 2400)
        cls.env["stock.quant"].with_company(cls.foreign)._update_available_quantity(
            cls.product, cls.foreign_warehouse.lot_stock_id, 4800,
        )
        Quant._update_available_quantity(cls.product, cls.warehouse.lot_stock_id, 1200, owner_id=cls.outlet)


@tagged("post_install", "-at_install")
class TestMobileRead(MobileFixture, TransactionCase):
    def service(self, user=None):
        actor = user or self.mobile
        return self.env["id.mobile.workday"].with_user(actor).with_context(allowed_company_ids=actor.company_ids.ids)

    def _delivery(self, name, *, warehouse=None, partner=None, user=None,
                  company=None, scheduled_date=None, trip="TRIP-NATIVE-01", quantity=2):
        warehouse = warehouse or self.warehouse
        company = company or self.company
        partner = partner or self.outlet
        user = user or self.mobile
        scheduled_date = scheduled_date or datetime.combine(business_date(), time(1))
        picking = self.env["stock.picking"].sudo().with_company(company).create({
            "name": name,
            "origin": trip,
            "partner_id": partner.id,
            "picking_type_id": warehouse.out_type_id.id,
            "location_id": warehouse.lot_stock_id.id,
            "location_dest_id": self.env.ref("stock.stock_location_customers").id,
            "company_id": company.id,
            "scheduled_date": scheduled_date,
            "user_id": user.id,
            "move_ids": [Command.create({
                "product_id": self.product.id,
                "product_uom_qty": quantity,
                "product_uom": self.product.uom_id.id,
                "location_id": warehouse.lot_stock_id.id,
                "location_dest_id": self.env.ref("stock.stock_location_customers").id,
            })],
        })
        picking.action_confirm()
        picking.action_assign()
        self.assertEqual(picking.state, "assigned")
        return picking

    def test_rollover_uses_past_plan_instead_of_future(self):
        day = business_date()
        self.assignment.business_date = day - timedelta(days=1)
        future_outlet = self.env["res.partner"].create({
            "name": "Future route only", "company_id": self.company.id,
        })
        future = self.assignment.copy({
            "business_date": day + timedelta(days=2), "outlet_ids": [Command.set(future_outlet.ids)],
        })
        current, actual_day = self.service()._current_assignment()
        self.assertEqual(actual_day, day)
        self.assertEqual(current.outlet_ids, self.outlet)
        self.assertEqual(current.product_ids, self.assignment.product_ids)
        self.assertEqual(current.warehouse_id, self.warehouse)
        self.assertEqual(current.pricelist_id, self.pricelist)
        self.assertEqual(current.company_id, self.company)
        self.assertEqual(current.user_id, self.mobile)
        again, _day = self.service()._current_assignment()
        self.assertEqual(again, current)
        self.assertEqual(future.business_date, day + timedelta(days=2))
        self.assertEqual(future.outlet_ids, future_outlet)

    def test_rollover_future_only_does_not_create_today(self):
        day = business_date()
        self.assignment.business_date = day + timedelta(days=2)
        with self.assertRaises(AccessError):
            self.service()._current_assignment()
        self.assertEqual(self.env["id.mobile.workday"].search_count([
            ("user_id", "=", self.mobile.id), ("company_id", "=", self.company.id),
            ("business_date", "=", day),
        ]), 0)

    def test_rollover_preserves_existing_today(self):
        current, _day = self.service()._current_assignment()
        self.assertEqual(current, self.assignment)
        self.assertEqual(self.service()._current_assignment()[0], self.assignment)

    def test_rollover_inactive_today_is_not_recreated_or_reenabled(self):
        day = business_date()
        self.assignment.copy({"business_date": day - timedelta(days=1)})
        self.assignment.active = False
        with self.assertRaisesRegex(AccessError, "inactive"):
            self.service()._current_assignment()
        self.assertFalse(self.assignment.active)
        self.assertEqual(self.env["id.mobile.workday"].with_context(active_test=False).search_count([
            ("user_id", "=", self.mobile.id), ("company_id", "=", self.company.id),
            ("business_date", "=", day),
        ]), 1)

    def extra_product(self, code):
        # Create a persisted second variant explicitly. product.product.copy()
        # can return an empty variant record in Odoo19's template copy flow.
        product = self.env["product.product"].create({
            "name": "Extra API Product", "default_code": code, "principal_id": self.principal.id,
            "company_id": False, "uom_id": self.product.uom_id.id, "list_price": 1000,
            "carton_qty": 24, "inner_qty": 6, "type": "consu", "is_storable": True,
            "taxes_id": [Command.clear()],
        })
        self.assertTrue(product.id)
        return product

    def hide_product_rule(self):
        self.env["ir.rule"].create({
            "name": "Hide assigned test product", "model_id": self.env.ref("product.model_product_product").id,
            "domain_force": "[('id', '!=', %s)]" % self.product.id,
        })

    def test_bootstrap_and_catalog_are_scoped_and_tax_excluded(self):
        bootstrap = self.service()._bootstrap_payload()
        self.assertEqual(bootstrap["id"], str(self.mobile.id))
        self.assertEqual(bootstrap["companyId"], str(self.company.id))
        self.assertEqual(bootstrap["companyName"], self.company.name)
        self.assertEqual(bootstrap["roles"], ["sales"])
        snapshot = self.service()._snapshot_payload()
        self.assertEqual(snapshot["scope"]["warehouse_id"], str(self.warehouse.id))
        self.assertEqual(snapshot["warehouseName"], self.warehouse.name)
        self.assertEqual(snapshot["scope"]["business_date"], business_date().isoformat())
        self.assertEqual(snapshot["products"][0]["packaging"], {"carton": 24, "pack": 6, "pcs": 1})
        self.assertEqual(snapshot["products"][0]["price"], 24000)
        self.assertEqual(snapshot["products"][0]["stock"], 1.5)
        self.assertEqual([p["id"] for p in snapshot["outlets"]], [str(self.outlet.id)])
        self.assertEqual(snapshot["deliveries"], [])
        serialized = str(snapshot)
        for secret in ("standard_price", "vat", "phone", "amount_residual", "demo_unrestricted"):
            self.assertNotIn(secret, serialized)
        self.assertEqual(snapshot["version"], self.service()._snapshot_payload()["version"])

    def test_delivery_manifest_uses_native_do_lines_and_all_assignment_boundaries(self):
        before = self.service()._snapshot_payload()
        outlet2 = self.env["res.partner"].create({
            "name": "API Scheduled Outlet 2", "company_id": self.company.id,
            "partner_latitude": 1.47, "partner_longitude": 124.84,
            "street": "Second Street",
        })
        self.assignment.outlet_ids = [Command.link(outlet2.id)]
        first = self._delivery("DO-NATIVE-001", quantity=2)
        second = self._delivery("DO-NATIVE-002", partner=outlet2, quantity=3)

        # Each otherwise-plausible DO crosses exactly one authoritative boundary.
        self._delivery("DO-OTHER-WAREHOUSE", warehouse=self.other_warehouse)
        self._delivery("DO-OTHER-DRIVER", user=self.other)
        unassigned = self.env["res.partner"].create({
            "name": "Unassigned delivery outlet", "company_id": self.company.id,
            "partner_latitude": 1.48, "partner_longitude": 124.85,
        })
        self._delivery("DO-OTHER-OUTLET", partner=unassigned)
        self._delivery(
            "DO-OTHER-DAY",
            scheduled_date=datetime.combine(business_date() + timedelta(days=1), time(1)),
        )
        self.mobile.company_ids = [Command.link(self.foreign.id)]
        foreign_partner = self.env["res.partner"].create({
            "name": "Foreign outlet", "company_id": self.foreign.id,
            "partner_latitude": 1.49, "partner_longitude": 124.86,
        })
        self._delivery(
            "DO-OTHER-COMPANY", warehouse=self.foreign_warehouse,
            partner=foreign_partner, company=self.foreign,
        )

        snapshot = self.service()._snapshot_payload()
        self.assertNotEqual(snapshot["version"], before["version"])
        self.assertEqual(
            [row["id"] for row in snapshot["deliveries"]],
            [first.name, second.name],
        )
        first_task = snapshot["deliveries"][0]
        self.assertEqual(first_task["workflow_version"], 2)
        self.assertEqual(first_task["trip"], "TRIP-NATIVE-01")
        self.assertEqual(first_task["outlet_id"], str(self.outlet.id))
        self.assertEqual(first_task["owner"], f"{self.company.id}:{self.mobile.id}")
        self.assertEqual(first_task["business_date"], business_date().isoformat())
        self.assertEqual(first_task["site"], {
            "latitude": self.outlet.partner_latitude,
            "longitude": self.outlet.partner_longitude,
            "radius": self.assignment.outlet_radius,
        })
        self.assertEqual(first_task["lines"], [{
            "id": str(first.move_ids.id),
            "name": "[API-SKU] API Product",
            "quantity": 2,
            "unit": self.product.uom_id.name,
        }])
        self.assertTrue(first_task["version"].startswith("odoo-delivery-v1:"))
        uuid = "11111111-1111-4111-8111-111111111111"
        pod = self.env["id.mobile.command"].sudo().create({
            "client_uuid": uuid,
            "fingerprint": uuid,
            "command_type": "delivery.pod.submit",
            "user_id": self.mobile.id,
            "company_id": self.company.id,
            "status": "accepted",
            "payload_json": json.dumps({
                "source": {**first_task, "site": {**first_task["site"], "demo_unrestricted": True}},
            }),
        })
        # PostgreSQL audit timestamps use the database clock, independent of freezegun.
        pod.flush_recordset()
        self.env.cr.execute(
            "UPDATE id_mobile_command SET create_date = %s WHERE id = %s",
            (MOBILE_TEST_UTC, pod.id),
        )
        pod.invalidate_recordset(["create_date"])
        after_pod = self.service()._snapshot_payload()
        self.assertEqual(after_pod["accepted_delivery_pods"], {first.name: uuid})
        self.assertEqual(after_pod["version"], snapshot["version"])
        self.assertEqual(after_pod["deliveries"], snapshot["deliveries"])
        for changed in (
            {"version": "stale"}, {"outlet_id": str(outlet2.id)},
            {"site": {**first_task["site"], "latitude": 0, "demo_unrestricted": True}},
        ):
            pod.payload_json = json.dumps({"source": {**first_task, **changed}})
            self.assertEqual(self.service()._snapshot_payload()["accepted_delivery_pods"], {})
        serialized = json.dumps(snapshot["deliveries"])
        for excluded in (
            "DO-OTHER-WAREHOUSE", "DO-OTHER-DRIVER", "DO-OTHER-OUTLET",
            "DO-OTHER-DAY", "DO-OTHER-COMPANY", "standard_price", "lot_id",
        ):
            self.assertNotIn(excluded, serialized)

    def test_snapshot_includes_approval_tiers_when_id_approval_installed(self):
        """BE-18: tier approval untuk pratinjau; opsional dan tanpa dependensi manifest."""
        if "fmcg.approval.category" not in self.env:
            self.skipTest("id_approval tidak terpasang")
        snapshot = self.service()._snapshot_payload()
        tiers = snapshot["approval_tiers"]["discount"]
        self.assertIn(tiers["scope"], ("order", "outlet_month", "salesman_day"))
        self.assertIn("free_zone_max", tiers["default"])
        self.assertTrue(tiers["default"]["tiers"])
        self.assertIsInstance(tiers["usage"], list)

    def test_snapshot_omits_unrepresentable_approval_names(self):
        if "fmcg.approval.category" not in self.env:
            self.skipTest("id_approval tidak terpasang")
        category = self.env.ref("id_approval.rule_tactical_tier0").sudo().category_id
        before = self.service()._snapshot_payload()
        for ranges, amounts in [(True, False), (False, True)]:
            category.write({"enforce_tier_ranges": ranges, "has_amount_tiers": amounts})
            after = self.service()._snapshot_payload()
            self.assertEqual(before["version"], after["version"])
            block = after["approval_tiers"]["discount"]["default"]
            self.assertEqual(block["free_zone_max"], before["approval_tiers"]["discount"]["default"]["free_zone_max"])
            self.assertEqual(block["tiers"], [])

    def test_approval_tiers_do_not_change_snapshot_version(self):
        """Regresi CI PR #179: konfigurasi/pemakaian tier di luar digest, agar command offline tidak 'stale'."""
        if "fmcg.approval.category" not in self.env:
            self.skipTest("id_approval tidak terpasang")
        before = self.service()._snapshot_payload()
        self.assertIn("approval_tiers", before)
        self.assertNotIn("approval_tiers", self.service()._snapshot_payload(include_volatile=False))
        self.env.ref("id_approval.rule_tactical_tier0").sudo().max_discount = 9.0
        after = self.service()._snapshot_payload()
        self.assertNotEqual(before["approval_tiers"], after["approval_tiers"])
        self.assertEqual(before["version"], after["version"])
        self.assertEqual(
            before["version"],
            self.service()._snapshot_payload(include_volatile=False)["version"])

    def test_snapshot_commercial_carries_credit_mode(self):
        """BE-19: kebijakan kredit outlet dikirim agar PWA dapat memblokir mode strict."""
        self.assertEqual(self.service()._snapshot_payload()["outlets"][0]["commercial"]["credit_mode"], "limit")
        self.outlet.credit_mode = "strict"
        self.assertEqual(self.service()._snapshot_payload()["outlets"][0]["commercial"]["credit_mode"], "strict")

    def test_outlet_credit_block_is_empty_without_overdue_invoices(self):
        self.assertEqual(self.service()._snapshot_payload()["outlet_credit"], {})
        self.assertNotIn("outlet_credit", self.service()._snapshot_payload(include_volatile=False))

    def test_outlet_credit_reports_overdue_outside_digest(self):
        """BE-19: tunggakan berubah tiap pembayaran → di luar digest; kriteria sama dengan sale.order."""
        seen = {}
        account_move = type(self.env["account.move"])

        def fake_read_group(model, domain, groupby=(), aggregates=(), *args, **kwargs):
            seen["domain"], seen["groupby"], seen["aggregates"] = domain, list(groupby), list(aggregates)
            return [(self.outlet, 2, 150000.0, business_date() - timedelta(days=9))]

        before = self.service()._snapshot_payload(include_volatile=False)
        with patch.object(account_move, "_read_group", fake_read_group):
            snapshot = self.service()._snapshot_payload()
        self.assertEqual(snapshot["outlet_credit"], {str(self.outlet.id): {
            "overdue_count": 2, "overdue_total": 150000.0,
            "oldest_due": (business_date() - timedelta(days=9)).isoformat(),
        }})
        self.assertEqual(snapshot["version"], before["version"])
        domain = seen["domain"]
        for clause in (
            ("company_id", "=", self.company.id), ("move_type", "=", "out_invoice"), ("state", "=", "posted"),
            ("payment_state", "not in", ["paid", "in_payment", "reversed"]),
            ("invoice_date_due", "<", business_date()),
        ):
            self.assertIn(clause, domain)
        self.assertIn(("commercial_partner_id", "in", [self.outlet.commercial_partner_id.id]), domain)
        self.assertNotIn("amount_residual", str(snapshot))

    def test_outlet_summary_respects_native_sales_acl_and_assigned_scope(self):
        self.outlet.pic_name = "Outlet contact"
        self.outlet.with_company(self.company).credit_limit = 1000000
        self.company.currency_id.active = True
        order = self.env["sale.order"].with_company(self.company).create({
            "partner_id": self.outlet.id, "company_id": self.company.id,
            "warehouse_id": self.warehouse.id, "pricelist_id": self.pricelist.id,
            "user_id": self.mobile.id,
            "order_line": [Command.create({"product_id": self.product.id, "product_uom_qty": 2,
                                           "price_unit": 1250, "tax_ids": [Command.clear()]})],
        })
        order.action_confirm()
        first = self.service()._snapshot_payload()["outlets"][0]["commercial"]
        self.assertIsNone(first["max_order"])
        self.assertIsNone(first["top_sku"])
        self.assertEqual(first["contact"], "Outlet contact")
        self.assertIsNone(first["previous_visit_total"])
        self.mobile.group_ids = [Command.link(self.env.ref("sales_team.group_sale_salesman").id)]
        summary = self.service()._snapshot_payload()["outlets"][0]["commercial"]
        self.assertEqual(summary["max_order"], order.amount_untaxed)
        self.assertEqual(summary["top_sku"], self.product.default_code)
        other_partner = self.env["res.partner"].create({"name": "Unassigned outlet", "company_id": self.company.id})
        other_order = order.copy({"partner_id": other_partner.id})
        other_order.order_line.write({"price_unit": 999999})
        other_order.action_confirm()
        scoped = self.service()._snapshot_payload()["outlets"]
        self.assertNotIn(str(other_partner.id), [row["id"] for row in scoped])
        self.assertEqual(scoped[0]["commercial"]["max_order"], order.amount_untaxed)

    def test_missing_role_assignment_and_portal_are_denied(self):
        for user in (self.other, self.internal, self.portal):
            with self.assertRaises(AccessError):
                self.service(user)._snapshot_payload()
        self.assignment.active = False
        with self.assertRaises(AccessError):
            self.service()._bootstrap_payload()

    def test_own_assignment_read_only_acl(self):
        own = self.env["id.mobile.workday"].with_user(self.mobile).search([])
        self.assertEqual(own, self.assignment)
        self.assertFalse(self.env["id.mobile.workday"].with_user(self.other).search([]))
        with self.assertRaises(AccessError):
            self.assignment.with_user(self.mobile).write({"warehouse_id": self.other_warehouse.id})
        with self.assertRaises(AccessError):
            self.assignment.with_user(self.mobile).unlink()
        with self.assertRaises(AccessError):
            self.env["id.mobile.workday"].with_user(self.mobile).create({"business_date": business_date()})

    def test_mobile_read_group_does_not_grant_business_write_access(self):
        with self.assertRaises(AccessError):
            self.env["sale.order"].with_user(self.mobile).create({"partner_id": self.outlet.id})
        with self.assertRaises(AccessError):
            self.env["stock.quant"].with_user(self.mobile).create({
                "product_id": self.product.id, "location_id": self.warehouse.lot_stock_id.id,
            })

    def test_empty_catalog_or_stops_is_configuration_error(self):
        self.assignment.product_ids = [Command.clear()]
        with self.assertRaises(UserError):
            self.service()._snapshot_payload()

    def test_company_membership_rechecked_and_cross_company_config_rejected(self):
        with self.assertRaises(ValidationError), self.env.cr.savepoint():
            self.assignment.company_id = self.foreign
        self.assignment.active = False
        self.mobile.company_ids = [Command.link(self.foreign.id)]
        self.mobile.company_id = self.foreign
        with self.assertRaises(AccessError):
            self.service()._snapshot_payload()

    def test_invalid_packaging_and_duplicate_codes_fail_closed(self):
        self.product.inner_qty = 5
        with self.assertRaises(UserError):
            self.service()._snapshot_payload()
        self.product.inner_qty = 6
        duplicate = self.extra_product(self.product.default_code)
        self.assignment.product_ids = [Command.link(duplicate.id)]
        with self.assertRaises(UserError):
            self.service()._snapshot_payload()

    def test_product_record_rule_is_not_bypassed(self):
        self.hide_product_rule()
        visible = self.env["product.product"].with_user(self.mobile).search([("id", "=", self.product.id)])
        self.assertFalse(visible)
        self.assertFalse(self.service().env.su)
        # Odoo filters hidden records from the assignment's M2M relation. An
        # entirely hidden catalog becomes empty and must not return a snapshot.
        with self.assertRaisesRegex(UserError, "Assign at least one product"):
            self.service()._snapshot_payload()

    def test_partially_hidden_catalog_preserves_native_record_rules(self):
        visible = self.extra_product("API-VISIBLE")
        self.assignment.product_ids = [Command.link(visible.id)]
        self.hide_product_rule()
        # Read relations afresh as a request would, rather than inheriting the
        # administrator's prefetched M2M while provisioning the assignment.
        self.env.invalidate_all()
        service = self.service()
        self.assertFalse(service.env.su)
        allowed = self.env["product.product"].with_user(self.mobile).search([
            ("id", "in", (self.product | visible).ids),
        ])
        self.assertEqual(allowed.ids, visible.ids)
        payload = service._snapshot_payload()
        self.assertEqual([row["id"] for row in payload["products"]], [str(visible.id)])
        self.assertNotIn(self.product.default_code, [row["sku_code"] for row in payload["products"]])
        # Explicit access to a recordset containing a forbidden SKU still fails;
        # neither relation filtering nor snapshot reads grant access to it.
        with self.assertRaises(AccessError):
            service.env["product.product"].browse((self.product | visible).ids).check_access("read")

    def test_day_rollover_is_conflict_not_a_new_scope(self):
        with patch("odoo.addons.id_mobile_api.models.mobile_workday.business_date", side_effect=[
            business_date(), business_date().replace(year=2000),
        ]):
            with self.assertRaises(MobileReadConflict):
                self.service()._bootstrap_payload()

    def test_read_does_not_write_business_models(self):
        models = ("sale.order", "stock.picking", "stock.move", "account.move", "account.payment", "id.mobile.workday")
        before = {model: self.env[model].search_count([]) for model in models}
        config_date = self.assignment.write_date
        self.service()._bootstrap_payload()
        self.service()._snapshot_payload()
        self.assertEqual(before, {model: self.env[model].search_count([]) for model in models})
        self.assertEqual(self.assignment.write_date, config_date)


@tagged("post_install", "-at_install")
class TestMobileReadHttp(MobileFixture, HttpCase):
    def test_public_portal_role_and_query_isolation(self):
        response = self.url_open("/api/v1/me/bootstrap")
        self.assertEqual(response.status_code, 401)
        self.authenticate(self.portal.login, "mobile-api-portal")
        self.assertEqual(self.url_open("/api/v1/sync/snapshot").status_code, 403)
        self.authenticate(self.internal.login, "mobile-api-denied")
        self.assertEqual(self.url_open("/api/v1/me/bootstrap").status_code, 403)
        self.authenticate(self.other.login, "mobile-api-other")
        self.assertEqual(self.url_open("/api/v1/me/bootstrap").status_code, 403)
        self.authenticate(self.mobile.login, "mobile-api-test")
        for query in ("?company_id=1", "?user_id=1", "?warehouse_id=1", "?db=other"):
            self.assertEqual(self.url_open("/api/v1/sync/snapshot" + query).status_code, 400)

    def test_outlet_image_is_private_and_assignment_scoped(self):
        import base64
        from io import BytesIO

        from PIL import Image
        buffer = BytesIO()
        Image.new("RGB", (8, 8), "blue").save(buffer, format="PNG")
        self.outlet.image_1920 = base64.b64encode(buffer.getvalue())
        unassigned = self.env["res.partner"].create({"name": "Other image", "company_id": self.company.id,
                                                   "image_1920": self.outlet.image_1920})
        path = f"/api/v1/outlets/{self.outlet.id}/image"
        self.assertEqual(self.url_open(path).status_code, 401)
        self.authenticate(self.other.login, "mobile-api-other")
        self.assertEqual(self.url_open(path).status_code, 403)
        self.authenticate(self.mobile.login, "mobile-api-test")
        response = self.url_open(path)
        self.assertEqual(response.status_code, 200)
        self.assertTrue(response.content.startswith(b"\x89PNG"))
        self.assertIn("no-store", response.headers["Cache-Control"])
        self.assertIn("Cookie", response.headers["Vary"])
        self.assertNotIn("Access-Control-Allow-Origin", response.headers)
        self.assertEqual(self.url_open(f"/api/v1/outlets/{unassigned.id}/image").status_code, 403)
        self.assertEqual(self.url_open(path + "?company_id=1").status_code, 400)
        self.assertEqual(self.url_open(path, headers={"Origin": "https://other.invalid"}).status_code, 400)

    def test_session_response_cache_boundary_and_read_only_routes(self):
        self.authenticate(self.mobile.login, "mobile-api-test")
        bootstrap = self.url_open("/api/v1/me/bootstrap")
        self.assertEqual(bootstrap.status_code, 200)
        self.assertEqual(bootstrap.json()["id"], str(self.mobile.id))
        self.assertTrue(bootstrap.json()["csrfToken"])
        snapshot = self.url_open("/api/v1/sync/snapshot")
        self.assertEqual(snapshot.status_code, 200)
        self.assertEqual(snapshot.json()["scope"]["company_id"], str(self.company.id))
        self.assertEqual(snapshot.json()["products"][0]["stock"], 1.5)
        self.assertIn("no-store", snapshot.headers["Cache-Control"])
        self.assertIn("Cookie", snapshot.headers["Vary"])
        self.assertNotIn("Access-Control-Allow-Origin", snapshot.headers)
        self.assertEqual(self.url_open("/api/v1/me/bootstrap", data="{}").status_code, 405)
        cross = self.url_open("/api/v1/sync/snapshot", headers={"Origin": "https://other.invalid"})
        self.assertEqual(cross.status_code, 400)
        self.assertEqual(self.url_open("/api/v1/sync/unknown", data="{}").status_code, 404)
        csrf = bootstrap.json()["csrfToken"]
        res = self.url_open("/api/v1/sync/commands", data="{}", headers={"X-CSRF-Token": csrf})
        self.assertEqual(res.status_code, 422)
