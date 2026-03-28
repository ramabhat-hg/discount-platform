package com.discountplatform.domain;

/**
 * Records a discount that was evaluated but not applied.
 *
 * @param discountId The id of the skipped {@link Discount}.
 * @param reason     Human-readable explanation of why it was skipped.
 */
public record SkippedDiscount(
        String discountId,
        String reason
) {}
