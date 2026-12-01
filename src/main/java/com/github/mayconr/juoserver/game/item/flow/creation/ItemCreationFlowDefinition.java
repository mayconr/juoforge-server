package com.github.mayconr.juoserver.game.item.flow.creation;

import com.github.mayconr.juoserver.game.container.WorldContainer;
import com.github.mayconr.juoserver.game.item.ItemModule;
import com.github.mayconr.juoserver.game.mobile.WorldMobile;
import com.github.mayconr.juoserver.game.item.flow.creation.validation.PrepareCreatedItemBackpackWeightStep;
import com.github.mayconr.juoserver.game.mobile.shared.ValidateBackpackWeightStep;

import com.github.mayconr.juoserver.game.item.flow.creation.factory.CreateItemDataStep;
import com.github.mayconr.juoserver.game.item.flow.creation.factory.ApplyItemQualityStep;
import com.github.mayconr.juoserver.game.item.flow.creation.factory.CreateItemStep;
import com.github.mayconr.juoserver.game.item.flow.creation.notification.NotifyItemCreatedStep;
import com.github.mayconr.juoserver.game.item.flow.creation.options.ExecuteOptionsStep;
import com.github.mayconr.juoserver.game.item.flow.creation.placement.PlaceContainerItemStep;
import com.github.mayconr.juoserver.game.item.flow.creation.placement.PlaceEquippedItemStep;
import com.github.mayconr.juoserver.game.item.flow.creation.placement.PlaceGroundItemStep;
import com.github.mayconr.juoserver.game.item.flow.creation.placement.PlaceOrphanItemStep;
import com.github.mayconr.juoserver.game.item.flow.creation.template.ResolveItemTileDataStep;
import com.github.mayconr.juoserver.game.item.flow.creation.template.ResolveItemUnitWeightStep;
import com.github.mayconr.juoserver.game.item.template.ItemUnitWeightResolver;
import com.github.mayconr.juoserver.game.item.flow.creation.template.TemplateLoaderStep;
import com.github.mayconr.juoserver.game.item.flow.creation.validation.ValidateItemAmountStep;
import com.github.mayconr.juoserver.game.item.flow.creation.validation.ValidateItemCreation;
import com.github.mayconr.juoserver.game.model.ContainerItemTarget;
import com.github.mayconr.juoserver.game.model.EquipItemTarget;
import com.github.mayconr.juoserver.game.model.GroundItemTarget;
import com.github.mayconr.juoserver.game.model.OrphanItemTarget;
import com.github.mayconr.juoserver.game.world.context.FlowRegistryFactory.GameInfra;
import com.github.mayconr.juoserver.game.world.context.FlowRegistryFactory.GameTemplates;
import com.github.mayconr.juoserver.infrastructure.flow.Flow;
import com.github.mayconr.juoserver.infrastructure.flow.FlowBuilder;
import com.github.mayconr.juoserver.infrastructure.flow.FlowFactory;
import com.github.mayconr.juoserver.infrastructure.storage.WorldStorage;

public final class ItemCreationFlowDefinition {

    private ItemCreationFlowDefinition() {
    }

    public static Flow<ItemCreationContext> build(
            GameInfra infra,
            GameTemplates templates,
            WorldContainer containers,
            WorldMobile mobiles,
            ItemModule items
    ) {
        return FlowFactory.<ItemCreationContext>builder()
                .step(new ValidateItemCreation())
                .step(new ExecuteOptionsStep())
                .step(new TemplateLoaderStep(templates.itemByName(), templates.itemByModelId()))
                .step(new ResolveItemTileDataStep(infra.fileReader()))
                .step(new ResolveItemUnitWeightStep(new ItemUnitWeightResolver(infra.fileReader())))
                .step(new ValidateItemAmountStep())
                .step(new CreateItemDataStep(infra.serialGenerator()))
                .step(new ApplyItemQualityStep())
                .appendGroup("BackpackWeight", backpackWeightPhase(infra.storage(), containers, mobiles))
                .step(new CreateItemStep(infra.storage()))
                .appendGroup("Placement", placementPhase(infra.storage(), containers, items))
                .step(new NotifyItemCreatedStep(infra.eventBus()))
                .build();
    }

    private static FlowBuilder<ItemCreationContext> backpackWeightPhase(
            WorldStorage storage, WorldContainer containers, WorldMobile mobiles) {
        return FlowFactory.<ItemCreationContext>builder()
                .step(new PrepareCreatedItemBackpackWeightStep(storage))
                .step(new ValidateBackpackWeightStep<>(mobiles, containers), ctx -> ctx.getBackpackOwner() != null);
    }

    private static FlowBuilder<ItemCreationContext> placementPhase(
            WorldStorage storage, WorldContainer containers, ItemModule items) {
        return FlowFactory.<ItemCreationContext>builder()
                .step(new PlaceGroundItemStep(storage), ctx -> ctx.getTarget() instanceof GroundItemTarget)
                .step(new PlaceContainerItemStep(containers), ctx -> ctx.getTarget() instanceof ContainerItemTarget)
                .step(new PlaceEquippedItemStep(items), ctx -> ctx.getTarget() instanceof EquipItemTarget)
                .step(new PlaceOrphanItemStep(), ctx -> ctx.getTarget() instanceof OrphanItemTarget);
    }

}
