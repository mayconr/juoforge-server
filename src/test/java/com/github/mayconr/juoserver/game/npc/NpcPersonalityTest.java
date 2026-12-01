package com.github.mayconr.juoserver.game.npc;

import com.github.mayconr.juoserver.game.npc.template.NpcTemplate;
import com.github.mayconr.juoserver.game.model.Personality;
import com.github.mayconr.juoserver.game.model.PointInTheWorld;
import com.github.mayconr.juoserver.game.model.UOMobileData;
import com.github.mayconr.juoserver.game.model.UONpc;
import com.github.mayconr.juoserver.game.npc.stats.NpcStats;
import com.github.mayconr.juoserver.infrastructure.template.JsonTemplateLoader;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class NpcPersonalityTest {
    @TempDir
    Path directory;

    @Test
    void loadsInformedTraitsAndDefaultsTheOthersToNeutral() throws Exception {
        var template = loadTemplate(",\"personality\":{\"greed\":0.9,\"trust\":0.2,\"discipline\":1.0}");

        var personality = template.personality();

        assertEquals(0.9, personality.greed());
        assertEquals(0.2, personality.trust());
        assertEquals(1.0, personality.discipline());
        assertEquals(Personality.NEUTRAL, personality.courage());
        assertEquals(Personality.NEUTRAL, personality.loyalty());
    }

    @Test
    void generatesANewPersonalityForEachNpcWhenPersonalityIsOmitted() throws Exception {
        var template = loadTemplate("");
        var location = new PointInTheWorld(0, 0, 0);
        var stats = new NpcStats(10, 10, 10, 10, 10, 10);

        var first = new UONpc(template.toData(1, Map.of(), location, stats));
        var second = new UONpc(template.toData(2, Map.of(), location, stats));

        assertNotEquals(Personality.DEFAULT, first.getPersonality());
        assertNotEquals(first.getPersonality(), second.getPersonality());
        assertEquals(first.getPersonality(), new UONpc(first.toData()).getPersonality());
    }

    @ParameterizedTest
    @ValueSource(doubles = {-0.1, 1.01, Double.NaN})
    void rejectsTraitsOutsideTheRange(double value) {
        assertThrows(IllegalArgumentException.class,
                () -> new Personality(value, null, null, null, null, null, null, null, null, null));
    }

    @Test
    void copiesTheTemplatePersonalityToTheCreatedNpc() throws Exception {
        var template = loadTemplate(",\"personality\":{\"courage\":0.3,\"sociability\":0.8}");

        var data = template.toData(1, Map.of(), new PointInTheWorld(0, 0, 0), new NpcStats(10, 10, 10, 10, 10, 10));
        var npc = new UONpc(data);

        assertEquals(template.personality(), npc.getPersonality());
        assertEquals(0.3, npc.getPersonality().courage());
    }

    @Test
    void keepsThePersonalityWhenTheNpcIsSavedAndLoaded() {
        var personality = new Personality(0.3, 0.1, 0.9, 0.6, 0.3, 0.8, 0.2, 0.5, 0.6, 0.8);
        var data = new UOMobileData();
        data.setType("N");
        data.setPersonality(personality);

        var saved = new UONpc(data).toData();

        assertEquals(personality, new UONpc(saved).getPersonality());
    }

    @Test
    void npcsPersistedWithoutPersonalityGetTheDefault() {
        var data = new UOMobileData();
        data.setType("N");

        assertEquals(Personality.DEFAULT, new UONpc(data).getPersonality());
    }

    private NpcTemplate loadTemplate(String personalityField) throws Exception {
        Files.writeString(directory.resolve("npcs.json"), """
                [{"name":"miner","displayName":"Miner","modelId":400,"aiProfile":"vendor_ore"%s}]
                """.formatted(personalityField));
        return new JsonTemplateLoader<>(directory, NpcTemplate.class).load().get("miner");
    }
}
