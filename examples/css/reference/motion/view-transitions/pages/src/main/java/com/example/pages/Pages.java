package com.example.pages;

import com.crystalgui.application.ApplicationKind;

/** A list page and a detail page, for the picture of {@code @view-transition} in the view transitions reference. */
public final class Pages {

    public static final ApplicationKind APP = ApplicationKind.define("pages:pages")
            .title("Gems")
            .window(w -> w.size(480, 300))
            .sheet("pages:pages")
            .routes(r -> r.page("list", ListPage::new).page("detail", DetailPage::new))
            .start("list")
            .build();

    private Pages() {
    }
}
