package com.github.mayconr.juoserver.game.model;

import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@EqualsAndHashCode(callSuper = true)
@Data
public class UONpc extends UOMobile {
    private int speechHue;
    private int speechFont;
    private BehaviorDefinition behavior;
    private String stockType;
    private List<String> roles;
    private Personality personality;

    public UONpc(UOMobileData data) {
        super(data);
        this.speechHue = data.getSpeechHue();
        this.speechFont = data.getSpeechFont();
        this.behavior = data.getBehavior();
        this.stockType = data.getStockType();
        this.roles = data.getRoles();
        this.personality = Personality.orDefault(data.getPersonality());
    }

    @Override
    protected void populateData(UOMobileData data) {
        super.populateData(data);
        data.setSpeechHue(speechHue);
        data.setSpeechFont(speechFont);
        data.setBehavior(behavior);
        data.setStockType(stockType);
        data.setRoles(roles);
        data.setPersonality(personality);
    }
}
