# Testing Strategy

This document covers what to test, what not to test

---

## 1. What MUST be Unit Tested

**Cap enforcement across all eligible items, not per item**
The most likely source of a silent correctness bug. A cap of ₹500 on a voucher
must be applied to the total discount across all eligible items combined — not
₹500 per item. A unit test with two eligible items should verify the cap fires
once on the aggregate amount.

**Multiplicative stacking math**
40% brand discount followed by 10% category discount must produce 46% effective
discount, not 50%. This is non-obvious and easy to get wrong.

**Item-level exclusion behaviour**
A voucher that excludes Nike must skip Nike items for that discount while still
allowing other discounts to apply to those same items.

**Constraint satisfaction — each ConstraintRule type in isolation**
Each of the six `ConstraintRule` implementations has its own `isSatisfied()`
logic, which should be tested.

---

## 2. What Needs Integration Testing

**Full cart with all four discount types applied in order**
Run the exact worked example from the README through `DiscountEngine` end to
end. Assert the final price, the number of applied discounts, and that the skipped items are correctly recorded.

**All items excluded by a discount — engine skips it gracefully**
A cart containing items which are excluded for the discounts should be executed gracefully and the skipped discounts should be recorded. Final price should be equal to the original cart total.

---

## 3. What NOT to Test — and Why

**The `Reasoning` string content**
The reasoning string is a human readable explanation for. Asserting exact wording can cause problems as it will break even with minor changes in the wordings.

**The deserializer against every possible JSON shape**
The `ConstraintRuleDeserializer` is infrastructure. Testing it exhaustively
means writing tests that mirror the JSON schema which can be an overkill as most of the models are similar.
---

## 4. Pseudocode Test Cases

### Edge case 1 — Voucher where all items are excluded

```
given:
  cart = [
    CartItem(brand="NIKE", category="FOOTWEAR", price=4999, qty=1)
  ]
  voucher = Discount(
    id         = "SUPER69",
    priority   = 1,
    stackable  = false,
    value      = PERCENTAGE(69),
    maxCap     = Money(50000),  // ₹500
    constraints = [
      BrandConstraint(brands=["NIKE"], mode=EXCLUDE)
    ]
  )

when:
  result = DiscountEngine.calculateDiscounts(cart, [voucher])

then:
  result.finalPrice         == Money(499900)   // ₹4,999 — unchanged
  result.appliedDiscounts   == []
  result.skippedDiscounts   == [
    SkippedDiscount(id="SUPER69", reason="no eligible items after exclusions")
  ]
  // no negative amounts anywhere in result
  all result.appliedDiscounts.amountSaved >= Money(0)
```

---

### Edge case 2 — Payment offer min cart value not met after prior discounts

```
given:
  cart = [
    CartItem(brand="PUMA", category="T_SHIRTS", price=999, qty=1)
  ]
  paymentMethod = ICICI_CREDIT_CARD

  discounts = [
    Discount(id="BRAND_PUMA_40",  priority=1, value=PERCENTAGE(40), constraints=[BrandConstraint(PUMA, INCLUDE)]),
    Discount(id="PAYMENT_ICICI",  priority=2, value=PERCENTAGE(10), maxCap=Money(20000),
             constraints=[
               PaymentMethodConstraint(ICICI_CREDIT_CARD, INCLUDE),
               MinCartValueConstraint(minValue=Money(200000))  // ₹2,000 minimum
             ])
  ]

when:
  result = DiscountEngine.calculateDiscounts(cart, discounts)

then:
  // after 40% brand discount: ₹999 → ₹599.40
  // cart total ₹599.40 < ₹2,000 minimum — payment offer must be skipped

  result.appliedDiscounts.size()  == 1   // only brand discount applied
  result.skippedDiscounts         == [
    SkippedDiscount(id="PAYMENT_ICICI", reason="cart total ₹599.40 below minimum ₹2,000")
  ]
  result.finalPrice == Money(59940)  // ₹599.40
```
