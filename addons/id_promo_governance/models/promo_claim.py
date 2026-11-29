from datetime import datetime, time, timedelta, timezone
from zoneinfo import ZoneInfo

from psycopg2.errors import UniqueViolation

from odoo import _, api, fields, models
from odoo.exceptions import AccessError, UserError


class PromoClaim(models.Model):
    _name = "id.promo.claim"
    _description = "Principal Promotion Claim"
    _inherit = ["mail.thread", "mail.activity.mixin"]
    _order = "id desc"
    _check_company_auto = True

    name = fields.Char(default=lambda self: _("New"), readonly=True, copy=False)
    company_id = fields.Many2one("res.company", required=True, default=lambda self: self.env.company)
    program_id = fields.Many2one("loyalty.program", required=True, check_company=True, index=True)
    principal_id = fields.Many2one("id.principal", readonly=True)
    currency_id = fields.Many2one("res.currency", required=True, default=lambda self: self.env.company.currency_id)
    date_from = fields.Date(required=True)
    date_to = fields.Date(required=True)
    source_line_ids = fields.Many2many("sale.order.line", string="Eligible Sales Lines", check_company=True)
    source_line_domain = fields.Binary(compute="_compute_source_line_domain")
    allocation_ids = fields.One2many("id.promo.claim.line", "claim_id", readonly=True)
    agreement_reference = fields.Char(string="Agreement Reference", readonly=True)
    submission_reference = fields.Char(tracking=True)
    supporting_document = fields.Binary(attachment=True)
    supporting_filename = fields.Char()
    notes = fields.Text()
    settlement_reference = fields.Char(tracking=True)
    settlement_date = fields.Date(tracking=True)
    total_amount = fields.Monetary(compute="_compute_total_amount", store=True)
    state = fields.Selection([
        ("draft", "Draft"), ("submitted", "Submitted to Principal"), ("approved", "Approved by Principal"),
        ("rejected", "Rejected by Principal"), ("settled", "Settled"),
    ], required=True, default="draft", tracking=True, index=True, copy=False, readonly=True)

    @api.depends("allocation_ids.amount")
    def _compute_total_amount(self):
        for claim in self:
            claim.total_amount = sum(claim.allocation_ids.mapped("amount"))

    @api.model_create_multi
    def create(self, vals_list):
        forbidden = {"allocation_ids", "principal_id", "agreement_reference", "state", "total_amount", "name"}
        clean = []
        for vals in vals_list:
            if forbidden.intersection(vals):
                raise AccessError(_("Claim state and confirmed amounts are set by the workflow."))
            clean.append({
                **vals, "allocation_ids": [], "principal_id": False, "agreement_reference": False,
                "state": "draft", "total_amount": 0,
                "name": self.env["ir.sequence"].next_by_code("id.promo.claim") or _("New"),
            })
        return super().create(clean)

    def write(self, vals):
        protected = {"state", "allocation_ids", "principal_id", "agreement_reference", "total_amount", "name"}
        if not self.env.su and protected.intersection(vals):
            raise AccessError(_("Claim state and confirmed amounts are set by the workflow."))
        if not self.env.su and any(claim.state != "draft" for claim in self):
            allowed = {"settlement_reference", "settlement_date"}
            if set(vals) - allowed or any(claim.state != "approved" for claim in self):
                raise AccessError(_("The submitted claim cannot be edited."))
        return super().write(vals)

    @api.ondelete(at_uninstall=False)
    def _unlink_only_draft(self):
        if self.filtered(lambda claim: claim.state != "draft"):
            raise UserError(_("Submitted claims cannot be deleted."))

    def _lock(self, expected):
        self.ensure_one()
        self.check_access("write")
        if not self.env.user.has_group("sales_team.group_sale_manager"):
            raise AccessError(_("Only a Sales Manager may process principal claims."))
        self.env.cr.execute("SELECT id FROM id_promo_claim WHERE id = %s FOR UPDATE", [self.id])
        self.invalidate_recordset()
        if self.state != expected:
            raise UserError(_("This claim is no longer in the expected state."))

    def action_load_sales_lines(self):
        self._lock("draft")
        self.source_line_ids = self.env["sale.order.line"].search(self._sales_domain())

    @api.depends("company_id", "currency_id", "program_id", "date_from", "date_to")
    def _compute_source_line_domain(self):
        for claim in self:
            if claim.date_from and claim.date_to and claim.date_from <= claim.date_to:
                claim.source_line_domain = claim._sales_domain()
            else:
                claim.source_line_domain = [("id", "=", False)]

    def _sales_domain(self):
        self.ensure_one()

        if not self.date_from or not self.date_to or self.date_from > self.date_to:
            raise UserError(_("Choose a valid WITA claim period."))
        wita = ZoneInfo("Asia/Makassar")
        start = datetime.combine(self.date_from, time.min, wita).astimezone(timezone.utc).replace(tzinfo=None)
        stop = datetime.combine(self.date_to + timedelta(days=1), time.min, wita)
        return [
            ("company_id", "=", self.company_id.id), ("currency_id", "=", self.currency_id.id),
            ("promo_reporting_program_id", "=", self.program_id.id), ("promo_claim_amount", ">", 0),
            ("order_id.state", "=", "sale"), ("order_id.date_order", ">=", start),
            ("order_id.date_order", "<", stop.astimezone(timezone.utc).replace(tzinfo=None)),
            ("fmcg_claim_line_ids", "not any", [("claim_id.state", "!=", "rejected")]),
        ]

    def action_submit(self):
        self._lock("draft")
        if not (self.program_id.program_type == "promotion" and self.program_id.principal_id
                and self.program_id.mou_number and self.supporting_document
                and (self.submission_reference or "").strip() and self.source_line_ids):
            raise UserError(_(
                "A principal, agreement, submission reference, supporting document and sales lines are required."
            ))
        self._check_company()
        lines = self.source_line_ids
        lines.check_access("read")
        self.env.cr.execute("SELECT id FROM sale_order_line WHERE id = ANY(%s) ORDER BY id FOR UPDATE", [lines.ids])
        lines.invalidate_recordset()
        if self.env["sale.order.line"].search_count([*self._sales_domain(), ("id", "in", lines.ids)]) != len(lines):
            raise UserError(_("Some sales lines are already claimed or no longer eligible. Reload the lines."))
        try:
            with self.env.cr.savepoint():
                self.sudo().write({
                    "principal_id": self.program_id.principal_id.id,
                    "agreement_reference": self.program_id.mou_number,
                    "allocation_ids": [fields.Command.create({
                        "source_line_id": line.id,
                        "amount": self.currency_id.round(line.promo_claim_amount),
                        "active_source_line_id": line.id,
                    }) for line in lines],
                    "state": "submitted",
                })
        except UniqueViolation as error:
            if error.diag.constraint_name != "id_promo_claim_line_unique_active_source":
                raise
            raise UserError(_("A sales line was already allocated. Reload the lines and try again.")) from error

    def action_approve(self):
        self._lock("submitted")
        self.sudo().write({"state": "approved"})

    def action_reject(self):
        self._lock("submitted")
        allocations = self.allocation_ids.sudo()
        allocations.write({"active_source_line_id": False})
        allocations.flush_recordset(["active_source_line_id"])
        self.sudo().write({"state": "rejected"})

    def action_settle(self):
        self._lock("approved")
        if not (self.settlement_reference or "").strip() or not self.settlement_date:
            raise UserError(_("Settlement requires a reference and date."))
        self.sudo().write({"state": "settled"})


class PromoClaimLine(models.Model):
    _name = "id.promo.claim.line"
    _description = "Principal Promotion Claim Allocation"

    claim_id = fields.Many2one("id.promo.claim", required=True, ondelete="cascade")
    company_id = fields.Many2one(related="claim_id.company_id", store=True)
    currency_id = fields.Many2one(related="claim_id.currency_id", store=True)
    source_line_id = fields.Many2one("sale.order.line", required=True, ondelete="restrict", index=True)
    active_source_line_id = fields.Many2one("sale.order.line", ondelete="restrict")
    amount = fields.Monetary(required=True)

    _unique_active_source = models.Constraint(
        "UNIQUE (active_source_line_id)", "This sales line is already allocated to a claim.",
    )


class SaleOrderLine(models.Model):
    _inherit = "sale.order.line"

    fmcg_claim_line_ids = fields.One2many("id.promo.claim.line", "source_line_id")
