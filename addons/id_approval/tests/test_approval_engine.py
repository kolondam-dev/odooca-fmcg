from unittest.mock import patch

from odoo import fields
from odoo.exceptions import AccessError, UserError
from odoo.tests.common import HttpCase, TransactionCase, tagged
from odoo.tools.safe_eval import safe_eval


# Record rules installed by downstream modules require the complete registry.
@tagged("post_install", "-at_install")
class TestApprovalEngine(TransactionCase):
    @classmethod
    def setUpClass(cls):
        super().setUpClass()
        cls.company = cls.env.company

        # Grup wewenang
        cls.grp_user = cls.env.ref("id_approval.group_fmcg_approval_user")
        cls.grp_spv = cls.env.ref("id_approval.group_fmcg_approval_supervisor")
        cls.grp_mgr = cls.env.ref("id_approval.group_fmcg_approval_manager")
        cls.grp_dir = cls.env.ref("id_approval.group_fmcg_approval_director")

        # Buat user SPV, Manager, Director
        cls.user_spv = cls.env["res.users"].create({
            "name": "Supervisor Sales Uji",
            "login": "spv_test",
            "email": "spv@example.test",
            "group_ids": [(6, 0, [cls.grp_spv.id])],
        })
        cls.user_mgr = cls.env["res.users"].create({
            "name": "Branch Manager Uji",
            "login": "mgr_test",
            "email": "mgr@example.test",
            "group_ids": [(6, 0, [cls.grp_mgr.id])],
        })
        cls.user_dir = cls.env["res.users"].create({
            "name": "Owner Director Uji",
            "login": "dir_test",
            "email": "dir@example.test",
            "group_ids": [(6, 0, [cls.grp_dir.id])],
        })

        # Payment terms Cash & Tempo
        cls.term_cash = cls.env["account.payment.term"].create({
            "name": "Tunai / Cash",
        })
        cls.term_tempo = cls.env["account.payment.term"].create({
            "name": "Tempo 14 Hari (Net 14)",
        })

        # Partner Cash & Tempo
        cls.partner_cash = cls.env["res.partner"].create({
            "name": "Kios Tunai Manado",
            "property_payment_term_id": cls.term_cash.id,
            "credit_limit": 0.0,
        })
        cls.partner_tempo = cls.env["res.partner"].create({
            "name": "Toko Tempo Minahasa",
            "property_payment_term_id": cls.term_tempo.id,
            "credit_mode": "limit",
            "credit_limit": 5_000_000.0,
        })

        # Product dengan HPP dan List Price
        cls.product = cls.env["product.product"].create({
            "name": "Kopi Susu Uji",
            "standard_price": 10_000.0,  # HPP = Rp 10.000
            "list_price": 12_000.0,      # Harga Jual Normal = Rp 12.000
        })

        # Akun Analitik untuk Diskon Taktikal
        cls.analytic_plan = cls.env["account.analytic.plan"].create({
            "name": "FMCG Commercial Plan",
        })
        cls.analytic_account = cls.env["account.analytic.account"].create({
            "name": "Beban Diskon Persaingan Lokal",
            "plan_id": cls.analytic_plan.id,
        })

    def test_01_credit_limit_cash_bypass_and_tempo_approval(self):
        """Pelanggan Cash tidak perlu approval, sedangkan Tempo memicu alur persetujuan."""
        # 1. Cash Partner: is_cash_customer harus True
        self.assertTrue(self.partner_cash.is_cash_customer)
        with self.assertRaises(UserError):
            self.partner_cash.action_request_credit_limit_approval()

        # 2. Tempo Partner: Ajukan approval kredit
        self.assertFalse(self.partner_tempo.is_cash_customer)
        action = self.partner_tempo.action_request_credit_limit_approval(reason="Permintaan limit Rp 5 jt outlet baru")
        req_id = action["res_id"]
        req = self.env["fmcg.approval.request"].browse(req_id)

        self.assertEqual(req.state, "pending")
        self.assertEqual(req.current_tier_sequence, 1)
        self.assertEqual(len(req.line_ids), 2)  # 2 tier: SPV lalu Manager
        self.assertEqual(self.partner_tempo.credit_approval_state, "pending")

        # Tier 1 (SPV) Approve
        req.with_user(self.user_spv).action_approve(notes="Verifikasi toko dan omset valid")
        self.assertEqual(req.state, "pending")
        self.assertEqual(req.current_tier_sequence, 2)

        # Tier 2 (Manager) Approve
        req.with_user(self.user_mgr).action_approve(notes="Plafon kredit disetujui")
        self.assertEqual(req.state, "approved")
        self.assertEqual(self.partner_tempo.credit_approval_state, "approved")

    def test_02_sale_order_below_hpp_blocks_confirmation(self):
        """Pesanan dengan harga net di bawah HPP diblokir dan wajib disetujui 2-line hingga Direksi."""
        # Buat order dengan harga rugi: Rp 8.000 < HPP Rp 10.000
        order = self.env["sale.order"].create({
            "partner_id": self.partner_tempo.id,
            "order_line": [
                (0, 0, {
                    "product_id": self.product.id,
                    "product_uom_qty": 10.0,
                    "price_unit": 8_000.0,
                }),
            ],
        })
        self.assertTrue(order.has_below_hpp)

        # Coba konfirmasi sebelum approval -> harus raise UserError
        with self.assertRaises(UserError):
            order.action_confirm()

        # Ajukan persetujuan 2-line ke Direksi
        action = order.action_request_below_hpp_approval(reason="Dumping cuci gudang stok mendekati ed")
        req = self.env["fmcg.approval.request"].browse(action["res_id"])
        self.assertEqual(req.state, "pending")
        self.assertEqual(req.current_tier_sequence, 1)

        # Tier 1: Branch Manager Approve
        req.with_user(self.user_mgr).action_approve(notes="Rekomendasi disetujui")
        self.assertEqual(req.state, "pending")
        self.assertEqual(req.current_tier_sequence, 2)

        # Masih belum bisa konfirmasi saat tier 2 belum approve
        with self.assertRaises(UserError):
            order.action_confirm()

        # Tier 2: Owner/Director Approve
        req.with_user(self.user_dir).action_approve(notes="Disetujui Owner")
        self.assertEqual(req.state, "approved")
        self.assertEqual(order.below_hpp_approval_state, "approved")

        # Sekarang bisa dikonfirmasi
        order.action_confirm()
        self.assertEqual(order.state, "sale")

    def test_03_tactical_discount_requires_analytic_account(self):
        """Diskon taktikal wajib mengisi akun analitik agar traceable."""
        order = self.env["sale.order"].create({
            "partner_id": self.partner_tempo.id,
            "order_line": [
                (0, 0, {
                    "product_id": self.product.id,
                    "product_uom_qty": 5.0,
                    "price_unit": 12_000.0,
                    "discount": 5.0,  # Diskon 5% manual
                }),
            ],
        })
        self.assertTrue(order.has_tactical_discount)

        # Coba ajukan tanpa akun analitik -> UserError
        with self.assertRaises(UserError):
            order.action_request_tactical_discount_approval()

        # Berikan akun analitik
        order.tactical_analytic_account_id = self.analytic_account.id
        action = order.action_request_tactical_discount_approval(reason="Pesaing memberi harga serupa")
        req = self.env["fmcg.approval.request"].browse(action["res_id"])
        self.assertEqual(req.state, "pending")
        self.assertEqual(req.analytic_account_id, self.analytic_account)

    def test_03b_mobile_auto_request_tactical_without_analytic(self):
        """BE-14: jalur lapangan membuat permintaan tanpa akun analitik, berjenjang, dan idempoten."""
        order = self.env["sale.order"].create({
            "partner_id": self.partner_tempo.id,
            "order_line": [
                (0, 0, {
                    "product_id": self.product.id,
                    "product_uom_qty": 5.0,
                    "price_unit": 12_000.0,
                    "discount": 5.0,
                }),
            ],
        })
        self.assertFalse(order.tactical_analytic_account_id)
        reqs = order._mobile_auto_request_approvals("Pesaing memberi harga serupa")
        self.assertEqual(len(reqs), 1)
        self.assertEqual(reqs.category_id.code, "tactical_discount")
        self.assertEqual(reqs.state, "pending")
        self.assertEqual(reqs.discount_percent, 5.0)
        self.assertEqual(reqs.reason, "Pesaing memberi harga serupa")
        self.assertGreaterEqual(len(reqs.line_ids), 2)  # 5% > 3%: SPV lalu Branch Manager
        self.assertEqual(order.discount_approval_state, "pending")
        # Idempoten: panggilan kedua tidak membuat permintaan baru
        self.assertFalse(order._mobile_auto_request_approvals("ulang"))
        self.assertEqual(
            self.env["fmcg.approval.request"].search_count([
                ("res_model", "=", "sale.order"), ("res_id", "=", order.id)]), 1)

    def test_03c_mobile_auto_request_below_hpp(self):
        order = self.env["sale.order"].create({
            "partner_id": self.partner_tempo.id,
            "order_line": [
                (0, 0, {
                    "product_id": self.product.id,
                    "product_uom_qty": 10.0,
                    "price_unit": 8_000.0,
                }),
            ],
        })
        reqs = order._mobile_auto_request_approvals()
        self.assertIn("discount_below_hpp", reqs.mapped("category_id.code"))
        self.assertEqual(order.below_hpp_approval_state, "pending")

    def test_03d_mobile_auto_request_noop_without_discount(self):
        order = self.env["sale.order"].create({
            "partner_id": self.partner_cash.id,
            "order_line": [
                (0, 0, {
                    "product_id": self.product.id,
                    "product_uom_qty": 1.0,
                    "price_unit": 12_000.0,
                }),
            ],
        })
        self.assertFalse(order._mobile_auto_request_approvals())

    def _tactical_order(self, partner=None, product=None, qty=5.0, discount=5.0, extra_lines=()):
        lines = [(0, 0, {
            "product_id": (product or self.product).id,
            "product_uom_qty": qty,
            "price_unit": 12_000.0,
            "discount": discount,
        })]
        lines += list(extra_lines)
        return self.env["sale.order"].create({
            "partner_id": (partner or self.partner_tempo).id,
            "order_line": lines,
        })

    def _free_zone_rule(self):
        return self.env.ref("id_approval.rule_tactical_tier0")

    def test_07_tier0_default_zero_keeps_old_behaviour(self):
        """BE-15: Tier 0 tersedia, batas awal 0% sehingga diskon manual tetap perlu approval."""
        rule = self._free_zone_rule()
        self.assertTrue(rule.is_free_zone)
        self.assertEqual(rule.max_discount, 0.0)
        reqs = self._tactical_order(discount=1.0)._mobile_auto_request_approvals()
        self.assertEqual(reqs.category_id.code, "tactical_discount")
        self.assertEqual(reqs.state, "pending")
        # Tier 0 bukan langkah approver
        self.assertNotIn(rule, reqs.line_ids.mapped("rule_id"))

    def test_08_free_zone_skips_approval_and_above_limit_chains(self):
        self._free_zone_rule().max_discount = 4.0
        within = self._tactical_order(discount=4.0)
        self.assertFalse(within._mobile_auto_request_approvals())
        self.assertEqual(within.discount_approval_state, "none")
        above = self._tactical_order(discount=5.0)
        reqs = above._mobile_auto_request_approvals()
        self.assertEqual(reqs.state, "pending")
        self.assertEqual(len(reqs.line_ids), 2)  # SPV lalu Branch Manager, berjenjang

    def test_09_free_zone_via_form_button_auto_approves(self):
        self._free_zone_rule().max_discount = 4.0
        order = self._tactical_order(discount=3.0)
        order.tactical_analytic_account_id = self.analytic_account.id
        action = order.action_request_tactical_discount_approval(reason="Dalam zona bebas")
        req = self.env["fmcg.approval.request"].browse(action["res_id"])
        self.assertEqual(req.state, "approved")
        self.assertFalse(req.line_ids)
        self.assertEqual(order.discount_approval_state, "approved")

    def test_10_cumulative_includes_program_reward_lines(self):
        """Diskon baris + baris reward program resmi digabung berbobot nilai."""
        order = self._tactical_order(discount=5.0, extra_lines=[(0, 0, {
            "product_id": self.product.id,
            "product_uom_qty": 1.0,
            "price_unit": -3_000.0,
        })])
        # gross 60.000; diskon 3.000 (5%) + reward 3.000 = 6.000 -> 10%
        self.assertAlmostEqual(order._approval_cumulative_discount_pct("order"), 10.0, places=2)

    def test_11_principal_specific_free_zone_overrides_default(self):
        principal = self.env["id.principal"].create({"name": "Principal Uji", "code": "PRU"})
        product_p = self.env["product.product"].create({
            "name": "Produk Principal Uji", "standard_price": 10_000.0,
            "list_price": 12_000.0, "principal_id": principal.id,
        })
        category = self._free_zone_rule().category_id
        self.env["fmcg.approval.rule"].create({
            "category_id": category.id, "tier_sequence": 0, "name": "Zona bebas Principal Uji",
            "approver_type": "group", "group_id": self.grp_spv.id,
            "is_free_zone": True, "max_discount": 6.0, "principal_id": principal.id,
        })
        # Principal Uji: 5% masih zona bebas; default (0%) tetap perlu approval
        order_p = self._tactical_order(product=product_p, discount=5.0)
        self.assertEqual(order_p._approval_principal_id(), principal.id)
        self.assertFalse(order_p._mobile_auto_request_approvals())
        order_default = self._tactical_order(discount=5.0)
        self.assertTrue(order_default._mobile_auto_request_approvals())
        # Aturan khusus principal juga menimpa tier umum: di atas 6% tetap melalui rantai
        order_p2 = self._tactical_order(product=product_p, discount=8.0)
        self.assertTrue(order_p2._mobile_auto_request_approvals())

    def test_12_cumulative_scope_outlet_month_accumulates_orders(self):
        category = self._free_zone_rule().category_id
        category.cumulative_scope = "outlet_month"
        prior = self._tactical_order(qty=10.0, discount=0.0)  # bruto 120.000, tanpa diskon
        order = self._tactical_order(qty=5.0, discount=5.0)   # bruto 60.000, diskon 3.000
        self.assertNotEqual(prior, order)
        # 3.000 / (60.000 + 120.000) = 1,6667%
        self.assertAlmostEqual(order._approval_cumulative_discount_pct("outlet_month"), 1.6667, places=3)
        self.assertAlmostEqual(order._approval_cumulative_discount_pct("order"), 5.0, places=3)
        self._free_zone_rule().max_discount = 2.0
        self.assertFalse(order._mobile_auto_request_approvals())  # kumulatif 1,67% <= 2%

    def _principal_product(self, code):
        principal = self.env["id.principal"].create({"name": f"Principal {code}", "code": code})
        product = self.env["product.product"].create({
            "name": f"Produk {code}", "standard_price": 10_000.0,
            "list_price": 12_000.0, "principal_id": principal.id,
        })
        return principal, product

    def _dated_order(self, date_order, **kwargs):
        order = self._tactical_order(**kwargs)
        order.date_order = date_order
        return order

    def test_13_window_boundaries_follow_wita_not_utc(self):
        """Review PR #176: hari/bulan kerja WITA (UTC+8), bukan batas UTC."""
        category = self._free_zone_rule().category_id
        category.cumulative_scope = "salesman_day"
        # 20 Nov 2026 pukul 10.00 WITA
        order = self._dated_order("2026-11-20 02:00:00", qty=5.0, discount=5.0)
        # 20 Nov 04.00 WITA (UTC 19 Nov 20.00): hari WITA yang sama -> ikut
        self._dated_order("2026-11-19 20:00:00", qty=10.0, discount=0.0)
        # 19 Nov 20.00 WITA (UTC 19 Nov 12.00): hari WITA sebelumnya -> tidak ikut
        self._dated_order("2026-11-19 12:00:00", qty=100.0, discount=0.0)
        # gross 60.000 + 120.000; diskon 3.000 -> 1,6667% (bukan ~0,2% bila hari sebelumnya ikut)
        self.assertAlmostEqual(order._approval_cumulative_discount_pct("salesman_day"), 1.6667, places=3)

        category.cumulative_scope = "outlet_month"
        dec = self._dated_order("2026-12-01 05:00:00", qty=5.0, discount=5.0)
        self._dated_order("2026-11-30 17:00:00", qty=10.0, discount=0.0)   # 1 Des 01.00 WITA -> ikut
        self._dated_order("2026-11-30 10:00:00", qty=100.0, discount=0.0)  # 30 Nov 18.00 WITA -> tidak
        self.assertAlmostEqual(dec._approval_cumulative_discount_pct("outlet_month"), 1.6667, places=3)

    def test_14_window_excludes_other_company(self):
        category = self._free_zone_rule().category_id
        category.cumulative_scope = "outlet_month"
        order = self._tactical_order(qty=5.0, discount=5.0)
        other_company = self.env["res.company"].create({"name": "Perusahaan Lain Uji"})
        warehouse = self.env["stock.warehouse"].search([("company_id", "=", other_company.id)], limit=1)
        other = self.env["sale.order"].with_company(other_company).create({
            "partner_id": self.partner_tempo.id,
            "company_id": other_company.id,
            "warehouse_id": warehouse.id,
            "order_line": [(0, 0, {"product_id": self.product.id, "product_uom_qty": 100.0,
                                   "price_unit": 12_000.0, "discount": 0.0})],
        })
        self.assertNotEqual(order.company_id, other.company_id)
        self.assertAlmostEqual(order._approval_cumulative_discount_pct("outlet_month"), 5.0, places=3)

    def test_15_multi_principal_evaluated_per_principal(self):
        """10% pada principal A tidak boleh larut oleh penjualan principal B tanpa diskon."""
        principal_a, product_a = self._principal_product("PRA")
        principal_b, product_b = self._principal_product("PRB")
        self._free_zone_rule().max_discount = 2.0
        order = self.env["sale.order"].create({
            "partner_id": self.partner_tempo.id,
            "order_line": [
                (0, 0, {"product_id": product_a.id, "product_uom_qty": 5.0,
                        "price_unit": 12_000.0, "discount": 10.0}),
                (0, 0, {"product_id": product_b.id, "product_uom_qty": 50.0,
                        "price_unit": 12_000.0, "discount": 0.0}),
            ],
        })
        by_principal = order._approval_cumulative_by_principal("order")
        self.assertAlmostEqual(by_principal[principal_a.id], 10.0, places=3)
        self.assertAlmostEqual(by_principal[principal_b.id], 0.0, places=3)
        reqs = order._mobile_auto_request_approvals()
        self.assertEqual(reqs.principal_id, principal_a)
        self.assertAlmostEqual(reqs.discount_percent, 10.0, places=3)
        self.assertEqual(len(reqs.line_ids), 3)  # 10% > 7%: SPV, Branch Manager, Direksi

    def test_16_multi_principal_chain_follows_highest_tier(self):
        principal_a, product_a = self._principal_product("PRC")
        principal_b, product_b = self._principal_product("PRD")
        order = self.env["sale.order"].create({
            "partner_id": self.partner_tempo.id,
            "order_line": [
                (0, 0, {"product_id": product_a.id, "product_uom_qty": 5.0,
                        "price_unit": 12_000.0, "discount": 2.0}),
                (0, 0, {"product_id": product_b.id, "product_uom_qty": 5.0,
                        "price_unit": 12_000.0, "discount": 8.0}),
            ],
        })
        reqs = order._mobile_auto_request_approvals()
        self.assertEqual(reqs.principal_id, principal_b)
        self.assertEqual(len(reqs.line_ids), 3)

    def test_17_free_zone_requires_every_principal_within_limit(self):
        principal_a, product_a = self._principal_product("PRE")
        principal_b, product_b = self._principal_product("PRF")
        self._free_zone_rule().max_discount = 4.0
        order = self.env["sale.order"].create({
            "partner_id": self.partner_tempo.id,
            "order_line": [
                (0, 0, {"product_id": product_a.id, "product_uom_qty": 5.0,
                        "price_unit": 12_000.0, "discount": 3.0}),
                (0, 0, {"product_id": product_b.id, "product_uom_qty": 5.0,
                        "price_unit": 12_000.0, "discount": 5.0}),
            ],
        })
        reqs = order._mobile_auto_request_approvals()
        self.assertTrue(reqs, "principal B (5%) melewati zona bebas 4%")
        self.assertEqual(reqs.principal_id, principal_b)

    def test_18_reward_line_attributed_to_its_own_principal(self):
        principal_a, product_a = self._principal_product("PRG")
        principal_b, product_b = self._principal_product("PRH")
        order = self.env["sale.order"].create({
            "partner_id": self.partner_tempo.id,
            "order_line": [
                (0, 0, {"product_id": product_a.id, "product_uom_qty": 5.0,
                        "price_unit": 12_000.0, "discount": 0.0}),
                (0, 0, {"product_id": product_b.id, "product_uom_qty": 5.0,
                        "price_unit": 12_000.0, "discount": 0.0}),
                (0, 0, {"product_id": product_b.id, "product_uom_qty": 1.0,
                        "price_unit": -6_000.0}),
            ],
        })
        by_principal = order._approval_cumulative_by_principal("order")
        self.assertAlmostEqual(by_principal[principal_a.id], 0.0, places=3)
        self.assertAlmostEqual(by_principal[principal_b.id], 10.0, places=3)

    def _reward_line(self):
        """Baris reward program (bernilai negatif) pada produk tanpa HPP agar tidak memicu 'di bawah HPP'."""
        reward = self.env["product.product"].create({
            "name": "Reward Program Uji", "standard_price": 0.0, "list_price": 0.0})
        return (0, 0, {"product_id": reward.id, "product_uom_qty": 1.0, "price_unit": -3_000.0})

    def test_19_no_principal_group_keeps_general_rules_on_submit(self):
        """Review PR #176 (P1): kelompok tanpa principal tidak boleh memakai batas principal pertama."""
        principal, product_p = self._principal_product("PRI")
        category = self._free_zone_rule().category_id
        self.env["fmcg.approval.rule"].create({
            "category_id": category.id, "tier_sequence": 0, "name": "Zona bebas Principal Uji",
            "approver_type": "group", "group_id": self.grp_spv.id,
            "is_free_zone": True, "max_discount": 6.0, "principal_id": principal.id,
        })
        for lines_reversed in (False, True):
            lines = [
                (0, 0, {"product_id": product_p.id, "product_uom_qty": 5.0,
                        "price_unit": 12_000.0, "discount": 0.0}),   # principal berbatas 6%
                (0, 0, {"product_id": self.product.id, "product_uom_qty": 5.0,
                        "price_unit": 12_000.0, "discount": 5.0}),   # tanpa principal, batas umum 0%
            ]
            if lines_reversed:
                lines.reverse()
            order = self.env["sale.order"].create({"partner_id": self.partner_tempo.id, "order_line": lines})
            reqs = order._mobile_auto_request_approvals()
            self.assertEqual(len(reqs), 1, f"reversed={lines_reversed}")
            self.assertEqual(reqs.state, "pending", f"reversed={lines_reversed}")
            self.assertTrue(reqs.principal_decided)
            self.assertFalse(reqs.principal_id)
            self.assertEqual(len(reqs.line_ids), 2)  # tier umum: SPV lalu Branch Manager

    def test_20_pure_official_promo_goes_to_supervisor_only(self):
        """Keputusan pemilik: pesanan murni promo resmi tetap approval, hanya hingga Supervisor."""
        category = self.env.ref("id_approval.cat_promo_program_usage")
        self.assertEqual(len(category.rule_ids), 1)
        order = self._tactical_order(discount=0.0, extra_lines=[self._reward_line()])
        self.assertFalse(order.has_tactical_discount)
        self.assertTrue(order._has_program_discount())
        reqs = order._mobile_auto_request_approvals()
        self.assertEqual(reqs.category_id.code, "promo_program_usage")
        self.assertEqual(reqs.state, "pending")
        self.assertEqual(len(reqs.line_ids), 1)
        self.assertEqual(reqs.line_ids.rule_id.group_id, self.env.ref("id_approval.group_fmcg_approval_supervisor"))
        # idempoten
        self.assertFalse(order._mobile_auto_request_approvals())

    def test_21_promo_with_manual_discount_uses_single_tactical_chain(self):
        order = self._tactical_order(discount=5.0, extra_lines=[self._reward_line()])
        reqs = order._mobile_auto_request_approvals()
        self.assertEqual(reqs.mapped("category_id.code"), ["tactical_discount"])
        self.assertTrue(order.has_tactical_discount and order._has_program_discount())
        # Konfirmasi terblokir selama rantai taktikal menunggu
        with self.assertRaises(UserError):
            order.action_confirm()
        # kumulatif 5% manual + 5% reward = 10% > 7%: rantai SPV -> Branch Manager -> Direksi
        self.assertEqual(len(reqs.line_ids), 3)
        reqs.with_user(self.user_spv).action_approve(notes="SPV")
        with self.assertRaises(UserError):
            order.action_confirm()  # tier Branch Manager masih menunggu
        reqs.with_user(self.user_mgr).action_approve(notes="Manager")
        with self.assertRaises(UserError):
            order.action_confirm()  # tier Direksi masih menunggu
        reqs.with_user(self.user_dir).action_approve(notes="Direksi")
        self.assertEqual(reqs.state, "approved")
        # Berhasil tanpa pengajuan promo kedua
        order.action_confirm()
        self.assertEqual(order.state, "sale")
        self.assertFalse(self.env["fmcg.approval.request"].search_count([
            ("res_model", "=", "sale.order"), ("res_id", "=", order.id),
            ("category_id.code", "=", "promo_program_usage")]))

    def test_21c_mixed_order_in_free_zone_still_needs_supervisor_promo_monitoring(self):
        self._free_zone_rule().max_discount = 12.0  # kumulatif: 5% manual + reward 5% = 10%
        order = self._tactical_order(discount=5.0, extra_lines=[self._reward_line()])
        reqs = order._mobile_auto_request_approvals()
        # diskon manual dalam zona bebas: tidak ada rantai taktikal; promo tetap dipantau Supervisor
        self.assertEqual(reqs.mapped("category_id.code"), ["promo_program_usage"])
        with self.assertRaises(UserError):
            order.action_confirm()
        reqs.with_user(self.user_spv).action_approve(notes="Sesuai alokasi")
        order.action_confirm()
        self.assertEqual(order.state, "sale")

    def _approve_chain(self, req):
        for user in (self.user_spv, self.user_mgr, self.user_dir):
            if req.state != "pending":
                break
            req.with_user(user).action_approve(notes="ok")
        self.assertEqual(req.state, "approved")

    def test_30_promo_added_after_tactical_approval_needs_supervisor_review(self):
        """Review PR #176: persetujuan taktikal lama tidak boleh meloloskan promo yang baru ditambahkan."""
        order = self._tactical_order(discount=5.0)
        req = order._mobile_auto_request_approvals()
        self._approve_chain(req)
        with self.assertRaises(UserError):
            order.action_request_promo_usage_approval()
        order.write({"order_line": [self._reward_line()]})
        self.assertTrue(order._has_program_discount())
        with self.assertRaises(UserError):  # promo baru belum ditinjau Supervisor
            order.action_confirm()
        replacement = order._mobile_auto_request_approvals()
        self.assertEqual(replacement.category_code, "tactical_discount")
        self._approve_chain(replacement)
        order.action_confirm()
        self.assertEqual(order.state, "sale")

    def test_approval_blocks_same_total_discount_reallocation(self):
        order = self._tactical_order(discount=8.0, extra_lines=[
            (0, 0, {"product_id": self.product.id, "name": "Offset control",
                     "product_uom_qty": 5.0, "price_unit": 12_000.0, "discount": 0.0}),
        ])
        line, other = order.order_line
        other.write({"price_unit": line.price_unit, "product_uom_qty": line.product_uom_qty})
        request = order._mobile_auto_request_approvals()
        self.assertTrue(request)
        with self.assertRaises(AccessError):
            request.with_user(self.env.ref("base.public_user")).action_approve()
        self._approve_chain(request)
        approved_total = order.amount_total
        line.discount = 0.0
        other.discount = 8.0
        self.assertEqual(order.amount_total, approved_total)
        with self.assertRaisesRegex(UserError, "Komposisi komersial berubah"):
            order.action_confirm()
        self.assertFalse(order.picking_ids)

    def test_footer_rounding_remainder_is_allocated_once(self):
        order = self._tactical_order(discount=0.0, qty=1.0, extra_lines=[
            (0, 0, {"product_id": self.product.id, "name": "Second SKU line",
                     "product_uom_qty": 1, "price_unit": 100, "discount": 0}),
        ])
        quantum = order.currency_id.rounding
        order.order_line.price_unit = 100 * quantum
        order.action_apply_tactical_components({}, quantum)
        first, second = order.order_line.sorted("id")
        self.assertEqual(first.discount, 1)
        self.assertEqual(second.discount, 0)
        self.assertAlmostEqual(order.amount_untaxed, 199 * quantum)

    def test_line_discount_cannot_bypass_required_header_approval(self):
        order = self._tactical_order(discount=8)
        with self.assertRaisesRegex(UserError, "Ajukan persetujuan diskon taktikal"):
            order.action_confirm()
        self.assertFalse(order.picking_ids)

    def test_31_manual_discount_raised_after_approval_blocks_confirmation(self):
        order = self._tactical_order(discount=5.0)
        req = order._mobile_auto_request_approvals()
        self._approve_chain(req)
        order.order_line.discount = 9.0
        with self.assertRaises(UserError):
            order.action_confirm()
        # ajukan ulang -> pengajuan baru -> disetujui -> konfirmasi
        new_req = order._mobile_auto_request_approvals()
        self.assertTrue(new_req)
        self._approve_chain(new_req)
        order.action_confirm()
        self.assertEqual(order.state, "sale")

    def test_32_promo_amount_raised_after_approval_blocks_confirmation(self):
        order, req = self._promo_order()
        req.with_user(self.user_spv).action_approve(notes="ok")
        reward = order.order_line.filtered(lambda line: line.price_subtotal < 0)
        reward.price_unit = -9_000.0
        with self.assertRaises(UserError):
            order.action_confirm()
        second = order._create_promo_usage_request()
        self.assertTrue(second)
        second.with_user(self.user_spv).action_approve(notes="ok")
        order.action_confirm()
        self.assertEqual(order.state, "sale")

    def test_33_unchanged_order_after_approval_still_confirms(self):
        """Kontrol: tanpa perubahan setelah disetujui, konfirmasi tetap berhasil (satu pengajuan)."""
        order = self._tactical_order(discount=5.0, extra_lines=[self._reward_line()])
        req = order._mobile_auto_request_approvals()
        self._approve_chain(req)
        order.action_confirm()
        self.assertEqual(order.state, "sale")

    def test_21b_mixed_order_rejected_tactical_blocks_without_promo_fallback(self):
        order = self._tactical_order(discount=5.0, extra_lines=[self._reward_line()])
        reqs = order._mobile_auto_request_approvals()
        reqs.with_user(self.user_spv).action_reject(notes="Terlalu besar")
        with self.assertRaises(UserError):
            order.action_confirm()

    def _promo_order(self):
        order = self._tactical_order(discount=0.0, extra_lines=[self._reward_line()])
        reqs = order._mobile_auto_request_approvals()
        self.assertEqual(reqs.category_id.code, "promo_program_usage")
        return order, reqs

    def test_22_promo_request_blocks_confirmation_until_supervisor_approves(self):
        """Review PR #176 (P1): pengajuan promo mengendalikan konfirmasi SO."""
        order, req = self._promo_order()
        with self.assertRaises(UserError):  # pending
            order.action_confirm()
        req.with_user(self.user_spv).action_approve(notes="Sesuai alokasi")
        self.assertEqual(req.state, "approved")
        order.action_confirm()
        self.assertEqual(order.state, "sale")

    def test_23_rejected_promo_request_blocks_confirmation(self):
        order, req = self._promo_order()
        req.with_user(self.user_spv).action_reject(notes="Melebihi alokasi")
        self.assertEqual(req.state, "rejected")
        with self.assertRaises(UserError):
            order.action_confirm()

    def test_24_tactical_request_blocks_confirmation_while_pending(self):
        order = self._tactical_order(discount=5.0)
        req = order._mobile_auto_request_approvals()
        self.assertEqual(req.state, "pending")
        with self.assertRaises(UserError):
            order.action_confirm()

    def test_25_promo_without_request_or_cancelled_blocks_confirmation(self):
        """Matriks siklus: promo wajib punya pengajuan yang berlaku dan disetujui."""
        order = self._tactical_order(discount=0.0, extra_lines=[self._reward_line()])
        with self.assertRaises(UserError):  # belum diajukan
            order.action_confirm()
        order.action_request_promo_usage_approval()
        req = order._approval_effective_request("promo_program_usage")
        req.sudo().write({"state": "cancelled"})
        with self.assertRaises(UserError):  # dibatalkan = tidak berlaku
            order.action_confirm()

    def test_26_rejected_then_replacement_lifecycle_keeps_history(self):
        """Tolak -> ajukan ulang -> menunggu (blokir) -> setujui -> konfirmasi; riwayat tetap."""
        order, first = self._promo_order()
        first.with_user(self.user_spv).action_reject(notes="Melebihi alokasi")
        with self.assertRaises(UserError):
            order.action_confirm()
        second = order._create_promo_usage_request()
        self.assertTrue(second)
        self.assertNotEqual(second, first)
        with self.assertRaises(UserError):  # pengganti masih menunggu; penolakan lama tidak relevan
            order.action_confirm()
        second.with_user(self.user_spv).action_approve(notes="Direvisi, sesuai")
        order.action_confirm()  # penolakan lama tidak lagi memblokir
        self.assertEqual(order.state, "sale")
        history = self.env["fmcg.approval.request"].search([
            ("res_model", "=", "sale.order"), ("res_id", "=", order.id),
            ("category_id.code", "=", "promo_program_usage")])
        self.assertEqual(sorted(history.mapped("state")), ["approved", "rejected"])

    def test_27_approved_then_replacement_rejected_blocks(self):
        order, first = self._promo_order()
        first.with_user(self.user_spv).action_approve(notes="ok")
        second = order._create_promo_usage_request()
        self.assertTrue(second)
        second.with_user(self.user_spv).action_reject(notes="Alokasi habis")
        with self.assertRaises(UserError):
            order.action_confirm()

    def test_28_tactical_rejected_then_replacement_approved_confirms(self):
        order = self._tactical_order(discount=5.0)
        first = order._mobile_auto_request_approvals()
        first.with_user(self.user_spv).action_reject(notes="Terlalu besar")
        with self.assertRaises(UserError):
            order.action_confirm()
        second = order._mobile_auto_request_approvals()
        self.assertTrue(second)
        with self.assertRaises(UserError):
            order.action_confirm()  # pengganti menunggu
        second.with_user(self.user_spv).action_approve(notes="SPV")
        second.with_user(self.user_mgr).action_approve(notes="Manager")
        self.assertEqual(second.state, "approved")
        order.action_confirm()
        self.assertEqual(order.state, "sale")

    def test_29_tactical_free_zone_still_confirms_without_approver(self):
        """Tier 0 tetap sah: pengajuan zona bebas langsung disetujui dan tidak memblokir konfirmasi."""
        self._free_zone_rule().max_discount = 4.0
        order = self._tactical_order(discount=3.0)
        order.tactical_analytic_account_id = self.analytic_account.id
        action = order.action_request_tactical_discount_approval(reason="Zona bebas")
        self.assertEqual(self.env["fmcg.approval.request"].browse(action["res_id"]).state, "approved")
        order.action_confirm()
        self.assertEqual(order.state, "sale")
        # Pesanan zona bebas tanpa pengajuan sama sekali (jalur lapangan) juga tidak diblokir
        free = self._tactical_order(discount=3.0)
        self.assertFalse(free._mobile_auto_request_approvals())
        free.action_confirm()
        self.assertEqual(free.state, "sale")

    def test_34_mobile_snapshot_payload_exposes_tiers_free_zone_and_usage(self):
        """BE-18: konfigurasi tier + pemakaian kumulatif untuk pratinjau PWA."""
        principal, product = self._principal_product("PRS")
        category = self._free_zone_rule().category_id
        category.cumulative_scope = "salesman_day"
        self._free_zone_rule().max_discount = 2.0
        self.env["fmcg.approval.rule"].create({
            "category_id": category.id, "tier_sequence": 0, "name": "Zona bebas PRS",
            "approver_type": "group", "group_id": self.grp_spv.id,
            "is_free_zone": True, "max_discount": 6.0, "principal_id": principal.id,
        })
        order = self._tactical_order(product=product, qty=5.0, discount=5.0)
        payload = self.env["fmcg.approval.category"]._mobile_snapshot_payload(
            principal_ids=[principal.id], partner_ids=[self.partner_tempo.id],
            user=order.user_id, company=order.company_id, anchor=order.date_order)
        self.assertEqual(payload["scope"], "salesman_day")
        self.assertEqual(payload["default"]["free_zone_max"], 2.0)
        self.assertEqual([t["min_discount"] for t in payload["default"]["tiers"]], [0.01, 3.01, 7.01])
        self.assertEqual(payload["principals"][str(principal.id)]["free_zone_max"], 6.0)
        # tier principal tanpa aturan khusus memakai tier umum
        self.assertEqual(len(payload["principals"][str(principal.id)]["tiers"]), 3)
        entry = next(e for e in payload["usage"] if e["principal"] == str(principal.id))
        self.assertEqual(entry["outlet_id"], None)
        self.assertAlmostEqual(entry["discount_amount"], 3000.0, places=2)
        self.assertAlmostEqual(entry["gross_amount"], 60000.0, places=2)

    def test_35_mobile_snapshot_payload_order_scope_has_no_usage(self):
        payload = self.env["fmcg.approval.category"]._mobile_snapshot_payload(
            principal_ids=[], partner_ids=[self.partner_tempo.id],
            user=self.env.user, company=self.env.company, anchor=fields.Datetime.now())
        self.assertEqual(payload["scope"], "order")
        self.assertEqual(payload["usage"], [])
        self.assertEqual(payload["principals"], {})
        self.assertEqual(payload["default"]["free_zone_max"], 0.0)

    def test_04_new_sku_activation_workflow(self):
        """SKU baru tidak aktif jual hingga disetujui manajemen."""
        prod_tmpl = self.env["product.template"].create({
            "name": "Biskuit Varian Baru",
            "fmcg_approval_state": "draft",
            "sale_ok": False,
        })
        self.assertFalse(prod_tmpl.sale_ok)

        # Ajukan aktivasi SKU
        action = prod_tmpl.action_request_new_sku_approval(reason="SKU baru dari Mayora")
        req = self.env["fmcg.approval.request"].browse(action["res_id"])
        self.assertEqual(prod_tmpl.fmcg_approval_state, "pending")

        # Manager approve
        req.with_user(self.user_mgr).action_approve(notes="Master data valid")
        self.assertEqual(prod_tmpl.fmcg_approval_state, "active")
        self.assertTrue(prod_tmpl.sale_ok)
        self.assertEqual(req.line_ids[0].actual_approver_id, self.user_mgr)
        with self.assertRaises(AccessError):
            req.line_ids[0].with_user(self.user_mgr).write({"state": "rejected"})

    def test_unregistered_code_does_not_dispatch_product_callback(self):
        product = self.env["product.template"].create({"name": "SKU standalone", "sale_ok": False})
        category = self.env["fmcg.approval.category"].create({
            "name": "Standalone", "code": "standalone_fixture", "res_model": product._name,
        })
        self.env.ref("id_approval.rule_new_sku_tier1").copy({"category_id": category.id})
        request = self.env["fmcg.approval.request"].create({
            "category_id": category.id, "res_model": product._name, "res_id": product.id,
            "reference_document": product.name, "reason": "Test callback registration",
        })
        request.action_submit()
        with patch.object(type(product), "_on_approval_status_change") as callback:
            request.with_user(self.user_mgr).action_reject(notes="Test")
            callback.assert_not_called()
        self.assertEqual(request.state, "rejected")

    def test_registered_callback_rejects_mismatched_configuration(self):
        product = self.env["product.template"].create({"name": "SKU mismatch", "sale_ok": False})
        action = product.action_request_new_sku_approval(reason="Test callback configuration")
        request = self.env["fmcg.approval.request"].browse(action["res_id"])
        request.category_id.res_model = "res.partner"
        with self.assertRaisesRegex(UserError, "Dokumen tidak cocok"):
            request.with_user(self.user_mgr).action_approve(notes="Test")
        self.assertEqual(request.state, "pending")
        self.assertFalse(product.sale_ok)

    def test_05_rejection_workflow(self):
        """Penolakan pengajuan langsung membatalkan alur dan mengubah status ke rejected."""
        prod_tmpl = self.env["product.template"].create({
            "name": "SKU Gagal Lolos QC",
            "fmcg_approval_state": "draft",
            "sale_ok": False,
        })
        action = prod_tmpl.action_request_new_sku_approval(reason="SKU uji coba")
        req = self.env["fmcg.approval.request"].browse(action["res_id"])

        # Manager tolak
        req.with_user(self.user_mgr).action_reject(notes="Dokumen izin edar BPOM belum lengkap")
        self.assertEqual(req.state, "rejected")
        self.assertEqual(prod_tmpl.fmcg_approval_state, "rejected")
        self.assertFalse(prod_tmpl.sale_ok)

    def test_06_search_my_approval(self):
        """Memverifikasi pencarian filter is_current_user_approver berjalan tanpa error."""
        prod_tmpl = self.env["product.template"].create({
            "name": "SKU Search Test",
            "fmcg_approval_state": "draft",
            "sale_ok": False,
        })
        action = prod_tmpl.action_request_new_sku_approval(reason="Testing search filter")
        req = self.env["fmcg.approval.request"].browse(action["res_id"])

        # Sebagai user manager, request harus ditemukan saat mencari is_current_user_approver = True
        my_reqs = self.env["fmcg.approval.request"].with_user(self.user_mgr).search([
            ("is_current_user_approver", "=", True),
        ])
        self.assertIn(req, my_reqs)


    def test_forwarded_rejection_keeps_personal_history_and_snapshots_policy(self):
        action = self.partner_tempo.action_request_credit_limit_approval(reason="Workflow reference")
        request = self.env["fmcg.approval.request"].browse(action["res_id"])
        self.assertEqual(request.rejection_policy, "stop")
        request.category_id.write({"rejection_policy": "continue", "assigned_tiers_only": True})
        self.assertEqual(request.rejection_policy, "stop")

        # Rebuild the workflow from the business entry point with a fresh document.
        partner = self.env["res.partner"].create({
            "name": "Forward workflow customer", "property_payment_term_id": self.term_tempo.id,
            "credit_mode": "limit", "credit_limit": 5_000_000,
        })
        action = partner.action_request_credit_limit_approval(reason="Escalate to manager")
        request = self.env["fmcg.approval.request"].browse(action["res_id"])
        self.assertEqual(request.rejection_policy, "continue")
        request.category_id.rejection_policy = "stop"
        # Directors in a tier group are eligible for that tier; a specifically assigned user is exclusive.
        request.sudo().line_ids[0].write({"group_id": False, "user_id": self.user_spv.id, "approver_type": "user"})
        with self.assertRaises(AccessError):
            request.with_user(self.user_dir).action_approve()
        request.with_user(self.user_spv).action_reject(notes="Require second-level review")
        self.assertEqual((request.state, request.current_tier_sequence), ("pending", 2))
        self.assertEqual(request.line_ids[0].actual_approver_id, self.user_spv)
        self.assertEqual(request.line_ids[0].notes, "Require second-level review")
        request.with_user(self.user_mgr).action_approve()
        self.assertEqual((request.state, partner.credit_approval_state), ("approved", "approved"))

        approved = self.env.ref("id_approval.action_my_approval_approved")
        rejected = self.env.ref("id_approval.action_my_approval_rejected")
        requests = self.env["fmcg.approval.request"]
        for user, expected in ((self.user_spv, rejected), (self.user_mgr, approved)):
            for menu in (approved, rejected):
                domain = safe_eval(menu.domain, {"uid": user.id})
                history = requests.with_user(user).search(domain)
                self.assertEqual(request in history, menu == expected)

    def test_workflow_conditions_use_optional_maximum(self):
        category = self.env["fmcg.approval.category"].create({
            "name": "Range fixture", "code": "range_fixture", "res_model": "account.payment",
            "has_amount_tiers": True, "enforce_tier_ranges": True,
        })
        low, high = self.env["fmcg.approval.rule"].create([
            {"name": "Range 1", "category_id": category.id, "min_amount": 100, "max_amount": 500},
            {"name": "Range 2", "category_id": category.id, "min_amount": 501},
        ])
        self.assertEqual(category._applicable_tier_rules(False, 0, 99), [])
        self.assertEqual(category._applicable_tier_rules(False, 0, 500), [low])
        self.assertEqual(category._applicable_tier_rules(False, 0, 501), [high])

    def _pending_sku(self):
        product = self.env["product.template"].create({
            "name": "Review SKU", "sale_ok": False, "fmcg_approval_state": "draft",
        })
        action = product.action_request_new_sku_approval(reason="Review")
        return self.env["fmcg.approval.request"].browse(action["res_id"]), product

    def _snapshot(self, req, prod):
        self.env.cr.flush()
        self.env.invalidate_all()
        return (req.state, req.current_tier_sequence, req.category_code,
                [(line.id, line.state, line.actual_approver_id.id, line.action_date, line.notes)
                 for line in req.line_ids],
                req.message_ids.ids, prod.message_ids.ids, prod.sale_ok, prod.fmcg_approval_state,
                (req.message_ids | prod.message_ids).tracking_value_ids.ids)

    def test_cosmetic_name_keeps_callback(self):
        req, prod = self._pending_sku()
        req.category_id.name = "SKU Review"
        req.with_user(self.user_mgr).action_approve(notes="Accepted")
        self.assertEqual((req.state, prod.fmcg_approval_state, prod.sale_ok), ("approved", "active", True))
        self.assertEqual(req.line_ids.actual_approver_id, self.user_mgr)
        self.assertEqual(req.line_ids.notes, "Accepted")
        self.assertTrue(req.line_ids.action_date)
        self.assertEqual(req.line_ids.tier_sequence, 1)

    def test_registered_code_mutation_fails_closed(self):
        req, prod = self._pending_sku()
        before = self._snapshot(req, prod)
        req.category_id.code = "renamed_sku"
        for decision in ("action_approve", "action_reject"):
            with self.assertRaisesRegex(UserError, "Dokumen tidak cocok"):
                getattr(req.with_user(self.user_mgr), decision)()
            self.assertEqual(self._snapshot(req, prod), before)
        req.category_id.code = "new_sku"
        req.with_user(self.user_mgr).action_approve()
        self.assertTrue(prod.sale_ok)
        req.category_id.code = "renamed_again"
        self.assertEqual(self._snapshot(req, prod)[2], "new_sku")

    def test_source_rollback_after_chatter(self):
        prod = self.env["product.template"].create({
            "name": "Source SKU", "sale_ok": False, "fmcg_approval_state": "draft",
        })
        self.env.cr.flush()
        messages = prod.message_ids.ids
        original = type(prod).message_post
        seen = []

        def interrupt(target, **kwargs):
            result = original(target, **kwargs)
            if target == prod and target.fmcg_approval_state == "pending":
                target.env.cr.flush()
                req = self.env["fmcg.approval.request"].search([
                    ("res_model", "=", prod._name), ("res_id", "=", prod.id),
                ]).ensure_one()
                seen.append((req.id, req.line_ids.ensure_one().id, result.id, req.message_ids.ids))
                raise UserError("Interrupted after source chatter")
            return result

        with patch.object(type(prod), "message_post", interrupt):
            with self.assertRaisesRegex(UserError, "Interrupted after source chatter"):
                prod.action_request_new_sku_approval(reason="Atomic source")
        self.env.cr.flush()
        self.env.invalidate_all()
        self.assertEqual(len(seen), 1)
        rid, lid, mid, history = seen[0]
        self.assertTrue(history)
        self.assertFalse(self.env["fmcg.approval.request"].browse(rid).exists())
        self.assertFalse(self.env["fmcg.approval.request.line"].browse(lid).exists())
        self.assertFalse(self.env["mail.message"].browse([mid, *history]).exists())
        self.assertEqual(prod.message_ids.ids, messages)
        self.assertEqual(prod.fmcg_approval_state, "draft")
        self.assertFalse(prod.sale_ok)

    def test_callback_rollback_after_real_write(self):
        req, prod = self._pending_sku()
        before = self._snapshot(req, prod)
        original = type(prod)._on_approval_status_change
        calls = []

        def interrupt(target, request, status):
            original(target, request, status)
            target.env.cr.flush()
            calls.append((target.fmcg_approval_state, request.line_ids.actual_approver_id.id))
            if len(calls) <= 2:
                raise UserError("After target write")

        actor = req.with_user(self.user_mgr)
        with patch.object(type(prod), "_on_approval_status_change", interrupt):
            for decide in (actor.action_approve, actor.action_reject):
                with self.assertRaisesRegex(UserError, "After target write"):
                    decide(notes="Interrupted")
                self.assertEqual(self._snapshot(req, prod), before)
            actor.action_approve(notes="Retry")
            after = self._snapshot(req, prod)
            with self.assertRaises(UserError):
                actor.action_approve()
            self.assertEqual(self._snapshot(req, prod), after)
        self.assertEqual(calls, [(s, self.user_mgr.id) for s in ("active", "rejected", "active")])
        self.assertEqual(req.line_ids.notes, "Retry")
        self.assertTrue(prod.sale_ok)

    def test_changed_credit_limit_cannot_consume_old_decision(self):
        action = self.partner_tempo.action_request_credit_limit_approval(reason="Limit")
        req = self.env["fmcg.approval.request"].browse(action["res_id"])
        req.with_user(self.user_spv).action_approve()
        self.partner_tempo.credit_limit += 100000
        with self.assertRaisesRegex(UserError, "Plafon"):
            req.with_user(self.user_mgr).action_approve()
        self.assertEqual(req.state, "pending")
        self.assertFalse(req.line_ids[1].actual_approver_id)

    def _hpp_history(self, req, order):
        self.env.cr.flush()
        self.env.invalidate_all()
        return (
            req.state, req.current_tier_sequence, req.commercial_fingerprint, req.message_ids.ids,
            [(line.id, line.state, line.actual_approver_id.id, line.action_date, line.notes)
             for line in req.line_ids],
            order.state, order.below_hpp_approval_state, order.message_ids.ids, order.invoice_ids.ids,
            (req.message_ids | order.message_ids).tracking_value_ids.ids,
        )

    def _exercise_hpp_reapproval(self, *, legacy, pending, edit=True):
        sales = self.env["res.users"].with_context(no_reset_password=True).create({
            "name": "Sales fixture", "login": "hpp_sales_fixture",
            "group_ids": [fields.Command.set(self.env.ref("sales_team.group_sale_salesman_all_leads").ids)],
        })
        order = self._tactical_order(discount=0)
        order.order_line.price_unit = 8000
        seller = order.with_user(sales)
        self.assertFalse(seller.env.su)

        def submit():
            action = seller.action_request_below_hpp_approval(reason="Revision")
            return self.env["fmcg.approval.request"].browse(action["res_id"])

        req = submit()
        req.with_user(self.user_mgr).action_approve()
        if not pending:
            req.with_user(self.user_dir).action_approve()
        if legacy:
            # Main did not capture HPP fingerprints. Simulate its stored value.
            req.sudo().commercial_fingerprint = False
        if edit:
            order.order_line.price_unit = 7000
        before = self._hpp_history(req, order)
        decide = req.with_user(self.user_dir).action_approve
        with self.assertRaisesRegex(UserError, "Ajukan ulang"):
            (decide if pending else seller.action_confirm)()
        self.assertEqual(self._hpp_history(req, order), before)
        self.assertTrue(seller.below_hpp_reapproval_required)
        fresh = submit()
        self.assertNotEqual(req, fresh)
        self.assertEqual(fresh.commercial_fingerprint, order._commercial_approval_fingerprint())
        self.assertFalse(seller.below_hpp_reapproval_required)
        fresh.with_user(self.user_mgr).action_approve()
        with self.assertRaisesRegex(UserError, "DI BAWAH HPP"):
            seller.action_confirm()
        fresh.with_user(self.user_dir).action_approve()
        self.assertEqual(fresh.line_ids.actual_approver_id.ids, [self.user_mgr.id, self.user_dir.id])
        seller.action_confirm()
        self.assertEqual(order.state, "sale")
        completed = self._hpp_history(fresh, order)
        with self.assertRaises(UserError):
            fresh.with_user(self.user_dir).action_approve()
        with self.assertRaises(UserError):
            submit()
        self.assertEqual(self._hpp_history(fresh, order), completed)
        self.assertEqual(self._hpp_history(req, order)[:5], before[:5])

    def test_hpp_legacy_pending_edit(self):
        self._exercise_hpp_reapproval(legacy=True, pending=True)

    def test_hpp_legacy_approved_edit(self):
        self._exercise_hpp_reapproval(legacy=True, pending=False)

    def test_hpp_approved_edit(self):
        self._exercise_hpp_reapproval(legacy=False, pending=False)

    def test_hpp_legacy_missing_even_without_edit(self):
        self._exercise_hpp_reapproval(legacy=True, pending=False, edit=False)

    def test_hpp_approved_code_drift(self):
        order = self._tactical_order(discount=0)
        order.order_line.price_unit = 8000
        action = order.action_request_below_hpp_approval(reason="Binding")
        req = self.env["fmcg.approval.request"].browse(action["res_id"])
        req.with_user(self.user_mgr).action_approve()
        req.with_user(self.user_dir).action_approve()
        req.category_id.code = "ambiguous_hpp"
        before = self._hpp_history(req, order)
        with self.assertRaisesRegex(UserError, "Ajukan ulang"):
            order.action_confirm()
        self.assertEqual(self._hpp_history(req, order), before)

    def test_changed_below_hpp_order_cannot_consume_old_decision(self):
        order = self._tactical_order(discount=0)
        order.order_line.price_unit = 8000
        action = order.action_request_below_hpp_approval(reason="Below HPP")
        req = self.env["fmcg.approval.request"].browse(action["res_id"])
        order.order_line.price_unit = 7000
        with self.assertRaisesRegex(UserError, "Komposisi"):
            req.with_user(self.user_mgr).action_approve()
        self.assertEqual(req.current_tier_sequence, 1)
        self.assertFalse(req.line_ids.actual_approver_id)

    def test_duplicate_cannot_advance_next_tier(self):
        self.env.ref("id_approval.rule_new_sku_tier1").copy({"tier_sequence": 2, "name": "Second"})
        req, product = self._pending_sku()
        actor = req.with_user(self.user_mgr)
        actor.action_approve(expected_tier=1)
        before = self._snapshot(req, product)
        self.assertEqual(before[:2], ("pending", 2))
        for tier in (None, 1, True, "2"):
            with self.assertRaisesRegex(UserError, "Muat ulang"):
                actor.action_approve(expected_tier=tier)
            self.assertEqual(self._snapshot(req, product), before)
        actor.action_approve(expected_tier=2)
        self.assertTrue(product.sale_ok)
        self.assertEqual(req.line_ids.mapped("state"), ["approved", "approved"])

    def _check_inbox(self, req, actor, eligible):
        item = req.with_user(actor)
        self.assertEqual(item.is_current_user_approver, eligible)
        for value in (True, False):
            found = item.search([("id", "=", req.id), ("is_current_user_approver", "=", value)])
            self.assertEqual(bool(found), value == eligible)

    def _deny_decisions(self, req, product, actor):
        before = self._snapshot(req, product)
        for method in ("action_approve", "action_reject"):
            with self.assertRaises(AccessError):
                getattr(req.with_user(actor), method)()
            self.assertEqual(self._snapshot(req, product), before)

    def test_assigned_direct_group_and_company_scope(self):
        self.env.ref("id_approval.cat_new_sku").assigned_tiers_only = True
        req, product = self._pending_sku()
        self.assertEqual(req.line_ids.group_id, self.grp_mgr)
        self.assertIn(self.grp_mgr, self.user_dir.all_group_ids)
        self.assertNotIn(self.grp_mgr, self.user_dir.group_ids)
        self._check_inbox(req, self.user_dir, False)
        self._deny_decisions(req, product, self.user_dir)
        other = self.env["res.company"].create({"name": "Other approval company"})
        outsider = self.env["res.users"].with_context(no_reset_password=True).create({
            "name": "Other manager", "login": "other_company_mgr", "company_id": other.id,
            "company_ids": [fields.Command.set(other.ids)], "group_ids": [fields.Command.set(self.grp_mgr.ids)],
        })
        self.assertIn(self.grp_mgr, outsider.group_ids)
        self.assertFalse(req.with_user(outsider).search([("id", "=", req.id)]))
        self._deny_decisions(req, product, outsider)
        self._check_inbox(req, self.user_mgr, True)
        req.with_user(self.user_mgr).action_approve()
        self.assertEqual(req.line_ids.actual_approver_id, self.user_mgr)
        self.assertTrue(product.sale_ok)
        self._check_inbox(req, self.user_mgr, False)

    def test_registered_requester_cannot_decide(self):
        self.user_dir.group_ids = [fields.Command.link(self.grp_mgr.id)]
        for strict in (False, True):
            self.env.ref("id_approval.cat_new_sku").assigned_tiers_only = strict
            product = self.env["product.template"].create({"name": "Self review", "sale_ok": False})
            action = product.with_user(self.user_mgr).sudo().action_request_new_sku_approval(reason="Review")
            req = self.env["fmcg.approval.request"].browse(action["res_id"])
            self.assertEqual(req.requested_by, self.user_mgr)
            self.assertEqual(req.assigned_tiers_only, strict)
            self._check_inbox(req, self.user_mgr, False)
            self._deny_decisions(req, product, self.user_mgr)
            self._check_inbox(req, self.user_dir, True)
            req.with_user(self.user_dir).action_approve()
            self.assertEqual(req.line_ids.actual_approver_id, self.user_dir)

    def test_assigned_requester_manager(self):
        self.env.ref("id_approval.cat_new_sku").assigned_tiers_only = True
        self.env.ref("id_approval.rule_new_sku_tier1").write({"approver_type": "manager", "group_id": False})
        staff = self.env["hr.employee"]
        boss = staff.create({"name": "Direct manager", "user_id": self.user_spv.id})
        staff.create({"name": "Applicant", "user_id": self.user_mgr.id, "parent_id": boss.id})
        product = self.env["product.template"].create({"name": "Reporting line", "sale_ok": False})
        action = product.with_user(self.user_mgr).sudo().action_request_new_sku_approval(reason="Manager")
        req = self.env["fmcg.approval.request"].browse(action["res_id"])
        self.assertEqual(req.line_ids.user_id, self.user_spv)
        self._check_inbox(req, self.user_dir, False)
        self._deny_decisions(req, product, self.user_dir)
        self._check_inbox(req, self.user_spv, True)
        req.with_user(self.user_spv).action_approve()
        self.assertEqual(req.line_ids.actual_approver_id, self.user_spv)
        self.assertTrue(product.sale_ok)

    def test_missing_or_moved_target(self):
        req, product = self._pending_sku()
        messages = req.message_ids.ids
        product.company_id = self.env["res.company"].create({"name": "Moved SKU"})
        for error in ("Perusahaan dokumen", "Dokumen workflow tidak ditemukan"):
            for method in ("action_approve", "action_reject"):
                with self.assertRaisesRegex(UserError, error):
                    getattr(req.with_user(self.user_mgr), method)()
                self.env.invalidate_all()
                self.assertEqual((req.state, req.line_ids.state), ("pending", "pending"))
                self.assertFalse(req.line_ids.actual_approver_id)
                self.assertEqual(req.message_ids.ids, messages)
            if product.exists():
                self.assertFalse(product.sale_ok)
                product.unlink()


@tagged("post_install", "-at_install")
class TestApprovalHttp(HttpCase):
    def test_callback_rollback_rpc(self):
        from uuid import uuid4

        secret = uuid4().hex
        actor = self.env["res.users"].with_context(no_reset_password=True).create({
            "name": "RPC Manager", "login": "rpc_approval_manager", "password": secret,
            "group_ids": [fields.Command.set([self.env.ref("id_approval.group_fmcg_approval_manager").id])],
        })
        self.authenticate(actor.login, secret)
        req, product = TestApprovalEngine._pending_sku(self)

        def snapshot():
            return TestApprovalEngine._snapshot(self, req, product)

        def decide(method):
            response = self.url_open("/web/dataset/call_button", json={
                "jsonrpc": "2.0", "method": "call", "id": 1,
                "params": {"model": req._name, "method": method, "args": [[req.id]],
                           "kwargs": {"expected_tier": 1}},
            })
            response.raise_for_status()
            return response.json()

        native = type(product)._on_approval_status_change
        calls = []

        def interrupt(target, request, status):
            native(target, request, status)
            target.env.cr.flush()
            calls.append((target.fmcg_approval_state, request.line_ids.actual_approver_id.id))
            if len(calls) <= 2:
                raise UserError("RPC after native write")

        before = snapshot()
        with patch.object(type(product), "_on_approval_status_change", interrupt):
            for method in ("action_approve", "action_reject"):
                self.assertEqual(decide(method)["error"]["data"]["message"], "RPC after native write")
                self.assertEqual(snapshot(), before)
            self.assertNotIn("error", decide("action_approve"))
            after = snapshot()
            self.assertEqual(after[0], "approved")
            self.assertTrue(product.sale_ok)
            self.assertEqual(req.line_ids.actual_approver_id, actor)
            self.assertIn("error", decide("action_approve"))
            self.assertEqual(snapshot(), after)
        self.assertEqual(calls, [(state, actor.id) for state in ("active", "rejected", "active")])
