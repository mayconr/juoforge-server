package com.github.mayconr.juoserver.game.economy;

import com.github.mayconr.juoserver.game.container.WorldContainer;
import com.github.mayconr.juoserver.game.economy.flow.purchase.ValidatePurchaseStockStep;
import com.github.mayconr.juoserver.game.economy.flow.purchase.ValidateVendorSessionStep;
import com.github.mayconr.juoserver.game.economy.flow.purchase.ValidateWalletBalanceStep;
import com.github.mayconr.juoserver.game.economy.flow.purchase.VendorPurchaseContext;
import com.github.mayconr.juoserver.game.economy.flow.purchase.VendorPurchaseFlowDefinition;
import com.github.mayconr.juoserver.game.economy.stock.StockEntry;
import com.github.mayconr.juoserver.game.item.ItemCreationFailure;
import com.github.mayconr.juoserver.game.item.ItemCreationResult;
import com.github.mayconr.juoserver.game.item.ItemRequest;
import com.github.mayconr.juoserver.game.item.WorldItem;
import com.github.mayconr.juoserver.game.item.template.ItemTemplate;
import com.github.mayconr.juoserver.game.messaging.WorldMessage;
import com.github.mayconr.juoserver.game.mobile.WorldMobile;
import com.github.mayconr.juoserver.game.model.UOContainer;
import com.github.mayconr.juoserver.game.model.UOItem;
import com.github.mayconr.juoserver.game.model.UOPlayer;
import com.github.mayconr.juoserver.game.model.VendorSession;
import com.github.mayconr.juoserver.game.model.VendorSessionItem;
import com.github.mayconr.juoserver.game.model.event.VendorPurchaseCompleted;
import com.github.mayconr.juoserver.game.model.event.message.MessageContent;
import com.github.mayconr.juoserver.game.wallet.Wallet;
import com.github.mayconr.juoserver.infrastructure.datafile.UOFileReader;
import com.github.mayconr.juoserver.infrastructure.eventbus.EventBus;
import com.github.mayconr.juoserver.infrastructure.flow.StepResult;
import com.github.mayconr.juoserver.network.packet.VendorBuyRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class VendorPurchaseFlowTest {
    private static final int BACKPACK = 99;
    private static final int SERIAL = 123;
    private static final int PRICE = 10;

    private final Wallet wallet = mock(Wallet.class);
    private final WorldItem items = mock(WorldItem.class);
    private final WorldContainer containers = mock(WorldContainer.class);
    private final WorldMobile mobiles = mock(WorldMobile.class);
    private final EventBus events = mock(EventBus.class);
    private final UOFileReader fileReader = mock(UOFileReader.class);
    private final WorldMessage messages = mock(WorldMessage.class);
    private final UOPlayer player = mock(UOPlayer.class);
    private final UOContainer backpack = mock(UOContainer.class);
    private final VendorBuyRequest request = mock(VendorBuyRequest.class);
    private final ItemTemplate template = mock(ItemTemplate.class);
    private final StockEntry stock = new StockEntry(template, 10, 1, 3);
    private final VendorSession session = new VendorSession(Map.of(SERIAL, new VendorSessionItem(SERIAL, PRICE, stock)));

    @BeforeEach
    void setUp() {
        when(player.getBackpack()).thenReturn(BACKPACK);
        when(containers.getContainerBySerialId(BACKPACK)).thenReturn(Optional.of(backpack));
        when(mobiles.calculateMaxWeight(player)).thenReturn(400);
        when(wallet.getBalance(player)).thenReturn(1000);
        when(wallet.withdraw(any(), anyInt())).thenReturn(true);
        when(items.tryCreateItem(any(), any())).thenAnswer(invocation -> created());
    }

    @Test
    void chargesDeliversEachUnitAndConsumesStock() {
        buy(2);

        var result = execute(session);

        assertTrue(result.flowSucceeded());
        verify(wallet).withdraw(player, 20);
        verify(items, times(2)).tryCreateItem(argThat(itemRequest -> itemRequest.amount() == 1), any());
        assertEquals(1, stock.getCurrentStock());
        assertEquals(2, stock.getConsumedUnits());
        verify(player).setVendorSession(null);
        verify(events).publish(any(VendorPurchaseCompleted.class));
        verifyNoInteractions(messages);
    }

    @Test
    void deliversStackableGraphicAsSingleStack() {
        when(template.modelId()).thenReturn(0x1BF2);
        when(fileReader.isStackable(0x1BF2)).thenReturn(true);
        buy(3);

        execute(session);

        verify(items).tryCreateItem(argThat(itemRequest -> itemRequest.amount() == 3), any());
    }

    @Test
    void rejectsPurchaseWithoutSession() {
        buy(1);

        var result = execute(null);

        assertEquals(ValidateVendorSessionStep.INVALID_PURCHASE, result.code());
        verifyNoInteractions(wallet, items);
    }

    @Test
    void rejectsItemsOutsideTheSession() {
        when(request.getItems()).thenReturn(List.of(new VendorBuyRequest.BuyItem(999, 1)));

        var result = execute(session);

        assertEquals(ValidateVendorSessionStep.INVALID_PURCHASE, result.code());
        verifyNoInteractions(wallet, items);
    }

    @Test
    void warnsWhenThePurchaseExceedsTheRegionStock() {
        buy(4);

        var result = execute(session);

        assertEquals(ValidatePurchaseStockStep.OUT_OF_STOCK, result.code());
        verify(messages).send(player, MessageContent.localized(ValidatePurchaseStockStep.OUT_OF_STOCK_MESSAGE));
        verify(wallet, never()).withdraw(any(), anyInt());
        assertEquals(3, stock.getCurrentStock());
    }

    @Test
    void sumsRepeatedItemsBeforeCheckingTheStock() {
        when(request.getItems()).thenReturn(List.of(
                new VendorBuyRequest.BuyItem(SERIAL, 2),
                new VendorBuyRequest.BuyItem(SERIAL, 2)
        ));

        var result = execute(session);

        assertEquals(ValidatePurchaseStockStep.OUT_OF_STOCK, result.code());
    }

    @Test
    void warnsWhenThePlayerCannotAffordThePurchase() {
        when(wallet.getBalance(player)).thenReturn(19);
        buy(2);

        var result = execute(session);

        assertEquals(ValidateWalletBalanceStep.PAYMENT_FAILED, result.code());
        verify(messages).send(player, MessageContent.localized(ValidateWalletBalanceStep.PAYMENT_FAILED_MESSAGE));
        verify(wallet, never()).withdraw(any(), anyInt());
        assertEquals(3, stock.getCurrentStock());
    }

    @Test
    void warnsWhenTheBackpackCannotHoldThePurchase() {
        when(template.unitWeight()).thenReturn(10);
        when(containers.getContentsWeight(backpack)).thenReturn(390L);
        buy(2);

        var result = execute(session);

        var overweight = ItemCreationFailure.BACKPACK_OVERWEIGHT;
        assertEquals(overweight.code(), result.code());
        verify(messages).send(player, overweight.displayMessage());
        verify(wallet, never()).withdraw(any(), anyInt());
    }

    @Test
    void returnsTheStockWhenTheWithdrawalFails() {
        when(wallet.withdraw(player, 20)).thenReturn(false);
        buy(2);

        var result = execute(session);

        assertEquals(ValidateWalletBalanceStep.PAYMENT_FAILED, result.code());
        assertEquals(3, stock.getCurrentStock());
        assertEquals(0, stock.getConsumedUnits());
        verifyNoInteractions(items);
    }

    @Test
    void undoesEverythingWhenADeliveryIsRejected() {
        var first = mock(UOItem.class);
        var rejection = new ItemCreationResult.Rejected(ItemCreationFailure.BACKPACK_OVERWEIGHT, "too heavy");
        when(items.tryCreateItem(any(), any())).thenReturn(new ItemCreationResult.Created(first), rejection);
        buy(2);

        var result = execute(session);

        assertEquals(ItemCreationFailure.BACKPACK_OVERWEIGHT.code(), result.code());
        verify(items).deleteItem(first);
        verify(wallet).deposit(player, 20);
        verify(messages).send(player, rejection.displayMessage());
        assertEquals(3, stock.getCurrentStock());
        assertEquals(0, stock.getConsumedUnits());
        verify(player, never()).setVendorSession(any());
        verifyNoInteractions(events);
    }

    @Test
    void undoesEverythingWhenADeliveryThrows() {
        var first = mock(UOItem.class);
        when(items.tryCreateItem(any(), any()))
                .thenReturn(new ItemCreationResult.Created(first))
                .thenThrow(new IllegalStateException("storage unavailable"));
        buy(2);

        var result = execute(session);

        assertTrue(result.flowFailed());
        verify(items).deleteItem(first);
        verify(wallet).deposit(player, 20);
        assertEquals(3, stock.getCurrentStock());
    }

    private void buy(int amount) {
        when(request.getItems()).thenReturn(List.of(new VendorBuyRequest.BuyItem(SERIAL, amount)));
    }

    private StepResult execute(VendorSession vendorSession) {
        return VendorPurchaseFlowDefinition.build(wallet, items, containers, mobiles, events, fileReader, messages)
                .execute(new VendorPurchaseContext(player, request, vendorSession));
    }

    private static ItemCreationResult created() {
        return new ItemCreationResult.Created(mock(UOItem.class));
    }
}
