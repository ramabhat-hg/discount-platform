package com.discountplatform.domain.constraint;

import com.discountplatform.domain.Cart;
import com.discountplatform.domain.CartItem;

import java.util.Set;

/**
 * Restricts the discount to carts where the selected payment method is
 * included in (or excluded from) the given set.
 * Payment method values are plain strings sourced from the database.
 * Cart-level constraint — the CartItem argument is intentionally unused.
 */
public record PaymentMethodConstraint(Set<String> methods, ConstraintMode mode) implements ConstraintRule {

    @Override
    public boolean isSatisfied(CartItem item, Cart cart) {
        boolean matches = methods.contains(cart.paymentMethod());
        return mode == ConstraintMode.INCLUDE ? matches : !matches;
    }
}
