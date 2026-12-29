package com.crystalgui.conformance.waapi;

import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-transitions/starting-style-rule-basic.html}. */
final class CssStartingBasic extends CssPage {

    CssStartingBasic() {
        super("css/css-transitions/starting-style-rule-basic.html",
                "#target { transition-property: background-color, color; transition-duration: 100s; transition-timing-function: steps(2, start); color: green; background-color: white } @starting-style { #target { background-color: black } } #target.red { background-color: red }");
        css("Triggered transition from first style update", () -> {
            UIElement target = addDiv();
            target.setId("target");
            target.addClass("trans");
            frame(16);
            frame(16);
            assertStyle(target, "color", "rgb(0, 128, 0)");
            assertStyle(target, "background-color", "rgb(128, 128, 128)");
        });
        css("Triggered transition from display:none to display:block", () -> {
            UIElement target = addDiv();
            target.setId("target");
            target.addClass("trans");
            frame(16);
            frame(16);
            style(target, "display", "none");
            target.addClass("red");
            assertStyle(target, "background-color", "rgb(255, 0, 0)");
            target.removeClass("red");
            assertStyle(target, "background-color", "rgb(255, 255, 255)");
            frame(16);
            frame(16);
            style(target, "display", "block");
            frame(16);
            frame(16);
            assertStyle(target, "background-color", "rgb(128, 128, 128)");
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
            assertStyle(target, "background-color", "rgb(128, 128, 128)");
        });
    }
}
