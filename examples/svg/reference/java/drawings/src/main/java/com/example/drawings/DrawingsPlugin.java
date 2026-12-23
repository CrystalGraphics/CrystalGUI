package com.example.drawings;

import com.crystalgui.CrystalGuiPlugin;

public final class DrawingsPlugin implements CrystalGuiPlugin {

    @Override
    public void register(Registrar add) {
        add.application(Drawings.PRICES);
        add.application(Drawings.COMPASS);
        add.application(Drawings.ATLAS);
        add.application(Drawings.LIGHTS);
        add.application(Drawings.NOTE);
    }
}
