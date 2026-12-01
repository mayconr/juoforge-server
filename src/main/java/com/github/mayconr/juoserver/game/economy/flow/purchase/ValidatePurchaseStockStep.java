package com.github.mayconr.juoserver.game.economy.flow.purchase;

import com.github.mayconr.juoserver.game.messaging.WorldMessage;
import com.github.mayconr.juoserver.game.model.event.message.MessageContent;
import com.github.mayconr.juoserver.infrastructure.flow.AbstractFlowStep;
import com.github.mayconr.juoserver.infrastructure.flow.StepResult;

/**
 * Revalidates the region stock at confirmation time, without taking it. {@link CommitPurchaseStep}
 * takes the units atomically, which also covers stock sold between this check and the commit.
 */
public class ValidatePurchaseStockStep extends AbstractFlowStep<VendorPurchaseContext> {
    public static final String OUT_OF_STOCK = "OUT_OF_STOCK";
    public static final String OUT_OF_STOCK_MESSAGE = "vendor.purchase.out_of_stock";

    private final WorldMessage messages;

    public ValidatePurchaseStockStep(WorldMessage messages) {
        super("validate-vendor-stock");
        this.messages = messages;
    }

    @Override
    public StepResult execute(VendorPurchaseContext context) {
        boolean available = context.getLines().stream()
                .allMatch(line -> line.amount() <= line.entry().getCurrentStock());
        return available ? StepResult.success() : rejectOutOfStock(messages, context);
    }

    /** Tells the player, in their language, that the region has no more stock for the purchase. */
    static StepResult rejectOutOfStock(WorldMessage messages, VendorPurchaseContext context) {
        messages.send(context.getPlayer(), MessageContent.localized(OUT_OF_STOCK_MESSAGE));
        return StepResult.failure(OUT_OF_STOCK, "Requested amount exceeds the region stock", OUT_OF_STOCK_MESSAGE);
    }
}
