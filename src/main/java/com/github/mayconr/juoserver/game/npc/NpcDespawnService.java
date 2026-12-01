package com.github.mayconr.juoserver.game.npc;

import com.github.mayconr.juoserver.game.model.UONpc;
import com.github.mayconr.juoserver.infrastructure.storage.item.Items;
import lombok.AllArgsConstructor;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

@Slf4j
@RequiredArgsConstructor
final class NpcDespawnService {

    private final Items items;
    private final NpcModule npcModule;
    private final Map<Integer, DespawnEntry> scheduled = new HashMap<>();

    public void update(double delta) {
        Iterator<Map.Entry<Integer, DespawnEntry>> iterator = scheduled.entrySet().iterator();

        while (iterator.hasNext()) {
            Map.Entry<Integer, DespawnEntry> entry = iterator.next();
            DespawnEntry despawnEntry = entry.getValue();

            despawnEntry.remainingSeconds -= delta;

            if (despawnEntry.remainingSeconds <= 0) {
                UONpc npc = despawnEntry.npc;

                if (!npc.isAlive()) {
                    despawn(npc);
                }

                iterator.remove();
            }
        }
    }

    private void despawn(UONpc npc) {
        var backpackSerial = npc.getBackpack();
        if (backpackSerial != null) {
            items.getContainer(backpackSerial).ifPresent(backpack ->
                    backpack.getContainerItems().forEach(this::deleteCachedItem));
        }
        npc.getEquippedItems().values().forEach(this::deleteCachedItem);
        npcModule.removeNpc(new NpcRequester.AsyncProcess("npc-despawn"), npc);
        log.info("Npc {} has been destroyed", npc.getId());
    }

    private void deleteCachedItem(int serialId) {
        items.get(serialId).ifPresent(items::delete);
    }

    public void scheduleDespawn(UONpc npc, int secs) {
        scheduled.put(npc.getSerialId(), new DespawnEntry(npc, secs));
    }

    @AllArgsConstructor
    private static final class DespawnEntry {
        private final UONpc npc;
        private double remainingSeconds;
    }
}
