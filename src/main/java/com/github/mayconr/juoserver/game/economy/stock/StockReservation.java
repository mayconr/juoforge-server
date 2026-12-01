package com.github.mayconr.juoserver.game.economy.stock;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Units taken from several stock entries as a single operation. Either every requested amount is
 * reserved or none is, so concurrent purchases cannot sell more than the region has.
 */
public final class StockReservation {

    private final Map<StockEntry, Integer> reserved;

    private StockReservation(Map<StockEntry, Integer> reserved) {
        this.reserved = Map.copyOf(reserved);
    }

    /**
     * Consumes the requested amount of each entry.
     *
     * @param requested amount per entry; amounts for the same entry must already be summed
     * @return the reservation, or empty when any entry lacks stock, in which case no entry is changed
     */
    public static Optional<StockReservation> tryReserve(Map<StockEntry, Integer> requested) {
        List<Map.Entry<StockEntry, Integer>> consumed = new ArrayList<>();
        for (var request : requested.entrySet()) {
            if (!request.getKey().tryConsume(request.getValue())) {
                consumed.forEach(entry -> entry.getKey().restore(entry.getValue()));
                return Optional.empty();
            }
            consumed.add(request);
        }
        return Optional.of(new StockReservation(requested));
    }

    /** Returns every reserved unit to its entry. */
    public void release() {
        reserved.forEach(StockEntry::restore);
    }
}
