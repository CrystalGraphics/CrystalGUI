package com.example.leaving;

import com.crystalgui.CrystalGuiPlugin;

public final class LeavingPlugin implements CrystalGuiPlugin {

    @Override
    public void register(Registrar add) {
        add.application(Leaving.APP);
    }
}
