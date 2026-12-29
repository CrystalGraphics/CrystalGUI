package com.crystalgui.conformance.waapi;

import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-transitions/starting-style-size-container.html}. */
final class CssStartingContainer extends CssPage {

    CssStartingContainer() {
        super("css/css-transitions/starting-style-size-container.html",
                "#container { container-type: inline-size; width: 100px } #target { transition-property: background-color; transition-duration: 100s; transition-timing-function: steps(2, start); background-color: lime; display: none } @container (width > 300px) { @starting-style { #target { background-color: white } } } @container ((width > 200px) and (width < 300px)) { #target { display: block } @starting-style { #target { background-color: white } } } @container (width < 200px) { @starting-style { #target { background-color: red } } }");
        css("Triggered transition from first style update based on up-to-date container query", () -> {
            UIElement container = addDiv();
            container.setId("container");
            UIElement target = addTo(container);
            target.setId("target");
            frame(16);
            frame(16);
            assertStyle(target, "background-color", "rgb(0, 255, 0)");
            style(container, "width", "400px");
            style(target, "display", "block");
            frame(16);
            frame(16);
            assertStyle(target, "background-color", "rgb(128, 255, 128)");
        });
        css("Triggered transition from the display change inside the up-to-date container query", () -> {
            UIElement container = addDiv();
            container.setId("container");
            UIElement target = addTo(container);
            target.setId("target");
            frame(16);
            frame(16);
            assertStyle(target, "background-color", "rgb(0, 255, 0)");
            style(container, "width", "250px");
            frame(16);
            frame(16);
            assertStyle(target, "background-color", "rgb(128, 255, 128)");
        });
    }
}
