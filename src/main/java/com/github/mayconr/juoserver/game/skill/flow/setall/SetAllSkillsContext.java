package com.github.mayconr.juoserver.game.skill.flow.setall;

import com.github.mayconr.juoserver.game.model.UOPlayer;
import com.github.mayconr.juoserver.game.skill.WorldSkill.SkillLimit;
import com.github.mayconr.juoserver.infrastructure.flow.AbstractSyncFlowContext;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public final class SetAllSkillsContext extends AbstractSyncFlowContext<Void> {
    private final UOPlayer player;
    private final SkillLimit limit;
}
