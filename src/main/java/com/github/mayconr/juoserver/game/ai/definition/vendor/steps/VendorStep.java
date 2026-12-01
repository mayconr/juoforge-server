package com.github.mayconr.juoserver.game.ai.definition.vendor.steps;

import com.github.mayconr.juoserver.game.ai.definition.vendor.VendorAIContext;
import com.github.mayconr.juoserver.game.model.UOPlayer;
import com.github.mayconr.juoserver.game.model.event.MobileSpeech;
import com.github.mayconr.juoserver.infrastructure.flow.AbstractFlowStep;
import com.github.mayconr.juoserver.infrastructure.flow.StepResult;

public class VendorStep extends AbstractFlowStep<VendorAIContext> {

    public VendorStep() {
        super("vendor");
    }

    @Override
    public StepResult execute(VendorAIContext context) {
        var speech = context.peekEvent(MobileSpeech.class);
        if (speech == null || speech.message() == null || !"buy".equalsIgnoreCase(speech.message().strip())) {
            return StepResult.skip();
        }

        speech = context.pollEvent(MobileSpeech.class);
        if (speech == null || !(speech.mobile() instanceof UOPlayer buyer) || !context.canInteractWith(buyer)) {
            return StepResult.skip();
        }

        context.requestPurchase(buyer);
        return StepResult.success();
    }
}
