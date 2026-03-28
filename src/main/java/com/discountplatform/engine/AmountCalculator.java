package com.discountplatform.engine;

import com.discountplatform.domain.CartItem;
import com.discountplatform.domain.Discount;
import com.discountplatform.domain.Money;

/**
 * Handles discount amount calculations.
 */
public class AmountCalculator {

    /**
     * Calculates the raw discount for a single item based on its current running price.
     */
    public Money calculateItemRawDiscount(Discount discount, Money currentRunningPrice) {
        return switch (discount.value().kind()) {
            case PERCENTAGE -> currentRunningPrice.percentage(discount.value().amount());
        };
    }
}
