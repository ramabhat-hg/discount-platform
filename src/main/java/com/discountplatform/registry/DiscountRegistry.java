package com.discountplatform.registry;

import com.discountplatform.domain.Cart;
import com.discountplatform.domain.Discount;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * In-memory store of all configured discount rules.
 *
 * <p>Responsibilities:
 * <ul>
 *   <li>Hold the canonical list of {@link Discount} objects.</li>
 *   <li>Filter to only those discounts that could potentially apply to a given cart
 *       (cart-level quick checks to avoid feeding irrelevant rules to the engine).</li>
 *   <li>Return results sorted by {@link Discount#priority()} (ascending).</li>
 * </ul>
 *
 * <p>In a distributed system this would be replaced by a Discount Config Service,
 * but the interface contract (cart in → sorted applicable discounts out) stays identical.
 */
public class DiscountRegistry {

    private final List<Discount> discounts;

    public DiscountRegistry(List<Discount> discounts) {
        List<Discount> mutable = new ArrayList<>(discounts);
        Collections.sort(mutable);           // sort by priority once at construction
        this.discounts = Collections.unmodifiableList(mutable);
    }

    /**
     * Returns every discount whose cart-level constraints could be satisfied by
     * this cart, in ascending priority order.
     *
     * <p>Item-level constraint evaluation is intentionally left to the engine's
     * {@code EligibilityChecker} so that per-item exclusions are handled there.
     *
     * @param cart The cart being priced.
     * @return Sorted, filtered list of candidate discounts.
     */
    public List<Discount> getApplicableDiscounts(Cart cart) {
        return discounts.stream()
                .filter(discount -> passesCartLevelQuickCheck(discount, cart))
                .toList();
    }

    /**
     * Quick cart-level check: if every constraint rule in a discount fails for
     * every item (e.g. wrong payment method, wrong voucher code), drop it early
     * before the engine does per-item work.
     *
     * <p>We use a "any item passes all constraints" heuristic. The engine will
     * refine further per-item.
     */
    private boolean passesCartLevelQuickCheck(Discount discount, Cart cart) {
        return cart.items().stream()
                .anyMatch(item -> discount.constraints().isSatisfied(item, cart));
    }

    /** Returns all registered discounts in priority order (for inspection/testing). */
    public List<Discount> all() {
        return discounts;
    }
}
