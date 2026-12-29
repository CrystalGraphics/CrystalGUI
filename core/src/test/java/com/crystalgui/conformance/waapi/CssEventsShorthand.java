package com.crystalgui.conformance.waapi;

import java.util.Collections;
import static org.junit.Assert.assertEquals;

import java.util.ArrayList;
import java.util.List;

import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-transitions/events-001.html}. */
final class CssEventsShorthand extends CssPage {

    CssEventsShorthand() {
        super("css/css-transitions/events-001.html",
                "");
        css("transition:all changing padding-left", () -> {
            UIElement div = addDiv("transition", "all .01s linear", "padding-left", "1px");
            List<String> said = transitions(div);
            styleOf(div, "padding-left");
            style(div, "padding-left", "10px");
            assertEquals(List.of("END padding-left 0.01"), ends(said));
        });
        css("transition:all changing padding", () -> {
            UIElement div = addDiv("transition", "all .01s linear", "padding", "1px");
            List<String> said = transitions(div);
            styleOf(div, "padding-left");
            style(div, "padding", "10px");
            assertEquals(List.of("END padding-bottom 0.01", "END padding-left 0.01", "END padding-right 0.01", "END padding-top 0.01"), ends(said));
        });
        css("transition:all changing padding but not padding-bottom", () -> {
            UIElement div = addDiv("transition", "all .01s linear", "padding", "1px");
            List<String> said = transitions(div);
            styleOf(div, "padding-left");
            style(div, "padding", "10px 10px 1px 10px");
            assertEquals(List.of("END padding-left 0.01", "END padding-right 0.01", "END padding-top 0.01"), ends(said));
        });
        css("transition:padding changing padding-left", () -> {
            UIElement div = addDiv("transition", "padding .01s linear", "padding-left", "1px");
            List<String> said = transitions(div);
            styleOf(div, "padding-left");
            style(div, "padding-left", "10px");
            assertEquals(List.of("END padding-left 0.01"), ends(said));
        });
        css("transition:padding changing padding", () -> {
            UIElement div = addDiv("transition", "padding .01s linear", "padding", "1px");
            List<String> said = transitions(div);
            styleOf(div, "padding-left");
            style(div, "padding", "10px");
            assertEquals(List.of("END padding-bottom 0.01", "END padding-left 0.01", "END padding-right 0.01", "END padding-top 0.01"), ends(said));
        });
        css("transition:padding changing padding but not padding-bottom", () -> {
            UIElement div = addDiv("transition", "padding .01s linear", "padding", "1px");
            List<String> said = transitions(div);
            styleOf(div, "padding-left");
            style(div, "padding", "10px 10px 1px 10px");
            assertEquals(List.of("END padding-left 0.01", "END padding-right 0.01", "END padding-top 0.01"), ends(said));
        });
        css("transition:padding-left changing padding-left", () -> {
            UIElement div = addDiv("transition", "padding-left .01s linear", "padding-left", "1px");
            List<String> said = transitions(div);
            styleOf(div, "padding-left");
            style(div, "padding-left", "10px");
            assertEquals(List.of("END padding-left 0.01"), ends(said));
        });
        css("transition:padding-left changing padding", () -> {
            UIElement div = addDiv("transition", "padding-left .01s linear", "padding", "1px");
            List<String> said = transitions(div);
            styleOf(div, "padding-left");
            style(div, "padding", "10px");
            assertEquals(List.of("END padding-left 0.01"), ends(said));
        });
        css("transition:padding-left changing padding but not padding-bottom", () -> {
            UIElement div = addDiv("transition", "padding-left .01s linear", "padding", "1px");
            List<String> said = transitions(div);
            styleOf(div, "padding-left");
            style(div, "padding", "10px 10px 1px 10px");
            assertEquals(List.of("END padding-left 0.01"), ends(said));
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
