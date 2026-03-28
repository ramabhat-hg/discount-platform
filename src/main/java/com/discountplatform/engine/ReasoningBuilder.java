package com.discountplatform.engine;

import com.discountplatform.domain.CartItem;
import com.discountplatform.domain.Discount;
import com.discountplatform.domain.Money;

import java.util.List;

/**
 * Helper to build the human-readable audit trail and reasoning.
 */
public class ReasoningBuilder {

    private final StringBuilder log = new StringBuilder();

    public void addAppliedEntry(Discount discount, List<CartItem> items, Money totalSaved, boolean anyCapped) {
        String itemNames = items.stream()
                .map(CartItem::name)
                .reduce((a, b) -> a + ", " + b)
                .orElse("all items");

        String capNote = anyCapped
                ? discount.maxCap()
                        .map(cap -> String.format(" (capped at %s)", cap))
                        .orElse("")
                : "";

        String description = String.format(
                "[%s] Applied %s%% off to %s — saved %s%s",
                discount.id(), discount.value().amount(), itemNames,
                totalSaved, capNote);

        log.append("✓ ").append(description).append("\n");
    }

    public void addSkippedEntry(Discount discount, String reason) {
        log.append("✗ ").append(reason).append("\n");
    }

    public String buildFinalReasoning(Money originalPrice, Money totalSaved, Money finalPrice) {
        return log
                + "─────────────────────────────────────────────\n"
                + String.format("Original total : %s%n", originalPrice)
                + String.format("Total saved    : -%s%n", totalSaved)
                + String.format("Final payable  : %s%n", finalPrice);
    }

    @Override
    public String toString() {
        return log.toString();
    }
}
