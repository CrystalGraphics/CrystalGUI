package com.crystalgui.style;

import static org.junit.Assert.assertTrue;

import java.lang.management.ManagementFactory;

import org.junit.Test;

import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;

/**
 * A playing animation allocates its new values and their slots, and nothing per element to work them out: 100 elements
 * at two properties each stay under 500 bytes an element a frame.
 */
public class AnimationAllocationTest extends UiDocumentTestBase {

    @Test
    public void samplingBuildsNoCollections() {
        document.styles().addStylesheet(StyleSheet.parse("@keyframes pulse { 0% { opacity: 0.2; width: 10px; }"
                + " 100% { opacity: 1; width: 30px; } } .c { animation: pulse 1s infinite alternate; height: 10px; }"));
        for (int i = 0; i < 100; i++) document.append(new UIElement().addClass("c"));
        for (int i = 0; i < 300; i++) frame();
        com.sun.management.ThreadMXBean bean = (com.sun.management.ThreadMXBean) ManagementFactory.getThreadMXBean();
        long id = Thread.currentThread().getId();
        long before = bean.getThreadAllocatedBytes(id);
        for (int i = 0; i < 200; i++) document.calculateStyle(0.016f);
        long each = (bean.getThreadAllocatedBytes(id) - before) / 200 / 100;
        assertTrue(each + " bytes an element a frame", each < 500);
    }

    /** A scroll-driven and a triggered animation nothing is scrolling: only their timelines are read each frame. */
    @Test
    public void aStillScrollTimelineWritesNothing() {
        document.styles().addStylesheet(StyleSheet.parse("@keyframes pulse { 0% { opacity: 0.2; width: 10px; }"
                + " 100% { opacity: 1; width: 30px; } } .list { height: 100px; overflow: auto; }"
                + " .c { height: 10px; animation: pulse linear both; animation-timeline: view(); }"
                + " .d { height: 10px; timeline-trigger: --t view() contain; animation: pulse 1s both;"
                + " animation-trigger: --t play-forwards; }"));
        UIElement list = new UIElement().addClass("list");
        document.append(list);
        for (int i = 0; i < 100; i++) list.append(new UIElement().addClass(i % 2 == 0 ? "c" : "d"));
        for (int i = 0; i < 300; i++) frame();
        for (int i = 0; i < 3000; i++) document.calculateStyle(0.016f);
        com.sun.management.ThreadMXBean bean = (com.sun.management.ThreadMXBean) ManagementFactory.getThreadMXBean();
        long id = Thread.currentThread().getId();
        long before = bean.getThreadAllocatedBytes(id);
        for (int i = 0; i < 200; i++) document.calculateStyle(0.016f);
        long each = (bean.getThreadAllocatedBytes(id) - before) / 200 / 100;
        assertTrue(each + " bytes an element a frame", each < 200);
    }
}
