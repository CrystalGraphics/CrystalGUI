package com.crystalgui.conformance.waapi;

import java.util.Collections;
import static org.junit.Assert.assertEquals;

import java.util.ArrayList;
import java.util.List;

import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-transitions/events-005.html}. */
final class CssEventsRepetition extends CssPage {

    CssEventsRepetition() {
        super("css/css-transitions/events-005.html",
                "");
        css("property repetition", () -> {
            UIElement div = addDiv("transition", "padding-left .01s, padding-left .02s", "padding-left", "1px");
            List<String> said = transitions(div);
            styleOf(div, "padding-left");
            style(div, "padding-left", "10px");
            assertEquals(List.of("END padding-left 0.02"), ends(said));
        });
        css("padding, padding-left", () -> {
            UIElement div = addDiv("transition", "padding .01s, padding-left .02s", "padding-left", "1px");
            List<String> said = transitions(div);
            styleOf(div, "padding-left");
            style(div, "padding-left", "10px");
            assertEquals(List.of("END padding-left 0.02"), ends(said));
        });
        css("padding-left, padding", () -> {
            UIElement div = addDiv("transition", "padding-left .01s, padding .02s", "padding-left", "1px");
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
