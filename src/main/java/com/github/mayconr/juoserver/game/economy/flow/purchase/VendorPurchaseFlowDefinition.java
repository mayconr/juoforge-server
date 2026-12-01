package com.github.mayconr.juoserver.game.economy.flow.purchase;

import com.github.mayconr.juoserver.game.container.WorldContainer;
import com.github.mayconr.juoserver.game.item.WorldItem;
import com.github.mayconr.juoserver.game.item.template.ItemUnitWeightResolver;
import com.github.mayconr.juoserver.game.messaging.WorldMessage;
import com.github.mayconr.juoserver.game.mobile.WorldMobile;
import com.github.mayconr.juoserver.game.wallet.Wallet;
import com.github.mayconr.juoserver.infrastructure.datafile.UOFileReader;
import com.github.mayconr.juoserver.infrastructure.eventbus.EventBus;
import com.github.mayconr.juoserver.infrastructure.flow.Flow;
import com.github.mayconr.juoserver.infrastructure.flow.FlowFactory;

/**
 * Vendor purchase: every check runs before anything changes, and {@link CommitPurchaseStep} applies
 * stock, payment and delivery together, undoing them when one fails.
 */
public final class VendorPurchaseFlowDefinition {
    private VendorPurchaseFlowDefinition() {}

    public static Flow<VendorPurchaseContext> build(Wallet wallet, WorldItem items, WorldContainer containers,
                                                    WorldMobile mobiles, EventBus events, UOFileReader fileReader,
                                                    WorldMessage messages) {
        return FlowFactory.<VendorPurchaseContext>builder()
                .step(new ValidateVendorSessionStep())
                .step(new ResolvePurchaseStep(new ItemUnitWeightResolver(fileReader)))
                .step(new ValidatePurchaseStockStep(messages))
                .step(new ValidateWalletBalanceStep(wallet, messages))
                .step(new ValidateInventoryCapacityStep(mobiles, containers, messages))
                .step(new CommitPurchaseStep(wallet, items, fileReader, messages))
                .step(new CloseVendorSessionStep())
                .step(new NotifyPurchaseCompletedStep(events))
                .build();
    }
}
