package com.github.mayconr.juoserver.network.session;

import com.github.mayconr.juoserver.game.GamePlaySettings;
import com.github.mayconr.juoserver.game.model.CharacterStatus;
import com.github.mayconr.juoserver.game.model.Direction;
import com.github.mayconr.juoserver.game.model.Notoriety;
import com.github.mayconr.juoserver.game.model.PointInTheWorld;
import com.github.mayconr.juoserver.game.model.UOItem;
import com.github.mayconr.juoserver.game.model.UONpc;
import com.github.mayconr.juoserver.game.model.UOPlayer;
import com.github.mayconr.juoserver.game.model.event.MobileMoved;
import com.github.mayconr.juoserver.game.model.event.PlayerLoggedIn;
import com.github.mayconr.juoserver.game.world.WorldInternal;
import com.github.mayconr.juoserver.infrastructure.i18n.ClientLocale;
import com.github.mayconr.juoserver.network.packet.DrawGamePlayer;
import com.github.mayconr.juoserver.network.packet.DrawMobile;
import com.github.mayconr.juoserver.network.packet.LoginComplete;
import com.github.mayconr.juoserver.network.packet.LoginConfirm;
import com.github.mayconr.juoserver.network.packet.MobileMoving;
import com.github.mayconr.juoserver.network.packet.MoveResyncAck;
import com.github.mayconr.juoserver.network.packet.ObjectInfo;
import com.github.mayconr.juoserver.network.packet.SeasonalInformation;
import com.github.mayconr.juoserver.network.packet.SendSkill;
import com.github.mayconr.juoserver.network.packet.StatusBarInfo;
import com.github.mayconr.juoserver.network.packet.UpdatePlayer;
import com.github.mayconr.juoserver.network.session.handler.WorldViewHandler;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelOutboundHandlerAdapter;
import io.netty.channel.embedded.EmbeddedChannel;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class WorldViewHandlerTest {
    @ParameterizedTest
    @CsvSource({"true,false", "false,false", "false,true"})
    void preservesNearbyVisibilityPacketOrderAndSingleFlush(boolean login, boolean teleport) {
        var world = mock(WorldInternal.class, RETURNS_DEEP_STUBS);
        var settings = mock(GamePlaySettings.class, RETURNS_DEEP_STUBS);
        when(settings.world().visibility().range()).thenReturn(18);
        var player = mock(UOPlayer.class, RETURNS_DEEP_STUBS);
        when(player.isAlive()).thenReturn(true);
        when(player.isConnected()).thenReturn(true);
        var online = mock(UOPlayer.class);
        when(online.isAlive()).thenReturn(true);
        when(online.isConnected()).thenReturn(true);
        var offline = mock(UOPlayer.class);
        when(offline.isAlive()).thenReturn(true);
        var npc = mock(UONpc.class);
        when(npc.isAlive()).thenReturn(true);
        var dead = mock(UONpc.class);
        var item = mock(UOItem.class);
        when(world.mobile().getMobilesInRange(eq(player), eq(18), any()))
                .thenReturn(List.of(player, online, offline, npc, dead));
        when(world.item().getItemsInRange(player, 18)).thenReturn(List.of(item));
        when(world.mobile().getEquippedItems(any())).thenReturn(Map.of());
        var flushCounter = new FlushCounter();
        var channel = new EmbeddedChannel(flushCounter);
        try {
            var handler = new WorldViewHandler(
                    new SessionView(() -> player, () -> ClientLocale.PT_BR, settings),
                    new SessionPacketWriter(channel, null), world, settings);
            if (login) {
                handler.onPlayerLoggedIn(new PlayerLoggedIn(player));
                assertInstanceOf(LoginConfirm.class, channel.readOutbound());
                assertInstanceOf(SeasonalInformation.class, channel.readOutbound());
            } else {
                var farOrigin = new PointInTheWorld(1000, 1000, 0);
                handler.onMobileMoved(new MobileMoved(player, null, farOrigin, player, false, 7, teleport));
                if (!teleport) {
                    assertInstanceOf(MoveResyncAck.class, channel.readOutbound());
                }
            }
            assertInstanceOf(DrawMobile.class, channel.readOutbound());
            assertInstanceOf(DrawMobile.class, channel.readOutbound());
            assertInstanceOf(ObjectInfo.class, channel.readOutbound());
            if (login) {
                assertInstanceOf(SendSkill.class, channel.readOutbound());
                assertInstanceOf(DrawGamePlayer.class, channel.readOutbound());
                assertInstanceOf(DrawMobile.class, channel.readOutbound());
                assertInstanceOf(StatusBarInfo.class, channel.readOutbound());
                assertInstanceOf(LoginComplete.class, channel.readOutbound());
            } else {
                if (teleport) {
                    assertInstanceOf(DrawGamePlayer.class, channel.readOutbound());
                } else {
                    assertInstanceOf(UpdatePlayer.class, channel.readOutbound());
                }
            }
            assertNull(channel.readOutbound());
            assertEquals(1, flushCounter.count);
            verify(world.mobile(), never()).getEquippedItems(offline);
            verify(world.mobile(), never()).getEquippedItems(dead);
            verify(world.mobile()).getMobilesInRange(eq(player), eq(18), argThat(filter ->
                    filter.test(online) && filter.test(npc) && !filter.test(offline) && !filter.test(dead)));
            verify(world.item()).getItemsInRange(player, 18);
        } finally {
            channel.finishAndReleaseAll();
        }
    }

    @Test
    void stepDoesNotResendEntitiesAlreadyInRangeAtOrigin() {
        var world = mock(WorldInternal.class, RETURNS_DEEP_STUBS);
        var settings = rangeSettings();
        var player = mock(UOPlayer.class, RETURNS_DEEP_STUBS);
        var npc = mock(UONpc.class);
        when(npc.isAlive()).thenReturn(true);
        when(npc.getX()).thenReturn(5);
        var item = mock(UOItem.class);
        when(world.mobile().getMobilesInRange(eq(player), eq(18), any())).thenReturn(List.of(player, npc));
        when(world.item().getItemsInRange(player, 18)).thenReturn(List.of(item));
        var channel = new EmbeddedChannel();
        try {
            var handler = new WorldViewHandler(
                    new SessionView(() -> player, () -> ClientLocale.PT_BR, settings),
                    new SessionPacketWriter(channel, null), world, settings);

            handler.onMobileMoved(new MobileMoved(player, Direction.EAST, new PointInTheWorld(0, 0, 0),
                    new PointInTheWorld(1, 0, 0), false, 7, false));

            assertInstanceOf(MoveResyncAck.class, channel.readOutbound());
            assertInstanceOf(UpdatePlayer.class, channel.readOutbound());
            assertNull(channel.readOutbound());
        } finally {
            channel.finishAndReleaseAll();
        }
    }

    @Test
    void observerReceivesStepCapturedWhenTheEventWasPublished() {
        var world = mock(WorldInternal.class, RETURNS_DEEP_STUBS);
        var settings = rangeSettings();
        var observer = mock(UOPlayer.class);
        var walker = walkingPlayer();
        var channel = new EmbeddedChannel();
        try {
            var handler = new WorldViewHandler(
                    new SessionView(() -> observer, () -> ClientLocale.PT_BR, settings),
                    new SessionPacketWriter(channel, null), world, settings);

            handler.onMobileMoved(new MobileMoved(walker, Direction.EAST, new PointInTheWorld(3, 4, 0),
                    new PointInTheWorld(4, 4, 0), true, 7, false));
            when(walker.getX()).thenReturn(6);
            channel.runPendingTasks();

            var step = assertInstanceOf(MobileMoving.class, channel.readOutbound());
            assertEquals(4, step.getX());
            assertEquals(4, step.getY());
            assertEquals(Direction.EAST.getCode() | 0x80, step.getDirection());
            assertNull(channel.readOutbound());
            verify(world.mobile(), never()).getEquippedItems(walker);
        } finally {
            channel.finishAndReleaseAll();
        }
    }

    @Test
    void observerDrawsMobileThatStepsIntoRange() {
        var world = mock(WorldInternal.class, RETURNS_DEEP_STUBS);
        when(world.mobile().getEquippedItems(any())).thenReturn(Map.of());
        var settings = rangeSettings();
        var observer = mock(UOPlayer.class);
        var walker = walkingPlayer();
        var channel = new EmbeddedChannel();
        try {
            var handler = new WorldViewHandler(
                    new SessionView(() -> observer, () -> ClientLocale.PT_BR, settings),
                    new SessionPacketWriter(channel, null), world, settings);

            handler.onMobileMoved(new MobileMoved(walker, Direction.WEST, new PointInTheWorld(19, 0, 0),
                    new PointInTheWorld(18, 0, 0), false, 7, false));
            channel.runPendingTasks();

            assertInstanceOf(DrawMobile.class, channel.readOutbound());
            assertNull(channel.readOutbound());
        } finally {
            channel.finishAndReleaseAll();
        }
    }

    private static GamePlaySettings rangeSettings() {
        var settings = mock(GamePlaySettings.class, RETURNS_DEEP_STUBS);
        when(settings.world().visibility().range()).thenReturn(18);
        return settings;
    }

    private static UOPlayer walkingPlayer() {
        var walker = mock(UOPlayer.class);
        when(walker.isAlive()).thenReturn(true);
        when(walker.isConnected()).thenReturn(true);
        when(walker.getX()).thenReturn(4);
        when(walker.getY()).thenReturn(4);
        when(walker.getStatus()).thenReturn(CharacterStatus.values()[0]);
        when(walker.getNotoriety()).thenReturn(Notoriety.values()[0]);
        return walker;
    }

    private static class FlushCounter extends ChannelOutboundHandlerAdapter {
        private int count;

        @Override
        public void flush(ChannelHandlerContext ctx) throws Exception {
            count++;
            super.flush(ctx);
        }
    }
}
