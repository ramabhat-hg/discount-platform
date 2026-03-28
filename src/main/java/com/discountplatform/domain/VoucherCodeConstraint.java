package com.discountplatform.domain;

/**
 * Requires the customer to have entered a specific voucher code.
 * Cart-level constraint — the CartItem argument is intentionally unused.
 */
public record VoucherCodeConstraint(String code) implements ConstraintRule {

    @Override
    public boolean isSatisfied(CartItem item, Cart cart) {
        return cart.appliedVoucherCode() != null
                && code.equalsIgnoreCase(cart.appliedVoucherCode());
    }
}
