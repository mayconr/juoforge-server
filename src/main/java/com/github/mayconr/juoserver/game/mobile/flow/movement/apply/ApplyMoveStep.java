package com.github.mayconr.juoserver.game.mobile.flow.movement.apply;

import com.github.mayconr.juoserver.game.mobile.flow.movement.MovementContext;
import com.github.mayconr.juoserver.game.model.PointInTheWorld;
import com.github.mayconr.juoserver.game.model.UOMobile;
import com.github.mayconr.juoserver.game.model.UOPlayer;
import com.github.mayconr.juoserver.infrastructure.flow.AbstractFlowStep;
import com.github.mayconr.juoserver.infrastructure.flow.StepResult;
import com.github.mayconr.juoserver.infrastructure.storage.WorldStorage;

/**
 * Applies an accepted step: direction, running state, location and spatial index.
 * For players it also advances the expected walk sequence.
 */
public class ApplyMoveStep extends AbstractFlowStep<MovementContext> {

    private final WorldStorage storage;

    public ApplyMoveStep(WorldStorage storage) {
        super("ApplyMoveStep");
        this.storage = storage;
    }

    @Override
    public StepResult execute(MovementContext context) {
        final var mobile = context.getMobile();
        final var to = new PointInTheWorld(context.getTargetLocation());

        synchronized (mobile) {
            final var from = new PointInTheWorld(mobile);
            context.setFrom(from);
            mobile.setDirection(context.getDirection());
            mobile.setRunning(context.isRunning());
            mobile.setLocation(to);
            advanceMovementSequence(mobile);
            storage.mobiles().updateLocation(mobile, from, to);
        }

        return StepResult.success();
    }

    private void advanceMovementSequence(UOMobile mobile) {
        if (mobile instanceof UOPlayer player) {
            player.movementSequence((player.movementSequence() + 1) & 0xFF);
        }
    }
}
