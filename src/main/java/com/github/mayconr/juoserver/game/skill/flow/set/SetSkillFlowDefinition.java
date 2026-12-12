package com.github.mayconr.juoserver.game.skill.flow.set;

import com.github.mayconr.juoserver.game.model.SkillValue;
import com.github.mayconr.juoserver.infrastructure.eventbus.EventBus;
import com.github.mayconr.juoserver.infrastructure.flow.Flow;
import com.github.mayconr.juoserver.infrastructure.flow.FlowFactory;

import java.util.function.Function;

public final class SetSkillFlowDefinition {
    private SetSkillFlowDefinition() { }

    public static Flow<SetSkillContext> build(EventBus events, Function<SetSkillContext, SkillValue> writeSkill) {
        return FlowFactory.<SetSkillContext>builder()
                .step(new ValidateSetSkillStep())
                .step(new SetSkillStep(events, writeSkill))
                .build();
    }
}
