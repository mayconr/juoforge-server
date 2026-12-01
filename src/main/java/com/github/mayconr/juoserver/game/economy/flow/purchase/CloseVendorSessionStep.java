package com.github.mayconr.juoserver.game.economy.flow.purchase;

import com.github.mayconr.juoserver.infrastructure.flow.AbstractFlowStep;
import com.github.mayconr.juoserver.infrastructure.flow.StepResult;

/** Ends the vendor session once the purchase is committed, so its prices cannot be reused. */
public class CloseVendorSessionStep extends AbstractFlowStep<VendorPurchaseContext> {

    public CloseVendorSessionStep() {
        super("close-vendor-session");
    }

    @Override
    public StepResult execute(VendorPurchaseContext context) {
        context.getPlayer().setVendorSession(null);
        return StepResult.success();
    }
}
