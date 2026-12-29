from base64 import b64encode

from odoo import fields
from odoo.exceptions import AccessError, UserError
from odoo.tests.common import TransactionCase


class TestPromoGovernance(TransactionCase):
    @classmethod
    def setUpClass(cls):
        super().setUpClass()
        cls.env = cls.env(context=dict(cls.env.context, tracking_disable=True))
        cls.principal_myr = cls.env.ref("id_base.principal_mayora")
        cls.program = cls.env["loyalty.program"].create({
            "name": "Promo Uji Coba Kopi Mayora",
            "program_type": "promotion",
            "trigger": "auto",
            "mou_number": "MOU/TEST/2026/001",
            "principal_id": cls.principal_myr.id,
            "budget_source": "principal",
        })
        cls.rule = cls.env["loyalty.rule"].create({
            "program_id": cls.program.id,
            "minimum_qty": 1,
            "reward_point_amount": 1,
        })
        cls.reward = cls.env["loyalty.reward"].create({
            "program_id": cls.program.id,
            "reward_type": "discount",
            "discount": 10.0,
            "discount_mode": "percent",
            "required_points": 1,
        })

    def test_01_approval_workflow(self):
        """Uji transisi state workflow approval promo FMCG."""
        self.assertEqual(self.program.governance_state, "draft")

        # Ajukan approval
        self.program.action_submit_approval()
        self.assertEqual(self.program.governance_state, "pending")

        # Setujui
        self.program.action_approve()
        self.assertEqual(self.program.governance_state, "approved")
        self.assertEqual(self.program.approver_id, self.env.user)
        self.assertTrue(self.program.approval_date)

        # Aktifkan
        self.program.action_activate()
        self.assertEqual(self.program.governance_state, "active")
        self.assertTrue(self.program.active)

    def test_02_sku_wizard_attachment(self):
        """Uji wizard seleksi SKU menempelkan produk ke loyalty.rule."""
        product = self.env["product.product"].create({
            "name": "Torabika Creamy Latte Test",
            "principal_id": self.principal_myr.id,
            "list_price": 15000.0,
            "sale_ok": True,
        })

        wizard = self.env["id.promo.sku.wizard"].create({
            "program_id": self.program.id,
            "principal_id": self.principal_myr.id,
        })
        wizard._onchange_filter_products()
        self.assertIn(product, wizard.product_ids)

        wizard.action_apply_skus_to_promo()
        self.assertIn(product, self.rule.product_ids)

    def test_03_claim_amount_calculation(self):
        """Uji kalkulasi nominal klaim ke prinsipal pada baris order."""
        partner = self.env["res.partner"].create({"name": "Outlet Mitra Test"})
        order = self.env["sale.order"].create({
            "partner_id": partner.id,
        })
        product = self.env["product.product"].create({
            "name": "Produk Diskon Test",
            "list_price": 100000.0,
        })
        line = self.env["sale.order.line"].create({
            "order_id": order.id,
            "product_id": product.id,
            "product_uom_qty": 1.0,
            "price_unit": 100000.0,
            "discount": 10.0,
            "promo_program_id": self.program.id,
        })

        # Diskon 10% dari 100.000 = 10.000
        self.assertAlmostEqual(line.promo_discount_amount, 10000.0, places=2)
        # 100% beban prinsipal = 10.000
        self.assertAlmostEqual(line.promo_claim_amount, 10000.0, places=2)

        # Ubah budget source menjadi joint sharing (50:50)
        self.program.budget_source = "joint"
        line._compute_promo_claim_amount()
        self.assertAlmostEqual(line.promo_claim_amount, 5000.0, places=2)


    def test_claim_submission_freezes_values_and_releases_rejected_allocation(self):
        self.program.company_id = self.env.company
        partner = self.env["res.partner"].create({"name": "Claim outlet"})
        product = self.env["product.product"].create({"name": "Claim product"})
        order = self.env["sale.order"].create({
            "partner_id": partner.id, "date_order": "2026-09-02 02:00:00",
        })
        self.program.currency_id = order.currency_id
        line = self.env["sale.order.line"].create({
            "order_id": order.id, "product_id": product.id, "price_unit": 10000,
            "discount": 10, "product_uom_qty": 1, "promo_program_id": self.program.id,
        })
        order.state = "sale"
        manager = self.env["res.users"].create({
            "name": "Promo claim manager", "login": "promo_claim_manager",
            "group_ids": [fields.Command.set(self.env.ref("sales_team.group_sale_manager").ids)],
        })
        model = self.env["id.promo.claim"].with_user(manager)
        values = {
            "program_id": self.program.id, "currency_id": order.currency_id.id,
            "date_from": "2026-09-02", "date_to": "2026-09-02",
            "submission_reference": "CLAIM-RECEIPT",
        }
        seller = self.env["res.users"].create({
            "name": "Promo salesperson", "login": "promo_claim_seller",
            "group_ids": [fields.Command.set(self.env.ref("sales_team.group_sale_salesman").ids)],
        })
        with self.assertRaises(AccessError):
            model.with_user(seller).create(values)
        first = model.create(values)
        restricted = first.with_user(seller)
        with self.assertRaises(AccessError):
            restricted.action_load_sales_lines()
        sales_lines = self.env["sale.order.line"].with_user(manager)
        first.write({"date_from": "2026-09-01", "date_to": "2026-09-01"})
        self.assertNotIn(line, sales_lines.search(first.source_line_domain))
        first.write({"date_from": "2026-09-02", "date_to": "2026-09-02"})
        first.action_load_sales_lines()
        self.assertEqual(first.source_line_ids, line)
        self.assertEqual(sales_lines.search(first.source_line_domain), line)
        with self.assertRaises(UserError):
            first.action_submit()
        first.supporting_document = b64encode(b"Fixture claim packet")
        with self.assertRaises(AccessError):
            restricted.action_submit()
        first.action_submit()
        with self.assertRaises(AccessError):
            restricted.action_approve()
        with self.assertRaises(AccessError):
            restricted.action_reject()
        self.assertEqual(first.state, "submitted")
        self.assertEqual(first.total_amount, 1000)
        self.assertEqual(first.agreement_reference, self.program.mou_number)
        second = model.create({**values, "source_line_ids": [fields.Command.set(line.ids)],
                               "supporting_document": first.supporting_document})
        self.assertNotIn(line, sales_lines.search(second.source_line_domain))
        with self.assertRaises(UserError):
            second.action_submit()
        first.action_reject()
        self.assertEqual(first.allocation_ids.source_line_id, line)
        self.assertIn(line, sales_lines.search(second.source_line_domain))
        second.action_submit()
        self.program.budget_source = "joint"
        self.assertEqual(second.total_amount, 1000)
        with self.assertRaises(AccessError):
            second.write({"state": "settled"})
        second.action_approve()
        second.write({"settlement_reference": "BANK-REF", "settlement_date": "2026-09-15"})
        with self.assertRaises(AccessError):
            second.with_user(seller).action_settle()
        self.assertEqual(second.state, "approved")
        second.action_settle()
        self.assertEqual(second.state, "settled")
        self.program.invalidate_recordset()
        self.assertEqual(self.program.confirmed_claim_count, 1)
        self.assertEqual(self.program.settled_claim_amount, 1000)

    def test_monitoring_counts_all_currencies_and_only_sums_program_currency(self):
        idr = self.env.ref("base.IDR")
        usd = self.env.ref("base.USD")
        idr.active = True
        usd.active = True
        self.program.write({"company_id": self.env.company.id, "currency_id": idr.id})
        partner = self.env["res.partner"].create({"name": "Multicurrency promo outlet"})
        product = self.env["product.product"].create({"name": "Multicurrency promo item"})
        manager = self.env["res.users"].create({
            "name": "Multicurrency claim manager", "login": "multicurrency_claim_manager",
            "group_ids": [fields.Command.set(self.env.ref("sales_team.group_sale_manager").ids)],
        })
        claim_model = self.env["id.promo.claim"].with_user(manager)
        detail_domain = self.program.action_view_claims()["domain"]
        details = self.env["sale.order.line"]
        expected_lines = details
        for currency, price, expected in ((usd, 200, (1, 0)), (idr, 10000, (2, 1000))):
            pricelist = self.env["product.pricelist"].create({
                "name": currency.name, "currency_id": currency.id,
            })
            order = self.env["sale.order"].create({
                "partner_id": partner.id, "pricelist_id": pricelist.id,
                "date_order": "2026-09-02 02:00:00",
            })
            line = details.create({
                "order_id": order.id, "product_id": product.id, "product_uom_qty": 1,
                "price_unit": price, "discount": 10, "promo_program_id": self.program.id,
            })
            self.assertEqual(line.currency_id, currency)
            self.assertEqual(details.search(detail_domain), expected_lines)
            order.state = "sale"
            expected_lines |= line
            claim = claim_model.create({
                "program_id": self.program.id, "currency_id": currency.id,
                "date_from": "2026-09-02", "date_to": "2026-09-02",
                "source_line_ids": [fields.Command.set(line.ids)],
                "submission_reference": currency.name,
                "supporting_document": b64encode(b"Claim packet"),
            })
            claim.action_submit()
            claim.action_approve()
            claim.write({"settlement_reference": currency.name, "settlement_date": "2026-09-15"})
            claim.action_settle()
            self.assertEqual(claim.total_amount, price * 0.1)

            self.program.invalidate_recordset()
            count, amount = expected
            self.assertEqual(details.search(detail_domain), expected_lines)
            self.assertEqual(self.program.order_line_count, count)
            self.assertEqual(self.program.confirmed_claim_count, count)
            self.assertEqual(self.program.monitored_discount_amount, amount)
            self.assertEqual(self.program.total_claimable_amount, amount)
            self.assertEqual(self.program.settled_claim_amount, amount)
