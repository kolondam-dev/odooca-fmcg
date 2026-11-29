import json
from datetime import datetime

from odoo import Command, fields
from odoo.exceptions import AccessError, UserError
from odoo.tests import TransactionCase, tagged

from .test_read_api import MOBILE_TEST_UTC, MobileFixture, business_date


@tagged("post_install", "-at_install")
class TestReturnHandover(MobileFixture, TransactionCase):

    def _picking(self, operation, quantity, origin_move=None):
        receiving = operation.code == "incoming"
        customers = self.env.ref("stock.stock_location_customers")
        stock = self.warehouse.lot_stock_id
        source, destination = (customers, stock) if receiving else (stock, customers)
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
                "origin_returned_move_id": origin_move.id if origin_move else False,
            })],
        })
        picking.action_confirm()
        picking.action_assign()
        picking.move_ids.quantity = quantity
        picking.move_ids.picked = True
        picking._action_done()
        self.assertEqual(picking.state, "done")
        return picking

    def _return_with_pod(self, returned):
        delivery = self._picking(self.warehouse.out_type_id, 10)
        receipt = self.env["id.mobile.command"].sudo().create({
            "client_uuid": "11111111-1111-4111-8111-111111111111",
            "fingerprint": "return-handover-test",
            "command_type": "delivery.pod.submit",
            "user_id": self.mobile.id,
            "company_id": self.company.id,
            "status": "accepted",
            "reference": "POD-HANDOVER",
            "payload_json": json.dumps({
                "source": {
                    "id": delivery.name, "trip": delivery.origin,
                    "outlet_id": str(delivery.partner_id.id), "business_date": business_date().isoformat(),
                },
                "outcome": "partial",
                "lines": [{"id": str(delivery.move_ids.id), "received": 6}],
            }),
        })
        receipt.flush_recordset()
        self.env.cr.execute(
            "UPDATE id_mobile_command SET create_date = %s WHERE id = %s", (fields.Datetime.now(), receipt.id),
        )
        receipt.invalidate_recordset(["create_date"])
        picking = self._picking(self.warehouse.in_type_id, returned, delivery.move_ids)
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
        self.assertIn("POD-HANDOVER", picking.fmcg_handover_summary)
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
