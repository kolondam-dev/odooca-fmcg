from uuid import uuid4
from datetime import datetime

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

    def _return_with_pod(self, returned, sent=10):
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
                "outcome": "partial",
                "lines": [{"id": str(delivery.move_ids.id), "received": 6}],
            },
        }
        quant = self.env["stock.quant"].with_company(self.company)
        before = quant._get_available_quantity(self.product, self.warehouse.lot_stock_id)
        result = model.process_command(command)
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
        self.assertEqual(accepted[delivery.name], command["client_uuid"])
        self.assertEqual(manifest["lines"][0]["quantity"], 10)
        delivery.move_ids.quantity = sent
        delivery.move_ids.picked = True
        delivery.with_context(skip_backorder=True, picking_ids_not_to_backorder=delivery.ids).button_validate()
        self.assertEqual(delivery.state, "done")
        self.assertEqual(delivery.move_ids.quantity, sent)
        before = quant._get_available_quantity(self.product, self.warehouse.lot_stock_id)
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
