package ai.wukong.plugin.contract.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Pricing descriptor. The contract (§2.1) fixes only {@code model}; the rest of the shape was
 * underspecified ("...") and is fixed here for v1. The CRM only needs {@code model} for display
 * today, so the remaining fields are nullable.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Pricing {

    /** {@code free | one_time | subscription}. REQUIRED. */
    private String model;

    /** Price in minor units (e.g. cents). Null for free. */
    private Long amountCents;

    /** ISO-4217 currency code (e.g. "USD"). Null for free. */
    private String currency;

    /** Billing period for subscriptions: {@code month | year}. Null otherwise. */
    private String period;

    /** Free-trial length in days for subscriptions, or null. */
    private Integer trialDays;

    public static Pricing free() {
        return new Pricing("free", null, null, null, null);
    }
}
