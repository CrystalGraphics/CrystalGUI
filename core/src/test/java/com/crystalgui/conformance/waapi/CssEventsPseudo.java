package com.crystalgui.conformance.waapi;

import java.util.Collections;
import static org.junit.Assert.assertEquals;

import java.util.ArrayList;
import java.util.List;

import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-transitions/events-006.html}. */
final class CssEventsPseudo extends CssPage {

    CssEventsPseudo() {
        super("css/css-transitions/events-006.html",
                ".before::before, .after:after { content: ''; transition: padding-left .01s; padding-left: 1px } .before.active::before, .after.active:after { padding-left: 10px }");
        css("transition padding-left on ::before", () -> {
            UIElement div = addDiv();
            div.addClass("before");
            List<String> said = transitions(div);
            styleOf(div, "padding-left");
            div.addClass("active");
            assertEquals(List.of("END padding-left 0.01 ::before"), ends(said));
        });
        css("transition padding-left on ::after", () -> {
            UIElement div = addDiv();
            div.addClass("after");
            List<String> said = transitions(div);
            styleOf(div, "padding-left");
            div.addClass("active");
            assertEquals(List.of("END padding-left 0.01 ::after"), ends(said));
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
