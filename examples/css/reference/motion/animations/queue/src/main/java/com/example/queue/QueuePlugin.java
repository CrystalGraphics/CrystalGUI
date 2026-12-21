package com.example.queue;

import com.crystalgui.CrystalGuiPlugin;

public final class QueuePlugin implements CrystalGuiPlugin {

    @Override
    public void register(Registrar add) {
        add.application(Queue.APP);
    }
}
