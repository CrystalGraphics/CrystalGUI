package com.example.lands;

import com.crystalgui.CrystalGuiPlugin;

public final class LandsPlugin implements CrystalGuiPlugin {

    @Override
    public void register(Registrar add) {
        add.application(Lands.MAP);
        add.application(Lands.CURVE);
        add.application(Lands.FORECAST);
        add.application(Lands.SIGN);
    }
}
