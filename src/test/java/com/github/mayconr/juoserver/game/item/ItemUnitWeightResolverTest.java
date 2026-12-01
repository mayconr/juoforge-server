package com.github.mayconr.juoserver.game.item;

import com.github.mayconr.juoserver.game.item.template.ItemTemplate;
import com.github.mayconr.juoserver.game.item.template.ItemUnitWeightResolver;
import com.github.mayconr.juoserver.infrastructure.datafile.ItemTileInfo;
import com.github.mayconr.juoserver.infrastructure.datafile.UOFileReader;
import com.github.mayconr.juoserver.infrastructure.template.JsonTemplateLoader;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ItemUnitWeightResolverTest {
    private static final int MODEL = 0xF60;

    @TempDir
    Path directory;

    private final UOFileReader fileReader = mock(UOFileReader.class);
    private final ItemUnitWeightResolver resolver = new ItemUnitWeightResolver(fileReader);

    @Test
    void usesTheWeightDeclaredByTheTemplate() throws Exception {
        var template = load(",\"unitWeight\":3");

        assertEquals(3, resolver.resolve(template));
        verify(fileReader, never()).getItemTileInfo(MODEL);
    }

    @Test
    void declaredZeroIsKeptInsteadOfTheTiledataWeight() throws Exception {
        when(fileReader.getItemTileInfo(MODEL)).thenReturn(Optional.of(tile(6)));

        assertEquals(0, resolver.resolve(load(",\"unitWeight\":0")));
    }

    @Test
    void fallsBackToTheTiledataWeightWhenTheTemplateDeclaresNone() throws Exception {
        when(fileReader.getItemTileInfo(MODEL)).thenReturn(Optional.of(tile(6)));
        var template = load("");

        assertNull(template.unitWeight());
        assertEquals(6, resolver.resolve(template));
    }

    @Test
    void usesZeroWhenNeitherTheTemplateNorTheTiledataHaveAWeight() throws Exception {
        when(fileReader.getItemTileInfo(MODEL)).thenReturn(Optional.empty());

        assertEquals(0, resolver.resolve(load("")));
        assertEquals(0, new ItemUnitWeightResolver(null).resolve(load("")));
    }

    private ItemTemplate load(String weightField) throws Exception {
        Files.writeString(directory.resolve("items.json"), """
                [{"name":"longsword","displayName":"longsword","modelId":%d%s}]
                """.formatted(MODEL, weightField));
        return new JsonTemplateLoader<>(directory, ItemTemplate.class).load().get("longsword");
    }

    private static ItemTileInfo tile(int weight) {
        return new ItemTileInfo(MODEL, "longsword", false, Set.of(), weight, 1, 0, 0, 0, 0, 0, 0);
    }
}
