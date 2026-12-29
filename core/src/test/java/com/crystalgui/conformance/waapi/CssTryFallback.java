package com.crystalgui.conformance.waapi;

/** {@code css/css-transitions/after-change-style-inherited-try-fallback.html}. */
final class CssTryFallback extends CssPage {

    CssTryFallback() {
        super("css/css-transitions/after-change-style-inherited-try-fallback.html",
                "");
leaveOut("Position fallback correctly applied to after-change style", "a position fallback's values are written at layout and do not transition yet");
            }
}
