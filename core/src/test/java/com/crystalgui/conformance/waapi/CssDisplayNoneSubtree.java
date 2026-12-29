package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;

import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-animations/display-none-prevents-starting-in-subtree.html}. */
final class CssDisplayNoneSubtree extends CssPage {

    CssDisplayNoneSubtree() {
        super("css/css-animations/display-none-prevents-starting-in-subtree.html",
                "@keyframes margin { 100% { margin-left: 200px } } #child { animation: margin 1s forwards }");
        css("Elements in a \"display: none\" tree cannot start CSS Animations.", () -> {
            UIElement container = addDiv();
            UIElement middle = addTo(container);
            UIElement child = addTo(middle);
            child.setId("child");
            assertEquals(1, container.getAnimations(true).size());
            style(container, "display", "none");
            assertEquals(0, container.getAnimations(true).size());
            style(container, "margin-left", "50px");
            style(middle, "margin-left", "100px");
            assertEquals(0, container.getAnimations(true).size());
        });
    }
}
