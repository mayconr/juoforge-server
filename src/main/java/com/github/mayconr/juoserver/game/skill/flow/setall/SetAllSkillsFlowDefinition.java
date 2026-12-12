package com.github.mayconr.juoserver.game.skill.flow.setall;

import com.github.mayconr.juoserver.game.skill.SkillModule;
import com.github.mayconr.juoserver.infrastructure.eventbus.EventBus;
import com.github.mayconr.juoserver.infrastructure.flow.Flow;
import com.github.mayconr.juoserver.infrastructure.flow.FlowFactory;

public final class SetAllSkillsFlowDefinition {
    private SetAllSkillsFlowDefinition() { }

    public static Flow<SetAllSkillsContext> build(SkillModule skills, EventBus events, double configuredCap) {
        return FlowFactory.<SetAllSkillsContext>builder()
                .step(new SetAllSkillsStep(skills, events, configuredCap))
                .build();
    }
}
