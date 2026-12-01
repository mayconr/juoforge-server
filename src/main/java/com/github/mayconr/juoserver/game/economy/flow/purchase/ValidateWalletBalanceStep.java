package com.github.mayconr.juoserver.game.economy.flow.purchase;

import com.github.mayconr.juoserver.game.messaging.WorldMessage;
import com.github.mayconr.juoserver.game.model.event.message.MessageContent;
import com.github.mayconr.juoserver.game.wallet.Wallet;
import com.github.mayconr.juoserver.infrastructure.flow.AbstractFlowStep;
import com.github.mayconr.juoserver.infrastructure.flow.StepResult;

/** Checks, without charging, that the player can pay the total cost of the purchase. */
public class ValidateWalletBalanceStep extends AbstractFlowStep<VendorPurchaseContext> {
    public static final String PAYMENT_FAILED = "PAYMENT_FAILED";
    public static final String PAYMENT_FAILED_MESSAGE = "vendor.purchase.payment_failed";

    private final Wallet wallet;
    private final WorldMessage messages;

    public ValidateWalletBalanceStep(Wallet wallet, WorldMessage messages) {
        super("validate-wallet-balance");
        this.wallet = wallet;
        this.messages = messages;
    }

    @Override
    public StepResult execute(VendorPurchaseContext context) {
        boolean affordable = wallet.getBalance(context.getPlayer()) >= context.getTotalCost();
        return affordable ? StepResult.success() : rejectPayment(messages, context);
    }

    /** Tells the player, in their language, that the purchase could not be paid. */
    static StepResult rejectPayment(WorldMessage messages, VendorPurchaseContext context) {
        messages.send(context.getPlayer(), MessageContent.localized(PAYMENT_FAILED_MESSAGE));
        return StepResult.failure(PAYMENT_FAILED, "Purchase could not be paid", PAYMENT_FAILED_MESSAGE);
    }
}
