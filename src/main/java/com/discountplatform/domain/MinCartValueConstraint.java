package com.discountplatform.domain;

/**
 * Requires the cart subtotal to meet a minimum threshold.
 * Cart-level constraint — the CartItem argument is intentionally unused.
 */
public record MinCartValueConstraint(Money minValue) implements ConstraintRule {

    @Override
    public boolean isSatisfied(CartItem item, Cart cart) {
        return cart.subtotal().isGreaterThanOrEqual(minValue);
    }
}
