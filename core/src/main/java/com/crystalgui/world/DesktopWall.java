package com.crystalgui.world;

import com.crystalgraphics.net.object.CgNetField;
import com.crystalgraphics.net.object.CgNetObject;
import com.crystalgraphics.net.object.CgNetType;
import com.crystalgraphics.net.rate.CgRatePolicy;
import com.crystalgraphics.serialization.CgCodec;
import com.crystalgraphics.serialization.CgCodecs;
import com.crystalgraphics.world.placement.CgPlacement;

import javax.annotation.Nullable;

/**
 * Where a player hung their desktop, kept by the server with their data, so it is back after a relog, a restart or a
 * change of dimension. The player's own client writes it; a server without CrystalGUI keeps nothing.
 *
 * <pre>{@code
 * CgNetObject mine = DesktopWall.mine();                                          // client
 * if (mine != null) mine.set(DesktopWall.WALL, new DesktopWall.Wall(dimension, at));
 * }</pre>
 */
public final class DesktopWall {

    public record Wall(String dimension, CgPlacement at) {
        static final CgCodec<Wall> CODEC = CgCodecs.record(
                CgCodecs.field("d", CgCodecs.STRING, Wall::dimension),
                CgCodecs.field("p", CgPlacement.CODEC, Wall::at),
                Wall::new);
    }

    public static final CgNetField<Wall> WALL = CgNetField.of("wall", Wall.CODEC)
            .predicted(CgRatePolicy.IMMEDIATE).persisted();

    public static final CgNetType<CgNetObject> TYPE = CgNetType.define("crystalgui:desktop_wall").fields(WALL)
            .onEntities("minecraft:player"::equals).copyOnDeath().build();

    private DesktopWall() {
    }

    /** Both sides, before any connection opens: naming the class declares it. */
    public static void declare() {
    }

    /** Client: this player's, once the server has sent it; null before, and where the server keeps none. */
    @Nullable
    public static CgNetObject mine() {
        for (CgNetObject each : TYPE.visible()) {
            if (each.isMine()) return each;
        }
        return null;
    }
}
