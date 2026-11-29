package com.example.bank.client;

import com.crystalgraphics.lifecycle.CgLifecycleListener;
import com.crystalgraphics.platform.input.CgKeyBindings;
import com.crystalgraphics.platform.input.CgKeyCodes;
import com.example.bank.Bank;

/** Opens the bank from a key. Only on players' games: {@code META-INF/crystalgraphics/listeners} says {@code client}. */
public final class BankClient implements CgLifecycleListener {

    @Override
    public void onPreInit() {
        // B, until the player picks another key in Controls
        CgKeyBindings.declare("bank:open", CgKeyCodes.KEY_B, "bank:keys", () -> Bank.APP.open().show());
    }
}
