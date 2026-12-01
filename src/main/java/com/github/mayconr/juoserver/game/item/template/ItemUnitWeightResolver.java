package com.github.mayconr.juoserver.game.item.template;

import com.github.mayconr.juoserver.infrastructure.datafile.ItemTileInfo;
import com.github.mayconr.juoserver.infrastructure.datafile.UOFileReader;
import lombok.extern.slf4j.Slf4j;

import java.util.Optional;

/**
 * Resolves the weight of one unit of an item: the weight declared by the template wins; otherwise the
 * weight the client tiledata gives for the template graphic is used.
 */
@Slf4j
public final class ItemUnitWeightResolver {

    private final UOFileReader fileReader;

    public ItemUnitWeightResolver(UOFileReader fileReader) {
        this.fileReader = fileReader;
    }

    public int resolve(ItemTemplate template) {
        if (template.unitWeight() != null) {
            return template.unitWeight();
        }
        return tileWeight(template).orElseGet(() -> undefinedWeight(template));
    }

    private Optional<Integer> tileWeight(ItemTemplate template) {
        if (fileReader == null) {
            return Optional.empty();
        }
        return fileReader.getItemTileInfo(template.modelId()).map(ItemTileInfo::weight);
    }

    private static int undefinedWeight(ItemTemplate template) {
        // TODO define the weight of items whose template declares none and whose graphic is outside the tiledata
        log.debug("Item {} has no unit weight in its template or in the tiledata; using 0", template.name());
        return 0;
    }
}
