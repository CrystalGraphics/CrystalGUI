package com.crystalgui.example.furnace;

import com.crystalgraphics.serialization.CgCodecs;
import com.crystalgraphics.serialization.CgObjectCodec;

/**
 * A furnace's state, which the server owns and every viewer's client replicates: whether it is lit (a viewer may
 * switch it), how far the current burn has gone, how many items it has smelted, and its name.
 *
 * <pre>{@code
 * Furnace furnace = new Furnace();
 * FurnaceApp.KIND.open(player).on(FurnaceApp.STATE, furnace).show();   // server: the player sees it
 * }</pre>
 */
public final class Furnace {

    /** A viewer may switch it, so its client edits it. */
    public boolean lit;
    /** 0 to 1, the server's alone. */
    public float burn;
    public int smelted;
    public String label = "Furnace";

    public static final CgObjectCodec<Furnace> CODEC = CgCodecs.fieldsOf(Furnace.class)
            .readOnly("burn").readOnly("smelted").readOnly("label").range("burn", 0, 1).build();

    /** Server, each tick it is lit: the burn moves, and an item is smelted at each full burn. */
    void tick() {
        if (!lit) return;
        burn += 0.05f;
        if (burn < 1f) return;
        burn = 0f;
        smelted++;
    }
}
