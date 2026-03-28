package com.discountplatform.engine;

import com.discountplatform.domain.Money;
import java.util.Optional;

/**
 * Handles cap enforcement for discounts.
 */
public class CapEnforcer {

    /**
     * Clamps the raw discount for an item to the specified max cap.
     */
    public Money applyCap(Money itemRawDiscount, Optional<Money> maxCap) {
        return maxCap
                .map(cap -> Money.min(itemRawDiscount, cap))
                .orElse(itemRawDiscount);
    }

    /**
     * Checks if the raw discount exceeded the cap.
     */
    public boolean isCapped(Money itemRawDiscount, Optional<Money> maxCap) {
        return maxCap
                .map(itemRawDiscount::isGreaterThan)
                .orElse(false);
    }
}
