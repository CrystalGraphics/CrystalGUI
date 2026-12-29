package com.crystalgui.conformance.waapi;

import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-transitions/starting-style-rule-pseudo-elements.html}. */
final class CssStartingPseudo extends CssPage {

    CssStartingPseudo() {
        super("css/css-transitions/starting-style-rule-pseudo-elements.html",
                "#target::before { transition-property: background-color, color; transition-duration: 100s; transition-timing-function: steps(2, start); color: green; background-color: white; content: '' } @starting-style { #target::before { background-color: black } } #target.red::before { background-color: red }");
        css("Triggered transition from first style update", () -> {
            UIElement target = addDiv();
            target.setId("target");
            target.addClass("trans");
            frame(16);
            frame(16);
            assertStyle(before(target), "color", "rgb(0, 128, 0)");
            assertStyle(before(target), "background-color", "rgb(128, 128, 128)");
        });
        css("Triggered transition from display:none to display:block", () -> {
            UIElement target = addDiv();
            target.setId("target");
            target.addClass("trans");
            frame(16);
            frame(16);
            style(target, "display", "none");
            target.addClass("red");
            assertStyle(before(target), "background-color", "rgb(255, 0, 0)");
            target.removeClass("red");
            assertStyle(before(target), "background-color", "rgb(255, 255, 255)");
            frame(16);
            frame(16);
            style(target, "display", "block");
            frame(16);
            frame(16);
            assertStyle(before(target), "background-color", "rgb(128, 128, 128)");
        });
        css("Triggered transition on DOM insertion", () -> {
            UIElement target = addDiv();
            target.setId("target");
            target.addClass("trans");
            frame(16);
            frame(16);
            target.removeSelf();
            frame(16);
            frame(16);
            document.append(target);
            frame(16);
            frame(16);
            assertStyle(before(target), "background-color", "rgb(128, 128, 128)");
        });
    }

    private static UIElement before(UIElement element) {
        for (UIElement child : element.composedChildren()) {
            if ("::before".equals(child.generatedName())) return child;
        }
        throw new AssertionError("no ::before");
    }
}
