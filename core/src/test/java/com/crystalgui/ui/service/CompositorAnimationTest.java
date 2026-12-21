package com.crystalgui.ui.service;

import com.crystalgui.style.property.visual.border.LengthPercent;
import com.crystalgui.style.property.visual.transform.Transform;
import com.crystalgui.viewport.CgUiViewport;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

/** An animation handed to the compositor: played only where one presents, on a clock that starts when it does. */
public class CompositorAnimationTest {

    private static final long DURATION = 100_000_000L;

    private static CompositorAnimation flight(UIElement target) {
        return new CompositorAnimation(target, Transform.IDENTITY, Transform.scale(0.5f), 1f, 0f,
                LengthPercent.ZERO, LengthPercent.ZERO, DURATION, t -> t);
    }

    @Test
    public void aSequencedDocumentHandsItToTheCompositorAndAnInlineOneDoesNot() {
        UIDocument async = new UIDocument();
        CgUiViewport viewport = CgUiViewport.open(async, CgUiViewport.Threading.SEQUENCED, "compositor");
        try {
            UIElement window = new UIElement();
            CompositorAnimation played = flight(window);
            assertTrue(viewport.ask(() -> async.scheduler().playOnCompositor(played)));
            assertSame(played, viewport.ask(() -> async.scheduler().onCompositor(window)));
            viewport.run(() -> async.scheduler().stopOnCompositor(played));
            assertNull(viewport.ask(() -> async.scheduler().onCompositor(window)));
        } finally {
            viewport.close();
        }

        UIDocument inline = new UIDocument();
        CgUiViewport.open(inline, CgUiViewport.Threading.INLINE, "inline");
        assertFalse(inline.scheduler().playOnCompositor(flight(new UIElement())));
        assertTrue(inline.scheduler().onCompositor().isEmpty());
    }

    @Test
    public void theClockHoldsTheStartUntilTheCompositorStartsIt() {
        CompositorAnimation flight = flight(new UIElement());
        long now = System.nanoTime();
        assertEquals(Transform.IDENTITY, flight.transformAt(now + DURATION));
        assertEquals(1f, flight.opacityAt(now + DURATION), 0f);
        assertFalse(flight.isFinished(now + DURATION));

        flight.startAt(now);
        flight.startAt(now + DURATION);
        assertEquals("a second start moves nothing", 0.5f, flight.opacityAt(now + DURATION / 2), 1e-4f);
        assertTrue(flight.isFinished(now + DURATION));
        assertEquals(Transform.scale(0.5f), flight.transformAt(now + DURATION));
        assertEquals(0f, flight.opacityAt(now + 2 * DURATION), 0f);
    }

    @Test
    public void forgettingASubtreeDropsWhatItsBoxesPlay() {
        FrameScheduler animation = new FrameScheduler(() -> true, System::nanoTime);
        UIElement window = new UIElement();
        UIElement content = new UIElement();
        window.append(content);
        animation.playOnCompositor(flight(content));
        animation.forget(window);
        assertTrue(animation.onCompositor().isEmpty());
    }
}
