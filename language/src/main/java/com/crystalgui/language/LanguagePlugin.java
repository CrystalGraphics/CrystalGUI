package com.crystalgui.language;

import com.crystalgui.CrystalGuiPlugin;
import com.crystalgui.language.run.view.ScriptWorkbench;

/**
 * What the language jar adds: its grammars and engines, switched on when a file is first classified, and scripting
 * for any workbench that names {@code crystalgui:scripting}. Having the jar is what turns them on.
 */
public final class LanguagePlugin implements CrystalGuiPlugin {

    @Override
    public void register(Registrar add) {
        add.languages(LanguageStack::new).workbenchExtension(ScriptWorkbench::new);
    }
}
