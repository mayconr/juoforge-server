package com.github.mayconr.juoserver.game.mobile.flow.setvitals;

import com.github.mayconr.juoserver.game.GamePlaySettings.Player.Limits;
import com.github.mayconr.juoserver.game.mobile.VitalType;
import com.github.mayconr.juoserver.game.model.UOMobile;
import com.github.mayconr.juoserver.game.model.UOPlayer;
import com.github.mayconr.juoserver.infrastructure.flow.AbstractSyncFlowContext;
import lombok.Getter;

@Getter
public final class SetVitalsContext extends AbstractSyncFlowContext<Void> {
    private static final int PROTOCOL_MAXIMUM = 0xFFFF;

    private final UOMobile mobile;
    private final VitalType type;
    private final int max;
    private final int value;

    public SetVitalsContext(UOMobile mobile, VitalType type, int max, int value, Limits limits) {
        this.mobile = mobile;
        this.type = type;
        int maximum = mobile instanceof UOPlayer ? playerMaximum(type, limits) : PROTOCOL_MAXIMUM;
        this.max = Math.clamp(max, 0, maximum);
        this.value = Math.clamp(value, 0, this.max);
    }

    private static int playerMaximum(VitalType type, Limits limits) {
        return switch (type) {
            case HITPOINTS -> limits.maxHitpoints();
            case STAMINA -> limits.maxStamina();
            case MANA -> limits.maxMana();
        };
    }
}
