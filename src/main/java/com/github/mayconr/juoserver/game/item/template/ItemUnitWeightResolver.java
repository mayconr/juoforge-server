package com.github.mayconr.juoserver.game.item.template;

/** Resolves the gameplay weight of one unit from its template. */
public final class ItemUnitWeightResolver {
    public int resolve(ItemTemplate template) {
        return template.unitWeight() == null ? 0 : template.unitWeight();
    }
}
