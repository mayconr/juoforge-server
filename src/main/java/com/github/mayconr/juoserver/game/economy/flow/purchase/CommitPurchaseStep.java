package com.github.mayconr.juoserver.game.economy.flow.purchase;

import com.github.mayconr.juoserver.game.economy.stock.StockEntry;
import com.github.mayconr.juoserver.game.economy.stock.StockReservation;
import com.github.mayconr.juoserver.game.item.ItemCreationResult;
import com.github.mayconr.juoserver.game.item.ItemRequest;
import com.github.mayconr.juoserver.game.item.WorldItem;
import com.github.mayconr.juoserver.game.item.template.ItemTemplate;
import com.github.mayconr.juoserver.game.messaging.WorldMessage;
import com.github.mayconr.juoserver.game.model.ContainerItemTarget;
import com.github.mayconr.juoserver.game.wallet.Wallet;
import com.github.mayconr.juoserver.infrastructure.datafile.UOFileReader;
import com.github.mayconr.juoserver.infrastructure.flow.AbstractFlowStep;
import com.github.mayconr.juoserver.infrastructure.flow.StepResult;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Applies the three changes of a purchase as one operation: takes the region stock, charges the
 * gold and delivers the items. When any of them fails, the ones already applied are undone, so the
 * player never pays without receiving everything and the stock never loses units that were not sold.
 */
public class CommitPurchaseStep extends AbstractFlowStep<VendorPurchaseContext> {
    private final Wallet wallet;
    private final WorldItem items;
    private final UOFileReader fileReader;
    private final WorldMessage messages;

    public CommitPurchaseStep(Wallet wallet, WorldItem items, UOFileReader fileReader, WorldMessage messages) {
        super("commit-vendor-purchase");
        this.wallet = wallet;
        this.items = items;
        this.fileReader = fileReader;
        this.messages = messages;
    }

    @Override
    public StepResult execute(VendorPurchaseContext context) {
        var reservation = StockReservation.tryReserve(requestedStock(context));
        if (reservation.isEmpty()) {
            return ValidatePurchaseStockStep.rejectOutOfStock(messages, context);
        }
        if (!wallet.withdraw(context.getPlayer(), context.getTotalCost())) {
            reservation.get().release();
            return ValidateWalletBalanceStep.rejectPayment(messages, context);
        }
        return deliverOrRollBack(context, reservation.get());
    }

    private static Map<StockEntry, Integer> requestedStock(VendorPurchaseContext context) {
        Map<StockEntry, Integer> requested = new HashMap<>();
        context.getLines().forEach(line -> requested.merge(line.entry(), line.amount(), Math::addExact));
        return requested;
    }

    private StepResult deliverOrRollBack(VendorPurchaseContext context, StockReservation reservation) {
        try {
            var rejection = deliver(context);
            if (rejection.isEmpty()) {
                return StepResult.success();
            }
            rollBack(context, reservation);
            return rejectDelivery(context, rejection.get());
        } catch (RuntimeException e) {
            rollBack(context, reservation);
            throw e;
        }
    }

    /** Creates every item in the backpack, stopping at the first rejection. */
    private Optional<ItemCreationResult.Rejected> deliver(VendorPurchaseContext context) {
        var target = ContainerItemTarget.of(context.getBackpack(), options -> options.tryStack(false));
        for (var line : context.getLines()) {
            boolean stackable = isStackable(line.template());
            int count = stackable ? 1 : line.amount();
            var request = ItemRequest.byTemplate(line.template()).withAmount(stackable ? line.amount() : 1);
            for (int i = 0; i < count; i++) {
                switch (items.tryCreateItem(request, target)) {
                    case ItemCreationResult.Created created -> context.getItems().add(created.item());
                    case ItemCreationResult.Rejected rejected -> {
                        return Optional.of(rejected);
                    }
                }
            }
        }
        return Optional.empty();
    }

    private boolean isStackable(ItemTemplate template) {
        return fileReader != null && fileReader.isStackable(template.modelId());
    }

    /** Removes the items delivered so far, refunds the gold and returns the units to the stock. */
    private void rollBack(VendorPurchaseContext context, StockReservation reservation) {
        context.getItems().forEach(items::deleteItem);
        context.getItems().clear();
        wallet.deposit(context.getPlayer(), context.getTotalCost());
        reservation.release();
    }

    private StepResult rejectDelivery(VendorPurchaseContext context, ItemCreationResult.Rejected rejection) {
        messages.send(context.getPlayer(), rejection.displayMessage());
        return StepResult.failure(rejection.reason().code(), rejection.detail(), rejection.displayMessage());
    }
}
