from functools import wraps

from odoo import api, fields, models
from odoo.exceptions import AccessError, UserError


COMMERCIAL_CATEGORIES = ("tactical_discount", "promo_program_usage", "discount_below_hpp")


def _atomic_workflow(method):
    """Keep database effects atomic even when callers catch workflow errors."""
    @wraps(method)
    def atomic(self, *args, **kwargs):
        with self.env.cr.savepoint():
            return method(self, *args, **kwargs)
    return atomic


class FmcgApprovalRequest(models.Model):
    _name = "fmcg.approval.request"
    _description = "Transaksi Pengajuan Persetujuan FMCG"
    _inherit = ["mail.thread", "mail.activity.mixin"]
    _order = "request_date desc, id desc"

    name = fields.Char(
        string="No. Pengajuan",
        required=True,
        copy=False,
        readonly=True,
        default=lambda self: self.env["ir.sequence"].next_by_code("fmcg.approval.request") or "Draft",
    )
    category_id = fields.Many2one(
        "fmcg.approval.category",
        string="Kategori Persetujuan",
        required=True,
        tracking=True,
    )
    category_code = fields.Char(related="category_id.code", depends=["category_id"], store=True, string="Kode Kategori")
    res_model = fields.Char(string="Model Sasaran", required=True)
    res_id = fields.Integer(string="ID Record Sasaran", required=True)
    reference_document = fields.Char(string="Dokumen / Mitra Terkait", required=True, tracking=True)

    requested_by = fields.Many2one(
        "res.users",
        string="Diajukan Oleh",
        default=lambda self: self.env.user,
        required=True,
        tracking=True,
    )
    request_date = fields.Datetime(
        string="Tanggal Pengajuan",
        default=fields.Datetime.now,
        required=True,
        tracking=True,
    )
    company_id = fields.Many2one(
        "res.company",
        string="Perusahaan",
        default=lambda self: self.env.company,
        required=True,
    )
    currency_id = fields.Many2one(
        "res.currency",
        related="company_id.currency_id",
        string="Mata Uang",
    )
    amount = fields.Monetary(string="Nominal Pengajuan", currency_field="currency_id", tracking=True)
    discount_percent = fields.Float(string="Persentase Diskon (%)", tracking=True)
    analytic_account_id = fields.Many2one(
        "account.analytic.account",
        string="Akun Analitik (Traceable)",
        help="Akun analitik operasional untuk pelacakan dampak diskon atau biaya.",
        tracking=True,
    )
    reason = fields.Text(string="Alasan & Justifikasi Pengajuan", required=True)

    state = fields.Selection([
        ("draft", "Draf"),
        ("pending", "Menunggu Persetujuan"),
        ("approved", "Disetujui Penuh"),
        ("rejected", "Ditolak"),
        ("cancelled", "Dibatalkan"),
    ], string="Status Persetujuan", default="draft", tracking=True, index=True)

    assigned_tiers_only = fields.Boolean(readonly=True, copy=False)
    rejection_policy = fields.Selection(
        [("stop", "Stop on first rejection"), ("continue", "Forward rejection to the next tier")],
        readonly=True, copy=False, default="stop",
    )
    commercial_fingerprint = fields.Char(readonly=True, copy=False)

    def _server_owned_category(self):
        self.ensure_one()
        return (self.category_code in self._server_owned_category_codes()
                or self.assigned_tiers_only or self.rejection_policy == "continue"
                or (self.state == "draft" and (
                    self.category_id.assigned_tiers_only or self.category_id.rejection_policy == "continue"
                )))

    @api.model
    def _server_owned_category_codes(self):
        return tuple(self._approval_callback_models())

    @api.model
    def _server_owned_extra_fields(self):
        return set()

    @api.model
    def _create_from_document(self, document, vals):
        document.ensure_one()
        document.check_access("write")
        context = {key: val for key, val in self.env.context.items() if not key.startswith("default_")}
        request = self.with_context(context).sudo().create(dict(
            vals, res_model=document._name, res_id=document.id, requested_by=self.env.uid,
            company_id=(document.company_id or self.env.company).id,
        ))
        return request.with_env(self.env)

    @api.model_create_multi
    def create(self, vals_list):
        if not self.env.su:
            vals_list = [dict(vals, rejection_policy="stop", assigned_tiers_only=False) for vals in vals_list]
            default_category = self.default_get(["category_id"]).get("category_id")
            categories = self.env["fmcg.approval.category"].browse([
                vals.get("category_id", default_category) for vals in vals_list
                if vals.get("category_id", default_category)
            ])
            if any(category.code in self._server_owned_category_codes() for category in categories):
                raise AccessError("Ajukan persetujuan dari dokumen terkait.")
            for vals in vals_list:
                category = categories.browse(vals.get("category_id", default_category) or [])
                if category.assigned_tiers_only or category.rejection_policy == "continue":
                    if (vals.get("state", "draft") != "draft" or vals.get("line_ids")
                            or vals.get("requested_by", self.env.uid) != self.env.uid):
                        raise AccessError("Pengajuan workflow baru harus berupa draf milik pemohon.")
                    vals.update(state="draft", line_ids=[], current_tier_sequence=1, requested_by=self.env.uid)
        return super().create(vals_list)

    def write(self, vals):
        if not self.env.su and {"rejection_policy", "assigned_tiers_only"}.intersection(vals):
            raise AccessError("Kebijakan pengajuan disalin dari workflow saat pengiriman.")
        protected = {"company_id", "commercial_fingerprint", "state", "line_ids", "current_tier_sequence",
                     "category_id", "category_code", "res_model", "res_id", "requested_by", "principal_id",
                     "principal_decided", "amount", "discount_percent", "snapshot_taken",
                     "manual_discount_amount", "program_discount_amount"} | self._server_owned_extra_fields()
        if not self.env.su and protected.intersection(vals):
            categories = self.category_id | self.env["fmcg.approval.category"].browse(vals.get("category_id") or [])
            if (any(category.code in self._server_owned_category_codes() for category in categories)
                    or any(rec._server_owned_category() for rec in self)):
                raise AccessError("Keputusan dan snapshot hanya dapat ditetapkan oleh action server.")
            workflow_fields = {"state", "line_ids", "current_tier_sequence", "requested_by", "category_id"}
            if workflow_fields.intersection(vals) and any(
                category.assigned_tiers_only or category.rejection_policy == "continue" for category in categories
            ):
                raise AccessError("Status dan tier workflow hanya dapat diubah melalui action server.")
        return super().write(vals)

    def unlink(self):
        if not self.env.su and any(request._server_owned_category() for request in self):
            raise AccessError("Riwayat persetujuan komersial tidak dapat dihapus.")
        return super().unlink()

    def _decision_writer(self):
        self.ensure_one()
        return self.sudo() if self._server_owned_category() else self

    snapshot_taken = fields.Boolean(
        string="Snapshot Diskon Tersimpan",
        help="True bila nilai diskon pesanan saat pengajuan dicatat; dipakai untuk mendeteksi perubahan "
             "pesanan setelah disetujui. Pengajuan lama (False) dianggap masih berlaku.")
    manual_discount_amount = fields.Float(string="Diskon Manual saat Pengajuan (Rp)")
    program_discount_amount = fields.Float(string="Diskon Program saat Pengajuan (Rp)")
    principal_decided = fields.Boolean(
        string="Principal Sudah Ditetapkan",
        help="True bila principal penentu sudah dipilih oleh perhitungan per principal; "
             "principal kosong berarti kelompok tanpa principal (aturan umum).")
    principal_id = fields.Many2one(
        "id.principal", string="Principal Penentu", index=True,
        help="Principal yang aturannya (zona bebas/tier) menentukan rantai approver pada pengajuan ini.")
    current_tier_sequence = fields.Integer(string="Tingkat Saat Ini (Tier)", default=1, tracking=True)
    total_tiers = fields.Integer(string="Total Tingkatan (Tiers)", compute="_compute_tier_summary", store=True)

    line_ids = fields.One2many(
        "fmcg.approval.request.line",
        "request_id",
        string="Riwayat & Rincian Tingkatan Persetujuan",
    )

    is_current_user_approver = fields.Boolean(
        string="Pengguna Berhak Menyetujui",
        compute="_compute_is_current_user_approver",
        search="_search_is_current_user_approver",
    )

    @api.depends("line_ids")
    def _compute_tier_summary(self):
        for rec in self:
            rec.total_tiers = len(rec.line_ids)

    @api.depends("state", "current_tier_sequence", "line_ids")
    @api.depends_context("uid")
    def _compute_is_current_user_approver(self):
        current_user = self.env.user
        for rec in self:
            if rec.state != "pending" or (rec._server_owned_category() and (
                    rec.requested_by == current_user or rec.company_id not in self.env.companies)):
                rec.is_current_user_approver = False
                continue

            current_line = rec.line_ids.filtered(
                lambda line: line.tier_sequence == rec.current_tier_sequence and line.state == "pending"
            )
            if not current_line:
                rec.is_current_user_approver = False
                continue

            # Periksa apakah user termasuk dalam approver line
            is_approver = False
            if current_line.user_id and current_line.user_id == current_user:
                is_approver = True
            elif current_line.group_id:
                is_approver = (current_user in current_line.group_id.sudo().user_ids if rec.assigned_tiers_only
                               else current_line.group_id in current_user.group_ids)
            elif current_line.approver_type == "manager":
                is_approver = rec._requester_manager_user() == current_user

            # Direktur / Administrator selalu berhak mengesahkan jika diperlukan
            if (not rec.assigned_tiers_only
                    and current_user.has_group("id_approval.group_fmcg_approval_director")):
                is_approver = True

            rec.is_current_user_approver = is_approver

    def _requester_manager_user(self):
        self.ensure_one()
        employee = self.env["hr.employee"].sudo().search([
            ("user_id", "=", self.requested_by.id), ("company_id", "=", self.company_id.id),
        ], limit=2)
        return employee.parent_id.user_id if len(employee) == 1 else self.env["res.users"]

    def _search_is_current_user_approver(self, operator, value):
        if operator in ("in", "not in") and len(value) == 1:
            operator = "=" if operator == "in" else "!="
            value = next(iter(value))
        if operator not in ("=", "!=") or not isinstance(value, bool):
            return NotImplemented

        current_user = self.env.user
        user_groups = current_user.group_ids.ids

        # Cari lines yang berstatus pending dan approver cocok dengan user atau group
        lines = self.env["fmcg.approval.request.line"].search([
            ("state", "=", "pending"),
            "|",
            ("user_id", "=", current_user.id),
            ("group_id", "in", user_groups),
        ])

        req_ids = set()
        for line in lines:
            req = line.request_id
            if req.state == "pending" and line.tier_sequence == req.current_tier_sequence:
                req_ids.add(req.id)

        # Direktur / Administrator berhak mengesahkan semua permintaan pending
        if current_user.has_group("id_approval.group_fmcg_approval_director"):
            all_pending = self.search([("state", "=", "pending")]).ids
            req_ids.update(all_pending)

        for req in self.search([
            ("state", "=", "pending"), "|", "|",
            ("assigned_tiers_only", "=", True), ("line_ids.approver_type", "=", "manager"),
            "&", ("requested_by", "=", current_user.id),
            ("category_code", "in", self._server_owned_category_codes()),
        ]):
            if req.is_current_user_approver:
                req_ids.add(req.id)
            else:
                req_ids.discard(req.id)

        is_positive = (operator == "=" and value is True) or (operator == "!=" and value is False)
        if is_positive:
            return [("id", "in", list(req_ids))]
        else:
            return [("id", "not in", list(req_ids))]

    @_atomic_workflow
    def action_submit(self):
        """Membangun lines tier persetujuan dan mengaktifkan status pending."""
        for rec in self:
            rec._lock_workflow_record()
            if rec.state != "draft":
                continue

            strict = rec.category_id.assigned_tiers_only or rec.category_id.rejection_policy == "continue"
            if strict and not (rec.env.su or rec.requested_by == rec.env.user):
                raise AccessError("Pengajuan hanya dapat dikirim oleh pemohon.")
            if strict and rec.res_model != rec.category_id.res_model:
                raise UserError("Dokumen tidak cocok dengan proses workflow.")

            # Cari aturan tier yang sesuai dari kategori
            callback = rec._callback_target()
            target = callback if callback is not None else self.env[rec.res_model].sudo().browse(rec.res_id).exists()
            if strict:
                if not target:
                    raise UserError("Dokumen workflow tidak ditemukan.")
                if not rec.env.su:
                    target.with_user(rec.env.user).check_access("read")
                if ("company_id" in target._fields and target.company_id
                        and target.company_id != rec.company_id):
                    raise UserError("Perusahaan dokumen dan pengajuan harus sama.")
            if rec.res_model == "sale.order" and rec.category_code in COMMERCIAL_CATEGORIES:
                if not (rec.env.su or rec.requested_by == rec.env.user):
                    raise AccessError("Pengajuan hanya dapat dikirim oleh pemohon.")
                rec.sudo().write({"commercial_fingerprint": target._commercial_approval_fingerprint()})
            if rec.principal_decided:
                # Keputusan per principal sudah final (False = kelompok tanpa principal, aturan umum):
                # jangan diganti principal pertama pesanan.
                principal_id = rec.principal_id.id
            else:
                principal_id = target._approval_principal_id() if target and hasattr(
                    target, "_approval_principal_id") else False
            # Zona bebas (Tier 0): diskon kumulatif di bawah batas tidak perlu approver.
            free_limit = rec.category_id._free_zone_limit(principal_id) \
                if rec.category_id.has_discount_tiers else None
            if free_limit is not None and rec.discount_percent <= free_limit:
                rec._decision_writer().write({"state": "approved", "current_tier_sequence": 0})
                rec.message_post(
                    body=f"Diskon kumulatif {rec.discount_percent:.2f}% berada dalam zona bebas "
                         f"(&le; {free_limit:.2f}%): tidak perlu persetujuan.",
                    subtype_xmlid="mail.mt_note",
                )
                rec._notify_target_record("approved", callback)
                continue
            applicable_rules = rec.category_id._applicable_tier_rules(principal_id, rec.discount_percent, rec.amount)
            if not applicable_rules:
                raise UserError("Workflow belum memiliki tier yang dapat digunakan.")
            if rec.category_id.rejection_policy == "continue" and len(applicable_rules) < 2:
                raise UserError("Eskalasi penolakan memerlukan minimal dua tier yang berlaku.")
            # Buat approval request lines
            lines_vals = []
            for idx, r in enumerate(applicable_rules):
                user, approver_type = r.user_id, r.approver_type
                if strict and approver_type == "manager":
                    user = rec._requester_manager_user()
                    approver_type = "user"
                if strict:
                    users = r.group_id.sudo().user_ids if approver_type == "group" else user.sudo()
                    eligible = users.filtered(lambda u: u.active and not u.share
                                              and rec.company_id in u.company_ids and u != rec.requested_by)
                    if not eligible:
                        raise UserError("Tier %s tidak memiliki approver aktif di perusahaan pengajuan." % r.name)
                lines_vals.append((0, 0, {
                    "tier_sequence": idx + 1,
                    "tier_name": r.name,
                    "rule_id": r.id,
                    "approver_type": approver_type,
                    "group_id": r.group_id.id if approver_type == "group" else False,
                    "user_id": user.id if approver_type == "user" else False,
                    "state": "pending" if idx == 0 else "waiting",
                }))

            writer = rec.sudo() if strict else rec._decision_writer()
            writer.write({
                "line_ids": [fields.Command.clear(), *lines_vals] if strict else lines_vals,
                "current_tier_sequence": 1,
                "state": "pending",
                **({"rejection_policy": rec.category_id.rejection_policy, "assigned_tiers_only": True}
                   if strict else {}),
            })
            rec.message_post(
                body=f"Pengajuan persetujuan <b>{rec.name}</b> telah diajukan untuk <b>{rec.reference_document}</b>.",
                subtype_xmlid="mail.mt_note",
            )
            # Notifikasi ke dokumen target
            rec._notify_target_record("pending", callback)

    def _lock_workflow_record(self):
        self.ensure_one()
        self.check_access("write")
        # Odoo 19 SKIP LOCKED raises LockError on contention instead of waiting
        # for a transaction that might already hold the document lock.
        self.lock_for_update()
        self.invalidate_recordset(["state", "current_tier_sequence", "line_ids", "is_current_user_approver"])
        self.line_ids.invalidate_recordset(["state", "actual_approver_id"])

    def _prepare_decision(self, expected_tier):
        self._lock_workflow_record()
        if self.state != "pending":
            raise UserError("Pengajuan ini tidak sedang menunggu persetujuan.")
        if expected_tier is None:
            expected_tier = self.env.context.get("approval_expected_tier")
        if expected_tier is not None:
            if type(expected_tier) is not int or expected_tier != self.current_tier_sequence:
                raise UserError("Tier persetujuan telah berubah. Muat ulang pengajuan.")
        elif self.env.user in self.line_ids.actual_approver_id:
            raise UserError("Muat ulang dan konfirmasi tier persetujuan berikutnya.")
        if not self.env.su and not self.is_current_user_approver:
            raise AccessError("Pengguna tidak berwenang memutuskan tier persetujuan ini.")
        line = self.line_ids.filtered(
            lambda item: item.tier_sequence == self.current_tier_sequence and item.state == "pending"
        )
        if len(line) != 1:
            raise UserError("Harus ada tepat satu tier aktif.")
        target = self._callback_target()
        if self.category_code == "discount_below_hpp":
            if target.state not in ("draft", "sent"):
                raise UserError("Keputusan HPP hanya untuk penawaran terbuka.")
            target._check_hpp_binding(decision=self)
        return line, target

    @_atomic_workflow
    def action_approve(self, notes="", expected_tier=None):
        """Menyetujui tier aktif saat ini. Jika ini tier terakhir, status menjadi approved."""
        for rec in self:
            current_line, callback = rec._prepare_decision(expected_tier)
            if rec.category_code in ("tactical_discount", "promo_program_usage"):
                callback._check_commercial_approval_revision(rec)
            if rec.category_code == "partner_credit_limit" and rec.currency_id.compare_amounts(
                    rec.amount, callback.credit_limit):
                raise UserError("Plafon kredit berubah. Ajukan ulang persetujuan.")
            current_line.sudo().write({
                "state": "approved",
                "actual_approver_id": self.env.user.id,
                "action_date": fields.Datetime.now(),
                "notes": notes or "Disetujui",
            })

            # Cek apakah ada tier selanjutnya
            next_tier = rec.current_tier_sequence + 1
            next_line = rec.line_ids.filtered(lambda line: line.tier_sequence == next_tier)

            if next_line:
                next_line.with_env(rec._decision_writer().env).write({"state": "pending"})
                rec._decision_writer().write({"current_tier_sequence": next_tier})
                rec.message_post(
                    body=f"Tingkat {current_line.tier_name} telah disetujui oleh {self.env.user.name}. "
                         f"Beralih ke tingkat berikutnya: <b>{next_line.tier_name}</b>.",
                    subtype_xmlid="mail.mt_note",
                )
            else:
                # Selesai seluruh tingkat approval
                rec._decision_writer().write({"state": "approved"})
                rec.message_post(
                    body=f"Persetujuan <b>{rec.name}</b> telah disetujui penuh oleh {self.env.user.name}!",
                    subtype_xmlid="mail.mt_note",
                )
                rec._notify_target_record("approved", callback)

    @_atomic_workflow
    def action_reject(self, notes="", expected_tier=None):
        """Menolak pengajuan persetujuan."""
        for rec in self:
            current_line, callback = rec._prepare_decision(expected_tier)
            current_line.sudo().write({
                "state": "rejected",
                "actual_approver_id": self.env.user.id,
                "action_date": fields.Datetime.now(),
                "notes": notes or "Ditolak",
            })

            if rec.rejection_policy == "continue":
                next_tier = rec.current_tier_sequence + 1
                next_line = rec.line_ids.filtered(lambda line: line.tier_sequence == next_tier)
                if next_line:
                    next_line.sudo().write({"state": "pending"})
                    rec.sudo().write({"current_tier_sequence": next_tier})
                    rec.message_post(body="Penolakan dicatat dan diteruskan ke tier berikutnya.",
                                     subtype_xmlid="mail.mt_note")
                    continue

            rec._decision_writer().write({"state": "rejected"})
            rec.message_post(
                body=f"Pengajuan <b>{rec.name}</b> DITOLAK oleh {self.env.user.name}. Catatan: {notes or '-'}",
                subtype_xmlid="mail.mt_note",
            )
            rec._notify_target_record("rejected", callback)

    @_atomic_workflow
    def action_cancel(self):
        for rec in self:
            if rec._server_owned_category():
                rec._lock_workflow_record()
                if not (rec.env.su or rec.requested_by == rec.env.user):
                    raise AccessError("Pengajuan hanya dapat dibatalkan oleh pemohon.")
                if rec.state not in ("draft", "pending"):
                    raise UserError("Pembatalan hanya berlaku untuk pengajuan yang masih berjalan.")
            callback = rec._callback_target()
            rec._decision_writer().write({"state": "cancelled"})
            rec._notify_target_record("cancelled", callback)

    @api.model
    def _approval_callback_models(self):
        """Extend in server modules only, alongside the document trigger."""
        return {
            "new_sku": ("id_approval.cat_new_sku", "product.template"),
            "partner_credit_limit": ("id_approval.cat_partner_credit_limit", "res.partner"),
            "discount_below_hpp": ("id_approval.cat_discount_below_hpp", "sale.order"),
            "promo_program_usage": ("id_approval.cat_promo_program_usage", "sale.order"),
            "tactical_discount": ("id_approval.cat_tactical_discount", "sale.order"),
        }

    def _callback_target(self):
        self.ensure_one()
        registry = self._approval_callback_models()
        binding = registry.get(self.category_code)
        if not binding:
            if self.category_id.code in registry or any(
                self.category_id == self.env.ref(xmlid, raise_if_not_found=False)
                for xmlid, _model in registry.values()
            ):
                raise UserError("Dokumen tidak cocok dengan proses workflow.")
            return None
        xmlid, model = binding
        if (self.category_id != self.env.ref(xmlid, raise_if_not_found=False)
                or self.category_id.code != self.category_code
                or model != self.res_model or model != self.category_id.res_model):
            raise UserError("Dokumen tidak cocok dengan proses workflow.")
        target = self.env[model].sudo().browse(self.res_id).exists()
        if not target:
            raise UserError("Dokumen workflow tidak ditemukan.")
        target.lock_for_update(allow_referencing=True)
        if model == "sale.order":
            target.order_line.lock_for_update(allow_referencing=True)
        if target.company_id and target.company_id != self.company_id:
            raise UserError("Perusahaan dokumen dan pengajuan harus sama.")
        return target.with_company(self.company_id)

    def _notify_target_record(self, status, target):
        if target is not None:
            target._on_approval_status_change(self, status)


class FmcgApprovalRequestLine(models.Model):
    _name = "fmcg.approval.request.line"
    _description = "Rincian Tingkatan Persetujuan (Tier Line)"
    _order = "tier_sequence, id"

    request_id = fields.Many2one(
        "fmcg.approval.request",
        string="Pengajuan Persetujuan",
        required=True,
        ondelete="cascade",
    )
    @api.model_create_multi
    def create(self, vals_list):
        if not self.env.su:
            if any({"actual_approver_id", "action_date"}.intersection(vals) for vals in vals_list):
                raise AccessError("Attribution is recorded by the approval action.")
            vals_list = [dict(vals, actual_approver_id=False, action_date=False) for vals in vals_list]
            default_request = self.default_get(["request_id"]).get("request_id")
            requests = self.env["fmcg.approval.request"].browse([
                vals.get("request_id", default_request) for vals in vals_list
                if vals.get("request_id", default_request)
            ])
            if any(request._server_owned_category() for request in requests):
                raise AccessError("Tier persetujuan komersial hanya dapat dibuat oleh server.")
        return super().create(vals_list)

    def write(self, vals):
        if not self.env.su:
            if {"actual_approver_id", "action_date"}.intersection(vals) or self.actual_approver_id:
                raise AccessError("Recorded approval decisions cannot be edited.")
            request = self.env["fmcg.approval.request"].browse(vals.get("request_id") or [])
            if any(item._server_owned_category() for item in self.request_id | request):
                raise AccessError("Keputusan tier komersial harus melalui action persetujuan.")
        return super().write(vals)

    def unlink(self):
        if not self.env.su and (
            self.actual_approver_id or any(request._server_owned_category() for request in self.request_id)
        ):
            raise AccessError("Recorded approval tiers cannot be deleted.")
        return super().unlink()

    tier_sequence = fields.Integer(string="Tingkat (Tier)", default=1, required=True)
    tier_name = fields.Char(string="Nama Tingkatan", required=True)
    rule_id = fields.Many2one("fmcg.approval.rule", string="Aturan Referensi")
    approver_type = fields.Selection([
        ("group", "Grup Pengguna"),
        ("user", "Pengguna Spesifik"),
        ("manager", "Atasan Langsung"),
    ], string="Tipe Approver", default="group")
    group_id = fields.Many2one("res.groups", string="Grup Wewenang")
    user_id = fields.Many2one("res.users", string="Pengguna Ditunjuk")
    actual_approver_id = fields.Many2one("res.users", string="Disetujui/Ditolak Oleh", copy=False)
    action_date = fields.Datetime(string="Waktu Aksi", copy=False)
    state = fields.Selection([
        ("waiting", "Menunggu Giliran"),
        ("pending", "Menunggu Persetujuan"),
        ("approved", "Disetujui"),
        ("rejected", "Ditolak"),
        ("skipped", "Dilewati"),
    ], string="Status Tier", default="waiting", required=True)
    notes = fields.Text(string="Catatan Manajerial")
