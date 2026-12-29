package com.crystalgui.conformance.waapi;

import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-animations/empty-pseudo-class-with-animation.html}. */
final class CssEmptyPseudo extends CssPage {

    CssEmptyPseudo() {
        super("css/css-animations/empty-pseudo-class-with-animation.html",
                ".container { width: 100px; height: 100px; background-color: rgb(0, 255, 0) } .container:empty { background-color: rgb(255, 0, 0); animation: anim 1s } @keyframes anim {}");
        css("Setting an \"animation\" style property on an element does not interfere with the :empty pseudo-class.", () -> {
            UIElement container = addDiv();
            container.addClass("container");
            assertStyle(container, "background-color", "rgb(255, 0, 0)");
            frame(16);
            frame(16);
            container.append(new UIElement());
            assertStyle(container, "background-color", "rgb(0, 255, 0)");
        });
    }
}
