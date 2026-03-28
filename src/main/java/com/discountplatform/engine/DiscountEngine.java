package com.discountplatform.engine;

import com.discountplatform.domain.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Entry point for the discount pricing engine.
 *
 * <p><b>Algorithm (per README §2 & §3)</b>:
 * <ol>
 *   <li>Initialise a <em>running price map</em>: itemId → current effective line total
 *       (starts at original unitPrice × quantity).</li>
 *   <li>For each discount (already sorted by priority ascending from the registry):
 *     <ol type="a">
 *       <li><b>Eligibility</b> — filters items that satisfy all constraints
 *           and are not blocked by a prior non-stackable discount.</li>
 *       <li>If no eligible items → record skip and continue.</li>
 *       <li><b>Amount calculation + cap</b> — for each eligible item, computes
 *           the raw saving (percentage of its running price) and clamps it
 *           individually to {@code maxCap}. The total actual discount is the
 *           sum of per-item capped savings.</li>
 *       <li>Update running prices for eligible items.</li>
 *       <li>If non-stackable, mark its items in the covered set.</li>
 *       <li><b>Reasoning</b> — appends to the audit log.</li>
 *     </ol>
 *   </li>
 *   <li>Derive {@code finalPrice} from the sum of all running prices.</li>
 *   <li>Return {@link DiscountResult}.</li>
 * </ol>
 */
public class DiscountEngine {

    /**
     * Calculates the final pricing after applying all applicable discounts.
     *
     * @param cart            The customer's cart.
     * @param sortedDiscounts Discounts already filtered and sorted by the registry.
     * @return A {@link DiscountResult} with final price, audit trail, and reasoning.
     */
    public DiscountResult calculateDiscounts(Cart cart, List<Discount> sortedDiscounts) {
        Money originalPrice = cart.subtotal();

        Map<String, Money> runningPrices    = initialiseRunningPrices(cart);
        Set<String>        nonStackableCovered = new HashSet<>();

        List<AppliedDiscount> applied  = new ArrayList<>();
        List<SkippedDiscount> skipped  = new ArrayList<>();
        StringBuilder         log      = new StringBuilder();

        for (Discount discount : sortedDiscounts) {

            // ── 1. Eligibility ──────────────────────────────────────────────
            List<CartItem> eligibleItems = filterEligibleItems(
                    discount, cart, nonStackableCovered);

            if (eligibleItems.isEmpty()) {
                List<CartItem> constraintPass = cart.items().stream()
                        .filter(item -> discount.constraints().isSatisfied(item, cart))
                        .toList();

                String reason = (!constraintPass.isEmpty() && !discount.stackable())
                        ? String.format("[%s] Skipped — non-stackable conflict with a previously applied discount on the same items.", discount.id())
                        : String.format("[%s] Skipped — no cart items satisfy the eligibility constraints.", discount.id());

                skipped.add(new SkippedDiscount(discount.id(), reason));
                log.append("✗ ").append(reason).append("\n");
                continue;
            }

            // ── 2. Amount calculation + per-item cap ────────────────────────
            ApplyResult applyResult = applyDiscountToItems(
                    discount, eligibleItems, runningPrices);

            // ── 3. Track non-stackable coverage ────────────────────────────
            if (!discount.stackable()) {
                eligibleItems.forEach(item -> nonStackableCovered.add(item.itemId()));
            }

            // ── 4. Reasoning ────────────────────────────────────────────────
            String itemNames = eligibleItems.stream()
                    .map(CartItem::name)
                    .reduce((a, b) -> a + ", " + b)
                    .orElse("all items");
            String capNote = applyResult.anyCapped()
                    ? String.format(" (capped at %s per item)", discount.maxCap())
                    : "";
            String description = String.format(
                    "[%s] Applied %s%% off to %s — saved %s%s",
                    discount.id(), discount.value().amount(), itemNames,
                    applyResult.totalSaved(), capNote);

            applied.add(new AppliedDiscount(discount.id(), description, applyResult.totalSaved()));
            log.append("✓ ").append(description).append("\n");
        }

        Money finalPrice  = sumRunningPrices(runningPrices);
        Money totalSaved  = applied.stream()
                .map(AppliedDiscount::amountSaved)
                .reduce(Money.ZERO, Money::add);

        String reasoning = log
                + "─────────────────────────────────────────────\n"
                + String.format("Original total : %s%n", originalPrice)
                + String.format("Total saved    : -%s%n", totalSaved)
                + String.format("Final payable  : %s%n", finalPrice);

        return new DiscountResult(originalPrice, finalPrice, applied, skipped, reasoning);
    }

    // ── Eligibility ─────────────────────────────────────────────────────────

    /**
     * Returns items whose constraints all pass and that are not blocked by a
     * previously applied non-stackable discount.
     */
    private List<CartItem> filterEligibleItems(
            Discount discount,
            Cart cart,
            Set<String> nonStackableCovered) {

        return cart.items().stream()
                .filter(item -> discount.constraints().isSatisfied(item, cart))
                .filter(item -> discount.stackable() || !nonStackableCovered.contains(item.itemId()))
                .toList();
    }

    // ── Amount calculation + per-item cap ────────────────────────────────────

    /**
     * For each eligible item: compute its raw saving, cap it individually to
     * {@code maxCap}, reduce its running price, and accumulate the total saved.
     *
     * @return An {@link ApplyResult} holding the total actual saving and whether
     *         any item's raw saving was capped.
     */
    private ApplyResult applyDiscountToItems(
            Discount discount,
            List<CartItem> eligibleItems,
            Map<String, Money> runningPrices) {

        Money   totalSaved = Money.ZERO;
        boolean anyCapped  = false;

        for (CartItem item : eligibleItems) {
            Money currentPrice = runningPrices.get(item.itemId());

            // Raw saving for this individual item
            Money itemRaw = switch (discount.value().kind()) {
                case PERCENTAGE -> currentPrice.percentage(discount.value().amount());
            };

            // Per-item cap
            Money itemActual = (discount.maxCap() != null)
                    ? Money.min(itemRaw, discount.maxCap())
                    : itemRaw;

            if (discount.maxCap() != null && itemRaw.isGreaterThan(discount.maxCap())) {
                anyCapped = true;
            }

            runningPrices.put(item.itemId(), currentPrice.subtract(itemActual));
            totalSaved = totalSaved.add(itemActual);
        }

        return new ApplyResult(totalSaved, anyCapped);
    }

    /** Carries the result of applying a discount across all eligible items. */
    private record ApplyResult(Money totalSaved, boolean anyCapped) {}

    // ── Helpers ──────────────────────────────────────────────────────────────

    private Map<String, Money> initialiseRunningPrices(Cart cart) {
        Map<String, Money> prices = new HashMap<>();
        cart.items().forEach(item -> prices.put(item.itemId(), item.lineTotal()));
        return prices;
    }

    private Money sumRunningPrices(Map<String, Money> runningPrices) {
        return runningPrices.values().stream().reduce(Money.ZERO, Money::add);
    }
}
