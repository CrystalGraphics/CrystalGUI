package com.example.mymod;

import com.crystalgui.application.ApplicationKind;

public final class Settings {

    public static final ApplicationKind APP = ApplicationKind.define("mymod:settings")
            .title("Sound & screen")
            .window(w -> w.size(400, 490))
            .sheet("mymod:settings")        // assets/mymod/ui/styles/settings.css
            .routes(r -> r.page("main", app -> new SettingsPage()))
            .start("main")
            .build();

    private Settings() {
    }
}
