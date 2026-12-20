package com.example.wolfquest;

import com.crystalgui.CrystalGuiPlugin;

public final class WolfQuestPlugin implements CrystalGuiPlugin {

    @Override
    public void register(Registrar add) {
        add.application(WolfQuest.APP);
        add.theme("wolfquest:wolf-den");
        add.theme("wolfquest:winter-den");
    }
}
