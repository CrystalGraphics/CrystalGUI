package com.example.drawings;

import com.crystalgui.application.ApplicationKind;
import com.crystalgui.ui.dom.UIElement;

import java.util.function.Supplier;

public final class Drawings {

    public static final ApplicationKind PRICES = app("prices", "Emerald prices", PricesPage::new);
    public static final ApplicationKind COMPASS = app("compass", "Compass", CompassPage::new);
    public static final ApplicationKind LIGHTS = app("lights", "Festival lights", LightsPage::new);
    public static final ApplicationKind NOTE = app("note", "Quest", NotePage::new);

    private Drawings() {
    }

    private static ApplicationKind app(String name, String title, Supplier<UIElement> page) {
        return ApplicationKind.define("drawings:" + name)
                .title(title)
                .window(w -> w.size(420, 320))
                .sheet("drawings:" + name)        // assets/drawings/ui/styles/<name>.css
                .routes(r -> r.page("main", app -> page.get()))
                .start("main")
                .build();
    }
}
