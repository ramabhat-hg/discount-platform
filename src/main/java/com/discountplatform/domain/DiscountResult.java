package com.discountplatform.domain;

import java.util.List;

/**
 * The complete output of the discount engine for a single cart evaluation.
 *
 * @param originalPrice      Cart subtotal before any discounts.
 * @param finalPrice         Amount the customer actually pays.
 * @param appliedDiscounts   Discounts that were applied, in application order.
 * @param skippedDiscounts   Discounts that were evaluated but skipped, with reasons.
 * @param reasoning          Formatted plain-text summary for logging or display.
 */
public record DiscountResult(
        Money originalPrice,
        Money finalPrice,
        List<AppliedDiscount> appliedDiscounts,
        List<SkippedDiscount> skippedDiscounts,
        String reasoning
) {
    /** Total amount saved across all applied discounts. */
    public Money totalSaved() {
        return appliedDiscounts.stream()
                .map(AppliedDiscount::amountSaved)
                .reduce(Money.ZERO, Money::add);
    }
}
