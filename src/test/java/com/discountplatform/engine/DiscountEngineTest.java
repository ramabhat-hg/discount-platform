package com.discountplatform.engine;

import com.discountplatform.domain.*;
import com.discountplatform.domain.constraint.*;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DiscountEngineTest {

    private final DiscountEngine engine = new DiscountEngine();

    @Test
    void testWorkedExample() {
        // 1. Setup Cart
        // 2 x PUMA T-shirts @ ₹999.00
        CartItem pumaTShirts = new CartItem(
                "PUMA_TSHIRT_1",
                "PUMA T-shirt",
                "PUMA",
                "T_SHIRTS",
                new Money(99900),
                2
        );

        // 1 x Nike Shoes @ ₹4,999.00
        CartItem nikeShoes = new CartItem(
                "NIKE_SHOES_1",
                "Nike Shoes",
                "NIKE",
                "FOOTWEAR",
                new Money(499900),
                1
        );

        Cart cart = new Cart(
                List.of(pumaTShirts, nikeShoes),
                "ICICI_CREDIT_CARD",
                CustomerTier.REGULAR,
                Optional.of("SUPER69")
        );

        // 2. Setup Discounts
        // Priority 1 — BRAND_PUMA_40 (40% off PUMA)
        Discount brandPuma40 = new Discount(
                "BRAND_PUMA_40",
                DiscountType.BRAND,
                1,
                true,
                DiscountValue.percentage(40),
                Optional.empty(),
                new Constraints(List.of(new BrandConstraint(Set.of("PUMA"), ConstraintMode.INCLUDE)))
        );

        // Priority 2 — CAT_TSHIRT_10 (10% off T-shirts, stackable)
        Discount catTshirt10 = new Discount(
                "CAT_TSHIRT_10",
                DiscountType.CATEGORY,
                2,
                true,
                DiscountValue.percentage(10),
                Optional.empty(),
                new Constraints(List.of(new CategoryConstraint(Set.of("T_SHIRTS"), ConstraintMode.INCLUDE)))
        );

        // Priority 3 — VOUCHER_SUPER69 (69% off, excludes Nike, cap ₹500)
        Discount voucherSuper69 = new Discount(
                "VOUCHER_SUPER69",
                DiscountType.VOUCHER,
                3,
                false,
                DiscountValue.percentage(69),
                Optional.of(new Money(50000)),
                new Constraints(List.of(
                        new BrandConstraint(Set.of("NIKE"), ConstraintMode.EXCLUDE),
                        new CustomerTierConstraint(Set.of(CustomerTier.REGULAR, CustomerTier.SILVER, CustomerTier.GOLD), ConstraintMode.INCLUDE),
                        new VoucherCodeConstraint("SUPER69")
                ))
        );

        // Priority 4 — PAYMENT_ICICI_10 (10% ICICI, min cart ₹2,000, cap ₹200)
        Discount paymentIcici10 = new Discount(
                "PAYMENT_ICICI_10",
                DiscountType.PAYMENT,
                4,
                false,
                DiscountValue.percentage(10),
                Optional.of(new Money(20000)),
                new Constraints(List.of(
                        new PaymentMethodConstraint(Set.of("ICICI_CREDIT_CARD"), ConstraintMode.INCLUDE),
                        new MinCartValueConstraint(new Money(200000))
                ))
        );

        List<Discount> discounts = List.of(brandPuma40, catTshirt10, voucherSuper69, paymentIcici10);

        // 3. Execute
        DiscountResult result = engine.calculateDiscounts(cart, discounts);

        // 4. Assertions
        // Original: 6,997.00
        assertEquals(699700L, result.originalPrice().amountPaise());

        // Applied savings:
        // BRAND_PUMA_40: 799.20
        // CAT_TSHIRT_10: 119.88
        // VOUCHER_SUPER69: 500.00
        // PAYMENT_ICICI_10: 200.00
        // Total saved: 1619.08
        // Final price: 5377.92

        assertEquals(537792L, result.finalPrice().amountPaise());

        AppliedDiscount brandApplied = result.appliedDiscounts().stream()
                .filter(d -> d.discountId().equals("BRAND_PUMA_40"))
                .findFirst().orElseThrow();
        assertEquals(79920L, brandApplied.amountSaved().amountPaise());

        AppliedDiscount catApplied = result.appliedDiscounts().stream()
                .filter(d -> d.discountId().equals("CAT_TSHIRT_10"))
                .findFirst().orElseThrow();
        assertEquals(11988L, catApplied.amountSaved().amountPaise());

        AppliedDiscount voucherApplied = result.appliedDiscounts().stream()
                .filter(d -> d.discountId().equals("VOUCHER_SUPER69"))
                .findFirst().orElseThrow();
        assertEquals(50000L, voucherApplied.amountSaved().amountPaise());

        AppliedDiscount paymentApplied = result.appliedDiscounts().stream()
                .filter(d -> d.discountId().equals("PAYMENT_ICICI_10"))
                .findFirst().orElseThrow();
        assertEquals(20000L, paymentApplied.amountSaved().amountPaise());
    }
}
