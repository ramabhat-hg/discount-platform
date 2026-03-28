package com.discountplatform.domain.constraint;

public enum ConstraintMode {
    /** The item/cart field must be in the allowed set. */
    INCLUDE,
    /** The item/cart field must NOT be in the excluded set. */
    EXCLUDE
}
