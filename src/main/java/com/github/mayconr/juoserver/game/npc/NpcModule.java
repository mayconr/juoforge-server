package com.github.mayconr.juoserver.game.npc;

import com.github.mayconr.juoserver.game.model.UONpc;
import com.github.mayconr.juoserver.game.world.WorldModule;

public interface NpcModule extends WorldNpc, WorldModule {
    /** Schedules a dead NPC for removal after the given delay in seconds. */
    void scheduleDespawn(UONpc npc, int seconds);
}
