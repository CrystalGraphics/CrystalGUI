package com.example.tipvariations;

import com.crystalgui.application.ApplicationKind;
import com.crystalgui.application.Presentation;

/** <em>Tip of the day</em> with each of <em>Make frosted glass</em>'s Java variations, so that all of them really run. */
public final class TipVariations {

    public static final ApplicationKind PANEL = ApplicationKind.define("tipvariations:panel")
            .title("Tip of the day")
            .window(w -> w.size(420, 240))
            .sheet("tips:tips")        // assets/tips/ui/styles/tips.css
            .routes(r -> r.page("main", app -> new PanelPage()))
            .start("main")
            .build();

    public static final ApplicationKind SCREEN = ApplicationKind.define("tipvariations:screen")
            .title("Tip of the day")
            .window(w -> w.size(420, 240))
            .presents(Presentation.SCREEN)        // open as a game screen
            .screen(s -> s.fills())               // the page fills the whole screen
            .sheet("tips:tips")        // assets/tips/ui/styles/tips.css
            .routes(r -> r.page("main", app -> new TipPage()))
            .start("main")
            .build();

    public static final ApplicationKind BRIGHT_SCREEN = ApplicationKind.define("tipvariations:bright-screen")
            .title("Tip of the day")
            .window(w -> w.size(420, 240))
            .presents(Presentation.SCREEN)        // open as a game screen
            .screen(s -> s.fills().background(ApplicationKind.Screen.Background.NONE))
            .sheet("tips:tips")        // assets/tips/ui/styles/tips.css
            .routes(r -> r.page("main", app -> new TipPage()))
            .start("main")
            .build();

    public static final ApplicationKind BUILT_IN_GLASS = ApplicationKind.define("tipvariations:built-in-glass")
            .title("Tip of the day")
            .window(w -> w.size(420, 240).glass())
            .sheet("tips:tips")        // assets/tips/ui/styles/tips.css
            .routes(r -> r.page("main", app -> new TipPage()))
            .start("main")
            .build();

    /** What the page warns about: without {@code fills()}, the page is in the middle of the screen, with no glass. */
    public static final ApplicationKind NOT_FILLED = ApplicationKind.define("tipvariations:not-filled")
            .title("Tip of the day")
            .presents(Presentation.SCREEN)
            .sheet("tips:tips")
            .routes(r -> r.page("main", app -> new TipPage()))
            .start("main")
            .build();

    /** What the page warns about: {@code content()} doesn't load the stylesheet. */
    public static final ApplicationKind CONTENT = ApplicationKind.define("tipvariations:content")
            .title("Tip of the day")
            .window(w -> w.size(420, 240))
            .sheet("tips:tips")
            .content(app -> new TipPage())
            .build();

    private TipVariations() {
    }
}
