import logging

from odoo import api, fields, models, _
from odoo.exceptions import UserError, ValidationError

_logger = logging.getLogger(__name__)


class LoyaltyProgram(models.Model):
    _inherit = "loyalty.program"

    mou_number = fields.Char(
        string="Nomor Perjanjian / MoU Prinsipal",
        copy=False,
        index=True,
        default=lambda self: self.env["ir.sequence"].next_by_code("id.promo.mou") or "MOU-PROMO-DRAFT",
        help="Nomor Surat Perjanjian Dagang / Trade Promo Agreement dari Prinsipal",
    )
    doc_date = fields.Date(
        string="Tanggal Dokumen Kontrak",
        default=fields.Date.context_today,
        help="Tanggal penandatanganan kesepakatan promosi antara prinsipal dan distributor",
    )
    budget_source = fields.Selection(
        [
            ("principal", "100% Beban Prinsipal (Klaim Penuh)"),
            ("distributor", "100% Beban Distributor MDU"),
            ("joint", "Joint Sharing (50% Prinsipal : 50% Distributor MDU)"),
        ],
        string="Sumber Anggaran Promosi",
        default="principal",
        tracking=True,
        help="Alokasi penanggung beban biaya diskon promosi",
    )
    principal_id = fields.Many2one(
        "id.principal",
        string="Prinsipal Pemilik",
        index=True,
        tracking=True,
        help="Prinsipal yang menerbitkan promo dan menjadi tujuan penagihan reimbursement",
    )
    claim_account_id = fields.Many2one(
        "account.account",
        string="Akun Piutang Klaim Promosi",
        domain="[('account_type', 'in', ['asset_receivable', 'asset_current'])]",
        help="Akun perantara neraca untuk mencatat saldo piutang klaim promosi ke prinsipal",
    )
    analytic_account_id = fields.Many2one(
        "account.analytic.account",
        string="Akun Analitik / Cost Center",
        help="Akun analitik untuk memonitor realisasi anggaran promosi per prinsipal",
    )
    principal_approver_name = fields.Char(
        string="Nama Approver Prinsipal",
        help="Nama pejabat resmi dari prinsipal yang menyetujui program promo",
    )
    principal_approver_title = fields.Char(
        string="Jabatan Approver Prinsipal",
        help="Jabatan pejabat prinsipal (contoh: Area Sales Manager, Regional Trade Marketing)",
    )
    mou_attachment = fields.Binary(
        string="Lampiran Dokumen MoU",
        attachment=True,
        help="File pindaian / digital dokumen resmi kesepakatan promo dari prinsipal",
    )
    mou_filename = fields.Char(string="Nama File MoU")
    governance_state = fields.Selection(
        [
            ("draft", "Draft Program"),
            ("pending", "Menunggu Approval Internal"),
            ("approved", "Disetujui (Approved)"),
            ("active", "Sedang Berjalan (Active)"),
            ("closed", "Selesai / Ditutup"),
            ("rejected", "Ditolak (Rejected)"),
        ],
        string="Status Tata Kelola",
        default="draft",
        tracking=True,
        copy=False,
    )
    approver_id = fields.Many2one(
        "res.users",
        string="Disetujui Oleh (Internal)",
        copy=False,
        readonly=True,
    )
    approval_date = fields.Datetime(
        string="Waktu Persetujuan",
        copy=False,
        readonly=True,
    )
    rejection_notes = fields.Text(
        string="Catatan Penolakan",
        copy=False,
    )
    total_claimable_amount = fields.Monetary(
        string="Potential Claim Amount (Program Currency)",
        compute="_compute_claim_totals",
        currency_field="currency_id",
        help="Claimable discounts from confirmed sales lines in the program currency.",
    )
    order_line_count = fields.Integer(
        string="Confirmed Sales Lines (All Currencies)",
        compute="_compute_claim_totals",
    )

    def _confirmed_sales_lines_domain(self):
        return [
            ("promo_reporting_program_id", "in", self.ids),
            ("order_id.state", "=", "sale"),
        ]

    @api.depends("currency_id")
    def _compute_claim_totals(self):
        groups = self.env["sale.order.line"]._read_group(
            self._confirmed_sales_lines_domain(),
            ["promo_reporting_program_id", "currency_id"],
            ["__count", "promo_discount_amount:sum", "promo_claim_amount:sum"],
        )
        for program in self:
            program.order_line_count = 0
            program.monitored_discount_amount = 0
            program.total_claimable_amount = 0
        for program, currency, count, discount, claim in groups:
            program.order_line_count += count
            if currency == program.currency_id:
                program.monitored_discount_amount = discount
                program.total_claimable_amount = claim

    monitored_discount_amount = fields.Monetary(
        string="Confirmed Discount (Program Currency)",
        compute="_compute_claim_totals", currency_field="currency_id",
    )
    confirmed_claim_count = fields.Integer(
        string="Confirmed Claims (All Currencies)",
        compute="_compute_confirmed_claims", groups="sales_team.group_sale_manager",
    )
    settled_claim_amount = fields.Monetary(
        string="Settled Claim Amount (Program Currency)",
        compute="_compute_confirmed_claims", currency_field="currency_id", groups="sales_team.group_sale_manager",
    )

    @api.depends("currency_id")
    def _compute_confirmed_claims(self):
        groups = self.env["id.promo.claim"]._read_group(
            [("program_id", "in", self.ids), ("state", "in", ["submitted", "approved", "settled"])],
            ["program_id", "currency_id", "state"], ["__count", "total_amount:sum"],
        )
        totals = {program.id: [0, 0] for program in self}
        for program, currency, state, count, amount in groups:
            totals[program.id][0] += count
            if state == "settled" and currency == program.currency_id:
                totals[program.id][1] += amount
        for program in self:
            program.confirmed_claim_count, program.settled_claim_amount = totals[program.id]

    @api.constrains("governance_state", "principal_id", "mou_number")
    def _check_fmcg_promo_requirements(self):
        for record in self:
            if record.governance_state in ["pending", "approved", "active"]:
                if not record.principal_id:
                    raise ValidationError(_("Prinsipal wajib ditentukan untuk program promosi yang diajukan/aktif!"))
                if not record.mou_number:
                    raise ValidationError(_("Nomor MoU wajib ditentukan untuk program promosi yang diajukan/aktif!"))

    def action_submit_approval(self):
        for record in self:
            if not record.rule_ids:
                msg = _("Harap tentukan minimal satu aturan promosi (SKU target) sebelum mengajukan approval!")
                raise ValidationError(msg)
            if not record.reward_ids:
                msg = _("Harap tentukan imbalan / nilai diskon promosi sebelum mengajukan approval!")
                raise ValidationError(msg)
            record.write({"governance_state": "pending"})
            _logger.info("Promo %s (%s) diajukan untuk approval internal", record.name, record.mou_number)

    def action_approve(self):
        for record in self:
            record.write({
                "governance_state": "approved",
                "approver_id": self.env.user.id,
                "approval_date": fields.Datetime.now(),
                "active": True,
            })
            _logger.info("Promo %s disetujui oleh %s", record.name, self.env.user.name)

    def action_activate(self):
        for record in self:
            if record.governance_state != "approved":
                raise UserError(_("Hanya program promosi yang telah disetujui (Approved) yang dapat diaktifkan!"))
            record.write({
                "governance_state": "active",
                "active": True,
            })

    def action_reject(self):
        for record in self:
            record.write({
                "governance_state": "rejected",
                "active": False,
            })

    def action_close(self):
        for record in self:
            record.write({
                "governance_state": "closed",
                "active": False,
            })

    def action_reset_draft(self):
        for record in self:
            record.write({
                "governance_state": "draft",
                "active": False,
                "approver_id": False,
                "approval_date": False,
            })

    def action_open_sku_wizard(self):
        self.ensure_one()
        return {
            "name": _("Pilih Target SKU Promosi"),
            "type": "ir.actions.act_window",
            "res_model": "id.promo.sku.wizard",
            "view_mode": "form",
            "target": "new",
            "context": {
                "default_program_id": self.id,
                "default_principal_id": self.principal_id.id,
            },
        }

    def action_view_claims(self):
        self.ensure_one()
        search_view = self.env.ref("id_promo_governance.view_sale_order_line_promo_claim_search")
        return {
            "name": _("Rincian Klaim Tagihan Promosi: %s") % self.name,
            "type": "ir.actions.act_window",
            "res_model": "sale.order.line",
            "view_mode": "list,pivot,form",
            "views": [
                (self.env.ref("id_promo_governance.view_sale_order_line_promo_claim_tree").id, "list"),
                (self.env.ref("id_promo_governance.view_sale_order_line_promo_claim_pivot").id, "pivot"),
                (False, "form"),
            ],
            "search_view_id": (search_view.id, search_view.name),
            "domain": self._confirmed_sales_lines_domain(),
            "context": {"create": False},
        }
