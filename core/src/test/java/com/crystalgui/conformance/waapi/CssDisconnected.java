package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.List;

import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-transitions/disconnected-element-001.html}. */
final class CssDisconnected extends CssPage {

    CssDisconnected() {
        super("css/css-transitions/disconnected-element-001.html",
                "");
        css("Transitions do not run on an element not in the document", () -> {
            UIElement div = addDiv("transition", "background-color 100s", "background-color", "red");
            List<String> said = transitions(div);
            div.removeSelf();
            styleOf(div, "background-color");
            style(div, "background-color", "green");
            styleOf(div, "background-color");
            frame(16);
            frame(16);
            assertEquals(List.of(), said);
        });
        css("Transitions do not run for an element newly added to the document", () -> {
            UIElement div = addDiv("transition", "background-color 100s", "background-color", "red");
            List<String> said = transitions(div);
            div.removeSelf();
            styleOf(div, "background-color");
            document.append(div);
            style(div, "background-color", "green");
            styleOf(div, "background-color");
            assertStyle(div, "background-color", "rgb(0, 128, 0)");
        });
        css("Transitions do not run for an element newly removed from the document", () -> {
            UIElement div = addDiv("transition", "background-color 100s", "background-color", "red");
            List<String> said = transitions(div);
            styleOf(div, "background-color");
            style(div, "background-color", "green");
            div.removeSelf();
            frame(16);
            frame(16);
            assertEquals(List.of(), said);
        });
        css("Transitions are canceled when an element is removed from the document", () -> {
            UIElement div = addDiv("transition", "background-color 100s", "background-color", "red");
            List<String> said = transitions(div);
            styleOf(div, "background-color");
            style(div, "background-color", "green");
            styleOf(div, "background-color");
            frame(16);
            assertTrue(said.toString(), said.stream().anyMatch(each -> each.startsWith("RUN")));
            div.removeSelf();
            frame(16);
            assertTrue(said.toString(), said.stream().anyMatch(each -> each.startsWith("CANCEL")));
        });
        css("Transitions are canceled when an element is re-parented", () -> {
            UIElement container = addDiv();
            UIElement div = addDiv("transition", "background-color 100s", "background-color", "red");
            List<String> said = transitions(div);
            styleOf(div, "background-color");
            style(div, "background-color", "green");
            styleOf(div, "background-color");
            frame(16);
            assertTrue(said.toString(), said.stream().anyMatch(each -> each.startsWith("RUN")));
            container.append(div);
            frame(16);
            assertTrue(said.toString(), said.stream().anyMatch(each -> each.startsWith("CANCEL")));
            assertStyle(div, "background-color", "rgb(0, 128, 0)");
        });
        css("Transitions are canceled when an element is re-parented to the same node", () -> {
            UIElement div = addDiv("transition", "background-color 100s", "background-color", "red");
            List<String> said = transitions(div);
            styleOf(div, "background-color");
            style(div, "background-color", "green");
            styleOf(div, "background-color");
            frame(16);
            assertTrue(said.toString(), said.stream().anyMatch(each -> each.startsWith("RUN")));
            document.append(div);
            frame(16);
            assertTrue(said.toString(), said.stream().anyMatch(each -> each.startsWith("CANCEL")));
            assertStyle(div, "background-color", "rgb(0, 128, 0)");
        });
    }
}
