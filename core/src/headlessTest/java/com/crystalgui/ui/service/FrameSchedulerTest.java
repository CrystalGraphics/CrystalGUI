package com.crystalgui.ui.service;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.crystalgui.core.signal.Connection;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;

import java.util.ArrayList;
import java.util.List;
import org.junit.Test;

/** The document's frame callbacks and timers: each owned by an element, each stopped by its connection. */
public class FrameSchedulerTest {

    @Test
    public void aHookIsDroppedWhenItsOwnerLeavesTheTree() {
        UIDocument document = new UIDocument();
        UIElement node = ServiceFixtures.at("node", 0, 0, 100, 100);
        document.append(node);
        List<String> log = new ArrayList<>();
        document.scheduler().every(node, delta -> log.add("tick"));

        document.scheduler().tick(0.016f);
        assertEquals(1, log.size());

        document.remove(node);
        document.scheduler().tick(0.016f);
        assertEquals("registration was one-way in the old engine, so the only thing that could stop a "
                + "ticker was the ticker", 1, log.size());
        assertEquals(0, document.scheduler().hookCount());
    }

    @Test
    public void aHookStopsByDisconnectingItself() {
        UIDocument document = new UIDocument();
        UIElement node = ServiceFixtures.at("node", 0, 0, 100, 100);
        document.append(node);
        List<String> log = new ArrayList<>();
        document.scheduler().every(node, (delta, self) -> {
            log.add("tick");
            self.disconnect();
        });

        document.scheduler().tick(0.016f);
        document.scheduler().tick(0.016f);
        assertEquals(1, log.size());
    }

    @Test
    public void itsConnectionStopsAHookFromOutside() {
        UIDocument document = new UIDocument();
        UIElement node = ServiceFixtures.at("node", 0, 0, 100, 100);
        document.append(node);
        List<String> log = new ArrayList<>();
        Connection hook = document.scheduler().every(node, delta -> log.add("tick"));
        document.scheduler().tick(0.016f);
        hook.disconnect();
        document.scheduler().tick(0.016f);
        assertEquals(1, log.size());
        assertFalse(hook.isConnected());
        assertEquals(0, document.scheduler().hookCount());
    }

    @Test
    public void everyIfAbsentAnswersTheLiveHooksConnection() {
        UIDocument document = new UIDocument();
        UIElement node = ServiceFixtures.at("node", 0, 0, 100, 100);
        document.append(node);
        FrameScheduler.Hook hook = delta -> { };
        Connection first = document.scheduler().everyIfAbsent(node, hook);
        assertTrue("the same hook is not registered twice", first == document.scheduler().everyIfAbsent(node, hook));
        assertEquals(1, document.scheduler().hookCount());
    }

    @Test
    public void nextFrameRunsOnce() {
        UIDocument document = new UIDocument();
        UIElement node = ServiceFixtures.at("node", 0, 0, 100, 100);
        document.append(node);
        List<String> log = new ArrayList<>();
        document.scheduler().nextFrame(node, () -> log.add("ran"));
        assertTrue("not before the frame", log.isEmpty());
        document.scheduler().tick(0.016f);
        document.scheduler().tick(0.016f);
        assertEquals(List.of("ran"), log);
    }

    private long now = 1_000_000_000L;

    private void at(UIDocument document, double seconds) {
        now = 1_000_000_000L + (long) (seconds * 1e9);
        document.timeline().sample();
        document.scheduler().tick(0.016f);
    }

    @Test
    public void afterAndRepeatCountTheDocumentsTime() {
        UIDocument document = new UIDocument();
        document.timeline().virtualClock(() -> now);
        UIElement node = ServiceFixtures.at("node", 0, 0, 100, 100);
        document.append(node);
        List<String> log = new ArrayList<>();
        document.scheduler().after(node, 0.5, () -> log.add("after"));
        Connection blink = document.scheduler().repeat(node, 0.2, () -> log.add("blink"));
        at(document, 0.1);
        assertTrue(log.isEmpty());
        at(document, 0.25);
        assertEquals(List.of("blink"), log);
        at(document, 0.5);
        // Both due by this frame: they run in its drain, in the loop's order
        assertEquals(2, log.stream().filter("blink"::equals).count());
        assertTrue(log.contains("after"));
        blink.disconnect();
        at(document, 2.0);
        assertEquals("a timer runs once; a disconnected repeat stops", 3, log.size());
    }

    @Test
    public void aTimerWaitsWhileTheDocumentIsPaused() {
        UIDocument document = new UIDocument();
        document.timeline().virtualClock(() -> now);
        UIElement node = ServiceFixtures.at("node", 0, 0, 100, 100);
        document.append(node);
        List<String> log = new ArrayList<>();
        document.scheduler().after(node, 0.5, () -> log.add("after"));
        at(document, 0.2);
        document.timeline().pause();
        at(document, 5.0);
        assertTrue("paused, the document's time stood at 0.2 s", log.isEmpty());
        document.timeline().play();
        at(document, 5.4);
        assertEquals(List.of("after"), log);
    }

    @Test
    public void aTimerSetBeforeItsElementJoinsWaitsForIt() {
        UIDocument document = new UIDocument();
        document.timeline().virtualClock(() -> now);
        UIElement node = ServiceFixtures.at("node", 0, 0, 100, 100);
        List<String> log = new ArrayList<>();
        document.scheduler().after(node, 0.1, () -> log.add("after"));
        at(document, 0.5);
        assertTrue("not before it joins", log.isEmpty());
        document.append(node);
        at(document, 0.6);
        assertEquals(List.of("after"), log);
    }

    @Test
    public void aTimerWhoseElementLeavesIsDroppedAndNeverFires() {
        UIDocument document = new UIDocument();
        document.timeline().virtualClock(() -> now);
        UIElement node = ServiceFixtures.at("node", 0, 0, 100, 100);
        document.append(node);
        List<String> log = new ArrayList<>();
        Connection timer = document.scheduler().after(node, 0.5, () -> log.add("after"));
        at(document, 0.1);
        node.removeSelf();
        at(document, 0.2);
        assertFalse("dropped by the next frame", timer.isConnected());
        document.append(node);
        at(document, 5.0);
        assertTrue("its element coming back later does not bring it back", log.isEmpty());
    }

    @Test
    public void aTimerSetBeforeItsElementJoinsIsDroppedIfItLeavesBeforeItIsDue() {
        UIDocument document = new UIDocument();
        document.timeline().virtualClock(() -> now);
        UIElement node = ServiceFixtures.at("node", 0, 0, 100, 100);
        List<String> log = new ArrayList<>();
        Connection timer = document.scheduler().repeat(node, 1.0, () -> log.add("blink"));
        document.append(node);
        at(document, 0.2);
        node.removeSelf();
        at(document, 0.3);
        assertFalse(timer.isConnected());
        document.append(node);
        at(document, 3.0);
        assertTrue(log.isEmpty());
    }
}
