package com.example.moves;

import java.util.function.Supplier;

import com.crystalgui.CrystalGuiPlugin;
import com.crystalgui.application.ApplicationKind;
import com.crystalgui.ui.dom.UIElement;

public final class MovesPlugin implements CrystalGuiPlugin {

    @Override
    public void register(Registrar add) {
        add.application(app("spin", "Spin", 420, 300, Pages::spin));
        add.application(app("control", "Control", 700, 200, Pages::control));
        add.application(app("timing", "Timing", 700, 400, Pages::timing));
        add.application(app("composite", "Composite", 700, 270, Pages::composite));
        add.application(app("together", "Together", 700, 480, Pages::together));
        add.application(app("trigger", "Trigger", 420, 300, Pages::trigger));
        add.application(app("recolour", "Recolour", 420, 240, Pages::recolour));
        add.application(app("values", "Values", 700, 270, Pages::values));
    }

    private static ApplicationKind app(String id, String title, int width, int height, Supplier<UIElement> page) {
        return ApplicationKind.define("moves:" + id)
                .title(title)
                .window(w -> w.size(width, height))
                .sheet("moves:moves")
                .routes(r -> r.page("main", app -> page.get()))
                .start("main")
                .build();
    }
}
