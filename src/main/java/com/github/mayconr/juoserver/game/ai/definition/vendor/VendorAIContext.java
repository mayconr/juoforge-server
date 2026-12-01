package com.github.mayconr.juoserver.game.ai.definition.vendor;

import com.github.mayconr.juoserver.game.ai.definition.AIFlowContext;
import com.github.mayconr.juoserver.game.model.GameMath;
import com.github.mayconr.juoserver.game.model.UONpc;
import com.github.mayconr.juoserver.game.model.UOPlayer;
import com.github.mayconr.juoserver.game.world.World;
import lombok.Getter;

import java.util.List;

@Getter
public class VendorAIContext extends AIFlowContext {

    private final String stockType;
    private final HawkingContext hawking = new HawkingContext();
    private VendorBehaviorStatus status = VendorBehaviorStatus.AVAILABLE;
    private UOPlayer customer;
    private UOPlayer pendingBuyer;

    public VendorAIContext(UONpc npc, World world, String stockType) {
        super(npc, world);
        this.stockType = stockType;
    }

    public HawkingContext hawking() {
        return hawking;
    }

    public boolean canInteractWith(UOPlayer player) {
        return player.isConnected() && player.isAlive() && GameMath.isInRange(npc(), player, hawking.range());
    }

    public void focusOn(UOPlayer player) {
        customer = player;
        status = VendorBehaviorStatus.INTERACTING;
    }

    public void clearCustomer() {
        customer = null;
        status = VendorBehaviorStatus.AVAILABLE;
    }

    public void requestPurchase(UOPlayer buyer) {
        focusOn(buyer);
        pendingBuyer = buyer;
    }

    public UOPlayer takePendingBuyer() {
        var buyer = pendingBuyer;
        pendingBuyer = null;
        return buyer;
    }

    /**
     * State of the player that approached the vendor. Each arrival is advertised to once and
     * approached by up to {@link #MAX_APPROACH_STEPS} tiles; leaving the range resets it.
     */
    public final class HawkingContext {

        public static final int MAX_APPROACH_STEPS = 2;
        private static final int DEFAULT_RANGE = 6;

        private UOPlayer nearbyPlayer;
        private boolean advertised;
        private boolean advertisementDeclined;
        private int approachSteps;
        private boolean approachAborted;

        public UOPlayer nearbyPlayer() {
            return nearbyPlayer;
        }

        /** Detection range from the profile's {@code perceptionRadius}, or a default for vendors. */
        public int range() {
            var behavior = npc().getBehavior();
            return behavior == null || behavior.perceptionRadius() == null
                    ? DEFAULT_RANGE : behavior.perceptionRadius();
        }

        /** Keeps the nearest player; a different player, or none, starts a new arrival. */
        public void updateNearbyPlayer(UOPlayer player) {
            if (!isSamePlayer(player)) {
                advertised = false;
                advertisementDeclined = false;
                approachSteps = 0;
                approachAborted = false;
            }
            nearbyPlayer = player;
        }

        private boolean isSamePlayer(UOPlayer player) {
            return player != null && nearbyPlayer != null && player.getSerialId() == nearbyPlayer.getSerialId();
        }

        public List<String> hawkingMessages() {
            var behavior = npc().getBehavior();
            return behavior == null || behavior.hawkingMessages() == null ? List.of() : behavior.hawkingMessages();
        }

        public int distanceTo(UOPlayer player) {
            int dx = Math.abs(npc().getX() - player.getX());
            int dy = Math.abs(npc().getY() - player.getY());
            return Math.max(dx, dy);
        }

        public boolean shouldAdvertise() {
            return nearbyPlayer != null && !advertised && !advertisementDeclined;
        }

        public void declineAdvertisement() {
            advertisementDeclined = true;
        }

        public void markAdvertised() {
            advertised = true;
        }

        public boolean shouldApproach() {
            return nearbyPlayer != null && advertised && !approachAborted
                    && approachSteps < MAX_APPROACH_STEPS && distanceTo(nearbyPlayer) > 1;
        }

        public void countApproachStep() {
            approachSteps++;
        }

        public void abortApproach() {
            approachAborted = true;
        }
    }
}
