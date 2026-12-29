package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;

import com.crystalgui.style.animation.DocumentTimeline;

final class DocumentTimelineConstructor extends WaapiPage {

    DocumentTimelineConstructor() {
        super("web-animations/interfaces/DocumentTimeline/constructor.html");
        test("An origin time of zero is used when none is supplied", () -> {
            document.timeline().virtualClock(DocumentTimeline::hostNanos);
            frame(0);
            assertEquals(timelineTime(), new DocumentTimeline().currentTime(), 50);
        });
        test("A zero origin time produces a document timeline with a current time identical to the default document timeline", () -> {
            document.timeline().virtualClock(DocumentTimeline::hostNanos);
            frame(0);
            assertEquals(timelineTime(), new DocumentTimeline(0).currentTime(), 50);
        });
        test("A positive origin time makes the document timeline's current time lag behind the default document timeline", () -> {
            document.timeline().virtualClock(DocumentTimeline::hostNanos);
            frame(0);
            assertEquals(timelineTime() - 10 * SEC, new DocumentTimeline(10 * SEC).currentTime(), 50);
        });
        test("A negative origin time makes the document timeline's current time run ahead of the default document timeline", () -> {
            document.timeline().virtualClock(DocumentTimeline::hostNanos);
            frame(0);
            assertEquals(timelineTime() + 10 * SEC, new DocumentTimeline(-10 * SEC).currentTime(), 50);
        });
    }
}
