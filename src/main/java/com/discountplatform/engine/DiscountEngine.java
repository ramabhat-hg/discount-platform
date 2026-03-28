package com.discountplatform.engine;

import com.discountplatform.domain.*;
import com.discountplatform.domain.constraint.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Entry point for the discount pricing engine.
 * Modularised version using helper components.
 */
public class DiscountEngine {

    private final EligibilityChecker eligibilityChecker = new EligibilityChecker();
    private final AmountCalculator amountCalculator = new AmountCalculator();
    private final CapEnforcer capEnforcer = new CapEnforcer();

    /**
     * Calculates the final pricing after applying all applicable discounts.
     *
     * @param cart            The customer's cart.
     * @param sortedDiscounts Discounts already filtered and sorted by the registry.
     * @return A {@link DiscountResult} with final price, audit trail, and reasoning.
     */
    public DiscountResult calculateDiscounts(Cart cart, List<Discount> sortedDiscounts) {
        Money originalPrice = cart.subtotal();

        Map<String, Money> runningPrices = initialiseRunningPrices(cart);
        Set<String> nonStackableCovered = new HashSet<>();

        List<AppliedDiscount> applied = new ArrayList<>();
        List<SkippedDiscount> skipped = new ArrayList<>();
        ReasoningBuilder reasoningBuilder = new ReasoningBuilder();

        for (Discount discount : sortedDiscounts) {

            // ── 1. Eligibility ──────────────────────────────────────────────
            List<CartItem> eligibleItems = eligibilityChecker.filterEligibleItems(
                    discount, cart, nonStackableCovered);

            if (eligibleItems.isEmpty()) {
                String reason = determineSkipReason(discount, cart);
                skipped.add(new SkippedDiscount(discount.id(), reason));
                reasoningBuilder.addSkippedEntry(discount, reason);
                continue;
            }

            // ── 2. Amount calculation + per-item cap ────────────────────────
            ApplyResult applyResult = applyDiscountToItems(discount, eligibleItems, runningPrices);

            // ── 3. Track non-stackable coverage ────────────────────────────
            if (!discount.stackable()) {
                eligibleItems.forEach(item -> nonStackableCovered.add(item.itemId()));
            }

            // ── 4. Reasoning ────────────────────────────────────────────────
            reasoningBuilder.addAppliedEntry(discount, eligibleItems, applyResult.totalSaved(), applyResult.anyCapped());
            applied.add(new AppliedDiscount(discount.id(), "Applied " + discount.id(), applyResult.totalSaved()));
        }

        Money finalPrice = sumRunningPrices(runningPrices);
        Money totalSaved = applied.stream()
                .map(AppliedDiscount::amountSaved)
                .reduce(Money.ZERO, Money::add);

        String reasoning = reasoningBuilder.buildFinalReasoning(originalPrice, totalSaved, finalPrice);

        return new DiscountResult(originalPrice, finalPrice, applied, skipped, reasoning);
    }

    private ApplyResult applyDiscountToItems(
            Discount discount,
            List<CartItem> eligibleItems,
            Map<String, Money> runningPrices) {

        // 1. Calculate each item's raw contribution and the total raw saved
        Map<String, Money> itemRawSavings = new HashMap<>();
        Money totalRawSaved = Money.ZERO;

        for (CartItem item : eligibleItems) {
            Money currentPrice = runningPrices.get(item.itemId());
            Money itemRaw = amountCalculator.calculateItemRawDiscount(discount, currentPrice);
            itemRawSavings.put(item.itemId(), itemRaw);
            totalRawSaved = totalRawSaved.add(itemRaw);
        }

        if (totalRawSaved.amountPaise() == 0) {
            return new ApplyResult(Money.ZERO, false);
        }

        // 2. Apply cap to the aggregate total
        Money totalActualSaved = capEnforcer.applyCap(totalRawSaved, discount.maxCap());
        boolean capped = capEnforcer.isCapped(totalRawSaved, discount.maxCap());

        // 3. Distribute actual savings back to items
        for (CartItem item : eligibleItems) {
            Money currentPrice = runningPrices.get(item.itemId());
            Money itemRaw = itemRawSavings.get(item.itemId());

            Money itemActual;
            if (!capped) {
                itemActual = itemRaw;
            } else {
                // Proportional share based on raw contribution: (totalActual * itemRaw) / totalRaw
                long sharePaise = (totalActualSaved.amountPaise() * itemRaw.amountPaise())
                        / totalRawSaved.amountPaise();
                itemActual = new Money(sharePaise);
            }

            runningPrices.put(item.itemId(), currentPrice.subtract(itemActual));
        }

        return new ApplyResult(totalActualSaved, capped);
    }

    private String determineSkipReason(Discount discount, Cart cart) {
        List<CartItem> constraintPass = cart.items().stream()
                .filter(item -> discount.constraints().isSatisfied(item, cart))
                .toList();

        if (!constraintPass.isEmpty() && !discount.stackable()) {
            return String.format("[%s] Skipped — non-stackable conflict with a previously applied discount on the same items.", discount.id());
        } else {
            return String.format("[%s] Skipped — no cart items satisfy the eligibility constraints.", discount.id());
        }
    }

    private record ApplyResult(Money totalSaved, boolean anyCapped) {}

    private Map<String, Money> initialiseRunningPrices(Cart cart) {
        Map<String, Money> prices = new HashMap<>();
        cart.items().forEach(item -> prices.put(item.itemId(), item.lineTotal()));
        return prices;
    }

    private Money sumRunningPrices(Map<String, Money> runningPrices) {
        return runningPrices.values().stream().reduce(Money.ZERO, Money::add);
    }
}
