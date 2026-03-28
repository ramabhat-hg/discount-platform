# Review Notes

Changes made after reviewing the AI generated implementation as a first PR.

---

## 1. Updated `.gitignore`

The AI generated code had not updated the `.gitignore`. Added entries for Gradle build
artifacts and Intellij/VSCode workspace files since those should never be committed.

---

## 2. Brand, Category, PaymentMethod changed from enums to String

The AI modelled `Brand`, `Category`, and `PaymentMethod` as enums. Changed
them to `String`.

**Why:** Enums require a code change and a redeployment every time a new brand,
category, or payment method is onboarded. In a discount platform, these values
are business data and not code constants. Using `String` means new brands and
categories can be added through configuration alone and can be fetched from some datastore.

---

## 3. Constraint models separated into a subfolder

The AI put all models in a single `domain` package. Moved constraint related
types into `domain/constraints/`.

**Why:** Constraint model has several implementations and its own enum. Keeping it flat in `domain` made the package hard to navigate.

---

## 4. Discount engine modularised into separate files

The AI implemented all engine logic in a single `DiscountEngine.java` where eligibility
checking, amount calculation, cap enforcement, and reasoning building were all
methods in one class. Split into dedicated classes:

**Why:** A single engine class is hard to test in isolation and becomes difficult to maintain. Each sub component now has one clear job and easy to maintain and test.

---

## 5. Null checks replaced with Optional and clean defaults

The AI used `null` checks at many places like `if (x != null)` which could lead to nul pointer exceptions. So replaced with `Optional` where a value is genuinely absent, and sensible defaults elsewhere. This helps in reducing the null pointer exceptions in the code if not handled properly.

**Why:** `null` is implicit and easy to miss a missing null check is a runtime
`NullPointerException` waiting to happen. `Optional` makes absence explicit in
the type system. The compiler forces you to handle the empty case.

---

## 6. Cap applied across all eligible items, not per item

The AI applied the `maxCap` to each individual `CartItem` separately. Changed
to apply the cap to the total discount across all eligible items for that rule.

**Why:** A cap of ₹500 on voucher `SUPER69` means the customer saves at most
₹500 total from that voucher and not ₹500 per item. Applying it per item would
allow a customer with 10 eligible items to save ₹5,000, which violates the
intent of the rule.
