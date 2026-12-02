package com.crystalgui.style.theme;

import com.crystalgui.CrystalGuiPlugin;

/** Lists a theme and a scheme as a mod's plug-in does, for {@link ThemeChoiceTest}. */
public final class ListedThemesPlugin implements CrystalGuiPlugin {

    @Override
    public void register(Registrar add) {
        add.theme("listedtest:listed").scheme("listedtest:listed");
    }
}
