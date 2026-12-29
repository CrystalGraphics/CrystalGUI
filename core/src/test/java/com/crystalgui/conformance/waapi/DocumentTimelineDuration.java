package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertNull;

import com.crystalgui.style.animation.DocumentTimeline;

final class DocumentTimelineDuration extends WaapiPage {

    DocumentTimelineDuration() {
        super("web-animations/interfaces/DocumentTimeline/duration.tentative.html");
        test("A document timeline does not have a duration", () -> {
            assertNull(new DocumentTimeline().duration());
        });
    }
}
