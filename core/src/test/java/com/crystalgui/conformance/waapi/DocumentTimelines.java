package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertTrue;

final class DocumentTimelines extends WaapiPage {

    DocumentTimelines() {
        super("web-animations/timing-model/timelines/document-timelines.html");
        test("Document timelines report current time relative to navigationStart", () -> {
            assertTrue("positive", timelineTime() >= 0);
            double before = timelineTime();
            frame(16);
            assertTime(before + 16, timelineTime());
        });
        leaveOut("Child frames do not report negative initial times");
        leaveOut("Document timeline current time remains valid for a hidden iframe");
    }
}
