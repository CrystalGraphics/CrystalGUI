package com.example.replaysteps;

import com.crystalgui.application.ApplicationKind;
import com.crystalgui.CrystalGuiPlugin;

public final class MyPlugin implements CrystalGuiPlugin {

    @Override
    public void register(Registrar add) {
        for (ApplicationKind step : Replays.STEPS) {
            add.application(step);
        }
    }
}
