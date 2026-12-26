package com.crystalgui.style;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.util.List;

import org.junit.Test;

import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.Keyframe;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.input.FocusPolicy;
import com.crystalgui.ui.dom.UIElement;

/** A removal that waits for the element's exit animations, as {@code AnimatePresence}. */
public class ExitAnimationTest {

    private long now = 1_000_000_000L;
    private final UIDocument document = new UIDocument();
    private UIElement list, toast;

    private void lay(String css) {
        document.timeline().virtualClock(() -> now);
        document.styles().addStylesheet(StyleSheet.parse(
                "@keyframes out { to { opacity: 0; } } @keyframes spin { to { opacity: 0.5; } } "
                        + ".toast { width: 40px; height: 20px; } " + css));
        list = new UIElement();
        toast = new UIElement().addClass("toast").exitOnRemove(true);
        list.append(toast);
        document.append(list);
        frame(0);
    }

    private void frame(long millis) {
        now += millis * 1_000_000L;
        document.frame(millis / 1000f, 300f, 200f);
    }

    @Test
    public void itLeavesWhenItsExitEnds() {
        lay(".toast:state(exiting) { animation: out 200ms linear forwards; }");
        toast.removeSelf();
        assertTrue(toast.isExiting());
        frame(16);
        frame(100);
        assertSame("still in the tree while it plays its exit", list, toast.getParent());
        assertTrue(toast.computedStyle().get(com.crystalgui.style.property.StylePropertyRegistry.OPACITY) < 1f);
        frame(150);
        frame(16);
        assertNull("gone once it has ended", toast.getParent());
        assertFalse(toast.isExiting());
    }

    @Test
    public void withNothingToPlayItLeavesAfterTheNextStylePass() {
        lay("");
        toast.removeSelf();
        frame(16);
        frame(16);
        assertNull(toast.getParent());
    }

    @Test
    public void addingItBackCancelsTheExit() {
        lay(".toast:state(exiting) { animation: out 200ms linear forwards; }");
        toast.removeSelf();
        frame(16);
        frame(50);
        list.append(toast);
        assertFalse(toast.isExiting());
        frame(500);
        frame(16);
        assertSame("it stays", list, toast.getParent());
        assertFalse(toast.hasState("exiting"));
    }

    @Test
    public void itsParentLeavingTakesItAtOnce() {
        lay(".toast:state(exiting) { animation: out 200ms linear forwards; }");
        toast.removeSelf();
        frame(16);
        document.remove(list);
        frame(16);
        assertNull("only the element removed plays its exit", toast.getParent());
        assertFalse(toast.isExiting());
        assertTrue(list.children().isEmpty());
    }

    @Test
    public void anExitFromJavaHoldsIt() {
        lay("");
        toast.animate(List.of(Keyframe.at(1).set("opacity", "0")), EffectTiming.of(200));
        toast.removeSelf();
        frame(16);
        frame(100);
        assertSame(list, toast.getParent());
        frame(150);
        frame(16);
        assertNull(toast.getParent());
    }

    @Test
    public void anAnimationThatNeverEndsDoesNotHoldIt() {
        lay(".toast { animation: spin 1s linear infinite; }");
        toast.removeSelf();
        frame(16);
        frame(16);
        assertNull(toast.getParent());
    }

    @Test
    public void removeAllLeavesAnExitingChildUntilItsExitEnds() {
        lay(".toast:state(exiting) { animation: out 200ms linear forwards; }");
        UIElement plain = new UIElement();
        list.append(plain);
        list.removeAll();
        assertEquals("the plain child at once, the exiting one stays", List.of(toast), list.children());
        frame(16);
        frame(300);
        frame(16);
        assertTrue(list.children().isEmpty());
    }

    @Test
    public void anExitingElementIsInertAndLosesFocus() {
        lay(".toast:state(exiting) { animation: out 200ms linear forwards; }");
        UIElement field = new UIElement();
        field.setFocusPolicy(FocusPolicy.FOCUSABLE);
        toast.append(field);
        frame(0);
        document.focus().requestFocus(field);
        assertSame(field, document.focus().focused());
        toast.removeSelf();
        assertNull("focus leaves it, as a removal's would", document.focus().focused());
        assertTrue(document.focus().isInert(field));
        list.append(toast);
        assertFalse("added back, it is interactive again", document.focus().isInert(field));
    }
}
