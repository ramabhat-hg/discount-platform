package com.discountplatform.domain.constraint;

import com.discountplatform.domain.Cart;
import com.discountplatform.domain.CartItem;

import java.util.Set;

/**
 * Restricts the discount to items whose category is included in (or excluded from) the given set.
 * Category values are plain strings sourced from the database.
 */
public record CategoryConstraint(Set<String> categories, ConstraintMode mode) implements ConstraintRule {

    @Override
    public boolean isSatisfied(CartItem item, Cart cart) {
        boolean matches = categories.contains(item.category());
        return mode == ConstraintMode.INCLUDE ? matches : !matches;
    }
}
