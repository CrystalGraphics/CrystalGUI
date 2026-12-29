package com.crystalgui.conformance.waapi;

import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-animations/responsive/column-width-001.html}. */
final class CssResponsiveColumnWidth extends CssPage {

    CssResponsiveColumnWidth() {
        super("css/css-animations/responsive/column-width-001.html",
                ".paused { animation-duration: 4s; animation-timing-function: linear; animation-delay: -2s; animation-play-state: paused } #container { column-width: 40px; font-size: 10px } #first { animation-name: first-anim } #second { animation-name: second-anim } #third { animation-name: third-anim } @keyframes first-anim { from { column-width: 3em } to { column-width: 5em } } @keyframes second-anim { from { column-width: 40px } to { column-width: calc(40px - 2em) } } @keyframes third-anim { from { column-width: 20px } to { column-width: inherit } }");
        css("column-width responds to font-size changes", () -> {
            UIElement container = addDiv();
            container.setId("container");
            UIElement first = addTo(container);
            first.setId("first");
            first.addClass("paused");
            UIElement second = addTo(container);
            second.setId("second");
            second.addClass("paused");
            UIElement third = addTo(container);
            third.setId("third");
            third.addClass("paused");
            assertStyle(first, "column-width", "40px");
            style(first, "font-size", "20px");
            assertStyle(first, "column-width", "80px");
        });
        css("column-width clamps to 0px", () -> {
            UIElement container = addDiv();
            container.setId("container");
            UIElement first = addTo(container);
            first.setId("first");
            first.addClass("paused");
            UIElement second = addTo(container);
            second.setId("second");
            second.addClass("paused");
            UIElement third = addTo(container);
            third.setId("third");
            third.addClass("paused");
            assertStyle(second, "column-width", "30px");
            style(second, "font-size", "90px");
            assertStyle(second, "column-width", "20px");
        });
        css("column-width responds to inherited changes", () -> {
            UIElement container = addDiv();
            container.setId("container");
            UIElement first = addTo(container);
            first.setId("first");
            first.addClass("paused");
            UIElement second = addTo(container);
            second.setId("second");
            second.addClass("paused");
            UIElement third = addTo(container);
            third.setId("third");
            third.addClass("paused");
            assertStyle(third, "column-width", "30px");
            style(container, "column-width", "auto");
            assertStyle(third, "column-width", "auto");
        });
    }
}
