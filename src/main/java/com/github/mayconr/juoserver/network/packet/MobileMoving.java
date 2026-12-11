package com.github.mayconr.juoserver.network.packet;

import com.github.mayconr.juoserver.game.model.Direction;
import com.github.mayconr.juoserver.game.model.Location;
import com.github.mayconr.juoserver.game.model.UOMobile;
import com.github.mayconr.juoserver.game.model.UOPlayer;
import com.github.mayconr.juoserver.infrastructure.server.AbstractPacket;
import io.netty.buffer.ByteBuf;
import lombok.Getter;

/**
 * Mobile moving (0x77) sent to observers of another mobile's step.
 * Every field is captured on construction, so the packet describes that step even when it is
 * encoded after the mobile has already taken the next one.
 */
@Getter
public class MobileMoving extends AbstractPacket {

    public static final int CODE = 0x77;
    private static final int RUNNING_FLAG = 0x80;

    private final int serialId;
    private final int modelId;
    private final int x;
    private final int y;
    private final int z;
    private final int direction;
    private final int hue;
    private final int status;
    private final int notoriety;

    public MobileMoving(UOMobile mobile, Location location, Direction direction, boolean running) {
        super(CODE, 17);
        boolean dead = isDead(mobile);
        this.serialId = mobile.getSerialId();
        this.modelId = dead ? ((UOPlayer) mobile).getGhostModelId() : mobile.getModelId();
        this.x = location.getX();
        this.y = location.getY();
        this.z = location.getZ();
        this.direction = direction.getCode() | (running ? RUNNING_FLAG : 0);
        this.hue = dead ? 0 : mobile.getHue();
        this.status = mobile.getStatus().getCode();
        this.notoriety = mobile.getNotoriety().getCode();
    }

    private static boolean isDead(UOMobile mobile) {
        return mobile instanceof UOPlayer player && !player.isAlive();
    }

    @Override
    public void writesTo(ByteBuf buf) {
        buf.writeByte(CODE);
        buf.writeInt(serialId);
        buf.writeShort(modelId);
        buf.writeShort(x);
        buf.writeShort(y);
        buf.writeByte(z);
        buf.writeByte(direction);
        buf.writeShort(hue);
        buf.writeByte(status);
        buf.writeByte(notoriety);
    }
}
