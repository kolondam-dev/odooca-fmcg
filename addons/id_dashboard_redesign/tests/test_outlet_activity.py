from datetime import date, datetime

from odoo import Command
from odoo.exceptions import AccessError, UserError
from odoo.tests import TransactionCase, tagged
from odoo.tests.common import new_test_user


@tagged("post_install", "-at_install")
class TestOutletActivity(TransactionCase):
    @classmethod
    def setUpClass(cls):
        super().setUpClass()
        cls.env.ref("base.IDR").active = True
        cls.env.company.currency_id = cls.env.ref("base.IDR")
        cls.manager = new_test_user(cls.env, login="d2_manager", groups="sales_team.group_sale_manager")
        cls.bridge = cls.env["id.dashboard.redesign"].with_user(cls.manager)
        cls.a, cls.b, cls.c = cls.env["res.partner"].create([{"name": "D2 Outlet " + key} for key in "ABC"])
        cls.focus, cls.other = cls.env["product.product"].create([
            {"name": "D2 " + key, "type": "consu"} for key in ("Focus", "Other")])
        cls.pricelist = cls.env["product.pricelist"].create({
            "name": "D2", "currency_id": cls.env.company.currency_id.id})

    def order(self, outlet, product, when, quantities=(1,)):
        order = self.env["sale.order"].create({
            "partner_id": outlet.id, "user_id": self.manager.id, "pricelist_id": self.pricelist.id,
            "order_line": [Command.create({"product_id": product.id, "price_unit": 1000,
                "product_uom_qty": qty, "tax_ids": [Command.clear()]}) for qty in quantities]})
        order.action_confirm()
        order.date_order = datetime.fromisoformat(when)
        return order

    def scope(self, day="2026-08-02"):
        return self.env["id.sales.assortment.scope"].create({
            "name": "D2 published", "date_from": day, "date_to": day,
            "source": "D2 fixture", "outlet_ids": [Command.set((self.a | self.b).ids)],
            "product_ids": [Command.set(self.focus.ids)]})

    def read_day(self):
        return self.bridge.get_outlet_activity("day", "2026-08-02")

    def test_transition_wita_and_turnover(self):
        self.order(self.a, self.other, "2026-08-01 15:59:59")
        self.order(self.c, self.other, "2026-08-01 15:59:59")
        sale = self.order(self.a, self.focus, "2026-08-01 16:00:00", (0.5, 0.5))
        second = self.order(self.b, self.other, "2026-08-02 15:59:59", (3,))
        self.assertEqual((sale.amount_untaxed, second.amount_untaxed), (1000, 3000))
        self.order(self.c, self.focus, "2026-08-02 16:00:00")
        draft = sale.copy({"partner_id": self.c.id, "date_order": datetime(2026, 8, 2, 2)})
        self.assertEqual(draft.state, "draft")
        self.scope().action_publish()
        data = self.read_day()
        self.assertEqual(data["activity"], {"current": 2, "previous": 2, "retained": 1,
            "entered": 1, "exited": 1, "retention": 0.5})
        for day, outlets in [(1, (self.a, self.c)), (2, (self.a, self.b))]:
            self.assertEqual(self.bridge._active_outlets(date(2026, 8, day), date(2026, 8, day + 1)),
                             {(self.env.company.id, p.id) for p in outlets})
        row, = data["distribution"]["rows"]
        self.assertEqual((row["selling"], row["eligible"], row["numeric"], row["weighted"]), (1, 2, 50, 25))
        self.assertEqual(row["buyer_ids"], self.a.ids)
        self.assertFalse(sale.invoice_ids)
        self.assertFalse(sale.picking_ids.filtered(lambda p: p.state == "done"))
        with self.assertRaises(UserError):
            self.bridge.get_outlet_activity("day", [("partner_id", "=", self.b.id)])

    def test_delivery_and_invoice_do_not_change_distribution(self):
        sale = self.order(self.a, self.focus, "2026-08-02 01:00:00")
        self.order(self.b, self.other, "2026-08-02 02:00:00", (3,))
        self.scope().action_publish()
        before = self.read_day()
        self.assertEqual(before["distribution"]["rows"][0]["weighted"], 25)
        picking, = sale.picking_ids
        picking.action_assign()
        picking.move_ids.quantity = 1
        picking.button_validate()
        self.assertEqual(picking.state, "done")
        self.assertEqual(self.read_day()["distribution"], before["distribution"])
        income, ar = self.env["account.account"].create([
            {"name": "D2 " + code, "code": code, "account_type": kind, "reconcile": kind == "asset_receivable",
             "company_ids": [Command.set(self.env.company.ids)]}
            for code, kind in (("D29901", "income"), ("D29902", "asset_receivable"))])
        self.a.property_account_receivable_id = ar
        journal = self.env["account.journal"].create({"name": "D2 invoices", "code": "D2R", "type": "sale"})
        invoice = self.env["account.move"].create({
            "move_type": "out_invoice", "partner_id": self.a.id, "invoice_date": "2026-08-02",
            "journal_id": journal.id, "invoice_line_ids": [Command.create({
                "product_id": self.focus.id, "quantity": 1, "price_unit": 300, "account_id": income.id,
                "tax_ids": [Command.clear()], "sale_line_ids": [Command.set(sale.order_line.ids)]})]})
        invoice.action_post()
        self.assertEqual((invoice.state, invoice.amount_total), ("posted", 300))
        self.assertIn(invoice, sale.invoice_ids)
        after = self.read_day()
        self.assertEqual(after["distribution"], before["distribution"])
        self.assertEqual(after["activity"], before["activity"])

    def test_unpublished_and_zero_weight(self):
        scope = self.scope()
        self.assertFalse(self.read_day()["distribution"]["available"])
        self.assertIsNone(self.read_day()["activity"]["retention"])
        scope.action_publish()
        row, = self.read_day()["distribution"]["rows"]
        self.assertEqual(row["numeric"], 0)
        self.assertIsNone(row["weighted"])
        self.order(self.a, self.other, "2026-08-02 01:00:00")
        row, = self.read_day()["distribution"]["rows"]
        self.assertEqual((row["numeric"], row["weighted"], row["buyer_ids"]), (0, 0, []))
        self.assertFalse(self.bridge.get_outlet_activity("month", "2026-08-02")["distribution"]["available"])

    def test_access_and_company(self):
        self.order(self.a, self.focus, "2026-08-02 01:00:00")
        self.scope().action_publish()
        user = new_test_user(self.env, login="d2_internal", groups="base.group_user")
        with self.assertRaises(AccessError):
            self.bridge.with_user(user).get_outlet_activity("day", "2026-08-02")
        own = new_test_user(self.env, login="d2_own", groups="sales_team.group_sale_salesman")
        data = self.bridge.with_user(own).get_outlet_activity("day", "2026-08-02")
        self.assertEqual(data["activity"]["current"], 0)
        self.assertFalse(data["distribution"]["available"])
        other = self.env["res.company"].create({"name": "D2 other"})
        self.manager.company_ids = [Command.link(other.id)]
        scoped = self.bridge.with_context(allowed_company_ids=other.ids)
        self.assertEqual(scoped.get_outlet_activity("day", "2026-08-02")["activity"]["current"], 0)
        self.assertFalse(scoped.get_outlet_activity("day", "2026-08-02")["distribution"]["available"])
        with self.assertRaises(UserError):
            self.bridge.with_context(allowed_company_ids=(self.env.company | other).ids).get_outlet_activity()
