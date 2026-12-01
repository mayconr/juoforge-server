package com.github.mayconr.juoserver.game.ai.definition.vendor.steps;

import com.github.mayconr.juoserver.game.ai.actions.SellListAction;
import com.github.mayconr.juoserver.game.ai.actions.SpeechAction;
import com.github.mayconr.juoserver.game.ai.definition.vendor.VendorAIContext;
import com.github.mayconr.juoserver.game.economy.stock.StockEntry;
import com.github.mayconr.juoserver.game.model.event.message.PlainTextMessageContent;
import com.github.mayconr.juoserver.infrastructure.flow.AbstractFlowStep;
import com.github.mayconr.juoserver.infrastructure.flow.StepResult;

import java.util.List;
import java.util.Optional;

public final class OfferVendorStockStep extends AbstractFlowStep<VendorAIContext> {
    public OfferVendorStockStep() {
        super("OfferVendorStock");
    }

    @Override
    public StepResult execute(VendorAIContext context) {
        var buyer = context.takePendingBuyer();
        if (buyer == null) {
            return StepResult.skip();
        }

        var entries = findStock(context);
        if (entries.isEmpty()) {
            context.enqueueAction(new SpeechAction(
                    context.npc(), buyer, new PlainTextMessageContent("I have nothing to sell")
            ));
        } else {
            context.enqueueAction(new SellListAction(context.npc(), buyer, entries));
        }
        return StepResult.stop();
    }

    private List<StockEntry> findStock(VendorAIContext context) {
        var npc = context.npc();
        var world = context.world();
        var region = world.map().getRegion(npc)
                .orElseThrow(() -> new IllegalStateException("Region not found for npc [" + npc.getId() + "]"));
        var economy = world.economy();
        return world.item().getItemsTemplate(context.getStockType()).stream()
                .map(template -> economy.getStockEntry(template, region))
                .flatMap(Optional::stream)
                .toList();
    }
}
