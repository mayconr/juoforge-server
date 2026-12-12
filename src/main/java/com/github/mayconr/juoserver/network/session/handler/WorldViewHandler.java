package com.github.mayconr.juoserver.network.session.handler;

import com.github.mayconr.juoserver.game.GamePlaySettings;
import com.github.mayconr.juoserver.game.model.GameMath;
import com.github.mayconr.juoserver.game.model.Location;
import com.github.mayconr.juoserver.game.model.MobileVisibility;
import com.github.mayconr.juoserver.game.model.Season;
import com.github.mayconr.juoserver.game.model.UOItem;
import com.github.mayconr.juoserver.game.model.UOMobile;
import com.github.mayconr.juoserver.game.model.UOPlayer;
import com.github.mayconr.juoserver.game.model.event.MobileEnteredLineOfSight;
import com.github.mayconr.juoserver.game.model.event.MobileMoveRejected;
import com.github.mayconr.juoserver.game.model.event.MobileMoveResync;
import com.github.mayconr.juoserver.game.model.event.MobileMoved;
import com.github.mayconr.juoserver.game.model.event.NpcCreated;
import com.github.mayconr.juoserver.game.model.event.NpcRemoved;
import com.github.mayconr.juoserver.game.model.event.PlayerDeleted;
import com.github.mayconr.juoserver.game.model.event.PlayerLoggedIn;
import com.github.mayconr.juoserver.game.model.event.PlayerLoggedOut;
import com.github.mayconr.juoserver.game.world.WorldInternal;
import com.github.mayconr.juoserver.network.packet.DeleteObject;
import com.github.mayconr.juoserver.network.packet.DrawGamePlayer;
import com.github.mayconr.juoserver.network.packet.DrawMobile;
import com.github.mayconr.juoserver.network.packet.LoginComplete;
import com.github.mayconr.juoserver.network.packet.LoginConfirm;
import com.github.mayconr.juoserver.network.packet.MobileMoving;
import com.github.mayconr.juoserver.network.packet.MoveReject;
import com.github.mayconr.juoserver.network.packet.MoveResyncAck;
import com.github.mayconr.juoserver.network.packet.ObjectInfo;
import com.github.mayconr.juoserver.network.packet.SeasonalInformation;
import com.github.mayconr.juoserver.network.packet.SendSkill;
import com.github.mayconr.juoserver.network.packet.StatusBarInfo;
import com.github.mayconr.juoserver.network.packet.UpdatePlayer;
import com.github.mayconr.juoserver.network.session.SessionPacketWriter;
import com.github.mayconr.juoserver.network.session.SessionView;
import lombok.extern.slf4j.Slf4j;

import java.util.List;

@Slf4j
public final class WorldViewHandler {
    private final SessionView session;
    private final SessionPacketWriter packetWriter;
    private final WorldInternal world;
    private final GamePlaySettings settings;

    public WorldViewHandler(SessionView session, SessionPacketWriter packetWriter, WorldInternal world, GamePlaySettings settings) {
        this.session = session;
        this.packetWriter = packetWriter;
        this.world = world;
        this.settings = settings;
    }

    public void onMobileMoved(MobileMoved moved) {
        if (session.player() == null) {
            return;
        }
        final UOMobile mobile = moved.mobile();

        // =========================
        // Case 1: Other mobile moved
        // =========================
        if (!session.isPlayer(mobile)) {
            handleOtherMobileMovement(moved);
            return;
        }

        // =========================
        // Case 2: Player moved
        // =========================
        handlePlayerMovement(moved);
    }

    private void handleOtherMobileMovement(MobileMoved moved) {
        final UOMobile mobile = moved.mobile();
        if (!session.shouldReceiveUpdate(mobile) || !MobileVisibility.isVisible(mobile)) {
            return;
        }
        if (moved.teleport() || !session.isInRange(moved.from())) {
            drawOtherMobile(mobile);
            return;
        }
        sendStep(mobile, new MobileMoving(mobile, moved.to(), moved.direction(), moved.running()));
    }

    /** Draws a mobile the client may not know yet, or that changed location without walking. */
    private void drawOtherMobile(UOMobile mobile) {
        packetWriter.enqueue(packets -> {
            if (session.shouldReceiveUpdate(mobile) && MobileVisibility.isVisible(mobile)) {
                packets.writeAndFlush(new DrawMobile(mobile, world.mobile().getEquippedItems(mobile)));
            }
        });
    }

    /**
     * Sends one step built when the event was published. The client animates consecutive steps
     * and teleports the mobile when a step skips a tile, so every step must keep its own location.
     */
    private void sendStep(UOMobile mobile, MobileMoving step) {
        packetWriter.enqueue(packets -> {
            if (MobileVisibility.isVisible(mobile)) {
                packets.writeAndFlush(step);
            }
        });
    }

    private void handlePlayerMovement(MobileMoved moved) {
        var player = session.player();
        var nearbyView = moved.teleport() ? loadNearbyView(player) : loadEnteringView(player, moved.from());

        // Teleports do not acknowledge a client walk request.
        if (!moved.teleport()) {
            packetWriter.write(new MoveResyncAck(moved.sequence(), player.getNotoriety()));
        }

        writeNearbyView(player, nearbyView);

        // Update the player itself
        if (moved.teleport()) {
            packetWriter.write(new DrawGamePlayer(session.player()));
        } else {
            packetWriter.write(new UpdatePlayer(session.player()));
        }

        packetWriter.flush();
    }

    private NearbyView loadNearbyView(UOPlayer player) {
        int range = visibilityRange();
        return new NearbyView(
                world.mobile().getMobilesInRange(player, range, MobileVisibility::isVisible),
                world.item().getItemsInRange(player, range));
    }

    /**
     * Loads only what entered the visibility range with the step. Entities already in range at the
     * origin were sent before and stay known by the client, so resending them would only redraw them.
     */
    private NearbyView loadEnteringView(UOPlayer player, Location from) {
        int range = visibilityRange();
        var nearbyView = loadNearbyView(player);
        return new NearbyView(
                nearbyView.mobiles().stream()
                        .filter(mobile -> !GameMath.isInRange(from, mobile, range))
                        .toList(),
                nearbyView.items().stream()
                        .filter(item -> !GameMath.isInRange(from, item, range))
                        .toList());
    }

    private int visibilityRange() {
        return settings.world().visibility().range();
    }

    /** Writes nearby entities without flushing; the caller owns the surrounding packet sequence. */
    private void writeNearbyView(UOPlayer player, NearbyView nearbyView) {
        for (UOMobile mobile : nearbyView.mobiles()) {
            if (!mobile.equals(player) && MobileVisibility.isVisible(mobile)) {
                packetWriter.write(new DrawMobile(mobile, world.mobile().getEquippedItems(mobile)));
            }
        }
        for (UOItem item : nearbyView.items()) {
            packetWriter.write(new ObjectInfo(item));
        }
    }

    private record NearbyView(List<UOMobile> mobiles, List<UOItem> items) { }

    public void onMobileMoveRejected(MobileMoveRejected rejected) {
        if (session.isPlayer(rejected.mobile())) {
            packetWriter.enqueue(packets -> {
                packets.write(new MoveReject(rejected.sequence(), rejected.mobile()));
                packets.writeAndFlush(new DrawGamePlayer(session.player()));
            });
        }
    }

    public void onMobileResynced(MobileMoveResync resync) {
        if (session.isPlayer(resync.player())) {
            packetWriter.enqueue(packets -> {
                log.info("Mobile resynced");
                packets.writeAndFlush(new DrawGamePlayer(session.player()));
            });
        }
    }

    public void onEnteredLineOfSight(MobileEnteredLineOfSight event) {
        if (session.player() != null && session.isPlayer(event.target())) {
            var mobile = event.observer();
            if (!MobileVisibility.isVisible(mobile)) {
                return;
            }

            packetWriter.writeAndFlush(new DrawMobile(mobile, world.mobile().getEquippedItems(mobile)));
        }
    }

    public void onNpcCreated(NpcCreated event) {
        if (!session.shouldReceiveUpdate(event.npc())) {
            return;
        }
        packetWriter.writeAndFlush(new DrawMobile(event.npc(), world.mobile().getEquippedItems(event.npc())));
    }

    public void onMobileDeleted(NpcRemoved event) {
        packetWriter.writeAndFlush(new DeleteObject(event.npc()));
    }

    public void onPlayerDeleted(PlayerDeleted event) {
        packetWriter.enqueue(packets -> packets.writeAndFlush(new DeleteObject(event.deletedPlayer())));
    }

    public void onPlayerLoggedIn(PlayerLoggedIn event) {
        if (session.player() != null && session.isPlayer(event.player())) {
            var player = session.player();
            var nearbyView = loadNearbyView(player);

            packetWriter.write(new LoginConfirm(session.player(), 7168, 4096));
            packetWriter.write(new SeasonalInformation(Season.Summer, true));

            writeNearbyView(player, nearbyView);

            packetWriter.write(new SendSkill(session.player()));
            packetWriter.write(new DrawGamePlayer(session.player()));
            packetWriter.write(new DrawMobile(session.player(), world.mobile().getEquippedItems(session.player())));
            packetWriter.write(new StatusBarInfo(session.player(), settings.player().limits()));
            packetWriter.write(new LoginComplete());
            packetWriter.flush();

        }
    }

    public void onPlayerLoggedOut(PlayerLoggedOut event) {
        if (session.isPlayer(event.player())) {
            // do not send anything. User has logged off
            return;
        }
        packetWriter.writeAndFlush(new DeleteObject(event.player()));
    }
}
