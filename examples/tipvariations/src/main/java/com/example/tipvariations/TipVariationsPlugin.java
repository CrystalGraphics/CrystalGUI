package com.example.tipvariations;

import com.crystalgui.CrystalGuiPlugin;

public final class TipVariationsPlugin implements CrystalGuiPlugin {

    @Override
    public void register(Registrar add) {
        add.application(TipVariations.PANEL);
        add.application(TipVariations.SCREEN);
        add.application(TipVariations.BRIGHT_SCREEN);
        add.application(TipVariations.BUILT_IN_GLASS);
        add.application(TipVariations.NOT_FILLED);
        add.application(TipVariations.CONTENT);
    }
}
