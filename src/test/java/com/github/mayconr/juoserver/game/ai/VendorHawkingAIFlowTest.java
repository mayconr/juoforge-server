package com.github.mayconr.juoserver.game.ai;

import com.github.mayconr.juoserver.game.ai.actions.NpcAction;
import com.github.mayconr.juoserver.game.ai.actions.SpeechAction;
import com.github.mayconr.juoserver.game.ai.actions.WalkAction;
import com.github.mayconr.juoserver.game.ai.definition.vendor.VendorAIContext;
import com.github.mayconr.juoserver.game.ai.definition.vendor.VendorAIDefinition;
import com.github.mayconr.juoserver.game.ai.definition.vendor.VendorBehaviorStatus;
import com.github.mayconr.juoserver.game.ai.definition.vendor.hawking.AdvertiseToPlayerStep;
import com.github.mayconr.juoserver.game.item.WorldItem;
import com.github.mayconr.juoserver.game.map.WorldMap;
import com.github.mayconr.juoserver.game.mobile.WorldMobile;
import com.github.mayconr.juoserver.game.model.BehaviorDefinition;
import com.github.mayconr.juoserver.game.model.Direction;
import com.github.mayconr.juoserver.game.model.GameMath;
import com.github.mayconr.juoserver.game.model.Personality;
import com.github.mayconr.juoserver.game.model.UONpc;
import com.github.mayconr.juoserver.game.model.UOPlayer;
import com.github.mayconr.juoserver.game.model.event.MobileSpeech;
import com.github.mayconr.juoserver.game.model.event.message.MessageContent;
import com.github.mayconr.juoserver.game.world.World;
import com.github.mayconr.juoserver.infrastructure.datafile.UOFileReader;
import com.github.mayconr.juoserver.infrastructure.flow.Flow;
import com.github.mayconr.juoserver.infrastructure.region.RegionNode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.random.RandomGenerator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class VendorHawkingAIFlowTest {
    private final UONpc npc = mock(UONpc.class);
    private final UOPlayer player = mock(UOPlayer.class);
    private final World world = mock(World.class);
    private final WorldMobile mobiles = mock(WorldMobile.class);
    private final UOFileReader fileReader = mock(UOFileReader.class);
    private VendorAIContext context;
    private Flow<VendorAIContext> flow;

    @BeforeEach
    void setUp() {
        when(world.mobile()).thenReturn(mobiles);
        when(player.isConnected()).thenReturn(true);
        when(player.isAlive()).thenReturn(true);
        when(player.getSerialId()).thenReturn(7);
        when(mobiles.getMobilesInRange(eq(npc), anyInt(), any())).thenAnswer(invocation ->
                GameMath.isInRange(npc, player, invocation.getArgument(1)) ? List.of(player) : List.of());
        when(fileReader.resolveWalkZ(eq(npc), any(Direction.class))).thenReturn(OptionalInt.of(0));
        withMessages(List.of("{vendor.greeting}"));
        withSociability(1.0);
        context = new VendorAIContext(npc, world, "ORE");
        flow = VendorAIDefinition.build(fileReader);
    }

    @Test
    void declinesHawkingForTheEntireArrivalWhenSociabilityIsZero() {
        withSociability(0.0);
        when(player.getX()).thenReturn(5);
        assertTrue(tick().isEmpty());

        withSociability(1.0);
        assertTrue(tick().isEmpty());

        when(player.getX()).thenReturn(25);
        tick();
        when(player.getX()).thenReturn(5);
        assertInstanceOf(SpeechAction.class, tick().getFirst());
    }

    @Test
    void advertisesOnceAndWalksAtMostTwoTilesTowardTheArrivingPlayer() {
        when(player.getX()).thenReturn(5);

        var first = tick();
        var speech = assertInstanceOf(SpeechAction.class, first.get(0));
        assertSame(player, speech.target());
        assertEquals(MessageContent.localized("vendor.greeting"), speech.content());
        assertEquals(Direction.EAST, assertInstanceOf(WalkAction.class, first.get(1)).direction());

        var second = tick();
        assertEquals(1, second.size());
        assertInstanceOf(WalkAction.class, second.get(0));

        assertTrue(tick().isEmpty());
    }

    @Test
    void keepsFocusOnTheBuyerUntilTheyLeaveRange() {
        var map = mock(WorldMap.class);
        var items = mock(WorldItem.class);
        when(world.map()).thenReturn(map);
        when(world.item()).thenReturn(items);
        when(map.getRegion(npc)).thenReturn(Optional.of(mock(RegionNode.class)));
        when(items.getItemsTemplate("ORE")).thenReturn(List.of());
        when(player.getX()).thenReturn(2);
        context.setDelta(2.0);

        context.enqueueEvent(new MobileSpeech(player, "buy", null));
        assertRespondsOnlyToCustomer(tick());
        assertEquals(VendorBehaviorStatus.INTERACTING, context.getStatus());
        assertSame(player, context.getCustomer());

        var other = mock(UOPlayer.class);
        when(other.getSerialId()).thenReturn(8);
        when(other.isConnected()).thenReturn(true);
        when(other.isAlive()).thenReturn(true);
        context.enqueueEvent(new MobileSpeech(other, "buy", null));
        assertTrue(tick().isEmpty());

        context.enqueueEvent(new MobileSpeech(other, "buy", null));
        context.enqueueEvent(new MobileSpeech(player, "buy", null));
        assertRespondsOnlyToCustomer(tick());
        assertSame(player, context.getCustomer());

        when(player.getX()).thenReturn(25);
        var actions = tick();
        assertEquals(VendorBehaviorStatus.AVAILABLE, context.getStatus());
        assertNull(context.getCustomer());
        assertEquals(1, actions.size());
        assertInstanceOf(WalkAction.class, actions.getFirst());
    }

    private void assertRespondsOnlyToCustomer(List<NpcAction> actions) {
        assertEquals(1, actions.size());
        assertSame(player, assertInstanceOf(SpeechAction.class, actions.getFirst()).target());
    }

    @Test
    void abortsTheApproachWhenTheNextTileIsBlocked() {
        when(player.getX()).thenReturn(5);
        when(fileReader.hasBlockingCollision(npc, 1, 0, 0)).thenReturn(true);

        var first = tick();
        assertEquals(1, first.size());
        assertInstanceOf(SpeechAction.class, first.get(0));

        when(fileReader.hasBlockingCollision(npc, 1, 0, 0)).thenReturn(false);
        assertTrue(tick().isEmpty());
    }

    @Test
    void doesNotWalkWhenThePlayerIsAlreadyAdjacent() {
        when(player.getX()).thenReturn(1);

        var actions = tick();

        assertEquals(1, actions.size());
        assertInstanceOf(SpeechAction.class, actions.get(0));
    }

    @Test
    void greetsAgainAfterThePlayerLeavesAndReturns() {
        when(player.getX()).thenReturn(5);
        tick();

        when(player.getX()).thenReturn(20);
        tick();
        when(player.getX()).thenReturn(5);

        assertInstanceOf(SpeechAction.class, tick().get(0));
    }

    @Test
    void walksWithoutSpeakingWhenTheProfileHasNoMessages() {
        withMessages(List.of());
        when(player.getX()).thenReturn(5);

        var actions = tick();

        assertEquals(1, actions.size());
        assertInstanceOf(WalkAction.class, actions.get(0));
    }

    @Test
    void sendsPlainMessagesAsWrittenAndPicksThemAtRandom() {
        withMessages(List.of("Welcome!", "Fresh ore, cheap prices!"));
        when(player.getX()).thenReturn(5);
        var random = mock(RandomGenerator.class);
        when(random.nextInt(2)).thenReturn(1);
        context.hawking().updateNearbyPlayer(player);

        new AdvertiseToPlayerStep(random).execute(context);

        var speech = assertInstanceOf(SpeechAction.class, context.actions().poll());
        assertEquals(MessageContent.plain("Fresh ore, cheap prices!"), speech.content());
    }

    private void withMessages(List<String> messages) {
        when(npc.getBehavior()).thenReturn(new BehaviorDefinition("DIALOGUE_REACTIVE", 24, null, 3,
                List.of("buy"), messages));
    }

    private void withSociability(double sociability) {
        when(npc.getPersonality()).thenReturn(new Personality(
                null, null, null, null, null, sociability, null, null, null, null
        ));
    }

    private List<NpcAction> tick() {
        flow.execute(context);
        var actions = new ArrayList<NpcAction>(context.actions());
        context.actions().clear();
        return actions;
    }
}
