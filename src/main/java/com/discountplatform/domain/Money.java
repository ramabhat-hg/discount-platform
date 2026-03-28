package com.discountplatform.domain;

/**
 * Immutable monetary value stored in paise (1 INR = 100 paise).
 * Using long arithmetic eliminates floating-point rounding errors.
 */
public record Money(long amountPaise) {

    public static final Money ZERO = new Money(0L);

    public Money {
        if (amountPaise < 0) {
            throw new IllegalArgumentException("Money cannot be negative: " + amountPaise);
        }
    }

    /** Returns this - other, or ZERO if the result would be negative. */
    public Money subtract(Money other) {
        long result = this.amountPaise - other.amountPaise;
        return new Money(Math.max(0, result));
    }

    /** Returns this + other. */
    public Money add(Money other) {
        return new Money(this.amountPaise + other.amountPaise);
    }

    /**
     * Returns pct% of this amount.
     * Uses integer division; any remainder (sub-paise fraction) is truncated.
     */
    public Money percentage(int pct) {
        if (pct < 0 || pct > 100) {
            throw new IllegalArgumentException("Percentage must be 0–100: " + pct);
        }
        return new Money((this.amountPaise * pct) / 100);
    }

    public boolean isGreaterThan(Money other) {
        return this.amountPaise > other.amountPaise;
    }

    public boolean isGreaterThanOrEqual(Money other) {
        return this.amountPaise >= other.amountPaise;
    }

    public static Money min(Money a, Money b) {
        return a.amountPaise <= b.amountPaise ? a : b;
    }

    /** Formats as "₹X.YY" for display. */
    @Override
    public String toString() {
        long rupees = amountPaise / 100;
        long paise  = amountPaise % 100;
        return String.format("₹%d.%02d", rupees, paise);
    }
}
