package com.crystalgui.conformance.waapi;

import java.util.Collections;
import static org.junit.Assert.assertEquals;

import java.util.ArrayList;
import java.util.List;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-transitions/animations/transition-end-event-shorthands.html}. */
final class CssEndEventShorthands extends CssPage {

    CssEndEventShorthands() {
        super("css/css-transitions/animations/transition-end-event-shorthands.html",
                "#box { transition: padding 1s; padding: 0px 1px 2px 3px }");
        css("Transition end events generated for transition on shorthand property", () -> {
            UIElement div = addDiv();
            List<String> said = transitions(div);
            div.setId("box");
            frame(16);
            frame(16);
            style(div, "padding", "8px 7px 2px 5px");
            List<String> properties = new ArrayList<>();
            for (Animation each : document.getAnimations()) properties.add(each.transitionProperty());
            Collections.sort(properties);
            assertEquals(List.of("padding-left", "padding-right", "padding-top"), properties);
            for (Animation each : document.getAnimations()) each.finish();
            assertEquals(List.of("END padding-left 1", "END padding-right 1", "END padding-top 1"), ends(said));
        });
    }

    /** Past every end, and the {@code transitionend}s heard, by property. */
    private List<String> ends(List<String> said) {
        frame(16);
        frame(100);
        frame(16);
        List<String> ends = new ArrayList<>();
        for (String each : said) if (each.startsWith("END")) ends.add(each);
        Collections.sort(ends);
        return ends;
    }
}
