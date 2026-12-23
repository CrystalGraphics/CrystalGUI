package com.example.lands;

import com.crystalgui.application.ApplicationKind;
import com.crystalgui.ui.dom.UIElement;

import java.util.function.Supplier;

public final class Lands {

    public static final ApplicationKind MAP = app("lands:map", "Map", MapPage::new);
    public static final ApplicationKind CURVE = app("lands:curve", "Speed curve", CurvePage::new);
    public static final ApplicationKind FORECAST = app("lands:forecast", "Today", ForecastPage::new);
    public static final ApplicationKind SIGN = app("lands:sign", "Signpost", SignPage::new);

    private Lands() {
    }

    private static ApplicationKind app(String id, String title, Supplier<UIElement> page) {
        return ApplicationKind.define(id)
                .title(title)
                .window(w -> w.size(420, 320))
                .sheet(id)        // "lands:map" is assets/lands/ui/styles/map.css
                .routes(r -> r.page("main", app -> page.get()))
                .start("main")
                .build();
    }
}
