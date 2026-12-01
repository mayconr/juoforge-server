package com.github.mayconr.juoserver.game.economy.flow.purchase;

import com.github.mayconr.juoserver.game.model.VendorSession;
import com.github.mayconr.juoserver.infrastructure.flow.AbstractFlowStep;
import com.github.mayconr.juoserver.infrastructure.flow.StepResult;
import com.github.mayconr.juoserver.network.packet.VendorBuyRequest;

/** Accepts only purchases of positive amounts of items listed in the player's open vendor session. */
public class ValidateVendorSessionStep extends AbstractFlowStep<VendorPurchaseContext> {
    public static final String INVALID_PURCHASE = "INVALID_PURCHASE";

    public ValidateVendorSessionStep() {
        super("validate-vendor-session");
    }

    @Override
    public StepResult execute(VendorPurchaseContext context) {
        var session = context.getSession();
        if (session == null) {
            return StepResult.failure(INVALID_PURCHASE, "Player has no vendor session");
        }
        var items = context.getRequest().getItems();
        if (items.isEmpty()) {
            return StepResult.failure(INVALID_PURCHASE, "Purchase has no items");
        }
        boolean valid = items.stream().allMatch(item -> isValid(session, item));
        return valid ? StepResult.success() : StepResult.failure(INVALID_PURCHASE,
                "Purchase has items outside the vendor session or non-positive amounts");
    }

    private static boolean isValid(VendorSession session, VendorBuyRequest.BuyItem item) {
        return item.amount() > 0 && session.items().containsKey(item.serialId());
    }
}
