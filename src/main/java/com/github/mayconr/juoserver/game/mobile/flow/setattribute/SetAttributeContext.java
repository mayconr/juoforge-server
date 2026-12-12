package com.github.mayconr.juoserver.game.mobile.flow.setattribute;

import com.github.mayconr.juoserver.game.GamePlaySettings.Player.Limits;
import com.github.mayconr.juoserver.game.mobile.MobileAttribute;
import com.github.mayconr.juoserver.game.mobile.shared.MobileStatusContext;
import com.github.mayconr.juoserver.game.model.UOMobile;
import com.github.mayconr.juoserver.game.model.UOPlayer;
import com.github.mayconr.juoserver.infrastructure.flow.AbstractSyncFlowContext;
import lombok.Getter;

@Getter
public final class SetAttributeContext extends AbstractSyncFlowContext<Void> implements MobileStatusContext {
    private final UOMobile mobile;
    private final MobileAttribute attribute;
    private final int value;

    public SetAttributeContext(UOMobile mobile, MobileAttribute attribute, int value, Limits limits) {
        this.mobile = mobile;
        this.attribute = attribute;
        this.value = mobile instanceof UOPlayer ? Math.min(value, maximum(attribute, limits)) : value;
    }

    private static int maximum(MobileAttribute attribute, Limits limits) {
        return switch (attribute) {
            case STR -> limits.maxStrength();
            case DEX -> limits.maxDexterity();
            case INT -> limits.maxIntelligence();
        };
    }
}
