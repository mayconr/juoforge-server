package com.github.mayconr.juoserver.game.npc;

import com.github.mayconr.juoserver.game.model.Layer;
import com.github.mayconr.juoserver.game.model.UOContainer;
import com.github.mayconr.juoserver.game.model.UOItem;
import com.github.mayconr.juoserver.game.model.UONpc;
import com.github.mayconr.juoserver.game.model.UOPlayer;
import com.github.mayconr.juoserver.game.npc.flow.removal.NpcRemovalContext;
import com.github.mayconr.juoserver.game.world.context.ModuleContext;
import com.github.mayconr.juoserver.infrastructure.storage.item.Items;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class NpcRemovalRequesterTest {
    @Test
    void passesPlayerAndProcessToRemovalFlow() {
        var flows = mock(ModuleContext.FlowFacade.class);
        var moduleContext = mock(ModuleContext.class);
        when(moduleContext.flows()).thenReturn(flows);
        var module = new NpcModuleImpl(mock(Items.class));
        module.initialize(moduleContext);
        var npc = mock(UONpc.class);
        var requesters = List.of(new NpcRequester.Player(mock(UOPlayer.class)),
                new NpcRequester.AsyncProcess("cleanup"));

        for (var requester : requesters) {
            module.removeNpc(requester, npc);
        }

        var contexts = ArgumentCaptor.forClass(NpcRemovalContext.class);
        verify(flows, times(2)).execute(contexts.capture());
        for (int i = 0; i < requesters.size(); i++) {
            assertSame(requesters.get(i), contexts.getAllValues().get(i).getRequester());
            assertSame(npc, contexts.getAllValues().get(i).getNpc());
        }
        assertThrows(NullPointerException.class, () -> module.removeNpc(null, npc));
    }

    @Test
    void npcModuleRemovesBackpackContentsBeforeDespawningDeadNpc() {
        var items = mock(Items.class);
        var flows = mock(ModuleContext.FlowFacade.class);
        var moduleContext = mock(ModuleContext.class);
        when(moduleContext.flows()).thenReturn(flows);
        var module = new NpcModuleImpl(items);
        module.initialize(moduleContext);

        var npc = mock(UONpc.class);
        var backpack = mock(UOContainer.class);
        var containedItem = mock(UOItem.class);
        when(npc.getBackpack()).thenReturn(100);
        when(npc.getEquippedItems()).thenReturn(Map.of(Layer.BACKPACK, 100));
        when(backpack.getContainerItems()).thenReturn(List.of(101));
        when(items.getContainer(100)).thenReturn(Optional.of(backpack));
        when(items.get(100)).thenReturn(Optional.of(backpack));
        when(items.get(101)).thenReturn(Optional.of(containedItem));

        module.scheduleDespawn(npc, 2);
        module.update(1);
        verifyNoInteractions(items, flows);

        module.update(1);
        module.update(1);

        var removal = ArgumentCaptor.forClass(NpcRemovalContext.class);
        var order = inOrder(items, flows);
        order.verify(items).delete(containedItem);
        order.verify(items).delete(backpack);
        order.verify(flows).execute(removal.capture());
        assertEquals(new NpcRequester.AsyncProcess("npc-despawn"), removal.getValue().getRequester());
        assertSame(npc, removal.getValue().getNpc());
        verify(flows, times(1)).execute(any(NpcRemovalContext.class));
    }
}
