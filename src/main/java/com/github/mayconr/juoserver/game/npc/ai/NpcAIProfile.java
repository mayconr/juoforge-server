package com.github.mayconr.juoserver.game.npc.ai;

import com.github.mayconr.juoserver.game.model.BehaviorDefinition;
import com.github.mayconr.juoserver.infrastructure.template.BaseTemplate;
import java.util.List;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonAlias;

/**
 * Explicit AI parameters shared by NPC templates.
 *
 * @param hawkingMessages optional phrases a vendor picks at random when a player approaches;
 *                        plain text or a localization key in braces
 */
@JsonIgnoreProperties({"profile", "stockType"})
public record NpcAIProfile(String name, String ai, Integer activationRadius, Integer perceptionRadius,
                           @JsonAlias("radius") Integer speechRadius,
                           @JsonAlias("supports") List<String> speechTriggers,
                           List<String> hawkingMessages) implements BaseTemplate {
    public NpcAIProfile {
        if (name == null || name.isBlank()) throw new IllegalArgumentException("NPC AI profile name is required");
        if (ai == null || ai.isBlank()) throw new IllegalArgumentException("NPC AI profile type is required");
        new BehaviorDefinition(ai, activationRadius, perceptionRadius, speechRadius, speechTriggers, hawkingMessages);
        speechTriggers = speechTriggers == null ? List.of() : List.copyOf(speechTriggers);
        hawkingMessages = hawkingMessages == null ? List.of() : List.copyOf(hawkingMessages);
    }

    /** Profile without hawking messages. */
    public NpcAIProfile(String name, String ai, Integer activationRadius, Integer perceptionRadius,
                        Integer speechRadius, List<String> speechTriggers) {
        this(name, ai, activationRadius, perceptionRadius, speechRadius, speechTriggers, null);
    }

    public BehaviorDefinition behavior() {
        return new BehaviorDefinition(ai, activationRadius, perceptionRadius, speechRadius, speechTriggers,
                hawkingMessages);
    }
}
