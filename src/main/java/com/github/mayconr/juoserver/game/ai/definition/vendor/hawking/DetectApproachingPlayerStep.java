package com.github.mayconr.juoserver.game.ai.definition.vendor.hawking;

import com.github.mayconr.juoserver.game.ai.definition.vendor.VendorAIContext;
import com.github.mayconr.juoserver.game.model.UOPlayer;
import com.github.mayconr.juoserver.infrastructure.flow.AbstractFlowStep;
import com.github.mayconr.juoserver.infrastructure.flow.StepResult;

import java.util.Comparator;

/** Keeps the nearest connected, living player within the vendor's range, or none. */
public final class DetectApproachingPlayerStep extends AbstractFlowStep<VendorAIContext> {

    public DetectApproachingPlayerStep() {
        super("DetectApproachingPlayerStep");
    }

    @Override
    public StepResult execute(VendorAIContext context) {
        var hawking = context.hawking();
        var nearest = context.world().mobile()
                .getMobilesInRange(context.npc(), hawking.range(),
                        mobile -> mobile instanceof UOPlayer player && player.isConnected() && player.isAlive())
                .stream()
                .map(UOPlayer.class::cast)
                .min(Comparator.comparingInt(hawking::distanceTo))
                .orElse(null);
        hawking.updateNearbyPlayer(nearest);
        return StepResult.success();
    }
}
