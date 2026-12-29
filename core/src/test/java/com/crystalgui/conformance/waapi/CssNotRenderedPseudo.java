package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertTrue;

import java.util.List;

import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-transitions/non-rendered-element-002.html}. */
final class CssNotRenderedPseudo extends CssPage {

    CssNotRenderedPseudo() {
        super("css/css-transitions/non-rendered-element-002.html",
                ".init-before::before { content: ''; width: 0px; transition: width 100s } .init-before.change::before { width: 100px } .init-before.cancel::before { content: none } .init-after::after { content: ''; width: 0px; transition: width 100s } .init-after.change::after { width: 100px } .init-after.cancel::after { content: none }");
        css("Transitions on ::before/::after pseudo-elements are canceled when the content property is cleared", () -> {
            {
            UIElement div = addDiv();
            div.addClass("init-before");
            List<String> said = transitions(div);
            styleOf(div, "width");
            frame(16);
            div.addClass("change");
            frame(16);
            frame(16);
            assertTrue(said.toString(), said.stream().anyMatch(each -> each.startsWith("RUN width")));
            div.addClass("cancel");
            frame(16);
            frame(16);
            assertTrue(said.toString(), said.stream().anyMatch(each -> each.startsWith("CANCEL width")));
            div.removeSelf();
            }
            {
            UIElement div = addDiv();
            div.addClass("init-after");
            List<String> said = transitions(div);
            styleOf(div, "width");
            frame(16);
            div.addClass("change");
            frame(16);
            frame(16);
            assertTrue(said.toString(), said.stream().anyMatch(each -> each.startsWith("RUN width")));
            div.addClass("cancel");
            frame(16);
            frame(16);
            assertTrue(said.toString(), said.stream().anyMatch(each -> each.startsWith("CANCEL width")));
            div.removeSelf();
            }
        });
    }
}
