package com.crystalgui.conformance.waapi;

/** {@code css/css-transitions/transition-events-with-document-change.html}. */
final class CssCancelDocumentChange extends CssPage {

    CssCancelDocumentChange() {
        super("css/css-transitions/transition-events-with-document-change.html",
                "");
        leaveOut("transition events for an element changing document", "it moves an element into an iframe");
    }
}
