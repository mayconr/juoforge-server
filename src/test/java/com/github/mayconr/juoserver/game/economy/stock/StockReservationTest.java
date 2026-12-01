package com.github.mayconr.juoserver.game.economy.stock;

import com.github.mayconr.juoserver.game.item.template.ItemTemplate;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

class StockReservationTest {

    @Test
    void consumesEveryRequestedAmount() {
        var ore = stock(5);
        var tool = stock(2);

        var reservation = StockReservation.tryReserve(Map.of(ore, 3, tool, 2));

        assertTrue(reservation.isPresent());
        assertEquals(2, ore.getCurrentStock());
        assertEquals(0, tool.getCurrentStock());
        assertEquals(3, ore.getConsumedUnits());
    }

    @Test
    void leavesEveryEntryUnchangedWhenOneLacksStock() {
        var ore = stock(5);
        var tool = stock(1);
        var requested = new LinkedHashMap<StockEntry, Integer>();
        requested.put(ore, 3);
        requested.put(tool, 2);

        var reservation = StockReservation.tryReserve(requested);

        assertTrue(reservation.isEmpty());
        assertEquals(5, ore.getCurrentStock());
        assertEquals(0, ore.getConsumedUnits());
        assertEquals(1, tool.getCurrentStock());
    }

    @Test
    void releaseReturnsReservedUnits() {
        var ore = stock(5);

        StockReservation.tryReserve(Map.of(ore, 4)).orElseThrow().release();

        assertEquals(5, ore.getCurrentStock());
        assertEquals(0, ore.getConsumedUnits());
    }

    @Test
    void concurrentReservationsNeverExceedTheStock() throws Exception {
        var ore = stock(10);
        ExecutorService executor = Executors.newFixedThreadPool(8);
        var start = new CountDownLatch(1);
        List<Future<Boolean>> attempts = new ArrayList<>();
        for (int i = 0; i < 40; i++) {
            attempts.add(executor.submit(() -> {
                start.await();
                return StockReservation.tryReserve(Map.of(ore, 1)).isPresent();
            }));
        }

        start.countDown();
        int reserved = 0;
        for (var attempt : attempts) {
            reserved += attempt.get() ? 1 : 0;
        }
        executor.shutdown();

        assertTrue(executor.awaitTermination(5, TimeUnit.SECONDS));
        assertEquals(10, reserved);
        assertEquals(0, ore.getCurrentStock());
    }

    private static StockEntry stock(int amount) {
        return new StockEntry(mock(ItemTemplate.class), 100, 1, amount);
    }
}
