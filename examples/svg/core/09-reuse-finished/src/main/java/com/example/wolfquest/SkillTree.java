package com.example.wolfquest;

import com.crystalgui.application.ApplicationKind;

public final class SkillTree {

    public static final ApplicationKind APP = ApplicationKind.define("wolfquest:skills")
            .title("Skill tree")
            .window(w -> w.size(680, 480))
            .sheet("wolfquest:skills")        // this connects your CSS file
            .routes(r -> r.page("main", app -> new SkillsPage()))
            .start("main")
            .build();

    private SkillTree() {
    }
}
