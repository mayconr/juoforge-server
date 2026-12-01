package com.github.mayconr.juoserver.game.economy.flow.purchase;

import com.github.mayconr.juoserver.game.container.WorldContainer;
import com.github.mayconr.juoserver.game.item.ItemCreationFailure;
import com.github.mayconr.juoserver.game.messaging.WorldMessage;
import com.github.mayconr.juoserver.game.mobile.WorldMobile;
import com.github.mayconr.juoserver.game.mobile.shared.ValidateBackpackWeightStep;
import com.github.mayconr.juoserver.infrastructure.flow.AbstractFlowStep;
import com.github.mayconr.juoserver.infrastructure.flow.StepResult;

/**
 * Checks that the backpack can hold the weight of every purchased item before anything is charged,
 * and keeps the backpack that will receive them.
 */
public class ValidateInventoryCapacityStep extends AbstractFlowStep<VendorPurchaseContext> {
    private final ValidateBackpackWeightStep<VendorPurchaseContext> backpackWeight;
    private final WorldContainer containers;
    private final WorldMessage messages;

    public ValidateInventoryCapacityStep(WorldMobile mobiles, WorldContainer containers, WorldMessage messages) {
        super("validate-inventory-capacity");
        this.backpackWeight = new ValidateBackpackWeightStep<>(mobiles, containers);
        this.containers = containers;
        this.messages = messages;
    }

    @Override
    public StepResult execute(VendorPurchaseContext context) {
        var result = backpackWeight.execute(context);
        if (result.flowFailed()) {
            return warnOverweight(context, result);
        }
        containers.getContainerBySerialId(context.getPlayer().getBackpack()).ifPresent(context::setBackpack);
        return result;
    }

    private StepResult warnOverweight(VendorPurchaseContext context, StepResult result) {
        var overweight = ItemCreationFailure.BACKPACK_OVERWEIGHT;
        if (overweight.code().equals(result.code())) {
            messages.send(context.getPlayer(), overweight.displayMessage());
            return StepResult.failure(result.code(), result.reason(), overweight.displayMessage());
        }
        return result;
    }
}
