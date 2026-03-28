package com.discountplatform.domain.constraint;

import com.discountplatform.domain.Cart;
import com.discountplatform.domain.CartItem;

import java.util.List;

/**
 * Composable AND-chain of constraint rules.
 * All rules must be satisfied for a discount to be eligible.
 */
public record Constraints(List<ConstraintRule> rules) {

    /**
     * Returns true only if every rule in the list is satisfied.
     *
     * @param item The cart item being evaluated.
     * @param cart The full cart.
     */
    public boolean isSatisfied(CartItem item, Cart cart) {
        return rules.stream().allMatch(r -> r.isSatisfied(item, cart));
    }

    /** Convenience factory for an unconstrained discount (always eligible). */
    public static Constraints none() {
        return new Constraints(List.of());
    }
}
