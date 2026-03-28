# Discount Platform

## Overview

This document covers the system design for a discount platform that supports multiple discount
types, stacking rules, conflict resolution, and extensibility over time.

---

## 1. Canonical Models

### Core Domain Types

```java
// Monetary value assuming only INR
record Money(long amountPaise) {
    public Money subtract(Money other) { ... }
    public Money percentage(int pct)   { ... }
    public boolean isGreaterThan(Money other) { ... }
}

// A single item in the cart
record CartItem(
    String itemId,
    String name,
    Brand brand,
    Category category,
    Money unitPrice,
    int quantity
) {}

// The full cart
record Cart(
    List<CartItem> items,
    PaymentMethod paymentMethod,
    CustomerTier customerTier // e.g. REGULAR, SILVER, GOLD
) {
    public Money subtotal() { /* sum of unitPrice × quantity */ }
}

// A discount rule
record Discount(
    String id,
    DiscountType type, // BRAND, CATEGORY, VOUCHER, PAYMENT
    int priority, // lower = applied first
    boolean stackable,
    DiscountValue value, // percentage or flat amount
    Money maxCap, // null = no cap
    Constraints constraints // eligibility rules
) {}

// Constraints — a composable list of rules, ALL must pass
record Constraints(List<ConstraintRule> rules) {
    public boolean isSatisfied(CartItem item, Cart cart) {
        return rules.stream().allMatch(r -> r.isSatisfied(item, cart));
    }
}

// Each rule is a sealed interface — compiler enforces exhaustive handling
sealed interface ConstraintRule permits
    BrandConstraint,
    CategoryConstraint,
    MinCartValueConstraint,
    CustomerTierConstraint,
    PaymentMethodConstraint,
    VoucherCodeConstraint {

    boolean isSatisfied(CartItem item, Cart cart);
}

enum ConstraintMode { INCLUDE, EXCLUDE }

// The "type" field in JSON is the discriminator — it tells the deserializer
// which ConstraintRule implementation to instantiate. Two JSON shapes exist:
//
//   Set-based  (BRAND, CATEGORY, TIER, PAYMENT_METHOD)
//     { "type": "BRAND", "mode": "INCLUDE", "values": ["PUMA"] }
//     fields: type · mode (INCLUDE|EXCLUDE) · values (string list)
//
//   Scalar     (MIN_CART_VALUE, VOUCHER_CODE)
//     { "type": "MIN_CART_VALUE", "value": { "amountPaise": 200000 } }
//     { "type": "VOUCHER_CODE",   "value": "SUPER69" }
//     fields: type · value (Money object or plain string)

record BrandConstraint(Set<Brand> brands, ConstraintMode mode)
    implements ConstraintRule {
    public boolean isSatisfied(CartItem item, Cart cart) {
        boolean matches = brands.contains(item.brand());
        return mode == ConstraintMode.INCLUDE ? matches : !matches;
    }
}

record CategoryConstraint(Set<Category> categories, ConstraintMode mode)
    implements ConstraintRule {
    public boolean isSatisfied(CartItem item, Cart cart) {
        boolean matches = categories.contains(item.category());
        return mode == ConstraintMode.INCLUDE ? matches : !matches;
    }
}

record CustomerTierConstraint(Set<CustomerTier> tiers, ConstraintMode mode)
    implements ConstraintRule {
    public boolean isSatisfied(CartItem item, Cart cart) {
        boolean matches = tiers.contains(cart.customerTier());
        return mode == ConstraintMode.INCLUDE ? matches : !matches;
    }
}

record PaymentMethodConstraint(Set<PaymentMethod> methods, ConstraintMode mode)
    implements ConstraintRule {
    public boolean isSatisfied(CartItem item, Cart cart) {
        boolean matches = methods.contains(cart.paymentMethod());
        return mode == ConstraintMode.INCLUDE ? matches : !matches;
    }
}

record MinCartValueConstraint(Money minValue)
    implements ConstraintRule {
    public boolean isSatisfied(CartItem item, Cart cart) {
        return cart.subtotal().isGreaterThan(minValue);
    }
}

record VoucherCodeConstraint(String code)
    implements ConstraintRule {
    public boolean isSatisfied(CartItem item, Cart cart) {
        return code.equalsIgnoreCase(cart.appliedVoucherCode());
    }
}

// What the engine returns
record DiscountResult(
    Money finalPrice,
    List<AppliedDiscount> appliedDiscounts,
    List<SkippedDiscount> skippedDiscounts,
    String reasoning
) {}

record AppliedDiscount(
    String discountId,
    String description,
    Money amountSaved
) {}

record SkippedDiscount(
    String discountId,
    String reason // human-readable: why it was skipped
) {}
```

---

### Example Rule Definitions (JSON)

**Rule 1 — Brand discount: 40% off all PUMA items**

```json
{
  "id": "BRAND_PUMA_40",
  "type": "BRAND",
  "priority": 1,
  "stackable": true,
  "value": { "kind": "PERCENTAGE", "amount": 40 },
  "maxCap": null,
  "constraints": {
    "rules": [
      { "type": "BRAND", "mode": "INCLUDE", "values": ["PUMA"] }
    ]
  }
}
```

**Rule 2 — Category discount: extra 10% off all T-shirts (stackable)**

```json
{
  "id": "CAT_TSHIRT_10",
  "type": "CATEGORY",
  "priority": 2,
  "stackable": true,
  "value": { "kind": "PERCENTAGE", "amount": 10 },
  "maxCap": null,
  "constraints": {
    "rules": [
      { "type": "CATEGORY", "mode": "INCLUDE", "values": ["T_SHIRTS"] }
    ]
  }
}
```

**Rule 3 — Voucher: SUPER69 — 69% off, excludes Nike, max cap ₹500**

```json
{
  "id": "VOUCHER_SUPER69",
  "type": "VOUCHER",
  "priority": 3,
  "stackable": false,
  "value": { "kind": "PERCENTAGE", "amount": 69 },
  "maxCap": { "amountPaise": 50000 },
  "constraints": {
    "rules": [
      { "type": "BRAND",   "mode": "EXCLUDE", "values": ["NIKE"] },
      { "type": "TIER",    "mode": "INCLUDE", "values": ["REGULAR", "SILVER", "GOLD"] },
      { "type": "VOUCHER_CODE",               "value":  "SUPER69" }
    ]
  }
}
```

**Rule 4 — Payment offer: 10% ICICI credit card, min cart ₹2,000, max cap ₹200**

```json
{
  "id": "PAYMENT_ICICI_10",
  "type": "PAYMENT",
  "priority": 4,
  "stackable": false,
  "value": { "kind": "PERCENTAGE", "amount": 10 },
  "maxCap": { "amountPaise": 20000 },
  "constraints": {
    "rules": [
      { "type": "PAYMENT_METHOD", "mode": "INCLUDE", "values": ["ICICI_CREDIT_CARD"] },
      { "type": "MIN_CART_VALUE",                    "value":  { "amountPaise": 200000 } }
    ]
  }
}
```

---

## 2. Constraints

### Conflicting Discounts

Conflicts are resolved at the **item level**, not the cart level.

When a discount has brand or category exclusions, those exclusions are applied
per `CartItem`. Eligible items within the same cart are still discounted — only
the excluded items are skipped for that specific rule.

---

### Order of Discount Application

Each `Discount` carries an explicit `priority` integer. **Lower priority value =
applied first.** The engine sorts all eligible discounts by this integer before
processing begins. This makes ordering explicit and configurable.

Recommended default priority assignment by type: BRAND first (applied to the
original item price), CATEGORY second (stacks multiplicatively on the
post-brand price), VOUCHER third (applied to the post item-discount subtotal),
and PAYMENT always last — payment offers are contractual commitments from the
provider and apply to the final payable amount, not an intermediate price.

---

### Upper Thresholds (Caps)

Each discount rule carries an optional `maxCap: Money` field.
The cap is enforced **after** the raw discount amount is calculated and final discount will be minimum of raw discount and cap.

For item-level discounts (BRAND, CATEGORY), the cap applies to the total discount
across all eligible items in that rule — not per item.

For cart-level discounts (VOUCHER, PAYMENT), the cap applies to the total discount
on the eligible cart value.

---

### Stackability

A discount is either stackable or not, controlled by the `stackable` boolean.

- **Stackable = true**: the discount applies on top of any previously applied
  discounts on the same item (multiplicative, not additive).
- **Stackable = false**: the engine checks whether any non-stackable discount
  has already been applied to the overlapping set of items. If yes, the later
  non-stackable discount is skipped and recorded in `skippedDiscounts` with
  the reason.

---

## 3. Architecture

### Component Overview

Two inputs go into the engine — the `Cart` from the caller, and the sorted
`Discount` list from the registry. The engine is the only place with logic.

```mermaid
graph TD
    caller([Caller])
    registry([Discount Registry])

    caller -->|Cart| engine
    registry -->|sorted Discount list| engine

    subgraph engine[Discount Engine]
        ec[Eligibility Checker\nper item · all constraint rules]
        ac[Amount Calculator\nmultiplicative · running price]
        ce[Cap Enforcer\nmin rawDiscount maxCap]
        rb[Reasoning Builder\napplied · skipped · why]

        ec --> ac --> ce --> rb
    end

    engine -->|DiscountResult| result([finalPrice · appliedDiscounts · reasoning])
```

### Data Flow

For each discount (processed in priority order), the engine runs four steps.
Item-level eligibility is checked first so that excluded items never reach
the calculator.

```mermaid
flowchart TD
    A([Cart + Discount Registry]) --> B[Sort discounts by priority]
    B --> C{For each Discount}

    C --> D[Eligibility Checker\nfilter eligible CartItems\ncheck cart-level constraints]
    D -->|no eligible items| E([Skip — record in skippedDiscounts])
    D -->|eligible items| F[Amount Calculator\nraw = eligibleSubtotal × %\napplied multiplicatively]
    F --> G[Cap Enforcer\napplied = min · raw · maxCap]
    G --> H[Reasoning Builder\nappend to applied / skipped log]
    H --> C

    C -->|all discounts done| I([DiscountResult])
```

### Package Structure

This is a single in-process library — no HTTP, no database, no frameworks.
The boundaries are logical (package level), not deployment boundaries.

```
discount-platform/
└── src/
    ├── domain/          Cart, CartItem, Money, Brand, Category
    │                    Discount, DiscountValue, ConstraintRule
    │                    DiscountResult, AppliedDiscount, SkippedDiscount
    │
    ├── registry/        DiscountRegistry  (in-memory list, pre-sorted)
    │
    └── engine/          DiscountEngine    (CalculateDiscounts entry point)
                         EligibilityChecker
                         AmountCalculator
                         CapEnforcer
                         ReasoningBuilder
```

We are assuming that the registry will take cart as input and filters out all the discounts that are not applicable to the cart and returns only the applicable discounts in sorted order.
If this were to grow into a distributed system, the natural split would be:

- **Pricing Service** — owns the engine, stateless, called per checkout
- **Discount Config Service** — owns the registry, persisted, admin-editable
- **Cart Service** — assembles the cart and calls Pricing Service at checkout

---

## 4. Worked Example

### Input

The cart contains 2 × PUMA T-shirts at ₹999 each and 1 × Nike Shoes at ₹4,999.
The customer is paying with an ICICI Credit Card and has applied voucher `SUPER69`.
Original cart total: ₹6,997.

### Discount Rules Applied (in priority order)

**Priority 1 — BRAND_PUMA_40 (40% off PUMA)**

The brand constraint matches only PUMA items, so Nike Shoes are skipped at the
item level. Each PUMA T-shirt goes from ₹999 to ₹599.40 (saving ₹399.60 per
unit, ₹799.20 total). Nike Shoes remain at ₹4,999. Running cart total: ₹6,197.80.

**Priority 2 — CAT_TSHIRT_10 (10% off T-shirts, stackable)**

The category constraint matches T-shirts only. Nike Shoes are Footwear — skipped.
The 10% applies multiplicatively to the post-brand price: each PUMA T-shirt goes
from ₹599.40 to ₹539.46 (saving ₹59.94 per unit, ₹119.88 total). Running cart
total: ₹6,077.92.

**Priority 3 — VOUCHER_SUPER69 (69% off, excludes Nike, cap ₹500)**

Nike Shoes are excluded by the `BRAND EXCLUDE` constraint — they are skipped at
the item level and remain at ₹4,999. The eligible subtotal is the two PUMA
T-shirts at their current running price: ₹1,078.92. Applying 69% gives a raw
discount of ₹744.45, which is capped at ₹500. The PUMA T-shirts together move
to ₹578.92. Running cart total: ₹5,577.92.

**Priority 4 — PAYMENT_ICICI_10 (10% ICICI, min cart ₹2,000, cap ₹200)**

The cart total of ₹5,577.92 satisfies the ₹2,000 minimum cart value constraint,
and the payment method is ICICI Credit Card. Applying 10% gives a raw discount
of ₹557.79, which is capped at ₹200. Final payable: ₹5,377.92.

### Final Result

```
Original total    ₹6,997.00
Brand discount     −₹799.20
Category discount  −₹119.88
Voucher (capped)   −₹500.00
Payment (capped)   −₹200.00
─────────────────────────────
Final payable     ₹5,377.92
Total saved       ₹1,619.08
```

---

## 5. Design Decisions & Trade-offs

**Why `Money` as `long` (paise) instead of `BigDecimal`?**
Paise representation avoids floating point errors entirely. All arithmetic stays
in integer space.

**Why explicit `priority` integer instead of type-based ordering?**
Type-based ordering bakes business rules into code. An explicit integer means
reordering is a configuration change, not a deployment. 

**Why multiplicative stacking instead of additive?**
Additive stacking (40% + 10% = 50%) is simpler but creates perverse incentives —
adding more small discounts inflates the total in a way that's hard to reason
about.

**Why item-level conflict resolution instead of cart-level?**
Cart-level exclusion (skip the whole discount if any item is excluded) punishes
customers with mixed-brand carts. Item-level resolution is fairer, predictable,
and matches how consumers expect it to work.

**Why generic `List<ConstraintRule>` instead of a flat `Constraints` object?**
A flat object with fixed fields (`includedBrands`, `excludedCategories`, etc.) requires
a schema change every time a new constraint type is added. Even though code is bit more complicated it is worth for the extension use cases.

**What this design does NOT handle (and why)**
- Flat-amount discounts (e.g. "₹200 off") — the `DiscountValue` type can be
  extended with a `FLAT` kind; left out to stay within scope.
- Buy-1-get-1 offers — requires quantity-aware logic. A separate rule type.
