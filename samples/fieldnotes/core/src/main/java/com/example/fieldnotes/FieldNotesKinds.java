package com.example.fieldnotes;

import com.crystalgui.CrystalGuiPlugin;


/** Puts Field Notes in every desktop's launcher. Found through {@code META-INF/services}. */
public final class FieldNotesKinds implements CrystalGuiPlugin {

    public FieldNotesKinds() {
    }

    @Override
    public void register(Registrar add) {
        add.application(FieldNotesApplication.KIND);
    }
}
