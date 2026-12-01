package com.github.mayconr.juoserver.game.npc;

import com.github.mayconr.juoserver.game.npc.ai.NpcAIProfile;
import com.github.mayconr.juoserver.game.npc.template.NpcTemplate;
import com.github.mayconr.juoserver.game.model.BehaviorDefinition;
import com.github.mayconr.juoserver.game.npc.ai.NpcAIProfileResolver;
import com.github.mayconr.juoserver.infrastructure.template.JsonTemplateLoader;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class NpcAIProfileHawkingMessagesTest {
    @TempDir
    Path directory;

    @Test
    void loadsHawkingMessagesFromTheProfileJson() throws Exception {
        Files.writeString(directory.resolve("ai.json"), """
                [{"name":"vendor_ore","ai":"DIALOGUE_REACTIVE",
                  "hawkingMessages":["{vendor.ore.greeting}","Fresh ore!"]}]
                """);

        var profile = new JsonTemplateLoader<>(directory, NpcAIProfile.class).load().get("vendor_ore");

        assertEquals(List.of("{vendor.ore.greeting}", "Fresh ore!"), profile.behavior().hawkingMessages());
    }

    @Test
    void defaultsToNoMessagesWhenOmitted() throws Exception {
        Files.writeString(directory.resolve("ai.json"), """
                [{"name":"vendor_ore","ai":"DIALOGUE_REACTIVE"}]
                """);

        var profile = new JsonTemplateLoader<>(directory, NpcAIProfile.class).load().get("vendor_ore");

        assertEquals(List.of(), profile.behavior().hawkingMessages());
    }

    @Test
    void inlineMessagesOverrideTheProfile() {
        var profile = new NpcAIProfile("vendor_ore", "DIALOGUE_REACTIVE", 24, null, 3, List.of("buy"),
                List.of("From profile"));
        var resolver = new NpcAIProfileResolver(List.of(profile));
        var npc = mock(NpcTemplate.class);
        when(npc.aiProfile()).thenReturn("vendor_ore");

        assertEquals(List.of("From profile"), resolver.resolve(npc).hawkingMessages());

        when(npc.behavior()).thenReturn(new BehaviorDefinition(null, null, null, null, null, List.of("Inline")));
        assertEquals(List.of("Inline"), resolver.resolve(npc).hawkingMessages());
    }
}
