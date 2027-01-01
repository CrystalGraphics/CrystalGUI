package com.crystalgui.ui.dom;

import com.crystalgui.render.CgUiPaintContext;
import com.crystalgui.ui.box.Box;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

/** {@link UIDocument#pictureVersion} holds while nothing a paint would draw differs, and moves when something does. */
public class PictureVersionTest {

    private final UIDocument document = new UIDocument();
    private final UIElement first = new UIElement();
    private final UIElement second = new UIElement();

    @Before
    public void setUp() {
        first.getStyle().getLayoutGroup().width(40f).height(20f);
        second.getStyle().getLayoutGroup().width(40f).height(20f);
        document.append(first);
        document.append(second);
        settle();
    }

    private long settle() {
        for (int i = 0; i < 3; i++) document.frame(0.016f, 200f, 100f);
        return document.pictureVersion();
    }

    private void assertChanges(String what, Runnable change) {
        long before = settle();
        assertTrue(what + ": not reusable before", before >= 0);
        change.run();
        assertNotEquals(what, before, settle());
    }

    @Test
    public void anIdleDocumentHolds() {
        long version = settle();
        assertTrue(version >= 0);
        assertEquals(version, settle());
    }

    @Test
    public void whatShowsMovesIt() {
        assertChanges("a size", () -> first.getStyle().getLayoutGroup().width(50f));
        assertChanges("an opacity", () -> first.getStyle().getGeneralGroup().opacity(0.5f));
        assertChanges("a repaint", first::repaint);
        assertChanges("an order", () -> document.insertAt(0, second));
        assertChanges("a removal", () -> second.removeSelf());
    }

    @Test
    public void anElementThatPaintsUnannouncedNeverHolds() {
        document.append(new UIElement() {
            @Override
            public void paintContent(CgUiPaintContext ctx, Box box) {
            }
        });
        assertEquals(-1L, settle());
    }
}
