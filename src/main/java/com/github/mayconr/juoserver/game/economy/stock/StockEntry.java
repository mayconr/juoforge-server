package com.github.mayconr.juoserver.game.economy.stock;

import com.github.mayconr.juoserver.game.item.template.ItemTemplate;
import lombok.Getter;

@Getter
public class StockEntry {
    private final ItemTemplate itemTemplate;
    private final int maxStock;
    private final double elasticity;

    private int currentStock;
    private int producedUnits;
    private int consumedUnits;

    public StockEntry(ItemTemplate itemTemplate,
                      int maxStock,
                      double elasticity,
                      int initialStock) {
        this.itemTemplate = itemTemplate;
        this.maxStock = maxStock;
        this.elasticity = elasticity;
        this.currentStock = initialStock;
    }

    public synchronized void increaseProduction(int amount) {
        if (amount <= 0) return;

        producedUnits += amount;
        currentStock = Math.min(maxStock, currentStock + amount);
    }

    public synchronized void increaseConsumption(int amount) {
        if (amount <= 0) return;

        consumedUnits += amount;
        currentStock = Math.max(0, currentStock - amount);
    }

    /**
     * Consumes the amount only when it is fully available, so the stock never goes below zero.
     *
     * @return {@code true} when the units were consumed; {@code false} when the amount is not positive or
     *         exceeds the current stock, leaving the entry unchanged
     */
    public synchronized boolean tryConsume(int amount) {
        if (amount <= 0 || amount > currentStock) return false;

        consumedUnits += amount;
        currentStock -= amount;
        return true;
    }

    /** Returns units taken by {@link #tryConsume(int)} that were not sold, undoing their consumption. */
    public synchronized void restore(int amount) {
        if (amount <= 0) return;

        consumedUnits -= amount;
        currentStock += amount;
    }

    public double getScarcityFactor() {
        if (maxStock == 0) return 1.0;
        return 1.0 - ((double) currentStock / maxStock);
    }
}
