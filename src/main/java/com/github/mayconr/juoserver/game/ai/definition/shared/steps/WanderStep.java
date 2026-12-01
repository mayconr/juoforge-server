package com.github.mayconr.juoserver.game.ai.definition.shared.steps;

import com.github.mayconr.juoserver.game.ai.actions.WalkAction;
import com.github.mayconr.juoserver.game.ai.definition.AIFlowContext;
import com.github.mayconr.juoserver.game.model.Direction;
import com.github.mayconr.juoserver.infrastructure.flow.AbstractFlowStep;
import com.github.mayconr.juoserver.infrastructure.flow.StepResult;

import java.util.concurrent.ThreadLocalRandom;

/**
 * Enqueues walk attempts at the configured interval. Each execution adds the elapsed
 * time from the AI context to an accumulator. When the accumulator reaches
 * {@code moveInterval} seconds, this step enqueues one {@link WalkAction} and resets
 * the accumulator. For example, an interval of {@code 2.0} produces a walk attempt
 * approximately every two seconds while this step runs.
 *
 * <p>{@code maxStepsPerDirection} limits consecutive walk attempts in the same direction.
 *
 * @param <T> the AI flow context type
 */
public class WanderStep<T extends AIFlowContext> extends AbstractFlowStep<T> {

    private static final Direction[] DIRECTIONS = Direction.values();
    private static final String ROUTE_KEY = "wander.route";

    private final double moveInterval;
    private final int maxStepsPerDirection;

    public WanderStep(double moveInterval, int maxStepsPerDirection) {
        super("WanderStep");
        if (maxStepsPerDirection < 1) {
            throw new IllegalArgumentException("Maximum steps per direction must be positive.");
        }
        this.moveInterval = moveInterval;
        this.maxStepsPerDirection = maxStepsPerDirection;
    }

    @Override
    public StepResult execute(AIFlowContext ctx) {
        double acc = ctx.getOrDefault("wander.acc", 0.0);
        acc += ctx.delta();

        if (acc < moveInterval) {
            ctx.set("wander.acc", acc);
            return StepResult.success();
        }

        ctx.set("wander.acc", 0.0);

        var route = ctx.get(ROUTE_KEY, WanderRoute.class);
        if (route == null || route.stepsRemaining() == 0) {
            route = chooseRoute(route);
        }

        ctx.enqueueAction(new WalkAction(ctx.npc(), route.direction()));
        ctx.set(ROUTE_KEY, new WanderRoute(route.direction(), route.stepsRemaining() - 1));
        return StepResult.success();
    }

    private WanderRoute chooseRoute(WanderRoute previous) {
        var random = ThreadLocalRandom.current();
        int directionIndex = previous == null
                ? random.nextInt(DIRECTIONS.length)
                : (previous.direction().ordinal() + random.nextInt(1, DIRECTIONS.length)) % DIRECTIONS.length;
        int steps = random.nextInt(maxStepsPerDirection) + 1;
        return new WanderRoute(DIRECTIONS[directionIndex], steps);
    }

    private record WanderRoute(Direction direction, int stepsRemaining) {
    }
}
