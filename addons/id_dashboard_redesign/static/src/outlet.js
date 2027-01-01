/** @odoo-module **/
import { Component, onWillStart, useState } from "@odoo/owl";
import { registry } from "@web/core/registry";
import { _t } from "@web/core/l10n/translation";
import { useService } from "@web/core/utils/hooks";
import { D2 } from "@id_dashboard_ui/pages/dashboard";

export class OutletActivity extends Component {
    static template = "id_dashboard_redesign.OutletActivity";
    static components = { D2 };
    static props = ["*"];

    setup() {
        this.orm = useService("orm");
        this.action = useService("action");
        this.state = useState({ mode: "month", anchor: "", data: null, error: "", loading: false });
        onWillStart(() => this.load());
    }

    async load() {
        if (this.state.loading) return;
        this.state.loading = true;
        this.state.error = "";
        this.state.data = null;
        try {
            const data = await this.orm.call("id.dashboard.redesign", "get_outlet_activity",
                [this.state.mode, this.state.anchor || null]);
            this.state.anchor ||= data.period.start;
            this.state.data = data;
        } catch (error) {
            this.state.error = error.data?.message || error.message;
        } finally {
            this.state.loading = false;
        }
    }

    openBuyers(row) {
        return this.action.doAction({
            type: "ir.actions.act_window",
            name: row.scope + " · " + row.sku,
            res_model: "res.partner",
            views: [[false, "list"], [false, "form"]],
            context: { active_test: false, create: false, edit: false, delete: false },
            domain: [["id", "in", row.buyer_ids]],
            target: "new",
        });
    }

    get header() {
        const d = this.state.data;
        if (!d) return {};
        return {
            sub: d.company + " · " + d.period.start + " – " + d.period.end + " WITA",
            sync: d.read_at + " UTC",
            role: d.manager ? _t("Sales manager") : _t("Sales"),
        };
    }

    percent(value) {
        return value == null ? "—" : value.toLocaleString(undefined, { maximumFractionDigits: 2 }) + "%";
    }

    get metrics() {
        const a = this.state.data.activity;
        return [
            [_t("Active outlets"), a.current], [_t("Previous period"), a.previous],
            [_t("Retained"), a.retained], [_t("Entered"), a.entered], [_t("Exited"), a.exited],
            [_t("Retention"), this.percent(a.retention == null ? null : a.retention * 100)],
        ];
    }
}
registry.category("actions").add("id_dashboard_redesign.d2", OutletActivity);
