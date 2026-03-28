package com.discountplatform.domain;

/**
 * Records a discount that was successfully applied to the cart.
 *
 * @param discountId  The id of the applied {@link Discount}.
 * @param description Human-readable explanation of what was applied.
 * @param amountSaved The monetary saving achieved by this discount.
 */
public record AppliedDiscount(
        String discountId,
        String description,
        Money amountSaved
) {}
