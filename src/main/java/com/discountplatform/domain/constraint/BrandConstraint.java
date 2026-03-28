package com.discountplatform.domain.constraint;

import com.discountplatform.domain.Cart;
import com.discountplatform.domain.CartItem;

import java.util.Set;

/**
 * Restricts the discount to items whose brand is included in (or excluded from) the given set.
 * Brand values are plain strings sourced from the database.
 */
public record BrandConstraint(Set<String> brands, ConstraintMode mode) implements ConstraintRule {

    @Override
    public boolean isSatisfied(CartItem item, Cart cart) {
        boolean matches = brands.contains(item.brand());
        return mode == ConstraintMode.INCLUDE ? matches : !matches;
    }
}
