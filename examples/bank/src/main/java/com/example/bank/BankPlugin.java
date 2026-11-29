package com.example.bank;

import com.crystalgui.CrystalGuiPlugin;

/**
 * Tells CrystalGUI about the bank, on players' games and on the server. CrystalGUI finds this class by its name in
 * {@code META-INF/services/com.crystalgui.CrystalGuiPlugin}.
 */
public final class BankPlugin implements CrystalGuiPlugin {

    @Override
    public void register(Registrar add) {
        add.application(Bank.APP);
    }
}
