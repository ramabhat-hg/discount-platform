package com.discountplatform.domain.constraint;

import com.discountplatform.domain.Cart;
import com.discountplatform.domain.CartItem;

/**
 * Requires the customer to have entered a specific voucher code.
 * Cart-level constraint — the CartItem argument is intentionally unused.
 */
public record VoucherCodeConstraint(String code) implements ConstraintRule {

    @Override
    public boolean isSatisfied(CartItem item, Cart cart) {
        return cart.appliedVoucherCode()
                .map(code::equalsIgnoreCase)
                .orElse(false);
    }
}
