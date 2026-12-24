package com.example.cheststeps;

import com.crystalgui.CrystalGuiPlugin;
import com.crystalgui.application.ApplicationKind;

/** The chest after each step: cheststeps:chest1 to chest6, then two that draw the whole way at once. */
public final class ChestSteps implements CrystalGuiPlugin {

    @Override
    public void register(Registrar add) {
        for (int i = 1; i <= 8; i++) {
            int step = i;
            add.application(ApplicationKind.define("cheststeps:chest" + step)
                    .title("A chest")
                    .window(w -> w.size(560, 480))
                    .sheet("cheststeps:chest")
                    .routes(r -> r.page("main", app -> new ChestPage(step)))
                    .start("main")
                    .build());
        }
    }
}
