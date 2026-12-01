package com.github.mayconr.juoserver.game.ai.definition.vendor.steps;

import com.github.mayconr.juoserver.game.ai.definition.vendor.VendorAIContext;
import com.github.mayconr.juoserver.infrastructure.flow.AbstractFlowStep;
import com.github.mayconr.juoserver.infrastructure.flow.StepResult;

public final class MaintainCustomerFocusStep extends AbstractFlowStep<VendorAIContext> {
    public MaintainCustomerFocusStep() {
        super("MaintainCustomerFocus");
    }

    @Override
    public StepResult execute(VendorAIContext context) {
        var customer = context.getCustomer();
        if (context.canInteractWith(customer)) {
            context.discardSpeech(speech -> speech.mobile().getSerialId() != customer.getSerialId());
        } else {
            context.clearCustomer();
        }
        return StepResult.success();
    }
}
