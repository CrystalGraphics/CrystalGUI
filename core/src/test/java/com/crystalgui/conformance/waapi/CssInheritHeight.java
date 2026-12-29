package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertTrue;

import java.util.List;

import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-transitions/inherit-height-transition.html}. */
final class CssInheritHeight extends CssPage {

    CssInheritHeight() {
        super("css/css-transitions/inherit-height-transition.html",
                "#outer, #outer * { height: inherit } #outer { height: 50px } #outer.collapsed { height: 0px; transition: height 0.01s }");
        css("Transitioned height, explicitly inherited down two DOM levels, should inherit correctly", () -> {
            UIElement outer = addDiv();
            outer.setId("outer");
            UIElement middle = addTo(outer);
            UIElement inner = addTo(middle);
            styleOf(inner, "height");
            List<String> said = transitions(outer);
            outer.addClass("collapsed");
            styleOf(inner, "height");
            frame(16);
            frame(100);
            frame(16);
            assertTrue(said.toString(), said.stream().anyMatch(each -> each.startsWith("END")));
            assertStyle(inner, "height", "0px");
        });
    }
}
