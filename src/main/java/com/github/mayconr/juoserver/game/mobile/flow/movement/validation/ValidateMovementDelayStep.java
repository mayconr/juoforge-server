package com.github.mayconr.juoserver.game.mobile.flow.movement.validation;

import com.github.mayconr.juoserver.game.mobile.WorldMobile;
import com.github.mayconr.juoserver.game.mobile.flow.movement.MovementContext;
import com.github.mayconr.juoserver.game.mobile.flow.movement.MovementContext.MoveIntent;
import com.github.mayconr.juoserver.game.model.UOMobile;
import com.github.mayconr.juoserver.game.model.UONpc;
import com.github.mayconr.juoserver.infrastructure.flow.AbstractFlowStep;
import com.github.mayconr.juoserver.infrastructure.flow.StepResult;

/**
 * Validates movement speed.
 * <p>
 * NPCs need a dexterity-based delay between steps. Players are checked against a movement
 * clock: each step advances it by the step cadence and turns cost nothing. A player may be up
 * to {@link #MAX_CREDIT_MILLIS} ahead of the clock and may carry up to {@link #MAX_DRIFT_MILLIS}
 * of lateness, so network jitter and steps delivered together are accepted while the sustained
 * rate stays limited by the cadence.
 */
public class ValidateMovementDelayStep extends AbstractFlowStep<MovementContext> {

    public static final String LAST_MOVE_TIME = "MOVEMENT.LAST_MOVE_TIME";
    public static final String MOVEMENT_CLOCK = "MOVEMENT.CLOCK";
    static final long MAX_CREDIT_MILLIS = 200;
    static final long MAX_DRIFT_MILLIS = 200;
    private static final int MOUNTED_CADENCE = 80;//ms
    private static final int UNMOUNTED_CADENCE = 180;//ms
    private static final int WALKING_EXTRA_DELAY = 30;//ms
    private static final int MAX_MOVEMENT_DEXTERITY = 100;
    private static final int MAX_WALKING_DEXTERITY = 40;
    private static final long NPC_DELAY_SCALE_MILLIS = 180;

    private final WorldMobile mobiles;

    public ValidateMovementDelayStep(WorldMobile mobiles) {
        super("ValidateMovementDelay");
        this.mobiles = mobiles;
    }

    @Override
    public StepResult execute(MovementContext context) {
        final long now = System.currentTimeMillis();
        if (context.getMobile() instanceof UONpc npc) {
            return validateNpc(context, npc, now);
        }
        return validatePlayer(context, context.getMobile(), now);
    }

    private StepResult validateNpc(MovementContext context, UONpc npc, long now) {
        if (npc.getDexterity() <= 0) {
            return StepResult.failure("NPC cannot move with zero or negative dexterity");
        }

        final long elapsed = now - mobiles.getProperty(npc, LAST_MOVE_TIME, 0L, true);
        final long delay = npcDelay(npc);
        if (elapsed < delay) {
            return StepResult.failure("Movement delay has been reached. elapsed " + elapsed
                    + " accepted " + delay + " for npc " + npc.getName());
        }

        context.setRunning(npc.getDexterity() > MAX_WALKING_DEXTERITY);
        mobiles.setProperty(npc, LAST_MOVE_TIME, now, true);
        return StepResult.success();
    }

    private long npcDelay(UONpc npc) {
        int dexterity = Math.clamp(npc.getDexterity(), 1, MAX_MOVEMENT_DEXTERITY);
        return Math.ceilDiv(NPC_DELAY_SCALE_MILLIS * (MAX_MOVEMENT_DEXTERITY - dexterity), dexterity);
    }

    private StepResult validatePlayer(MovementContext context, UOMobile mobile, long now) {
        // A turn does not change the location, so it does not consume movement time.
        if (context.getMoveIntent() == MoveIntent.TURN) {
            return StepResult.success();
        }

        final long storedClock = mobiles.getProperty(mobile, MOVEMENT_CLOCK, 0L, true);
        final long clock = Math.max(storedClock, now - MAX_DRIFT_MILLIS);
        final long ahead = clock - now;
        if (ahead > MAX_CREDIT_MILLIS) {
            return StepResult.failure("Movement delay has been reached. ahead " + ahead
                    + "ms, accepted " + MAX_CREDIT_MILLIS + "ms for player " + mobile.getName());
        }

        mobiles.setProperty(mobile, MOVEMENT_CLOCK, clock + stepCadence(mobile, context.isRunning()), true);
        return StepResult.success();
    }

    private long stepCadence(UOMobile mobile, boolean running) {
        int cadence = mobile.isMounted() ? MOUNTED_CADENCE : UNMOUNTED_CADENCE;
        return cadence + (running ? 0 : WALKING_EXTRA_DELAY);
    }
}
