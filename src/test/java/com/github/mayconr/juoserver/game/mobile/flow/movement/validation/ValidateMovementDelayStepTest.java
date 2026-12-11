package com.github.mayconr.juoserver.game.mobile.flow.movement.validation;

import com.github.mayconr.juoserver.game.GamePlaySettings;
import com.github.mayconr.juoserver.game.mobile.MobileModuleImpl;
import com.github.mayconr.juoserver.game.mobile.WorldMobile;
import com.github.mayconr.juoserver.game.mobile.flow.movement.MovementContext;
import com.github.mayconr.juoserver.game.mobile.flow.movement.MovementContext.MoveIntent;
import com.github.mayconr.juoserver.game.model.Direction;
import com.github.mayconr.juoserver.game.model.UOMobileData;
import com.github.mayconr.juoserver.game.model.UOPlayer;
import com.github.mayconr.juoserver.infrastructure.flow.ResultStatus;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ValidateMovementDelayStepTest {
    private final WorldMobile mobiles = new MobileModuleImpl(null, null, null, new GamePlaySettings());
    private final ValidateMovementDelayStep step = new ValidateMovementDelayStep(mobiles);
    private final UOPlayer player = new UOPlayer(new UOMobileData());

    @Test
    void turnsDoNotConsumeMovementTime() {
        for (int i = 0; i < 10; i++) {
            assertTrue(validate(MoveIntent.TURN));
        }

        assertNull(mobiles.getProperty(player, ValidateMovementDelayStep.MOVEMENT_CLOCK, true));
        assertTrue(validate(MoveIntent.FORWARD));
    }

    @Test
    void stepRightAfterTurnIsAccepted() {
        assertTrue(validate(MoveIntent.FORWARD));
        assertTrue(validate(MoveIntent.TURN));
        assertTrue(validate(MoveIntent.FORWARD));
    }

    @Test
    void creditAbsorbsStepsDeliveredTogetherButLimitsTheBurst() {
        // Running on foot advances the clock 180ms per step: drift and credit cover three steps.
        assertTrue(validate(MoveIntent.FORWARD));
        assertTrue(validate(MoveIntent.FORWARD));
        assertTrue(validate(MoveIntent.FORWARD));

        assertFalse(validate(MoveIntent.FORWARD));
    }

    private boolean validate(MoveIntent intent) {
        var context = MovementContext.of(player, Direction.EAST, true);
        context.setMoveIntent(intent);
        return step.execute(context).status() == ResultStatus.SUCCESS;
    }
}
