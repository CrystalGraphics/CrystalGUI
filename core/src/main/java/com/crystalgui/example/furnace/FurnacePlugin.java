package com.crystalgui.example.furnace;

import com.crystalgui.CrystalGuiPlugin;

/**
 * How a mod lists the furnace: one plug-in class, named in its jar's
 * {@code META-INF/services/com.crystalgui.CrystalGuiPlugin}. CrystalGUI's own jar does not name this one, so the
 * example adds no menu type to a shipped game.
 */
// docs:begin plugin
public final class FurnacePlugin implements CrystalGuiPlugin {
    @Override
    public void register(Registrar add) {
        add.application(FurnaceApp.KIND).application(FurnaceSlots.KIND);
    }
}
// META-INF/services/com.crystalgui.CrystalGuiPlugin  ->  com.crystalgui.example.furnace.FurnacePlugin
// docs:end plugin
