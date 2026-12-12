package com.github.mayconr.juoserver.game.item;

import com.github.mayconr.juoserver.game.item.template.ItemTemplate;
import com.github.mayconr.juoserver.game.item.template.ItemUnitWeightResolver;
import com.github.mayconr.juoserver.infrastructure.template.JsonTemplateLoader;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class ItemUnitWeightResolverTest {
    @TempDir
    Path directory;

    private final ItemUnitWeightResolver resolver = new ItemUnitWeightResolver();

    @Test
    void usesTheWeightDeclaredByTheTemplate() throws Exception {
        assertEquals(3, resolver.resolve(load(",\"unitWeight\":3")));
    }

    @Test
    void keepsExplicitZero() throws Exception {
        assertEquals(0, resolver.resolve(load(",\"unitWeight\":0")));
    }

    @Test
    void defaultsToZeroWhenTheTemplateOmitsTheWeight() throws Exception {
        var template = load("");

        assertNull(template.unitWeight());
        assertEquals(0, resolver.resolve(template));
    }

    private ItemTemplate load(String weightField) throws Exception {
        Files.writeString(directory.resolve("items.json"), """
                [{"name":"gold_coin","displayName":"gold coins","modelId":3823%s}]
                """.formatted(weightField));
        return new JsonTemplateLoader<>(directory, ItemTemplate.class).load().get("gold_coin");
    }
}
