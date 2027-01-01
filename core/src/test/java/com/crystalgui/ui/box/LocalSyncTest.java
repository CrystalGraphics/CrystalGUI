package com.crystalgui.ui.box;

import static com.crystalgui.ui.box.BoxFixtures.box;
import static com.crystalgui.ui.box.BoxFixtures.sized;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import org.junit.Test;

/** A node shown or hidden re-syncs its own subtree, in place among its siblings, without walking the document. */
public class LocalSyncTest {

    private final UIDocument document = new UIDocument();
    private final UIElement list = sized(100f, 300f);
    private final UIElement a = sized(100f, 10f), b = sized(100f, 20f), c = sized(100f, 30f);

    private void layout() {
        document.update(100f, 300f);
    }

    private void build() {
        document.append(list);
        list.append(a);
        list.append(b);
        list.append(c);
        b.append(sized(50f, 5f));
        layout();
    }

    @Test
    public void hidingAndShowingARowRebuildsNothingElse() {
        build();
        int syncs = document.boxes().syncPasses();

        b.setDisplayed(false);
        layout();
        assertNull("a hidden row keeps no box", b.box());
        assertEquals("the row below it closes the gap", 10f, box(c).y(), 0.01f);

        b.setDisplayed(true);
        layout();
        assertEquals("shown again in its own place", 10f, box(b).y(), 0.01f);
        assertEquals(30f, box(c).y(), 0.01f);
        assertEquals("its children came back with it", 1, box(b).children().size());
        assertSame(box(list), box(b).host());
        assertEquals("neither change walked the document", syncs, document.boxes().syncPasses());
    }

    /** An element the stylesheet makes {@code position: fixed}, {@code left} across the screen. */
    private UIElement pinned(float left) {
        document.styles().addStylesheet(StyleSheet.parse(
                ".pinned { position: fixed; left: " + left + "px; top: 5px; width: 10px; height: 10px; }"));
        return new UIElement().addClass("pinned");
    }

    @Test
    public void aFixedBoxElsewhereDoesNotMakeARowWalkTheDocument() {
        document.append(pinned(70f));
        build();
        // A row with a transform would hold fixed boxes, so showing it again must not look like a change in that
        document.styles().addStylesheet(StyleSheet.parse(".turned { transform: rotate(90deg); }"));
        b.addClass("turned");
        layout();
        int syncs = document.boxes().syncPasses();

        b.setDisplayed(false);
        layout();
        b.setDisplayed(true);
        layout();
        assertEquals(30f, box(c).y(), 0.01f);
        assertEquals("neither change walked the document", syncs, document.boxes().syncPasses());
    }

    @Test
    public void aRowHoldingAFixedBoxStillWalksTheDocument() {
        UIElement inside = pinned(70f);
        build();
        b.append(inside);
        layout();
        int syncs = document.boxes().syncPasses();

        b.setDisplayed(false);
        layout();
        assertTrue("its fixed box leaves with it", document.boxes().syncPasses() > syncs);
        assertNull(inside.box());

        b.setDisplayed(true);
        layout();
        document.boxes().composeIfDirty();
        assertEquals("and comes back on the screen", 70f, inside.box().worldX(), 0.5f);
        assertEquals(5f, inside.box().worldY(), 0.5f);
    }

    @Test
    public void aChangeThatIsNotLocalStillSyncsTheDocument() {
        build();
        int syncs = document.boxes().syncPasses();
        list.append(sized(100f, 5f));
        layout();
        assertTrue("an insert walks the document", document.boxes().syncPasses() > syncs);
    }
}
