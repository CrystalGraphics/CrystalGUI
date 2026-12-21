package com.example.pages;

import com.crystalgui.CrystalGuiPlugin;

public final class PagesPlugin implements CrystalGuiPlugin {

    @Override
    public void register(Registrar add) {
        add.application(Pages.APP);
    }
}
