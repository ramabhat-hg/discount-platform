package com.discountplatform.domain.constraint;

import com.discountplatform.domain.Cart;
import com.discountplatform.domain.CartItem;

/**
 * A single eligibility rule evaluated against a cart item and the cart.
 * All implementations are a sealed set — the compiler enforces exhaustive
 * handling in switch expressions.
 */
public sealed interface ConstraintRule
        permits BrandConstraint,
                CategoryConstraint,
                CustomerTierConstraint,
                PaymentMethodConstraint,
                MinCartValueConstraint,
                VoucherCodeConstraint {

    /**
     * @param item The cart item being evaluated.
     * @param cart The full cart (for cart-level attributes like tier and payment method).
     * @return true if the constraint is satisfied and the discount may apply.
     */
    boolean isSatisfied(CartItem item, Cart cart);
}
