package com.crystalgui.conformance.waapi;

/** {@code css/css-transitions/dynamic-root-element.html}. */
final class CssDynamicRoot extends CssPage {

    CssDynamicRoot() {
        super("css/css-transitions/dynamic-root-element.html",
                "");
        leaveOut("Transitions don't incorrectly start on dynamic document element insertion", "Java has no realms or documents in frames");
    }
}
