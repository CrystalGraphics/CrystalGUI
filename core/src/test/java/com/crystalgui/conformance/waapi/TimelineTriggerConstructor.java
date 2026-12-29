package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;

import com.crystalgui.style.animation.TimelineTrigger;
import com.crystalgui.style.animation.AnimationRange;
import com.crystalgui.style.animation.ScrollTimeline;
import com.crystalgui.style.animation.ViewTimeline;
import com.crystalgui.style.animation.Timeline;

final class TimelineTriggerConstructor extends WaapiPage {

    TimelineTriggerConstructor() {
        super("web-animations/interfaces/TimelineTrigger/constructor.html");
        test("All values supplied (scroll timeline).", () -> {
            Timeline timeline = new ScrollTimeline(createDiv(), null);
            TimelineTrigger trigger = new TimelineTrigger(timeline, AnimationRange.parse("contain 10% contain 90%"),
                    AnimationRange.parse("cover 10% cover 90%"));
            assertSame(timeline, trigger.source());
            assertEquals(AnimationRange.parse("contain 10% contain 90%"), trigger.activationRange());
            assertEquals(AnimationRange.parse("cover 10% cover 90%"), trigger.activeRange());
        });
        test("All values supplied (view timeline).", () -> {
            Timeline timeline = new ViewTimeline(createDiv(), null, null, null);
            TimelineTrigger trigger = new TimelineTrigger(timeline, AnimationRange.parse("contain 10% contain 90%"),
                    AnimationRange.parse("cover 10% cover 90%"));
            assertSame(timeline, trigger.source());
            assertEquals(AnimationRange.parse("contain 10% contain 90%"), trigger.activationRange());
            assertEquals(AnimationRange.parse("cover 10% cover 90%"), trigger.activeRange());
        });
        test("Entry range supplied; active copied from entry", () -> {
            Timeline timeline = new ViewTimeline(createDiv(), null, null, null);
            TimelineTrigger trigger = new TimelineTrigger(timeline, AnimationRange.parse("contain 10% contain 90%"), AnimationRange.NORMAL);
            assertEquals(AnimationRange.parse("contain 10% contain 90%"), trigger.activeRange());
        });
        leaveOut("Empty ranges when no list is supplied.", "a Java TimelineTrigger is one range, given at construction");
        leaveOut("Empty ranges when empty list is supplied.", "a Java TimelineTrigger is one range, given at construction");
        leaveOut("Default values when an empty property bag is supplied.", "a Java TimelineTrigger is one range, given at construction");
        leaveOut("Active range supplied; entry copied from active", "a Java TimelineTrigger is one range, given at construction");
        leaveOut("Multiple (empty) timelines not supported", "a Java TimelineTrigger is one range, given at construction");
        leaveOut("Multiple timelines not supported", "a Java TimelineTrigger is one range, given at construction");
    }
}
