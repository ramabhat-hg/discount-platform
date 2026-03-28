package com.discountplatform.domain;

import java.util.List;
import java.util.Optional;

/**
 * The full shopping cart passed to the discount engine.
 *
 * @param items              Line items in the cart.
 * @param paymentMethod      Payment method selected at checkout (free-form string, sourced from DB).
 * @param customerTier       Loyalty tier of the customer.
 * @param appliedVoucherCode Voucher code entered by the customer.
 */
public record Cart(
        List<CartItem> items,
        String paymentMethod,
        CustomerTier customerTier,
        Optional<String> appliedVoucherCode
) {
    /** Sum of all line totals before any discounts. */
    public Money subtotal() {
        return items.stream()
                .map(CartItem::lineTotal)
                .reduce(Money.ZERO, Money::add);
    }
}
