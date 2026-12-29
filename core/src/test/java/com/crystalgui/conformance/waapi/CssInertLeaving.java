package com.crystalgui.conformance.waapi;

import com.crystalgui.ui.input.FocusPolicy;
import static org.junit.Assert.assertNotSame;

import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-transitions/inert-while-transitioning-to-display-none.html}. */
final class CssInertLeaving extends CssPage {

    CssInertLeaving() {
        super("css/css-transitions/inert-while-transitioning-to-display-none.html",
                ".ready { transition: display 500ms }");
        css("Elements which are transitioning to display:none should be inert.", () -> {
            UIElement panel = addDiv();
            UIElement button = addTo(panel);
            button.setFocusPolicy(FocusPolicy.FOCUSABLE);
            panel.addClass("ready");
            styleOf(panel, "display");
            style(panel, "display", "none");
            frame(16);
            document.focus().requestFocus(button);
            assertNotSame(button, document.focus().focused());
        });
    }
}
