package com.crystalgui.conformance.waapi;

import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-animations/animation-iteration-count-calc.html}. */
final class CssIterationCountCalc extends CssPage {

    CssIterationCountCalc() {
        super("css/css-animations/animation-iteration-count-calc.html",
                "");
        css("calc() should be accepted in animation-iteration-count.", () -> {
            UIElement target = addDiv("animation-iteration-count", "calc(1 + 3)");
            assertStyle(target, "animation-iteration-count", "4");
        });
    }
}
