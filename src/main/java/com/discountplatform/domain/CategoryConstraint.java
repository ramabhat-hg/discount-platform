package com.discountplatform.domain;

import java.util.Set;

/**
 * Restricts the discount to items whose category is included in (or excluded from) the given set.
 */
public record CategoryConstraint(Set<Category> categories, ConstraintMode mode) implements ConstraintRule {

    @Override
    public boolean isSatisfied(CartItem item, Cart cart) {
        boolean matches = categories.contains(item.category());
        return mode == ConstraintMode.INCLUDE ? matches : !matches;
    }
}
