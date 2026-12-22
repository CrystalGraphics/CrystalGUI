package com.example.brew;

import com.crystalgui.CrystalGuiPlugin;

public final class BrewPlugin implements CrystalGuiPlugin {

    @Override
    public void register(Registrar add) {
        add.application(Brew.APP);
    }
}
