package com.discountplatform.domain;

import java.util.Set;

/**
 * Restricts the discount to carts where the selected payment method is
 * included in (or excluded from) the given set.
 * Cart-level constraint — the CartItem argument is intentionally unused.
 */
public record PaymentMethodConstraint(Set<PaymentMethod> methods, ConstraintMode mode) implements ConstraintRule {

    @Override
    public boolean isSatisfied(CartItem item, Cart cart) {
        boolean matches = methods.contains(cart.paymentMethod());
        return mode == ConstraintMode.INCLUDE ? matches : !matches;
    }
}
