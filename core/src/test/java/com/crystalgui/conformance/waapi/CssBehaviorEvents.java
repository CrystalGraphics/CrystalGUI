package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertTrue;

import java.util.List;

import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-transitions/transition-behavior-events.html}. */
final class CssBehaviorEvents extends CssPage {

    CssBehaviorEvents() {
        super("css/css-transitions/transition-behavior-events.html",
                "");
        css("transitionrun events", () -> {
            UIElement one = addDiv("width", "auto", "transition", "width 3s -1s linear", "transition-behavior", "normal");
            UIElement two = addDiv("width", "auto", "transition", "width 3s -1s linear", "transition-behavior", "allow-discrete");
            List<String> first = transitions(one);
            List<String> second = transitions(two);
            styleOf(one, "width");
            style(one, "width", "100px");
            style(two, "width", "100px");
            frame(16);
            frame(16);
            frame(16);
            assertTrue(first.toString(), first.stream().noneMatch(each -> each.startsWith("RUN")));
            assertTrue(second.toString(), second.stream().anyMatch(each -> each.startsWith("RUN")));
        });
        css("transitionstart events", () -> {
            UIElement one = addDiv("width", "auto", "transition", "width 3s -1s linear", "transition-behavior", "normal");
            UIElement two = addDiv("width", "auto", "transition", "width 3s -1s linear", "transition-behavior", "allow-discrete");
            List<String> first = transitions(one);
            List<String> second = transitions(two);
            styleOf(one, "width");
            style(one, "width", "100px");
            style(two, "width", "100px");
            frame(16);
            frame(16);
            frame(16);
            assertTrue(first.toString(), first.stream().noneMatch(each -> each.startsWith("START")));
            assertTrue(second.toString(), second.stream().anyMatch(each -> each.startsWith("START")));
        });
    }
}
