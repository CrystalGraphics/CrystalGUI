package com.crystalgui.conformance.waapi;

/** {@code css/css-transitions/transitioncancel-001.html}. */
final class CssCancelHidden extends CssPage {

    CssCancelHidden() {
        super("css/css-transitions/transitioncancel-001.html",
                "");
        leaveOut("transitioncancel should be fired if the element is made display:none during the transition", "Chrome fails it too");
    }
}
