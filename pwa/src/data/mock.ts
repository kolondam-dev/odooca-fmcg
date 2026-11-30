import {
    ApiError,
    type Command,
    type FieldProvider,
    type Identity,
    type Receipt,
    type Scenario,
    type Snapshot,
} from "../domain/contracts";
import { orderHasDiscountRequest } from "../domain/order-pricing";
import { ExpenseRealizationSchema } from "../domain/settlement-contracts";
import { FieldStore } from "../storage/store";
import { isDemoMode } from "../domain/running-mode";
import { fieldBusinessDate } from "../domain/morning";

/** Tanggal bisnis WITA bergeser n hari (data demo relatif agar tidak basi). */
function dayOffset(n: number, businessDate: string) {
    const [y, m, d] = businessDate.split("-").map(Number);
    return new Date(Date.UTC(y, m - 1, d + n)).toISOString().slice(0, 10);
}
const actors: Record<string, Omit<Identity, "businessDate">> = {
    sales: {
        id: "DEMO-ANDRE",
        companyId: "demo-mdu",
        name: "Andre",
        title: "Sales • Manado Barat",
        roles: ["sales", "hris"],
    },
    delivery: {
        id: "DEMO-NOVRY",
        companyId: "demo-mdu",
        name: "Novry",
        title: "Driver • Trip Maumbi",
        roles: ["delivery", "hris"],
        capabilities: ["collection.capture"],
    },
    canvass: {
        id: "DEMO-STEVEN",
        companyId: "demo-mdu",
        name: "Steven",
        title: "Canvasser • Manado",
        roles: ["sales", "delivery", "hris"],
        capabilities: ["collection.capture"],
    },
};
export class MockProvider implements FieldProvider {
    readonly mode = "demo" as const;
    scenario: Scenario = "normal";
    private store = new FieldStore();
    constructor(
        private actor: string,
        private _relaxedLocation?: boolean,
        private authenticated?: Pick<
            FieldProvider,
            "bootstrap" | "snapshot"
        > & {
            submit?: FieldProvider["submit"];
            submitWithEvidence?: FieldProvider["submitWithEvidence"];
        },
        private fixtureBusinessDate?: string,
    ) {}
    get relaxedLocation(): boolean {
        return this._relaxedLocation !== undefined
            ? this._relaxedLocation
            : isDemoMode();
    }
    async bootstrap() {
        if (this.authenticated) return this.authenticated.bootstrap();
        return {
            ...(actors[this.actor] ?? actors.sales),
            businessDate: this.fixtureBusinessDate ?? fieldBusinessDate(),
        };
    }
    async snapshot(): Promise<Snapshot> {
        if (this.authenticated) {
            const snapshot = await this.authenticated.snapshot();
            // Preserve the existing remote-demo allowance only in the local
            // workflow. The HTTP payload and official evidence gates stay strict.
            return {
                ...snapshot,
                deliveries: snapshot.deliveries.map((delivery) => ({
                    ...delivery,
                    site: this.relaxedLocation
                        ? {
                              ...delivery.site,
                              demo_unrestricted: true as const,
                          }
                        : delivery.site,
                })),
                outlets: this.relaxedLocation
                    ? snapshot.outlets.map((outlet) => ({
                          ...outlet,
                          demo_unrestricted: true as const,
                      }))
                    : snapshot.outlets,
            };
        }
        const identity = await this.bootstrap();
        const dueDate = (days: number) =>
            dayOffset(days, identity.businessDate);
        return {
            catalog_version: 2,
            scope: {
                company_id: identity.companyId,
                user_id: identity.id,
                business_date: identity.businessDate,
                warehouse_id: "SIM-WH-MAUMBI",
            },
            version: "demo-snapshot-1",
            updatedAt: new Date().toISOString(),
            outlets: [
                {
                    id: "demo-outlet-1",
                    name: "Toko Sinar Pagi",
                    channel: "General Trade",
                    address: "Jl. Sam Ratulangi, Sario",
                    distance: "1,2 km",
                    time: "08.30",
                    latitude: 1.465,
                    longitude: 124.833,
                    radius: 15,
                    ...(this.relaxedLocation
                        ? { demo_unrestricted: true as const }
                        : {}),
                },
                {
                    id: "demo-outlet-2",
                    name: "Toko Berkat Bahu",
                    channel: "General Trade",
                    address: "Jl. Wolter Monginsidi, Bahu",
                    distance: "2,8 km",
                    time: "09.15",
                    latitude: 1.447,
                    longitude: 124.825,
                    radius: 15,
                    ...(this.relaxedLocation
                        ? { demo_unrestricted: true as const }
                        : {}),
                },
                {
                    id: "demo-outlet-3",
                    name: "Minimarket Pelangi",
                    channel: "Retail",
                    address: "Jl. Bethesda, Ranotana",
                    distance: "3,4 km",
                    time: "10.00",
                    latitude: 1.456,
                    longitude: 124.84,
                    radius: 10,
                    commercial: {
                        max_order: null,
                        previous_visit_total: null,
                        top_sku: null,
                        payment_terms: "Tunai (wajib lunas)",
                        credit_limit: null,
                        contact: null,
                        credit_mode: "strict" as const,
                    },
                    ...(this.relaxedLocation
                        ? { demo_unrestricted: true as const }
                        : {}),
                },
            ],
            products: [
                {
                    id: "demo-product-1",
                    name: "Biskuit Kelapa 300 g",
                    brand: "MAYORA • BISKUIT",
                    principal: "mayora",
                    unit: "Karton 144 pcs · Renceng 12 pcs",
                    price: 187200,
                    stock: 48,
                    sku_code: "SIM-SKU-1",
                    price_basis: "carton",
                    stock_basis: "carton",
                    packaging: { carton: 144, pack: 12, pcs: 1 },
                    carton_label: "Karton",
                    pack_label: "Renceng",
                    unit_label: "Pcs",
                },
                {
                    id: "demo-product-2",
                    name: "Wafer Cokelat 24 g",
                    brand: "MAYORA • WAFER",
                    principal: "mayora",
                    unit: "Karton 144 pcs · Pack 12 pcs",
                    price: 158400,
                    stock: 32,
                    sku_code: "SIM-SKU-2",
                    price_basis: "carton",
                    stock_basis: "carton",
                    packaging: { carton: 144, pack: 12, pcs: 1 },
                    carton_label: "Karton",
                    pack_label: "Pack",
                    unit_label: "Pcs",
                },
                {
                    id: "demo-product-3",
                    name: "Kopi Bubuk 165 g",
                    brand: "SANTOS • KOPI",
                    principal: "santos",
                    unit: "Karton 144 pcs · Renceng 12 pcs",
                    price: 273600,
                    stock: 21,
                    sku_code: "SIM-SKU-3",
                    price_basis: "carton",
                    stock_basis: "carton",
                    packaging: { carton: 144, pack: 12, pcs: 1 },
                    carton_label: "Karton",
                    pack_label: "Renceng",
                    unit_label: "Pcs",
                },
                {
                    id: "demo-product-4",
                    sku_code: "SIM-SKU-4",
                    name: "Biskuit Mini 24 pcs",
                    brand: "MAYORA • BISKUIT",
                    principal: "mayora",
                    unit: "Box 24 pcs · Pack 6 pcs",
                    price_basis: "carton",
                    stock_basis: "carton",
                    packaging: { carton: 24, pack: 6, pcs: 1 },
                    carton_label: "Box",
                    pack_label: "Pack",
                    unit_label: "Pcs",
                    price: 24000,
                    stock: 40,
                },
            ],
            features: {
                order_pricing_v2: true,
                field_expense_v2: true,
                cash_deposit_v1: true,
                collection_v2: true,
                outlet_expense_v1: true,
            },
            extra_call_outlets: [
                {
                    id: "demo-extra-1",
                    name: "Grosir Istiqlal Sentosa",
                    address: "Jl. Sam Ratulangi / Calaca No. 10",
                },
                {
                    id: "demo-extra-2",
                    name: "Grosir Calaca Baru",
                    address: "Jl. Sam Ratulangi / Calaca No. 12",
                },
                {
                    id: "demo-extra-3",
                    name: "Warung Bahu Mall",
                    address: "Jl. Piere Tendean No. 4",
                },
            ],
            order_history: [
                {
                    outlet_id: "demo-outlet-1",
                    product_ids: ["demo-product-1", "demo-product-2"],
                },
            ],
            outlet_credit: {
                "demo-outlet-3": {
                    overdue_count: 2,
                    overdue_total: 1250000,
                    oldest_due: dueDate(-34),
                },
            },
            outlet_receivables: {
                "demo-outlet-3": {
                    outstanding_total: 1750000,
                    open_count: 4,
                    overdue_count: 2,
                    overdue_total: 1250000,
                    oldest_due: dueDate(-34),
                    truncated: false,
                    collect_today: {
                        window_days: 7,
                        count: 3,
                        total: 1550000,
                        overdue_count: 2,
                    },
                    invoices: [
                        {
                            reference: "INV/2026/0412",
                            partner: "Minimarket Pelangi",
                            invoice_date: dueDate(-64),
                            due_date: dueDate(-34),
                            total: 750000,
                            balance: 750000,
                            overdue: true,
                        },
                        {
                            reference: "INV/2026/0455",
                            partner: "Minimarket Pelangi",
                            invoice_date: dueDate(-48),
                            due_date: dueDate(-18),
                            total: 500000,
                            balance: 500000,
                            overdue: true,
                        },
                        {
                            reference: "INV/2026/0501",
                            partner: "Minimarket Pelangi",
                            invoice_date: dueDate(-25),
                            due_date: dueDate(5),
                            total: 300000,
                            balance: 300000,
                            overdue: false,
                        },
                        {
                            reference: "INV/2026/0533",
                            partner: "Minimarket Pelangi",
                            invoice_date: dueDate(-10),
                            due_date: dueDate(20),
                            total: 200000,
                            balance: 200000,
                            overdue: false,
                        },
                    ],
                },
            },
            approval_tiers: {
                discount: {
                    scope: "outlet_month" as const,
                    default: {
                        free_zone_max: 2,
                        tiers: [
                            { min_discount: 0.01, approver: "Supervisor" },
                            { min_discount: 3, approver: "Branch Manager" },
                            { min_discount: 7, approver: "Direksi" },
                        ],
                    },
                    principals: {},
                    usage: [],
                },
            },
            discount_programs: [
                {
                    id: "demo-promo-biskuit",
                    name: "Gebyar Promo Biskuit Q4 (simulasi)",
                    scope: "line" as const,
                    principal: "mayora",
                    product_ids: ["demo-product-1"],
                    max_percent: 10,
                    budget_remaining: 12500000,
                },
                {
                    id: "demo-promo-footer",
                    name: "Potongan Footer Q4 (simulasi)",
                    scope: "footer" as const,
                    principal: "mayora",
                    max_amount: 100000,
                    budget_remaining: 1000000,
                },
            ],
            deliveries: [
                {
                    workflow_version: 2 as const,
                    id: "DEMO-DO-001",
                    outlet_id: "demo-outlet-1",
                    outlet: "Toko Sinar Pagi",
                    address: "Sario, Manado",
                    trip: "TRIP-01",
                    vehicle: "DB 8471 MD",
                    owner: `${identity.companyId}:${identity.id}`,
                    business_date: identity.businessDate,
                    version: "SIM-MANIFEST-1",
                    site: {
                        latitude: 1.465,
                        longitude: 124.833,
                        radius: 15,
                        ...(this.relaxedLocation
                            ? { demo_unrestricted: true as const }
                            : {}),
                    },
                    lines: [
                        {
                            id: "DEMO-DO-001-1",
                            name: "Biskuit Kelapa 300 g (contoh)",
                            quantity: 1440,
                            unit: "pcs",
                        },
                        {
                            id: "DEMO-DO-001-2",
                            name: "Wafer Cokelat (contoh)",
                            quantity: 144,
                            unit: "pcs",
                        },
                        {
                            id: "DEMO-DO-001-3",
                            name: "Kopi Bubuk (contoh)",
                            quantity: 144,
                            unit: "pcs",
                        },
                    ],
                },
                {
                    workflow_version: 2 as const,
                    id: "DEMO-DO-002",
                    outlet_id: "demo-outlet-2",
                    outlet: "Toko Berkat Bahu",
                    address: "Bahu, Manado",
                    trip: "TRIP-01",
                    vehicle: "DB 8471 MD",
                    owner: `${identity.companyId}:${identity.id}`,
                    business_date: identity.businessDate,
                    version: "SIM-MANIFEST-1",
                    site: {
                        latitude: 1.447,
                        longitude: 124.825,
                        radius: 15,
                        ...(this.relaxedLocation
                            ? { demo_unrestricted: true as const }
                            : {}),
                    },
                    lines: [
                        {
                            id: "DEMO-DO-002-1",
                            name: "Biskuit Kelapa 300 g (contoh)",
                            quantity: 864,
                            unit: "pcs",
                        },
                        {
                            id: "DEMO-DO-002-2",
                            name: "Wafer Cokelat (contoh)",
                            quantity: 144,
                            unit: "pcs",
                        },
                        {
                            id: "DEMO-DO-002-3",
                            name: "Kopi Bubuk (contoh)",
                            quantity: 144,
                            unit: "pcs",
                        },
                    ],
                },
            ],
        };
    }
    async deliveryTasks() {
        const owner = await this.bootstrap();
        const snapshot = await this.snapshot();
        return snapshot.deliveries.map((delivery) => {
            const outlet = snapshot.outlets.find(
                (candidate) => candidate.id === delivery.outlet_id,
            );
            if (!outlet)
                throw new ApiError(
                    409,
                    "Outlet manifest tidak tersedia dalam penugasan.",
                );
            if (
                delivery.owner !== `${owner.companyId}:${owner.id}` ||
                delivery.business_date !== owner.businessDate ||
                delivery.outlet !== outlet.name
            )
                throw new ApiError(
                    409,
                    "Manifest delivery tidak cocok dengan sesi atau outlet.",
                );
            return delivery;
        });
    }
    async collectionTasks() {
        // Dua faktur contoh per toko agar layar multi-faktur dapat diuji (saldo contoh, bukan piutang Odoo).
        return (await this.deliveryTasks()).flatMap((delivery, i) =>
            [
                ["", "1000000"],
                ["B", "750000"],
            ].map(([suffix, due]) => ({
                delivery,
                receivable_reference: `SIM-TAGIHAN-${i + 1}${suffix}`,
                amount_due: due,
                currency: "IDR" as const,
                version: "SIM-COLLECTION-1",
                issued_at: new Date().toISOString(),
                capture_allowed: true as const,
            })),
        );
    }
    async expensePolicy() {
        // Fixture only, never a company approval limit.
        return { version: "SIM-EXPENSE-POLICY-1", supervisor_limit: "250000" };
    }
    async submitWithEvidence(
        command: Command,
        store: FieldStore,
        owner: string,
    ): Promise<Receipt> {
        if (this.authenticated) {
            // The QA-only HTTP simulator serves SIM-MANIFEST-1 with non-numeric
            // outlet IDs; it has no Odoo evidence API. Never permit this path
            // for a native manifest or in a runtime build without QA tools.
            if (
                __QA_TOOLS__ &&
                command.type === "delivery.pod.submit" &&
                command.payload.source.version === "SIM-MANIFEST-1"
            )
                return this.submit(command);
            if (!this.authenticated.submitWithEvidence)
                throw new ApiError(409, "Unggah bukti resmi belum tersedia.");
            return this.authenticated.submitWithEvidence(command, store, owner);
        }
        return this.submit(command);
    }
    async submit(command: Command): Promise<Receipt> {
        if (!navigator.onLine)
            throw new ApiError(0, "Perangkat offline. Data tetap tersimpan.");
        if (this.scenario === "timeout")
            throw new ApiError(503, "Simulasi gangguan jaringan.");
        if (this.scenario === "expired")
            throw new ApiError(401, "Simulasi sesi habis. Antrean dikunci.");

        if (
            this.authenticated &&
            typeof this.authenticated.submit === "function" &&
            [
                "sales.order.submit",
                "delivery.pod.submit",
                "delivery.trip.close",
            ].includes(command.type)
        ) {
            // Authenticated reads carry native Odoo DO identities, so their
            // sales and delivery writes must use the same official API.
            return await this.authenticated.submit(command);
        }

        const owner = (await this.bootstrap()).id;
        const key = `${owner}:${command.type}:${command.client_uuid}`;
        const payload = JSON.stringify(command);
        const existing = await this.store.receipt(key);
        if (existing) {
            if (existing.payload !== payload)
                throw new ApiError(409, "UUID sama dengan payload berbeda.");
            return existing.receipt;
        }
        if (
            command.type === "field_expense.realization.submit" &&
            !ExpenseRealizationSchema.safeParse(command.payload).success
        )
            throw new ApiError(
                422,
                "Data realisasi tidak sesuai kontrak simulator.",
            );
        const discounted =
            (command.type === "sales.order.submit" ||
                command.type === "sales.order.revise") &&
            orderHasDiscountRequest(command.payload);
        const policyApproval = [
            "sales.order.revise",
            "delivery.pod.submit",
            "collection.receipt.submit",
            "delivery.cash_deposit.submit",
            "collection.settlement.submit",
            "field_expense.request",
            "field_expense.realization.submit",
            "sales.extra_call.request",
            "hris.leave.request",
        ].includes(command.type);
        const status =
            this.scenario === "rejected"
                ? "rejected"
                : this.scenario === "approval" || policyApproval || discounted
                  ? "needs_approval"
                  : "accepted";
        const receipt: Receipt = {
            client_uuid: command.client_uuid,
            status,
            message:
                status === "rejected"
                    ? "Simulasi: perlu koreksi. Buat pengajuan baru."
                    : status === "needs_approval"
                      ? "Simulasi: menunggu review supervisor; belum disetujui."
                      : discounted
                        ? "SIMULASI: diskon diminta disetujui seluruhnya; total sesuai pengajuan. Bukan approval Odoo."
                        : "Diterima simulator. Belum menjadi dokumen Odoo.",
            reference: `DEMO-${command.client_uuid.slice(0, 8).toUpperCase()}`,
        };
        await this.store.saveReceipt(key, receipt, payload);
        return receipt;
    }
}
