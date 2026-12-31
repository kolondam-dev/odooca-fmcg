import json
from unittest.mock import patch
from uuid import uuid4
from datetime import datetime, timedelta

from odoo import Command, fields
from odoo.exceptions import AccessError, UserError
from odoo.tests import TransactionCase, tagged

from odoo.tests.common import new_test_user

from ..models.mobile_workday import MobileReadConflict
from .test_evidence_api import EvidenceFixture
from .test_read_api import MOBILE_TEST_UTC


@tagged("post_install", "-at_install")
class TestReturnHandover(EvidenceFixture, TransactionCase):

    def _delivery(self, quantity):
        operation = self.warehouse.out_type_id
        source = self.warehouse.lot_stock_id
        destination = self.env.ref("stock.stock_location_customers")
        picking = self.env["stock.picking"].with_company(self.company).create({
            "picking_type_id": operation.id,
            "partner_id": self.outlet.id,
            "user_id": self.mobile.id,
            "scheduled_date": datetime.fromisoformat(MOBILE_TEST_UTC),
            "origin": "TRIP-HANDOVER",
            "location_id": source.id,
            "location_dest_id": destination.id,
            "move_ids": [Command.create({
                "company_id": self.company.id,
                "product_id": self.product.id,
                "product_uom": self.product.uom_id.id,
                "product_uom_qty": quantity,
                "location_id": source.id,
                "location_dest_id": destination.id,
            })],
        })
        picking.action_confirm()
        picking.action_assign()
        self.assertEqual(picking.state, "assigned")
        return picking

    def _return_with_pod(self, returned, sent=10, client_quantity=None, received=6, rollback=False):
        delivery = self._delivery(10)
        workday = self.env["id.mobile.workday"].with_user(self.mobile).with_company(self.company)
        manifest, = workday._snapshot_payload()["deliveries"]
        self.assertEqual(manifest["id"], delivery.name)
        metadata = self.metadata()
        evidence, created = self.api()._capture(metadata, self.source)
        self.assertTrue(created)
        model = self.env["id.mobile.command"].with_user(self.mobile).with_company(self.company)
        command = {
            "client_uuid": str(uuid4()),
            "type": "delivery.pod.submit",
            "payload": {
                "source": manifest,
                "recipient": "Budi",
                "evidence": {"id": metadata["client_uuid"], "packageHash": evidence["original_sha256"]},
                "outcome": "partial" if received else "rejected",
                "lines": [{"id": str(delivery.move_ids.id), "received": received}],
            },
        }
        if client_quantity is not None:
            command["payload"]["source"] = dict(manifest, lines=[
                dict(manifest["lines"][0], quantity=client_quantity),
            ])
        quant = self.env["stock.quant"].with_company(self.company)
        before = quant._get_available_quantity(self.product, self.warehouse.lot_stock_id)
        if rollback:
            persist = type(model)._create_log_record

            def fail_after_insert(records, vals):
                row = persist(records, vals)
                row.flush_recordset()
                self.assertEqual(row.dispatch_manifest_lines, manifest["lines"])
                raise UserError("Simulated post-insert failure")

            with patch.object(type(model), "_create_log_record", fail_after_insert):
                with self.assertRaisesRegex(UserError, "Simulated post-insert failure"):
                    model.process_command(command)
            self.assertFalse(model.sudo().search([("client_uuid", "=", command["client_uuid"])]))
            self.assertEqual(quant._get_available_quantity(self.product, self.warehouse.lot_stock_id), before)
            self.assertEqual(delivery.state, "assigned")
        resolver = type(workday)._delivery_manifest_pickings
        with patch.object(type(workday), "_delivery_manifest_pickings", autospec=True, side_effect=resolver) as calls:
            result = model.with_context(default_dispatch_manifest_lines=[{"quantity": 1}]).process_command(command)
            self.assertEqual(calls.call_count, 1)
            self.assertEqual(calls.call_args.kwargs["trip_id"], delivery.origin)
            self.assertEqual(calls.call_args.kwargs["do_name"], delivery.name)
        self.assertEqual(result["status"], "accepted")
        self.assertEqual(model.process_command(command)["reference"], result["reference"])
        with self.assertRaises(MobileReadConflict):
            model.process_command(dict(command, payload=dict(command["payload"], recipient="Other")))
        self.assertEqual(quant._get_available_quantity(self.product, self.warehouse.lot_stock_id), before)
        self.assertFalse(delivery.move_ids.returned_move_ids)
        receipt = model.sudo().search([("client_uuid", "=", command["client_uuid"])])
        receipt.ensure_one()
        # PostgreSQL does not share the fixture's frozen Python clock.
        receipt.flush_recordset()
        self.env.cr.execute(
            "UPDATE id_mobile_command SET create_date = %s WHERE id = %s", (fields.Datetime.now(), receipt.id),
        )
        receipt.invalidate_recordset(["create_date"])
        accepted = workday._snapshot_payload()["accepted_delivery_pods"]
        if client_quantity is None:
            self.assertEqual(accepted[delivery.name], command["client_uuid"])
        else:
            self.assertNotIn(delivery.name, accepted)
        self.assertEqual(receipt.dispatch_manifest_lines, manifest["lines"])
        self.assertEqual(manifest["lines"][0]["quantity"], 10)
        delivery.move_ids.quantity = sent
        delivery.move_ids.picked = True
        delivery.with_context(skip_backorder=True, picking_ids_not_to_backorder=delivery.ids).button_validate()
        self.assertEqual(delivery.state, "done")
        self.assertEqual(delivery.move_ids.quantity, sent)
        before = quant._get_available_quantity(self.product, self.warehouse.lot_stock_id)
        self.assertEqual(model.process_command(command), result)
        receipt.invalidate_recordset()
        self.assertEqual(receipt.dispatch_manifest_lines, manifest["lines"])
        wizard = self.env["stock.return.picking"].with_company(self.company).with_context(
            active_model="stock.picking", active_id=delivery.id, active_ids=delivery.ids,
        ).create({"picking_id": delivery.id})
        wizard.product_return_moves.ensure_one().quantity = returned
        action = wizard.action_create_returns()
        picking = delivery.browse(action["res_id"])
        self.assertEqual(picking.move_ids.origin_returned_move_id, delivery.move_ids)
        picking.move_ids.quantity = returned
        picking.move_ids.picked = True
        picking.button_validate()
        self.assertEqual(picking.state, "done")
        self.assertEqual(quant._get_available_quantity(self.product, self.warehouse.lot_stock_id), before + returned)
        return picking, receipt

    def test_handover_records_receiver_without_moving_stock_again(self):
        picking, pod = self._return_with_pod(4)
        self.env.user.write({"group_ids": [Command.link(self.env.ref("stock.group_stock_manager").id)]})
        with self.assertRaises(AccessError):
            picking.with_user(self.mobile).action_fmcg_confirm_return_handover()
        with self.assertRaises(AccessError):
            picking.write({"fmcg_handover_received_by": self.mobile.id})
        quant = self.env["stock.quant"].with_company(self.company)
        before = quant._get_available_quantity(self.product, self.warehouse.lot_stock_id)
        self.assertTrue(picking.action_fmcg_confirm_return_handover())
        self.assertEqual(picking.fmcg_handover_pod, pod)
        self.assertEqual(picking.fmcg_handover_received_by, self.env.user)
        self.assertIn(pod.reference, picking.fmcg_handover_summary)
        confirmed_at = picking.fmcg_handover_received_at
        self.assertTrue(picking.action_fmcg_confirm_return_handover())
        self.assertEqual(picking.fmcg_handover_received_at, confirmed_at)
        self.assertEqual(quant._get_available_quantity(self.product, self.warehouse.lot_stock_id), before)
        with self.assertRaises(AccessError):
            picking.fmcg_handover_note = "replace audit note"

    def test_discrepancy_requires_note(self):
        picking, _pod = self._return_with_pod(3)
        self.env.user.write({"group_ids": [Command.link(self.env.ref("stock.group_stock_manager").id)]})
        with self.assertRaises(UserError):
            picking.action_fmcg_confirm_return_handover()
        self.assertFalse(picking.fmcg_handover_received_at)
        picking.fmcg_handover_note = "One unit missing at handover"
        self.assertTrue(picking.action_fmcg_confirm_return_handover())
        self.assertIn("4", picking.fmcg_handover_summary)
        self.assertIn("3", picking.fmcg_handover_summary)

    def test_foreign_manager_cannot_confirm(self):
        picking, _pod = self._return_with_pod(4)
        manager = new_test_user(
            self.env, login="foreign-handover-manager", groups="stock.group_stock_manager",
            company_id=self.foreign.id, company_ids=[Command.set(self.foreign.ids)],
        )
        with self.assertRaises(AccessError):
            picking.with_user(manager).with_context(
                allowed_company_ids=[self.foreign.id],
            ).action_fmcg_confirm_return_handover()
        self.assertFalse(picking.fmcg_handover_received_at)

    def test_manifest_short_dispatch_requires_explanation(self):
        picking, _pod = self._return_with_pod(2, sent=8)
        self.env.user.write({"group_ids": [Command.link(self.env.ref("stock.group_stock_manager").id)]})
        quant = self.env["stock.quant"].with_company(self.company)
        before = quant._get_available_quantity(self.product, self.warehouse.lot_stock_id)
        with self.assertRaises(UserError):
            picking.action_fmcg_confirm_return_handover()
        self.assertFalse(picking.fmcg_handover_pod)
        picking.fmcg_handover_note = "Two units not dispatched"
        self.assertTrue(picking.action_fmcg_confirm_return_handover())
        self.assertIn("manifest 10", picking.fmcg_handover_summary)
        self.assertIn("dispatched 8", picking.fmcg_handover_summary)
        self.assertEqual(quant._get_available_quantity(self.product, self.warehouse.lot_stock_id), before)

    def test_different_driver_pod_cannot_sign_handover(self):
        picking, pod = self._return_with_pod(4)
        self.env.user.write({"group_ids": [Command.link(self.env.ref("stock.group_stock_manager").id)]})
        delivery = picking.move_ids.origin_returned_move_id.picking_id
        self.assertNotEqual(pod.user_id, self.other)
        delivery.user_id = self.other
        with self.assertRaises(UserError):
            picking.action_fmcg_confirm_return_handover()
        self.assertFalse(picking.fmcg_handover_pod)
        self.assertFalse(picking.fmcg_handover_received_by)
        self.assertFalse(picking.fmcg_handover_received_at)
        self.assertFalse(picking.fmcg_handover_summary)

    def test_client_cannot_hide_short_dispatch(self):
        picking, pod = self._return_with_pod(2, sent=8, client_quantity=8)
        self.env.user.write({"group_ids": [Command.link(self.env.ref("stock.group_stock_manager").id)]})
        self.assertEqual(pod.dispatch_manifest_lines[0]["quantity"], 10)
        with self.assertRaises(UserError):
            picking.action_fmcg_confirm_return_handover()
        self.assertFalse(picking.fmcg_handover_received_at)
        picking.fmcg_handover_note = "Two units not loaded, driver sent a stale manifest"
        self.assertTrue(picking.action_fmcg_confirm_return_handover())
        self.assertIn("manifest 10", picking.fmcg_handover_summary)
        self.assertIn("dispatched 8", picking.fmcg_handover_summary)

    def test_dispatch_evidence_is_orm_immutable(self):
        picking, pod = self._return_with_pod(4)
        manager = new_test_user(
            self.env, login="pod-auditor", groups="base.group_system",
            company_id=self.company.id, company_ids=[Command.set(self.company.ids)],
        )
        audit = pod.with_user(manager).with_company(self.company)
        self.assertFalse(audit.env.su)
        self.assertEqual(audit.read(["status"])[0]["status"], "accepted")
        vals = {
            "client_uuid": str(uuid4()), "command_type": pod.command_type, "user_id": self.mobile.id,
            "company_id": self.company.id, "payload_json": pod.payload_json, "fingerprint": "fixture",
            "status": "accepted",
        }
        for row in (audit, pod.with_user(self.mobile).with_company(self.company), pod.sudo()):
            with self.assertRaises(AccessError):
                row.create(vals)
            with self.assertRaises(AccessError):
                row.create(dict(vals, dispatch_manifest_lines=pod.dispatch_manifest_lines))
            with self.assertRaises(AccessError):
                row.with_context(default_command_type=pod.command_type).create(
                    {k: v for k, v in vals.items() if k != "command_type"})
            with self.assertRaises(AccessError):
                row.copy({"client_uuid": str(uuid4())})
            for change in ({"dispatch_manifest_lines": False}, {"payload_json": "{}"},
                           {"status": "rejected"}, {"command_type": "sales.visit.check_in"},
                           {"user_id": self.other.id}, {"reference": "replaced"}):
                with self.assertRaises(AccessError):
                    row.write(change)
            with self.assertRaises(AccessError):
                row.unlink()
        other_vals = dict(vals, command_type="sales.visit.check_in", payload_json="{}")
        with self.assertRaises(AccessError):
            audit.with_context(default_dispatch_manifest_lines=pod.dispatch_manifest_lines).create(other_vals)
        with self.assertRaises(AccessError):
            audit.create([other_vals, dict(vals, client_uuid=str(uuid4()))])
        other = audit.create(other_vals)
        other.write({"reference": "unrelated"})
        with self.assertRaises(AccessError):
            other.write({"command_type": pod.command_type})
        with self.assertRaises(AccessError):
            other.write({"dispatch_manifest_lines": pod.dispatch_manifest_lines})
        with self.assertRaises(AccessError):
            (other | audit).write({"payload_json": "{}"})
        self.assertEqual(other.reference, "unrelated")
        self.assertEqual(pod.dispatch_manifest_lines[0]["quantity"], 10)
        self.assertFalse(picking.fmcg_handover_received_at)

    def test_historical_pod_replay_does_not_backfill_manifest(self):
        picking, pod = self._return_with_pod(4)
        # Simulate the pre-upgrade NULL column only in this disposable transaction.
        pod.flush_recordset()
        self.env.cr.execute("UPDATE id_mobile_command SET dispatch_manifest_lines = NULL WHERE id = %s", (pod.id,))
        pod.invalidate_recordset(["dispatch_manifest_lines"])
        command = json.loads(pod.payload_json)
        model = self.env["id.mobile.command"].with_user(self.mobile).with_company(self.company)
        self.assertEqual(model.process_command(command)["reference"], pod.reference)
        self.assertFalse(pod.dispatch_manifest_lines)
        with self.assertRaises(AccessError):
            pod.write({"dispatch_manifest_lines": command["payload"]["source"]["lines"]})
        self.env.user.write({"group_ids": [Command.link(self.env.ref("stock.group_stock_manager").id)]})
        with self.assertRaises(UserError):
            picking.action_fmcg_confirm_return_handover()
        self.assertFalse(picking.fmcg_handover_pod)
        picking.fmcg_handover_note = "Reviewed historical delivery with warehouse supervisor"
        self.assertTrue(picking.action_fmcg_confirm_return_handover())
        self.assertFalse(pod.dispatch_manifest_lines)

    def test_full_rejection_rollback_retry_and_native_return(self):
        picking, pod = self._return_with_pod(10, received=0, rollback=True)
        self.env.user.write({"group_ids": [Command.link(self.env.ref("stock.group_stock_manager").id)]})
        quant = self.env["stock.quant"].with_company(self.company)
        before = quant._get_available_quantity(self.product, self.warehouse.lot_stock_id)
        self.assertTrue(picking.action_fmcg_confirm_return_handover())
        self.assertEqual(picking.fmcg_handover_pod, pod)
        self.assertEqual(picking.move_ids.quantity, 10)
        self.assertEqual(quant._get_available_quantity(self.product, self.warehouse.lot_stock_id), before)

    def test_receipt_wita_day_is_half_open(self):
        picking, pod = self._return_with_pod(4)
        delivery = picking.move_ids.origin_returned_move_id.picking_id
        midnight = datetime.fromisoformat(MOBILE_TEST_UTC).replace(hour=0) - timedelta(hours=8)
        for seconds, valid in ((-1, False), (0, True), (86399, True), (86400, False)):
            with self.subTest(seconds=seconds):
                pod.flush_recordset()
                self.env.cr.execute("UPDATE id_mobile_command SET create_date = %s WHERE id = %s",
                                    (midnight + timedelta(seconds=seconds), pod.id))
                pod.invalidate_recordset(["create_date"])
                if valid:
                    self.assertEqual(picking._fmcg_return_pod(delivery), pod)
                else:
                    with self.assertRaises(UserError):
                        picking._fmcg_return_pod(delivery)
