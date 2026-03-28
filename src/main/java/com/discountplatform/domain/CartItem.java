package com.discountplatform.domain;

/**
 * A single line item in the cart.
 *
 * @param itemId    Unique identifier for this cart line (e.g. SKU or UUID).
 * @param name      Human-readable product name.
 * @param brand     Brand of the item.
 * @param category  Product category.
 * @param unitPrice Price for one unit (in paise).
 * @param quantity  Number of units.
 */
public record CartItem(
        String itemId,
        String name,
        Brand brand,
        Category category,
        Money unitPrice,
        int quantity
) {
    public CartItem {
        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be positive: " + quantity);
        }
    }

    /** Gross value of this line = unitPrice × quantity. */
    public Money lineTotal() {
        return new Money(unitPrice.amountPaise() * quantity);
    }
}
