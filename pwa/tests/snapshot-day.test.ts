import { expect, it, vi } from "vitest";
import { MockProvider } from "../src/data/mock";
import { SnapshotSchema } from "../src/domain/contracts";
import { alignMockDay } from "./browser/snapshot-day";

it.each([
    ["2026-11-29", "2026-11-26", "2026-10-23", "2026-12-01"],
    ["2026-11-30", "2026-11-30", "2026-10-27", "2026-12-05"],
])(
    "snapshot Node %s mengikuti hari browser %s",
    async (nodeDay, date, overdue, upcoming) => {
        vi.useFakeTimers({ now: new Date(nodeDay + "T02:00:00Z") });
        try {
            const snapshot = await new MockProvider("sales", true).snapshot();
            expect(snapshot.deliveries.length).toBeGreaterThan(0);
            expect(snapshot.scope?.business_date).toBe(nodeDay);
            const mismatched = {
                ...snapshot,
                scope: { ...snapshot.scope, business_date: date },
            };
            expect(SnapshotSchema.safeParse(mismatched).success).toBe(
                nodeDay === date,
            );
            alignMockDay(snapshot, date);
            expect(SnapshotSchema.parse(snapshot).scope?.business_date).toBe(
                date,
            );
            const ledger = snapshot.outlet_receivables?.["demo-outlet-3"];
            expect(ledger?.oldest_due).toBe(overdue);
            expect(ledger?.invoices[0].due_date).toBe(overdue);
            expect(ledger?.invoices[2].due_date).toBe(upcoming);
        } finally {
            vi.useRealTimers();
        }
    },
);
