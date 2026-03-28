package com.discountplatform.engine;

import com.discountplatform.domain.Cart;
import com.discountplatform.domain.CartItem;
import com.discountplatform.domain.Discount;

import java.util.List;
import java.util.Set;

/**
 * Handles eligibility logic for discounts.
 */
public class EligibilityChecker {

    /**
     * Returns items whose constraints all pass and that are not blocked by a
     * previously applied non-stackable discount.
     */
    public List<CartItem> filterEligibleItems(
            Discount discount,
            Cart cart,
            Set<String> nonStackableCovered) {

        return cart.items().stream()
                .filter(item -> discount.constraints().isSatisfied(item, cart))
                .filter(item -> discount.stackable() || !nonStackableCovered.contains(item.itemId()))
                .toList();
    }
}
