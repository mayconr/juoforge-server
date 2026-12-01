package com.github.mayconr.juoserver.game.model;

import java.util.List;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonAlias;

/**
 * Resolved AI parameters of an NPC.
 *
 * @param hawkingMessages phrases a vendor says to a player that approaches; each one is plain text
 *                        or a localization key in braces, such as {@code "{vendor.greeting}"}
 */
// Accept the retired field when loading previously persisted NPCs.
@JsonIgnoreProperties({"profile", "stockType"})
public record BehaviorDefinition(String ai, Integer activationRadius, Integer perceptionRadius,
                                 @JsonAlias("radius") Integer speechRadius,
                                 @JsonAlias("supports") List<String> speechTriggers,
                                 List<String> hawkingMessages) {
    public BehaviorDefinition {
        validateRadius("activationRadius", activationRadius);
        validateRadius("perceptionRadius", perceptionRadius);
        validateRadius("speechRadius", speechRadius);
        speechTriggers = speechTriggers == null ? null : List.copyOf(speechTriggers);
        hawkingMessages = hawkingMessages == null ? null : List.copyOf(hawkingMessages);
    }

    public BehaviorDefinition(String ai, Integer activationRadius, Integer perceptionRadius, Integer speechRadius,
                              List<String> speechTriggers) {
        this(ai, activationRadius, perceptionRadius, speechRadius, speechTriggers, null);
    }

    private static void validateRadius(String field, Integer radius) {
        if (radius != null && radius < 0) throw new IllegalArgumentException("AI " + field + " must be non-negative");
    }

}
