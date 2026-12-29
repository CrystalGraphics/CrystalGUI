package com.crystalgui.conformance.waapi;

import com.crystalgui.style.animation.Animation;

final class StartTimeCompat extends WaapiPage {

    StartTimeCompat() {
        super("web-animations/timing-model/animations/start-time-compat.html");
        test("Checking the start time of animations started at various times between two page rendering updates", () -> {
            frames(2);
            // During a frame, and twice between frames: each starts at the time of the frame that takes it up
            Animation during = animate(createDiv(), 100 * SEC);
            frame(16);
            double first = timelineTime();
            Animation after = animate(createDiv(), 100 * SEC), again = animate(createDiv(), 100 * SEC);
            frame(16);
            double second = timelineTime();
            assertTime(first, during.startTime());
            assertTime(second, after.startTime());
            assertTime(second, again.startTime());
        });
    }
}
