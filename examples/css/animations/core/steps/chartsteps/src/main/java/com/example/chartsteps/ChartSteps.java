package com.example.chartsteps;

import com.crystalgui.CrystalGuiPlugin;
import com.crystalgui.application.ApplicationKind;

/** The chart after steps 1 to 5 of the lesson, as chartsteps:steps1 to steps5. */
public final class ChartSteps implements CrystalGuiPlugin {

    @Override
    public void register(Registrar add) {
        for (int i = 1; i <= 5; i++) {
            int step = i;
            add.application(ApplicationKind.define("chartsteps:steps" + step)
                    .title("Steps")
                    .window(w -> w.size(560, 440))
                    .sheet("chartsteps:steps")
                    .routes(r -> r.page("main", app -> new StepsPage(step)))
                    .start("main")
                    .build());
        }
    }
}
