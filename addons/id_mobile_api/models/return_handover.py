from collections import defaultdict

from odoo import _, api, fields, models
from odoo.exceptions import AccessError, UserError
from odoo.tools.float_utils import float_compare, float_repr

from .mobile_command import extract_cmd_payload, to_wita_date
from .mobile_workday import pod_day_domain


class StockPicking(models.Model):
    _inherit = "stock.picking"

    fmcg_handover_note = fields.Text(string="Condition / Discrepancy", copy=False)
    fmcg_handover_pod = fields.Many2one("id.mobile.command", copy=False, readonly=True, ondelete="restrict")
    fmcg_handover_received_by = fields.Many2one("res.users", copy=False, readonly=True)
    fmcg_handover_received_at = fields.Datetime(copy=False, readonly=True)
    fmcg_handover_summary = fields.Text(copy=False, readonly=True)
    fmcg_handover_available = fields.Boolean(compute="_compute_fmcg_handover_available")

    _fmcg_handover_unique_pod = models.Constraint(
        "UNIQUE(fmcg_handover_pod)",
        "This POD already has a confirmed warehouse handover.",
    )
    _handover_audit_fields = frozenset({
        "fmcg_handover_pod", "fmcg_handover_received_by",
        "fmcg_handover_received_at", "fmcg_handover_summary",
    })

    @api.depends("picking_type_id.code", "move_ids.origin_returned_move_id")
    def _compute_fmcg_handover_available(self):
        for picking in self:
            picking.fmcg_handover_available = (
                picking.picking_type_id.code == "incoming" and bool(picking.move_ids.origin_returned_move_id)
            )

    @api.model_create_multi
    def create(self, vals_list):
        if any(f"default_{name}" in self.env.context for name in self._handover_audit_fields) or any(
            self._handover_audit_fields.intersection(vals) for vals in vals_list
        ):
            raise AccessError(_("Confirm the handover to record its audit fields."))
        return super().create(vals_list)

    def write(self, vals):
        if self._handover_audit_fields.intersection(vals) or (
            "fmcg_handover_note" in vals and self.filtered("fmcg_handover_received_at")
        ):
            raise AccessError(_("Confirmed handover evidence cannot be edited."))
        return super().write(vals)

    def action_fmcg_confirm_return_handover(self):
        self.ensure_one()
        self.check_access("write")
        if not self.env.user.has_group("stock.group_stock_manager"):
            raise AccessError(_("Only a warehouse manager can confirm a return handover."))
        self.flush_recordset(["fmcg_handover_received_at", "fmcg_handover_note"])
        self.env.cr.execute("SELECT id FROM stock_picking WHERE id = %s FOR UPDATE", (self.id,))
        self.invalidate_recordset(["fmcg_handover_received_at", "fmcg_handover_note"])
        if self.fmcg_handover_received_at:
            return True
        moves = self.move_ids.filtered(lambda move: move.state == "done")
        origins = moves.origin_returned_move_id
        delivery = origins.picking_id
        if (
            not self.fmcg_handover_available or self.state != "done" or not moves
            or any(
                not move.origin_returned_move_id or move.origin_returned_move_id.state != "done"
                or move.product_id != move.origin_returned_move_id.product_id
                for move in moves
            )
            or len(delivery) != 1 or delivery.state != "done"
            or delivery.picking_type_id.code != "outgoing" or delivery.company_id != self.company_id
            or delivery.picking_type_id.warehouse_id != self.picking_type_id.warehouse_id
        ):
            raise UserError(_("Validate a native return for a single delivery in this warehouse first."))
        receipt = self._fmcg_return_pod(delivery)
        summary, discrepancy = self._fmcg_return_reconciliation(delivery, receipt)
        if discrepancy and not (self.fmcg_handover_note or "").strip():
            raise UserError(_("Add a note for the difference between POD and warehouse receipt:\n%s", summary))
        # The native return already moved stock. Record only the signed handover.
        return super(StockPicking, self).write({
            "fmcg_handover_pod": receipt.id,
            "fmcg_handover_received_by": self.env.uid,
            "fmcg_handover_received_at": fields.Datetime.now(),
            "fmcg_handover_summary": summary,
        })

    def _fmcg_return_pod(self, delivery):
        date = delivery.scheduled_date or delivery.date_deadline or delivery.date_done
        day = to_wita_date(date)
        if not day or not delivery.user_id or not delivery.origin:
            raise UserError(_("The delivery has no assigned driver, trip, or operational date."))
        commands = self.env["id.mobile.command"].sudo().search([
            ("company_id", "=", delivery.company_id.id),
            ("user_id", "=", delivery.user_id.id),
            ("command_type", "=", "delivery.pod.submit"),
            ("status", "=", "accepted"),
            *pod_day_domain(day),
        ], order="id desc")
        for receipt in commands:
            payload = extract_cmd_payload(receipt)
            source = payload.get("source")
            if not isinstance(source, dict):
                continue
            if (
                source.get("id") == delivery.name and source.get("trip") == delivery.origin
                and source.get("outlet_id") == str(delivery.partner_id.id)
                and source.get("business_date") == day.isoformat()
                and to_wita_date(receipt.create_date) == day
            ):
                if payload.get("outcome") in ("partial", "rejected"):
                    return receipt
                break
        raise UserError(_("No accepted partial or rejected POD matches this delivery and driver."))

    def _fmcg_return_reconciliation(self, delivery, receipt):
        payload = extract_cmd_payload(receipt)
        lines = payload.get("lines")
        # Native validation can split or reduce demand after the driver captured the manifest.
        declared = payload["source"].get("lines")
        original = receipt.dispatch_manifest_lines or declared
        if not isinstance(original, list) or not all(isinstance(row, dict) for row in original):
            raise UserError(_("The POD has no usable dispatch manifest."))
        manifest = {str(row.get("id")): row.get("quantity") for row in original}
        if not isinstance(lines, list) or not all(isinstance(line, dict) for line in lines):
            raise UserError(_("The POD has no usable delivery lines."))
        dispatched = delivery.move_ids.filtered(lambda move: move.state == "done")
        reported = {str(line.get("id")): line.get("received") for line in lines}
        if len(reported) != len(lines) or set(reported) != {str(move.id) for move in dispatched}:
            raise UserError(_("The POD lines do not match the completed delivery."))
        if len(manifest) != len(original) or manifest.keys() != reported.keys() or any(
            type(qty) is not int or not 0 < qty <= 1_000_000_000 for qty in manifest.values()
        ):
            raise UserError(_("The dispatch manifest does not match the POD lines."))
        returned = defaultdict(float)
        for move in self.move_ids.filtered(lambda move: move.state == "done"):
            returned[move.origin_returned_move_id.id] += move.product_uom._compute_quantity(
                move.quantity, move.product_id.uom_id, round=False,
            )
        report = [_("Delivery %(delivery)s · Trip %(trip)s · Driver %(driver)s · POD %(pod)s") % {
            "delivery": delivery.name,
            "trip": delivery.origin,
            "driver": delivery.user_id.name,
            "pod": receipt.reference or receipt.client_uuid,
        }]
        discrepancy = not receipt.dispatch_manifest_lines or declared != original
        if not receipt.dispatch_manifest_lines:
            report.append(_("No server manifest at submission. Quantities are driver declarations."))
        elif discrepancy:
            report.append(_("Driver manifest differs from the server manifest at submission."))
        has_return = False
        for move in dispatched:
            received = reported[str(move.id)]
            uom = move.product_id.uom_id
            sent = move.product_uom._compute_quantity(move.quantity, uom, round=False)
            if type(received) is not int or received < 0 or float_compare(
                received, sent, precision_rounding=uom.rounding,
            ) > 0:
                raise UserError(_("Invalid POD receipt quantity for %s.", move.product_id.display_name))
            planned = manifest[str(move.id)]
            if float_compare(planned, sent, precision_rounding=uom.rounding):
                discrepancy = True
                report.append(_("%(product)s: manifest %(planned)s, dispatched %(sent)s %(unit)s") % {
                    "product": move.product_id.display_name, "planned": planned,
                    "sent": float_repr(sent, 6).rstrip("0").rstrip("."), "unit": uom.name,
                })
            expected = sent - received
            actual = returned[move.id]
            has_return |= float_compare(expected, 0, precision_rounding=uom.rounding) > 0
            discrepancy |= float_compare(actual, expected, precision_rounding=uom.rounding) != 0
            report.append(_("%(product)s: POD return %(expected)s %(unit)s, received %(actual)s %(unit)s") % {
                "product": move.product_id.display_name,
                "expected": float_repr(expected, 6).rstrip("0").rstrip("."),
                "actual": float_repr(actual, 6).rstrip("0").rstrip("."),
                "unit": uom.name,
            })
        if not has_return:
            raise UserError(_("The POD does not report goods to return."))
        return "\n".join(report), discrepancy
