package com.github.mayconr.juoserver.game.skill.flow.set;

import com.github.mayconr.juoserver.game.model.SkillValue;
import com.github.mayconr.juoserver.game.model.event.SkillUpdated;
import com.github.mayconr.juoserver.infrastructure.eventbus.EventBus;
import com.github.mayconr.juoserver.infrastructure.flow.AbstractFlowStep;
import com.github.mayconr.juoserver.infrastructure.flow.StepResult;

import java.util.function.Function;

public final class SetSkillStep extends AbstractFlowStep<SetSkillContext> {
    private final EventBus events;
    private final Function<SetSkillContext, SkillValue> writeSkill;

    public SetSkillStep(EventBus events, Function<SetSkillContext, SkillValue> writeSkill) {
        super("set-skill");
        this.events = events;
        this.writeSkill = writeSkill;
    }

    @Override
    public StepResult execute(SetSkillContext context) {
        var skill = writeSkill.apply(context);
        context.complete(skill);
        if (context.getConfiguredCap() == null) {
            events.publish(new SkillUpdated(context.getPlayer(), skill));
        }
        return StepResult.success();
    }
}
