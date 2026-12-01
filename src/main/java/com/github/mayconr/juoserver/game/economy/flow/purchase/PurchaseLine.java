package com.github.mayconr.juoserver.game.economy.flow.purchase;

import com.github.mayconr.juoserver.game.economy.stock.StockEntry;
import com.github.mayconr.juoserver.game.item.template.ItemTemplate;
import com.github.mayconr.juoserver.game.item.template.ItemUnitWeightResolver;
import com.github.mayconr.juoserver.game.model.VendorSessionItem;

/**
 * One item of a purchase, with the amounts requested for it already summed.
 *
 * @param item   session item, holding the price shown to the player and its region stock
 * @param amount total units requested
 */
public record PurchaseLine(VendorSessionItem item, int amount) {

    public StockEntry entry() {
        return item.entry();
    }

    public ItemTemplate template() {
        return item.entry().getItemTemplate();
    }

    public int cost() {
        return Math.multiplyExact(item.price(), amount);
    }

    public int weight(ItemUnitWeightResolver weights) {
        return Math.multiplyExact(weights.resolve(template()), amount);
    }
}
