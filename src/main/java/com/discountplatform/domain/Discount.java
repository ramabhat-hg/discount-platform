package com.discountplatform.domain;

/**
 * A discount rule loaded from the registry.
 *
 * @param id          Unique identifier (e.g. "BRAND_PUMA_40").
 * @param type        Structural type of the discount.
 * @param priority    Processing order — lower value is applied first.
 * @param stackable   Whether this discount stacks on top of other non-stackable discounts.
 * @param value       How the discount is calculated (percentage, etc.).
 * @param maxCap      Optional ceiling on the discount; null means no cap.
 * @param constraints Eligibility rules — all must pass per item.
 */
public record Discount(
        String id,
        DiscountType type,
        int priority,
        boolean stackable,
        DiscountValue value,
        Money maxCap,          // null = no cap
        Constraints constraints
) implements Comparable<Discount> {

    @Override
    public int compareTo(Discount other) {
        return Integer.compare(this.priority, other.priority);
    }
}
