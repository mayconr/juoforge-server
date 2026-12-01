package com.github.mayconr.juoserver.game.economy.flow.purchase;

import com.github.mayconr.juoserver.game.item.template.ItemUnitWeightResolver;
import com.github.mayconr.juoserver.infrastructure.flow.AbstractFlowStep;
import com.github.mayconr.juoserver.infrastructure.flow.StepResult;
import com.github.mayconr.juoserver.network.packet.VendorBuyRequest;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Turns the request into purchase lines, summing repeated items, and computes the total cost and
 * weight at the prices of the session. Changes nothing.
 */
public class ResolvePurchaseStep extends AbstractFlowStep<VendorPurchaseContext> {
    private final ItemUnitWeightResolver weights;

    public ResolvePurchaseStep(ItemUnitWeightResolver weights) {
        super("resolve-vendor-purchase");
        this.weights = weights;
    }

    @Override
    public StepResult execute(VendorPurchaseContext context) {
        var lines = toLines(context, sumAmounts(context.getRequest().getItems()));
        context.setLines(lines);
        context.setTotalCost(lines.stream().mapToInt(PurchaseLine::cost).reduce(0, Math::addExact));
        context.setTotalWeight(lines.stream().mapToInt(line -> line.weight(weights)).reduce(0, Math::addExact));
        return StepResult.success();
    }

    private static Map<Integer, Integer> sumAmounts(List<VendorBuyRequest.BuyItem> items) {
        Map<Integer, Integer> amounts = new LinkedHashMap<>();
        items.forEach(item -> amounts.merge(item.serialId(), item.amount(), Math::addExact));
        return amounts;
    }

    private static List<PurchaseLine> toLines(VendorPurchaseContext context, Map<Integer, Integer> amounts) {
        var sessionItems = context.getSession().items();
        return amounts.entrySet().stream()
                .map(amount -> new PurchaseLine(sessionItems.get(amount.getKey()), amount.getValue()))
                .toList();
    }
}
