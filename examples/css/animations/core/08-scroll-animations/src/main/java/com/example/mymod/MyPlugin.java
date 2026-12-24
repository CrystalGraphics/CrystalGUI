package com.example.mymod;

import com.crystalgui.CrystalGuiPlugin;

public final class MyPlugin implements CrystalGuiPlugin {

    @Override
    public void register(Registrar add) {
        add.application(PatchNotes.APP);
        add.application(PatchNotes.LAUNCH);
    }
}
