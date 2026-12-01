package com.github.mayconr.juoserver.game.item;

import com.github.mayconr.juoserver.infrastructure.flow.Flow;
import com.github.mayconr.juoserver.game.model.UOMobile;
import com.github.mayconr.juoserver.game.model.UOItemData;
import com.github.mayconr.juoserver.game.model.UOItem;
import com.github.mayconr.juoserver.game.model.UOContainer;
import com.github.mayconr.juoserver.game.model.ItemLocation;
import com.github.mayconr.juoserver.game.mobile.WorldMobile;
import com.github.mayconr.juoserver.game.container.WorldContainer;
import com.github.mayconr.juoserver.game.container.ContainerModuleImpl;
import com.github.mayconr.juoserver.game.item.ItemModule;
import com.github.mayconr.juoserver.game.item.flow.creation.*;
import com.github.mayconr.juoserver.game.item.flow.creation.template.TemplateLoaderStep;
import com.github.mayconr.juoserver.game.item.template.ItemTemplate;
import com.github.mayconr.juoserver.game.model.ItemTarget;
import com.github.mayconr.juoserver.game.world.SerialGenerator;
import com.github.mayconr.juoserver.game.world.ModuleOperationException;
import com.github.mayconr.juoserver.game.world.context.*;
import com.github.mayconr.juoserver.game.world.context.FlowRegistryFactory.*;
import com.github.mayconr.juoserver.infrastructure.datafile.UOFileReader;
import com.github.mayconr.juoserver.infrastructure.eventbus.EventBus;
import com.github.mayconr.juoserver.infrastructure.storage.WorldStorage;
import com.github.mayconr.juoserver.infrastructure.template.InMemoryTemplateRegistry;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ItemCreationTemplateTest {
    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void backpackCapacityIsCheckedBeforeCreatingOrNotifying(boolean overweight) {
        var containers = mock(WorldContainer.class);
        var mobiles = mock(WorldMobile.class);
        var mobile = mock(UOMobile.class);
        var backpack = mock(UOContainer.class);
        when(backpack.getSerialId()).thenReturn(100);
        when(backpack.getCurrentLocation()).thenReturn(ItemLocation.equipped(42));
        when(mobile.getBackpack()).thenReturn(100);
        when(storage.getMobile(42)).thenReturn(java.util.Optional.of(mobile));
        when(containers.getContainerBySerialId(100)).thenReturn(java.util.Optional.of(backpack));
        when(containers.getContentsWeight(backpack)).thenReturn(overweight ? 61L : 60L);
        when(mobiles.calculateMaxWeight(mobile)).thenReturn(80);
        var template = mock(ItemTemplate.class);
        when(template.unitWeight()).thenReturn(5);
        var data = new UOItemData();
        when(template.toData(anyInt())).thenReturn(data);
        var item = mock(UOItem.class);
        when(storage.createItem(data)).thenReturn(item);
        when(containers.addItem(eq(backpack), eq(item), anyBoolean(), anyBoolean())).thenReturn(item);
        var fileReader = mock(UOFileReader.class);
        when(fileReader.isStackable(anyInt())).thenReturn(true);
        var flow = ItemCreationFlowDefinition.build(
                GameInfra.builder().storage(storage).eventBus(events).serialGenerator(serials)
                        .fileReader(fileReader).build(),
                GameTemplates.builder().itemByName(names).itemByModelId(models).build(), containers, mobiles, mock(ItemModule.class));
        var result = flow.execute(new ItemCreationContext(ItemRequest.byTemplate(template).withAmount(4), ItemTarget.container(backpack)));
        if (overweight) {
            assertEquals("BACKPACK_OVERWEIGHT", result.code());
            verify(storage, never()).createItem(any());
            verify(containers, never()).addItem(any(), any(), anyBoolean(), anyBoolean());
            verifyNoInteractions(events);
        } else {
            assertTrue(result.flowSucceeded());
            verify(storage).createItem(data);
            verify(containers).addItem(eq(backpack), eq(item), anyBoolean(), anyBoolean());
        }
    }

    private final InMemoryTemplateRegistry<String, ItemTemplate> names =
            new InMemoryTemplateRegistry<>(List.of(), ItemTemplate::name);
    private final InMemoryTemplateRegistry<Integer, ItemTemplate> models =
            new InMemoryTemplateRegistry<>(List.of(), ItemTemplate::modelId);
    private final WorldStorage storage = mock(WorldStorage.class);
    private final EventBus events = mock(EventBus.class);
    private final SerialGenerator serials = mock(SerialGenerator.class);

    private Flow<ItemCreationContext> flow() {
        return ItemCreationFlowDefinition.build(GameInfra.builder().storage(storage).eventBus(events)
                        .serialGenerator(serials).build(),
                GameTemplates.builder().itemByName(names).itemByModelId(models).build(),
                new ContainerModuleImpl(storage, new ContainerHandler(events, storage)),
                mock(WorldMobile.class), mock(ItemModule.class));
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void missingNameOrModelReturnsExplicitFailureWithoutCreatingItem(boolean byName) {
        var request = byName ? ItemRequest.byName("missing_item") : ItemRequest.byModelId(999);

        var result = flow().execute(new ItemCreationContext(request, ItemTarget.orphan()));

        assertTrue(result.flowFailed());
        assertEquals("ITEM_TEMPLATE_NOT_FOUND", result.code());
        assertEquals("{item.template_not_found}", result.displayMessage());
        assertTrue(result.reason().contains(byName ? "missing_item" : "999"));
        verifyNoInteractions(storage, events, serials);
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void bothModuleOverloadsPreserveTemplateFailure(boolean withOptions) {
        var registry = new DefaultFlowRegistry();
        registry.register("create-item", flow(), ItemCreationContext.class);
        var module = new ItemModuleImpl(storage, null, null);
        module.initialize(DefaultModuleContext.builder()
                .flowFacade(DefaultFlowFacade.builder().registry(registry).build()).build());
        clearInvocations(storage);
        var request = ItemRequest.byName("missing_item");

        var error = assertThrows(ModuleOperationException.class, () -> {
            if (withOptions) {
                module.tryCreateItem(request, ItemTarget.orphan(), options -> options.renderOnCreate(false)).orThrow();
            } else {
                module.tryCreateItem(request, ItemTarget.orphan()).orThrow();
            }
        });

        assertEquals("ITEM_TEMPLATE_NOT_FOUND", error.getCode());
        assertEquals("createItem", error.getOperation());
        assertEquals("{item.template_not_found}", error.getDisplayMessage());
        assertTrue(error.getMessage().contains("missing_item"));
        verifyNoInteractions(storage, events, serials);
    }

    @Test
    void explicitTemplateIsResolvedWithoutRegistryLookup() {
        var template = mock(ItemTemplate.class);
        var context = new ItemCreationContext(ItemRequest.byTemplate(template), ItemTarget.orphan());

        assertTrue(new TemplateLoaderStep(names, models).execute(context).flowSucceeded());
        assertSame(template, context.getTemplate());
    }
}
