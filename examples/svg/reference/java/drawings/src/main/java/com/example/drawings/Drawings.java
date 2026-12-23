package com.example.drawings;

import com.crystalgui.application.ApplicationKind;
import com.crystalgui.ui.dom.UIElement;

import java.util.function.Supplier;

public final class Drawings {

    public static final ApplicationKind PRICES = app("drawings:prices", "Emerald prices", PricesPage::new);
    public static final ApplicationKind COMPASS = app("drawings:compass", "Compass", CompassPage::new);
    public static final ApplicationKind ATLAS = app("drawings:atlas", "Island map", AtlasPage::new);
    public static final ApplicationKind LIGHTS = app("drawings:lights", "Festival lights", LightsPage::new);
    public static final ApplicationKind NOTE = app("drawings:note", "Quest", NotePage::new);

    private Drawings() {
    }

    private static ApplicationKind app(String id, String title, Supplier<UIElement> page) {
        return ApplicationKind.define(id)
                .title(title)
                .window(w -> w.size(420, 320))
                .sheet(id)        // "drawings:note" is assets/drawings/ui/styles/note.css
                .routes(r -> r.page("main", app -> page.get()))
                .start("main")
                .build();
    }
}
