package com.example.townsteps;

import com.crystalgui.CrystalGuiPlugin;
import com.crystalgui.application.ApplicationKind;

/** The map with its drawer held in one place: townsteps:hold0, hold40, hold50 and hold100, by how far it's open in percent. */
public final class TownSteps implements CrystalGuiPlugin {

    @Override
    public void register(Registrar add) {
        for (int at : new int[] {0, 40, 50, 100}) {
            add.application(ApplicationKind.define("townsteps:hold" + at)
                    .title("Town map")
                    .window(w -> w.size(420, 560))
                    .sheet("townsteps:town")
                    .routes(r -> r.page("main", app -> new TownPage(at / 100f)))
                    .start("main")
                    .build());
        }
    }
}
