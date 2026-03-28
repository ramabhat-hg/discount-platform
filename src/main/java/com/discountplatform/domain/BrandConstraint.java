package com.discountplatform.domain;

import java.util.Set;

/**
 * Restricts the discount to items whose brand is included in (or excluded from) the given set.
 */
public record BrandConstraint(Set<Brand> brands, ConstraintMode mode) implements ConstraintRule {

    @Override
    public boolean isSatisfied(CartItem item, Cart cart) {
        boolean matches = brands.contains(item.brand());
        return mode == ConstraintMode.INCLUDE ? matches : !matches;
    }
}
