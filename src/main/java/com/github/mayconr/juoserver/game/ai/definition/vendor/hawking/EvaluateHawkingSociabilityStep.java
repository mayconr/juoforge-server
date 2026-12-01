package com.github.mayconr.juoserver.game.ai.definition.vendor.hawking;

import com.github.mayconr.juoserver.game.ai.definition.vendor.VendorAIContext;
import com.github.mayconr.juoserver.game.model.Personality;
import com.github.mayconr.juoserver.infrastructure.flow.AbstractFlowStep;
import com.github.mayconr.juoserver.infrastructure.flow.StepResult;

import java.util.random.RandomGenerator;

public final class EvaluateHawkingSociabilityStep extends AbstractFlowStep<VendorAIContext> {
    private final RandomGenerator random;

    public EvaluateHawkingSociabilityStep() {
        this(RandomGenerator.getDefault());
    }

    public EvaluateHawkingSociabilityStep(RandomGenerator random) {
        super("EvaluateHawkingSociability");
        this.random = random;
    }

    @Override
    public StepResult execute(VendorAIContext context) {
        double sociability = Personality.orDefault(context.npc().getPersonality()).sociability();
        if (random.nextDouble() < sociability) {
            return StepResult.success();
        }

        context.hawking().declineAdvertisement();
        return StepResult.skip();
    }
}
