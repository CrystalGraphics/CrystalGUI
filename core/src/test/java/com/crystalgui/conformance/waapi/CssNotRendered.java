package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.List;

import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-transitions/non-rendered-element-001.html}. */
final class CssNotRendered extends CssPage {

    CssNotRendered() {
        super("css/css-transitions/non-rendered-element-001.html",
                "");
        css("Transitions do not run on an element not being rendered", () -> {
            UIElement div = addDiv("transition", "background-color 100s", "background-color", "red", "display", "none");
            List<String> said = transitions(div);
            styleOf(div, "background-color");
            style(div, "background-color", "green");
            styleOf(div, "background-color");
            frame(16);
            frame(16);
            assertEquals(List.of(), said);
        });
        css("Transitions do not run for an element newly rendered", () -> {
            UIElement div = addDiv("transition", "background-color 100s", "background-color", "red", "display", "none");
            List<String> said = transitions(div);
            styleOf(div, "background-color");
            style(div, "display", "block");
            style(div, "background-color", "green");
            styleOf(div, "background-color");
            assertStyle(div, "background-color", "rgb(0, 128, 0)");
        });
        css("Transitions do not run for an element newly made not rendered", () -> {
            UIElement div = addDiv("transition", "background-color 100s", "background-color", "red");
            List<String> said = transitions(div);
            styleOf(div, "background-color");
            style(div, "background-color", "green");
            style(div, "display", "none");
            frame(16);
            frame(16);
            assertEquals(List.of(), said);
        });
        css("Transitions are canceled when an element is no longer rendered", () -> {
            UIElement div = addDiv("transition", "background-color 100s", "background-color", "red");
            List<String> said = transitions(div);
            styleOf(div, "background-color");
            style(div, "background-color", "green");
            styleOf(div, "background-color");
            frame(16);
            assertTrue(said.toString(), said.stream().anyMatch(each -> each.startsWith("RUN")));
            style(div, "display", "none");
            frame(16);
            assertTrue(said.toString(), said.stream().anyMatch(each -> each.startsWith("CANCEL")));
        });
    }
}
