package com.crystalgui.workbench.region;

import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.layout.SplitView;

import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** In a small window, or a page zoomed in, panels fold away for the editor and come back with the room. */
public class WorkbenchRegionFoldTest extends UiDocumentTestBase {

    private final UIElement editor = new UIElement();
    private WorkbenchRegions regions;
    private UIElement root;

    @Before
    public void openEveryRegion() {
        regions = new WorkbenchRegions(editor);
        for (DockRegion region : new DockRegion[] {DockRegion.SIDEBAR, DockRegion.AUXILIARY, DockRegion.PANEL}) {
            regions.host(region).show(RegionSide.PRIMARY, region.name(), new UIElement());
        }
        regions.sync();
        root = new UIElement();
        root.append(regions.root().layout(l -> l.heightPercent(100f)));
        document.append(root);
        size(1000, 600);
    }

    private void size(float width, float height) {
        root.layout(l -> l.width(width).height(height));
        for (int i = 0; i < 6; i++) frame();
    }

    private void assertShown(boolean left, boolean right, boolean bottom) {
        assertEquals("left", left, regions.isShown(DockRegion.SIDEBAR));
        assertEquals("right", right, regions.isShown(DockRegion.AUXILIARY));
        assertEquals("bottom", bottom, regions.isShown(DockRegion.PANEL));
    }

    @Test
    public void panelsMakeWayAndComeBack() {
        assertShown(true, true, true);
        size(560, 600);
        assertShown(true, false, true);
        size(400, 200);
        assertShown(false, false, false);
        assertEquals("all of it is the editor's", 400f, editor.box().width(), 0.5f);
        assertTrue("folded, not closed", regions.isVisible(DockRegion.SIDEBAR));
        size(1000, 600);
        assertShown(true, true, true);
    }

    /** The split's smallest width was the one it had with every panel in it. */
    @Test
    public void theRestFitsOnceAPanelIsGone() {
        editor.layout(l -> l.minWidth(240));
        regions.host(DockRegion.SIDEBAR).layout(l -> l.minWidth(170));
        regions.host(DockRegion.AUXILIARY).layout(l -> l.minWidth(170));
        size(1000, 600);
        size(560, 600);
        assertShown(true, false, true);
        assertEquals(560f, regions.host(DockRegion.SIDEBAR).box().width() + editor.box().width(), 0.5f);
    }

    @Test
    public void aNarrowWindowsSidePanelOpensReadableAndDragsSmaller() {
        size(560, 600);
        assertEquals(176f, regions.host(DockRegion.SIDEBAR).box().width(), 1f);
        for (UIElement each : regions.root().composedSubtree()) {
            if (each instanceof SplitView split && split.getOrientation() == SplitView.Orientation.HORIZONTAL
                    && split.paneCount() == 2) {
                split.setPercentageAt(0, 10f);
            }
        }
        size(560, 600);
        assertEquals("as small as it was dragged", 56f, regions.host(DockRegion.SIDEBAR).box().width(), 1f);
        size(1000, 600);
        assertEquals("a wide window's own share", 200f, regions.host(DockRegion.SIDEBAR).box().width(), 1f);
    }

    @Test
    public void oneAskedForStaysAndTheLastAskedForWins() {
        size(400, 200);
        regions.unfold(DockRegion.SIDEBAR);
        size(400, 200);
        assertShown(true, false, false);
        regions.unfold(DockRegion.AUXILIARY);
        size(400, 200);
        assertShown(false, true, false);
        regions.unfold(DockRegion.PANEL);
        size(400, 200);
        assertShown(false, true, true);
        size(1000, 600);
        size(400, 200);
        assertShown(false, false, false);
        assertFalse(regions.root().children().isEmpty());
    }
}
