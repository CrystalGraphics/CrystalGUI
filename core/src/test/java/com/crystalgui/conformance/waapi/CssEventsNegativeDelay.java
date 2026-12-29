package com.crystalgui.conformance.waapi;

import java.util.Collections;
import static org.junit.Assert.assertEquals;

import java.util.ArrayList;
import java.util.List;

import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-transitions/events-003.html}. */
final class CssEventsNegativeDelay extends CssPage {

    CssEventsNegativeDelay() {
        super("css/css-transitions/events-003.html",
                "");
        css("duration: 0.02s, delay: -0.01s", () -> {
            UIElement div = addDiv("transition", "all .02s -.01s", "padding-left", "1px");
            List<String> said = transitions(div);
            styleOf(div, "padding-left");
            style(div, "padding-left", "10px");
            assertEquals(List.of("END padding-left 0.02"), ends(said));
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
