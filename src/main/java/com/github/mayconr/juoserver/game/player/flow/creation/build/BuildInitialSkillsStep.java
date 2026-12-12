package com.github.mayconr.juoserver.game.player.flow.creation.build;

import com.github.mayconr.juoserver.game.GamePlaySettings;
import com.github.mayconr.juoserver.game.player.flow.creation.PlayerCreationContext;
import com.github.mayconr.juoserver.game.model.SkillValue;
import com.github.mayconr.juoserver.infrastructure.flow.AbstractFlowStep;
import com.github.mayconr.juoserver.infrastructure.flow.StepResult;

import java.util.Map;

public class BuildInitialSkillsStep extends AbstractFlowStep<PlayerCreationContext> {

    private final GamePlaySettings settings;

    public BuildInitialSkillsStep(GamePlaySettings settings) {
        super("BuildInitialSkills");
        this.settings = settings;
    }

    @Override
    public StepResult execute(PlayerCreationContext context) {
        var c = context.getCharacter();

        // TODO validate supported skills
        var skills = Map.of(c.getSkill1(), SkillValue.of(c.getSkill1(), c.getSkill1Value(), settings.player().limits().maxSkill()),
                c.getSkill2(), SkillValue.of(c.getSkill2(), c.getSkill2Value(), settings.player().limits().maxSkill()),
                c.getSkill3(), SkillValue.of(c.getSkill3(), c.getSkill3Value(), settings.player().limits().maxSkill()));

        context.setSkills(skills);
        return StepResult.success();
    }
}
