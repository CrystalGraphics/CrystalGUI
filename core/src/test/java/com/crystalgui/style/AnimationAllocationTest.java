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
}
