package com.crystalgui.desktop.app;

import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.service.AnchoredPlacement;
import com.crystalgui.application.ApplicationKind;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import com.crystalgraphics.platform.input.CgSystemInput;
import com.crystalgui.desktop.Desktop;
import com.crystalgui.desktop.motion.WindowAnimator;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.overlay.Popover;
import com.crystalgui.widget.text.UIText;

import dev.vfyjxf.taffy.style.TaffyPosition;

/** An application's popups: its top layer is a surface of its own, the shell shows it, and the shell keeps it in the work area. */
public class PopupLayerTest {

    private static final class Stub implements AppDocument.Backend {
        @Override
        public boolean consumeMouseEvent(CgSystemInput.Mouse.Event event) {
            return true;
        }

        @Override
        public boolean consumeKeyboardEvent(CgSystemInput.Keyboard.Event event) {
            return true;
        }

        @Override
        public void close() {
        }
    }

    private static final ApplicationKind KIND = ApplicationKind.define("test:popups").title("Popups").multiInstance().build();

    private boolean animationsWere;
    private UIDocument applicationDocument;
    private PopupLayer layer;
    private AppDocument document;

    @Before
    public void open() {
        animationsWere = WindowAnimator.isEnabled();
        WindowAnimator.setEnabled(false);
        applicationDocument = new UIDocument();
        applicationDocument.styles().addStylesheet(StyleSheet.parse(ClientRoot.SHEET + PopupLayer.SHEET));
        layer = new PopupLayer();
        applicationDocument.useTopLayer(layer);
        document = new AppDocument(applicationDocument, new Stub());
    }

    @After
    public void restore() {
        WindowAnimator.setEnabled(animationsWere);
    }

    private UIElement popup(float left, float top, float width, float height) {
        UIElement popup = new UIElement();
        applicationDocument.append(popup);
        popup.layout(l -> l.positionType(TaffyPosition.ABSOLUTE).left(left).top(top).width(width).height(height));
        applicationDocument.promote(popup);
        return popup;
    }

    @Test
    public void theTopLayerIsThePopupLayer() {
        assertSame(layer, document.popups());
        assertSame(layer, applicationDocument.topLayerNode());
    }

    /** A popup's fade on the compositor, which moves nothing in the layer's picture, left it open and see-through. */
    @Test
    public void aPopupFadesInTheApplicationFromItsFirstFrame() throws InterruptedException {
        applicationDocument.styles().animations().compositor(() -> true, () -> 1);
        applicationDocument.styles().addStylesheet(StyleSheet.parse("popover { transition: opacity 0.1s; opacity: 0; } popover:popover-open { opacity: 1; }"));
        Popover popover = new Popover();
        popover.append(new UIText("A menu"));
        applicationDocument.append(popover);
        applicationDocument.frame(0.02f, 400, 300);
        popover.showAt(20f, 20f, null);
        // The fade runs on the wall's clock here
        long until = System.nanoTime() + 3_000_000_000L;
        for (int i = 0; i < 3 || popover.box().opacity() < 1f && System.nanoTime() < until; i++) {
            Thread.sleep(5);
            applicationDocument.frame(0.02f, 400, 300);
            layer.committed();
            assertNull("frame " + i, applicationDocument.styles().animations().promoted(popover));
        }
        assertEquals(1f, popover.box().opacity(), 0.001f);
    }

    /** Nothing of the window is in the popups' picture, so the shell draws their glass over the window itself. */
    @Test
    public void aPopupsGlassIsTheShellsToDraw() {
        applicationDocument.styles().addStylesheet(StyleSheet.parse(".glass { backdrop-filter: blur(8px); border-radius: 6px; opacity: 0.5; }"));
        popup(20f, 10f, 50f, 30f);
        UIElement glazed = popup(100f, 60f, 40f, 20f);
        glazed.addClass("glass");
        applicationDocument.update(400, 300);
        applicationDocument.update(400, 300);
        layer.committed();
        assertEquals("only the one that has some", 1, layer.glass().size());
        PopupLayer.Glass glass = layer.glass().get(0);
        assertEquals(100f, glass.x0(), 0.5f);
        assertEquals(80f, glass.y1(), 0.5f);
        assertEquals(6f, glass.radius(), 0.01f);
        assertEquals("it fades with its popup", 0.5f, glass.opacity(), 0.01f);
        assertTrue("so the popup leaves it out", glazed.isBackdropBehind());

        glazed.removeClass("glass");
        applicationDocument.update(400, 300);
        layer.committed();
        assertTrue(layer.glass().isEmpty());
        assertFalse(glazed.isBackdropBehind());
    }

    @Test
    public void aMenuOverAPopupFiltersThatPopupItself() {
        applicationDocument.styles().addStylesheet(StyleSheet.parse(".glass { backdrop-filter: blur(8px); }"));
        UIElement under = popup(20f, 10f, 100f, 60f);
        UIElement over = popup(80f, 40f, 90f, 50f);
        over.addClass("glass");
        applicationDocument.update(400, 300);
        applicationDocument.update(400, 300);
        layer.committed();
        assertEquals(1, layer.glass().size());
        float[][] own = over.backdropOver();
        assertNotNull("it blurs only the window", own);
        assertEquals(1, own.length);
        // Its top left quarter is over the other, in its own pixels
        float unit = over.box().width() / 90f;
        assertEquals(0f, own[0][0], 0.5f);
        assertEquals(0f, own[0][1], 0.5f);
        assertEquals(40f * unit, own[0][2], 0.5f);
        assertEquals(30f * unit, own[0][3], 0.5f);
        assertNull(under.backdropOver());

        applicationDocument.demote(under);
        applicationDocument.remove(under);
        applicationDocument.update(400, 300);
        layer.committed();
        assertNull(over.backdropOver());
        assertTrue(over.isBackdropBehind());
    }

    @Test
    public void nothingIsOccupiedUntilSomethingIsShown() {
        applicationDocument.update(400, 300);
        layer.committed();
        assertNull(layer.occupied());
        assertNull(layer.picture());
    }

    @Test
    public void whatIsShownIsWhereItsBoundsAre() {
        popup(20f, 10f, 50f, 30f);
        popup(100f, 60f, 40f, 20f);
        applicationDocument.update(400, 300);
        applicationDocument.update(400, 300);
        layer.committed();
        float[] occupied = layer.occupied();
        assertNotNull(occupied);
        assertEquals(20f, occupied[0], 0.5f);
        assertEquals(10f, occupied[1], 0.5f);
        assertEquals(140f, occupied[2], 0.5f);
        assertEquals(80f, occupied[3], 0.5f);
    }

    @Test
    public void aPopoverShownInTheApplicationIsInTheLayer() {
        Popover popover = new Popover();
        popover.append(new UIText("A menu"));
        applicationDocument.append(popover);
        popover.showAt(24f, 40f, null);
        applicationDocument.update(400, 300);
        applicationDocument.update(400, 300);
        layer.committed();
        assertTrue("the popover is open", popover.isOpen());
        assertTrue("promoted", applicationDocument.isPromoted(popover));
        assertNotNull("and occupying the layer", layer.occupied());
    }

    @Test
    public void theShellHoldsOnePortalForTheDocument() {
        Desktop desktop = Desktop.of(new UIDocument());
        AppWindows.open(desktop, KIND, document, WindowSpec.titled("One"));
        AppWindows.open(desktop, KIND, document, WindowSpec.titled("Two"));
        long portals = desktop.document().promotedNodes().stream().filter(n -> n instanceof PopupPortal).count();
        assertEquals(1L, portals);
    }

    @Test
    public void aPopoverGoesPastTheWindowAsFarAsThePopupBounds() {
        applicationDocument.styles().addStylesheet(StyleSheet.DEFAULT);   // a popover's own size
        applicationDocument.setPopupBounds(new AnchoredPlacement.Rect(-100f, -50f, 1100f, 700f));
        Popover popover = new Popover();
        popover.append(new UIText("A menu with a reasonably long row of text in it"));
        applicationDocument.append(popover);
        popover.showAt(390f, 290f, null);
        for (int i = 0; i < 3; i++) applicationDocument.frame(0.016f, 400, 300);
        Box box = popover.box();
        assertEquals("opens at the point, past the window's corner", 390f, box.worldX(), 1f);
        assertEquals(290f, box.worldY(), 1f);
        float wide = box.width();
        assertTrue("it spills: " + wide, wide > 20f && box.worldX() + wide > 400f);
        popover.showAt(10f, 10f, null);
        for (int i = 0; i < 3; i++) applicationDocument.frame(0.016f, 400, 300);
        assertEquals("not squeezed by the window's edge", popover.box().width(), wide, 0.5f);
        popover.showAt(390f, 290f, null);
        for (int i = 0; i < 3; i++) applicationDocument.frame(0.016f, 400, 300);
        Box hit = applicationDocument.box().hitTest(popover.box().worldX() + wide - 2f, popover.box().worldY() + popover.box().height() / 2f);
        assertNotNull("a press past the window lands on it", hit);
        UIElement at = (UIElement) hit.node();
        while (at != null && at != popover) at = at.parentElement();
        assertSame(popover, at);
        layer.committed();
        assertTrue("and the layer says so", layer.occupied()[2] > 400f);
    }

    @Test
    public void theShellsAreaBecomesThePopupBoundsInTheApplicationsUnits() {
        applicationDocument.styles().setZoom(1f, 2f);
        document.popupArea(-200f, -100f, 1600f, 900f);
        document.applyPopupArea();
        AnchoredPlacement.Rect bounds = applicationDocument.popupBounds();
        assertEquals(-100f, bounds.x(), 0.01f);
        assertEquals(-50f, bounds.y(), 0.01f);
        assertEquals(800f, bounds.width(), 0.01f);
        assertEquals(450f, bounds.height(), 0.01f);
    }

    @Test
    public void aPopupOpenedAtAPointKeepsItsPlaceOnScreenWhenTheZoomChanges() {
        applicationDocument.styles().addStylesheet(StyleSheet.DEFAULT);
        Popover popover = new Popover();
        popover.append(new UIText("A menu"));
        applicationDocument.append(popover);
        popover.showAt(100f, 60f, null);
        for (int i = 0; i < 3; i++) applicationDocument.frame(0.016f, 800, 600);
        assertEquals(100f, popover.box().worldX(), 1f);
        applicationDocument.styles().setZoom(1f, 1.5f);
        for (int i = 0; i < 3; i++) applicationDocument.frame(0.016f, 800, 600);
        assertEquals(100f, popover.box().worldX(), 1f);
        assertEquals(60f, popover.box().worldY(), 1f);
    }

    @Test
    public void aPopupFollowsAMovingPoint() {
        applicationDocument.styles().addStylesheet(StyleSheet.DEFAULT);
        Popover popover = new Popover();
        popover.append(new UIText("A list"));
        applicationDocument.append(popover);
        float[][] at = {{100f, 60f}};
        popover.showAt(() -> at[0], null);
        for (int i = 0; i < 3; i++) applicationDocument.frame(0.016f, 800, 600);
        at[0] = new float[] {140f, 90f};
        for (int i = 0; i < 3; i++) applicationDocument.frame(0.016f, 800, 600);
        assertEquals(140f, popover.box().worldX(), 1f);
        assertEquals(90f, popover.box().worldY(), 1f);
        at[0] = null;   // out of view: stays
        for (int i = 0; i < 3; i++) applicationDocument.frame(0.016f, 800, 600);
        assertEquals(140f, popover.box().worldX(), 1f);
    }
}
