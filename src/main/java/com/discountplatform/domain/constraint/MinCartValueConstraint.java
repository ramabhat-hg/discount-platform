package com.discountplatform.domain.constraint;

import com.discountplatform.domain.Cart;
import com.discountplatform.domain.CartItem;
import com.discountplatform.domain.Money;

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
