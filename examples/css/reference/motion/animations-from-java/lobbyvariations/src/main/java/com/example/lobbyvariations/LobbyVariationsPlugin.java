package com.example.lobbyvariations;

import com.crystalgui.CrystalGuiPlugin;

public final class LobbyVariationsPlugin implements CrystalGuiPlugin {

    @Override
    public void register(Registrar add) {
        add.application(LobbyVariations.DETAILS);
        add.application(LobbyVariations.MOMENT);
        add.application(LobbyVariations.SCROLL);
        add.application(LobbyVariations.DRAG);
        add.application(LobbyVariations.TRIGGER);
        add.application(LobbyVariations.KEYFRAMES);
        add.application(LobbyVariations.PLUS_ONE);
        add.application(LobbyVariations.LEAVING);
        add.application(LobbyVariations.FOUND);
    }
}
