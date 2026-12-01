package com.github.mayconr.juoserver.game.ai.definition.vendor.hawking;

import com.github.mayconr.juoserver.game.ai.actions.WalkAction;
import com.github.mayconr.juoserver.game.ai.definition.vendor.VendorAIContext;
import com.github.mayconr.juoserver.game.model.Direction;
import com.github.mayconr.juoserver.game.model.UONpc;
import com.github.mayconr.juoserver.infrastructure.datafile.UOFileReader;
import com.github.mayconr.juoserver.infrastructure.flow.AbstractFlowStep;
import com.github.mayconr.juoserver.infrastructure.flow.StepResult;

/**
 * Walks one tile straight toward the approaching player per execution, up to
 * {@link VendorAIContext.HawkingContext#MAX_APPROACH_STEPS} tiles. There is no pathfinding: when
 * the next tile is blocked, the approach to this player is aborted.
 */
public final class ApproachPlayerStep extends AbstractFlowStep<VendorAIContext> {
    private final UOFileReader fileReader;

    public ApproachPlayerStep(UOFileReader fileReader) {
        super("ApproachPlayerStep");
        this.fileReader = fileReader;
    }

    @Override
    public StepResult execute(VendorAIContext context) {
        var hawking = context.hawking();
        var npc = context.npc();
        var player = hawking.nearbyPlayer();
        var direction = Direction.fromDelta(player.getX() - npc.getX(), player.getY() - npc.getY());
        if (isBlocked(npc, direction)) {
            hawking.abortApproach();
            return StepResult.skip();
        }
        context.enqueueAction(new WalkAction(npc, direction));
        hawking.countApproachStep();
        return StepResult.success();
    }

    private boolean isBlocked(UONpc npc, Direction direction) {
        var walkZ = fileReader.resolveWalkZ(npc, direction);
        int x = npc.getX() + direction.getDx();
        int y = npc.getY() + direction.getDy();
        return walkZ.isEmpty() || fileReader.hasBlockingCollision(npc, x, y, walkZ.getAsInt());
    }
}
