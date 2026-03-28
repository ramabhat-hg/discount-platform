package com.discountplatform.domain;

/**
 * The value of a discount — currently supports PERCENTAGE only.
 * Extend with a FLAT kind when flat-amount discounts are required.
 *
 * @param kind   Kind of discount value.
 * @param amount For PERCENTAGE: 0–100.
 */
public record DiscountValue(Kind kind, int amount) {

    public enum Kind {
        PERCENTAGE
    }

    public DiscountValue {
        if (kind == Kind.PERCENTAGE && (amount < 0 || amount > 100)) {
            throw new IllegalArgumentException("Percentage must be 0–100: " + amount);
        }
    }

    public static DiscountValue percentage(int pct) {
        return new DiscountValue(Kind.PERCENTAGE, pct);
    }
}
