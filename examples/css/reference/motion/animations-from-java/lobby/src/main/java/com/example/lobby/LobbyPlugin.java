package com.example.lobby;

import com.crystalgui.CrystalGuiPlugin;

public final class LobbyPlugin implements CrystalGuiPlugin {

    @Override
    public void register(Registrar add) {
        add.application(Lobby.APP);
    }
}
