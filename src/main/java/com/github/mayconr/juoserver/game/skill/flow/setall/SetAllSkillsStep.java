package com.github.mayconr.juoserver.game.skill.flow.setall;

import com.github.mayconr.juoserver.game.model.Skill;
import com.github.mayconr.juoserver.game.model.SkillValue;
import com.github.mayconr.juoserver.game.model.UOPlayer;
import com.github.mayconr.juoserver.game.model.event.SkillUpdated;
import com.github.mayconr.juoserver.game.skill.SkillModule;
import com.github.mayconr.juoserver.infrastructure.eventbus.EventBus;
import com.github.mayconr.juoserver.infrastructure.flow.AbstractFlowStep;
import com.github.mayconr.juoserver.infrastructure.flow.StepResult;

import java.util.ArrayList;
import java.util.List;

final class SetAllSkillsStep extends AbstractFlowStep<SetAllSkillsContext> {
    private final SkillModule skills;
    private final EventBus events;
    private final double configuredCap;

    SetAllSkillsStep(SkillModule skills, EventBus events, double configuredCap) {
        super("set-all-skills");
        this.skills = skills;
        this.events = events;
        this.configuredCap = configuredCap;
    }

    @Override
    public StepResult execute(SetAllSkillsContext context) {
        double value = switch (context.getLimit()) {
            case MIN -> 0;
            case MAX -> configuredCap;
        };
        var player = context.getPlayer();
        for (var skill : setSkills(player, value)) {
            events.publish(new SkillUpdated(player, skill));
        }
        return StepResult.success();
    }

    private List<SkillValue> setSkills(UOPlayer player, double value) {
        var updated = new ArrayList<SkillValue>();
        synchronized (player.getSkills()) {
            for (Skill skill : Skill.values()) {
                updated.add(skills.setSkill(player, skill.getId(), value, configuredCap));
            }
        }
        return updated;
    }
}
