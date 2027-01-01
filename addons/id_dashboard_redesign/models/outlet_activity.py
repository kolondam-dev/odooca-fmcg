"""D2 counts confirmed SO outlets by WITA period, independently of delivery and posting."""
from datetime import timedelta

from odoo import _, api, fields, models
from odoo.exceptions import UserError
from odoo.addons.id_dashboard_sales.models.sales_productivity import (
    CONFIRMED_STATES, DEFAULT_PERIOD_MIN, MAX_ORDERS, _to_utc,
)


class OutletDashboard(models.AbstractModel):
    _inherit = "id.dashboard.redesign"

    @api.model
    def _active_outlets(self, start, end):
        groups = self.env["sale.order"]._read_group([
            ("company_id", "=", self.env.company.id), ("state", "in", CONFIRMED_STATES),
            ("date_order", ">=", _to_utc(start)), ("date_order", "<", _to_utc(end)),
        ], ["company_id", "partner_id"], ["__count"], limit=MAX_ORDERS + 1)
        if sum(count for company, partner, count in groups) > MAX_ORDERS:
            raise UserError(_("Too many orders for one query; narrow the period or filters."))
        return {(company.id, partner.id) for company, partner, count in groups}

    @api.model
    def get_outlet_activity(self, mode="month", anchor=None):
        service = self.env["id.sales.productivity"]
        service._check_access()
        if len(self.env.companies) != 1:
            raise UserError(_("Select one company for outlet distribution."))
        if anchor is None:
            anchor = service._param("period_min", DEFAULT_PERIOD_MIN)
        start, end = service._period(mode, anchor)
        prior, _end = service._period(mode, (start - timedelta(days=1)).isoformat())
        period = {"start": start.isoformat(), "end": (end - timedelta(days=1)).isoformat()}
        activity = service._outlet_activity(self._active_outlets(start, end), self._active_outlets(prior, start))
        distribution = self.env["id.sales.assortment.scope"]._distribution(period, False, include_buyers=True)
        if distribution["available"] and not distribution["rows"]:
            distribution = {"available": False, "reason": "no_published_scope", "rows": []}
        return {
            "period": period, "previous_start": prior.isoformat(),
            "company": self.env.company.display_name, "activity": activity,
            "distribution": distribution, "read_at": str(fields.Datetime.now()),
            "manager": self.env.user.has_group("sales_team.group_sale_manager"),
        }
