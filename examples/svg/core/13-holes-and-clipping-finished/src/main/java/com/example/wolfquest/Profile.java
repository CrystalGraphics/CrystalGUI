package com.example.wolfquest;

import com.crystalgui.application.ApplicationKind;

public final class Profile {

    public static final ApplicationKind APP = ApplicationKind.define("wolfquest:profile")
            .title("Profile")
            .window(w -> w.size(700, 400))
            .sheet("wolfquest:profile")        // this connects your CSS file
            .routes(r -> r.page("main", app -> new ProfilePage()))
            .start("main")
            .build();

    private Profile() {
    }
}
