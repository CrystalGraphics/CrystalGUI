package com.crystalgui.conformance.waapi;

import java.util.Collections;
import static org.junit.Assert.assertEquals;

import java.util.ArrayList;
import java.util.List;

import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-transitions/events-004.html}. */
final class CssEventsLists extends CssPage {

    CssEventsLists() {
        super("css/css-transitions/events-004.html",
                "");
        css("repeating lists", () -> {
            UIElement div = addDiv("padding", "1px");
            List<String> said = transitions(div);
            styleOf(div, "padding-left");
            style(div, "transition-property", "padding-top, padding-right, padding-bottom, padding-left");
            style(div, "transition-duration", "0.02s, 0.01s");
            style(div, "transition-timing-function", "linear, ease-in");
            style(div, "transition-delay", "0.01s, 0.02s");
            style(div, "padding", "10px");
            assertEquals(List.of("END padding-bottom 0.02", "END padding-left 0.01", "END padding-right 0.01", "END padding-top 0.02"), ends(said));
        });
        css("truncating lists", () -> {
            UIElement div = addDiv("padding", "1px");
            List<String> said = transitions(div);
            styleOf(div, "padding-left");
            style(div, "transition-property", "padding-top");
            style(div, "transition-duration", "0.02s, 0.01s");
            style(div, "transition-timing-function", "linear, ease-in");
            style(div, "transition-delay", "0.01s, 0.02s");
            style(div, "padding", "10px");
            assertEquals(List.of("END padding-top 0.02"), ends(said));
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
