package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertSame;

import com.crystalgui.ui.dom.UIDocument;

final class DocumentTimelineProperty extends WaapiPage {

    DocumentTimelineProperty() {
        super("web-animations/interfaces/Document/timeline.html");
        test("Document.timeline returns the default document timeline", () -> {
            assertSame(document.timeline(), document.timeline());
            assertNotSame(document.timeline(), new UIDocument().timeline());
        });
    }
}
