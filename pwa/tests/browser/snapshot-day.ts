import type { Snapshot } from "../../src/domain/contracts";

// Hanya untuk snapshot MockProvider baru, sebelum override data skenario.
// Geser seluruh tanggal relatif bersama scope, termasuk bila jam browser
// berada di hari lain dari proses Node. Jangan mengubah owner atau outlet.
export function alignMockDay(snapshot: Snapshot, date: string) {
    if (!snapshot.scope) throw new Error("Scope snapshot demo wajib ada");
    const delta = Date.parse(date) - Date.parse(snapshot.scope.business_date);
    if (!delta) return;
    const shift = (value: string | null) =>
        value === null
            ? null
            : new Date(Date.parse(value) + delta).toISOString().slice(0, 10);
    snapshot.scope.business_date = date;
    for (const task of snapshot.deliveries) task.business_date = date;
    for (const credit of Object.values(snapshot.outlet_credit ?? {}))
        credit.oldest_due = shift(credit.oldest_due);
    for (const ledger of Object.values(snapshot.outlet_receivables ?? {})) {
        ledger.oldest_due = shift(ledger.oldest_due);
        for (const invoice of ledger.invoices) {
            invoice.invoice_date = shift(invoice.invoice_date);
            invoice.due_date = shift(invoice.due_date);
        }
    }
}
