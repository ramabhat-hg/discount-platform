package com.discountplatform.domain;

public enum DiscountType {
    /** Applied to items of a specific brand. */
    BRAND,
    /** Applied to items of a specific category. */
    CATEGORY,
    /** Requires a voucher code; applied on the eligible item subtotal. */
    VOUCHER,
    /** Applied by the payment provider on the final payable amount. */
    PAYMENT
}
