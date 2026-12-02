package com.example.tips;

import com.crystalgui.CrystalGuiPlugin;

public final class TipsPlugin implements CrystalGuiPlugin {

    @Override
    public void register(Registrar add) {
        add.application(Tips.APP);
    }
}
