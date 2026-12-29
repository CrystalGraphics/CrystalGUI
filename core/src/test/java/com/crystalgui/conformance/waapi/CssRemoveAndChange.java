package com.crystalgui.conformance.waapi;

import java.util.List;

import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-transitions/transition-remove-and-change-immediate.html}. */
final class CssRemoveAndChange extends CssPage {

    CssRemoveAndChange() {
        super("css/css-transitions/transition-remove-and-change-immediate.html",
                "");
        css("Removing transition and changing width applies change immediately", () -> {
            UIElement div = addDiv("transition", "width 0.02s", "width", "0px");
            List<String> said = transitions(div);
            styleOf(div, "width");
            style(div, "width", "100px");
            frame(16);
            frame(50);
            frame(16);
            assertStyle(div, "width", "100px");
            style(div, "width", "0px");
            style(div, "transition", "");
            assertStyle(div, "width", "0px");
        });
    }
}
