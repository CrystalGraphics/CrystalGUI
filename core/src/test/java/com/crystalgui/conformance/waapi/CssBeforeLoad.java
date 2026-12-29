package com.crystalgui.conformance.waapi;

/** {@code css/css-transitions/before-load-001.html}. */
final class CssBeforeLoad extends CssPage {

    CssBeforeLoad() {
        super("css/css-transitions/before-load-001.html",
                "");
        leaveOut("CSS Transitions Test: Transitioning before load event", "Chrome fails it too");
    }
}
