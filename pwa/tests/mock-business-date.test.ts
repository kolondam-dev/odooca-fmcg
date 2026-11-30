import { afterEach, expect, it, vi } from "vitest";
import { MockProvider } from "../src/data/mock";
import { SnapshotSchema } from "../src/domain/contracts";
import { fieldBusinessDate } from "../src/domain/morning";

afterEach(() => vi.useRealTimers());

it("keeps Node fixture invoices and delivery manifest on the browser's shifted WITA day", async () => {
    // Sunday in WITA: the browser fixture represents Thursday, three days
    // earlier. Its Node-side provider must use that SAME business date.
    vi.useFakeTimers();
    vi.setSystemTime(new Date("2026-11-29T02:00:00Z"));
    expect(fieldBusinessDate()).toBe("2026-11-29");
    const browserDate = "2026-11-26";
    const provider = new MockProvider("sales", true, undefined, browserDate);
    const identity = await provider.bootstrap();
    const snapshot = await provider.snapshot();
    expect(identity.businessDate).toBe(browserDate);
    expect(snapshot.scope?.business_date).toBe(browserDate);
    expect(
        snapshot.deliveries.every((line) => line.business_date === browserDate),
    ).toBe(true);
    expect(SnapshotSchema.safeParse(snapshot).success).toBe(true);
    const receivables = snapshot.outlet_receivables?.["demo-outlet-3"];
    expect(receivables?.oldest_due).toBe("2026-10-23");
    expect(receivables?.invoices.map((line) => line.due_date)).toEqual([
        "2026-10-23",
        "2026-11-08",
        "2026-12-01",
        "2026-12-16",
    ]);

    // Control: without the injected browser date the same Node mock generates
    // Sunday invoices/manifest, the old 31-day label and an invalid scope.
    const unaligned = await new MockProvider("sales", true).snapshot();
    expect(unaligned.deliveries[0].business_date).toBe("2026-11-29");
    expect(
        SnapshotSchema.safeParse({
            ...unaligned,
            scope: { ...unaligned.scope, business_date: browserDate },
        }).success,
    ).toBe(false);
    expect(unaligned.outlet_receivables?.["demo-outlet-3"]?.oldest_due).toBe(
        "2026-10-26",
    );
});
