package com.crystalgui.conformance.waapi;

/** {@code css/css-transitions/starting-style-adjustment.html}. */
final class CssStartingAdjustment extends CssPage {

    CssStartingAdjustment() {
        super("css/css-transitions/starting-style-adjustment.html",
                "");
        leaveOut("The display property in <legend> @starting-style should be blockified so no transition should start", "there is no <legend> element");
    }
}
