package com.github.mayconr.juoserver.game.economy;

import com.github.mayconr.juoserver.game.economy.stock.StockEntry;
import com.github.mayconr.juoserver.game.model.VendorSession;
import com.github.mayconr.juoserver.game.model.VendorSessionItem;
import com.github.mayconr.juoserver.game.world.SerialGenerator;
import lombok.RequiredArgsConstructor;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RequiredArgsConstructor
public class VendorHandler {

    private final SerialGenerator serialGenerator;
    private final PricingStrategy pricingStrategy;

    public VendorSession createVendorSession(List<StockEntry> items) {
        final Map<Integer, VendorSessionItem> vendorSessionItems = new HashMap<>();
        for (StockEntry entry : items) {
            var price = pricingStrategy.calculate(entry, entry.getItemTemplate());
            var serial = serialGenerator.getNextVirtual();
            vendorSessionItems.put(serial, new VendorSessionItem(serial, price, entry));
        }
        return new VendorSession(vendorSessionItems);
    }
}
