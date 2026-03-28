package com.discountplatform.domain.constraint;

import com.discountplatform.domain.Cart;
import com.discountplatform.domain.CartItem;
import com.discountplatform.domain.CustomerTier;

import java.util.Set;

/**
 * Restricts the discount to customers whose tier is included in (or excluded from) the given set.
 * Cart-level constraint — the CartItem argument is intentionally unused.
 */
public record CustomerTierConstraint(Set<CustomerTier> tiers, ConstraintMode mode) implements ConstraintRule {

    @Override
    public boolean isSatisfied(CartItem item, Cart cart) {
        boolean matches = tiers.contains(cart.customerTier());
        return mode == ConstraintMode.INCLUDE ? matches : !matches;
    }
}
