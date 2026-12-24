package com.example.racesteps;

import com.crystalgui.CrystalGuiPlugin;
import com.crystalgui.application.ApplicationKind;

/** The race after steps 1 to 3, as racesteps:race1 to race3, and the same with a slower title, as slow1 to slow3. */
public final class RaceSteps implements CrystalGuiPlugin {

    @Override
    public void register(Registrar add) {
        for (int i = 1; i <= 3; i++) {
            add.application(race("racesteps:race", i, 500));
            add.application(race("racesteps:slow", i, 1200));
        }
    }

    private static ApplicationKind race(String id, int step, int titleTakes) {
        return ApplicationKind.define(id + step)
                .title("Night race")
                .window(w -> w.size(640, 460))
                .sheet("racesteps:race")
                .routes(r -> r.page("main", app -> new FinishPage(step, titleTakes)))
                .start("main")
                .build();
    }
}
