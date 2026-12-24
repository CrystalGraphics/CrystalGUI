package com.crystalgui.ui.box;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import com.crystalgui.render.CgUiPaintContext;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.style.property.visual.filter.FilterFunction;
import com.crystalgui.style.property.visual.filter.FilterList;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.text.UIText;

/**
 * <b>What changed since the last frame, which is the only thing that has to be drawn again.</b>
 *
 * <p>A box's inner revision is what lets its surface be kept: same number, same picture, so the
 * frame owes it one composited quad instead of a clear, a walk and every draw underneath. The value
 * itself means nothing — these assert the two properties a cache depends on, that it moves when
 * something changed and <em>does not</em> when nothing did.</p>
 */
public class PaintDamageTest extends UiDocumentTestBase {

    /** The property everything else rests on: a frame in which nothing happened damages nothing. */
    @Test
    public void aStillFrameChangesNoRevision() {
        UIElement parent = new UIElement().layout(l -> l.width(40).height(20));
        UIElement child = new UIElement().layout(l -> l.width(10).height(10));
        parent.append(child);
        document.append(parent);
        document.update(W, H);

        long was = parent.box().innerRevision();
        document.update(W, H);
        document.update(W, H);
        assertEquals(was, parent.box().innerRevision());
    }

    /** Moving a child reaches every ancestor, because a layer above it holds its picture. */
    @Test
    public void movingAChildDamagesItsAncestors() {
        UIElement parent = new UIElement().layout(l -> l.width(40).height(20));
        UIElement child = new UIElement().layout(l -> l.width(10).height(10));
        parent.append(child);
        document.append(parent);
        document.update(W, H);

        long was = parent.box().innerRevision();
        child.layout(l -> l.width(20));
        document.update(W, H);

        assertNotEquals("the parent still thinks it holds the old picture",
                was, parent.box().innerRevision());
    }

    /** And reaches nothing else, or retention would be worth nothing. */
    @Test
    public void aSiblingIsLeftAlone() {
        UIElement left = new UIElement().layout(l -> l.width(10).height(10));
        UIElement right = new UIElement().layout(l -> l.width(10).height(10));
        UIElement root = new UIElement().layout(l -> l.width(40).height(20));
        root.append(left);
        root.append(right);
        document.append(root);
        document.update(W, H);

        long wasRight = right.box().innerRevision();
        left.generalStyle(g -> g.backgroundColor(0xFF00FF00));
        document.update(W, H);

        assertEquals(wasRight, right.box().innerRevision());
        assertNotEquals(wasRight, left.box().innerRevision());
    }

    /**
     * A repaint the engine cannot see is one the widget has to declare.
     *
     * @see UIElement#repaint
     */
    @Test
    public void anExplicitRepaintDamages() {
        UIElement parent = new UIElement().layout(l -> l.width(40).height(20));
        UIElement child = new UIElement().layout(l -> l.width(10).height(10));
        parent.append(child);
        document.append(parent);
        document.update(W, H);

        long was = parent.box().innerRevision();
        child.repaint();
        document.update(W, H);
        assertNotEquals(was, parent.box().innerRevision());
    }

    /** A repaint refolds its own ancestry and nothing beside it. */
    @Test
    public void aRepaintLeavesASiblingAlone() {
        UIElement left = new UIElement().layout(l -> l.width(10).height(10));
        UIElement right = new UIElement().layout(l -> l.width(10).height(10));
        UIElement root = new UIElement().layout(l -> l.width(40).height(20));
        root.append(left);
        root.append(right);
        document.append(root);
        document.update(W, H);

        long wasRight = right.box().innerRevision();
        long wasRoot = root.box().innerRevision();
        left.repaint();
        document.update(W, H);

        assertEquals(wasRight, right.box().innerRevision());
        assertNotEquals(wasRoot, root.box().innerRevision());
    }

    /** A repaint asked in the same frame as a move is taken by the full walk, not lost to it. */
    @Test
    public void aRepaintBesideAMoveStillDamages() {
        UIElement left = new UIElement().layout(l -> l.width(10).height(10));
        UIElement right = new UIElement().layout(l -> l.width(10).height(10));
        UIElement root = new UIElement().layout(l -> l.width(40).height(20));
        root.append(left);
        root.append(right);
        document.append(root);
        document.update(W, H);

        long wasRight = right.box().innerRevision();
        right.repaint();
        left.layout(l -> l.width(12));
        document.update(W, H);

        assertNotEquals(wasRight, right.box().innerRevision());
    }

    /** Everything dirtied between two paints shares one tick, so a busy frame is still one comparison. */
    @Test
    public void everythingDamagedBetweenTwoPaintsSharesATick() {
        UIElement left = new UIElement().layout(l -> l.width(10).height(10));
        UIElement right = new UIElement().layout(l -> l.width(10).height(10));
        UIElement root = new UIElement().layout(l -> l.width(40).height(20));
        root.append(left);
        root.append(right);
        document.append(root);
        document.update(W, H);

        left.repaint();
        right.repaint();
        document.update(W, H);
        assertEquals(left.box().innerRevision(), right.box().innerRevision());
    }

    /**
     * A subtree is keepable only while nothing in it paints out of state the tree cannot see.
     *
     * @see UIElement#paintsDynamically
     */
    @Test
    public void aHandPaintingNodeMakesItsWholeAncestryUnretainable() {
        UIElement parent = new UIElement().layout(l -> l.width(40).height(20));
        UIElement plain = new UIElement().layout(l -> l.width(10).height(10));
        parent.append(plain);
        document.append(parent);
        document.update(W, H);
        assertTrue("plain elements are keepable", parent.box().retainable());

        parent.append(new HandPainted().layout(l -> l.width(10).height(10)));
        document.update(W, H);
        assertFalse("a hand painter reaches every ancestor", parent.box().retainable());
    }

    /** What glass filters in a texture is drawn there too, so a change behind it is a change the tree sees. */
    @Test
    public void glassIsStillKeepable() {
        document.styles().addStylesheet(StyleSheet.parse(".glass { backdrop-filter: blur(4px); }"));
        UIElement parent = new UIElement().layout(l -> l.width(40).height(20));
        parent.append(new UIElement().addClass("glass").layout(l -> l.width(10).height(10)));
        document.append(parent);
        document.update(W, H);

        assertTrue(parent.box().hasBackdrop());
        assertTrue(parent.box().retainable());
    }

    /** A filter is a backdrop root: glass inside one sees nothing past it, and the element's own glass still does. */
    @Test
    public void glassInsideAFilterIsNotTheFrames() {
        document.styles().addStylesheet(StyleSheet.parse(".glass { backdrop-filter: blur(4px); }"));
        UIElement parent = new UIElement().layout(l -> l.width(40).height(20));
        parent.append(new UIElement().addClass("glass").layout(l -> l.width(10).height(10)));
        document.append(parent);
        parent.generalStyle(g -> g.filter(FilterList.of(FilterFunction.grayscale(1f))));
        document.update(W, H);
        assertFalse(parent.box().hasBackdrop());

        parent.addClass("glass");
        document.update(W, H);
        assertTrue("its own is under the filter, not in it", parent.box().hasBackdrop());
    }

    /** A label is the exception that makes retention worth having — it is in nearly every subtree. */
    @Test
    public void aLabelIsStillKeepable() {
        UIElement parent = new UIElement().layout(l -> l.width(40).height(20));
        parent.append(new UIText("hello"));
        document.append(parent);
        document.update(W, H);

        assertFalse("a label paints its own content", new UIText("x").paintsDynamically());
        assertTrue(parent.box().retainable());
    }

    /** …and changing its text damages it, even when the words measure the same. */
    @Test
    public void changingTextOfTheSameWidthStillDamages() {
        UIElement parent = new UIElement().layout(l -> l.width(40).height(20));
        UIText label = new UIText("abc");
        parent.append(label);
        document.append(parent);
        document.update(W, H);

        long was = parent.box().innerRevision();
        label.setText("abd");
        document.update(W, H);
        assertNotEquals(was, parent.box().innerRevision());
    }

    /**
     * <b>Fading an element does not repaint it.</b>
     *
     * <p>Its own opacity is applied when it is composited, so what changed is the picture above it. A
     * window fading in over a still desktop paints its contents once and is re-composited at a new
     * opacity every frame after.</p>
     */
    @Test
    public void aCompositorOpacityDamagesTheHostAndNotTheElement() {
        UIElement root = new UIElement().layout(l -> l.width(40).height(20));
        UIElement faded = new UIElement().layout(l -> l.width(10).height(10));
        root.append(faded);
        document.append(root);
        document.update(W, H);

        long wasFaded = faded.box().innerRevision();
        long wasRoot = root.box().innerRevision();
        faded.box().setOpacity(0.5f);
        document.update(W, H);

        assertEquals("the faded element's own picture is unchanged",
                wasFaded, faded.box().innerRevision());
        assertNotEquals("what contains it composites it differently",
                wasRoot, root.box().innerRevision());
    }

    /**
     * What {@code will-change: transform} promises, whoever moves it: a turn or a fade written in its style moves its
     * kept picture, and anything else in that style draws it again.
     */
    @Test
    public void turningAKeptBoxKeepsItsPicture() {
        document.styles().addStylesheet(StyleSheet.parse("""
                .kept { will-change: transform; width: 10px; height: 10px; }
                .turned { rotate: 40deg; opacity: 0.5; }
                .red { background-color: red; }
                """, "kept"));
        UIElement kept = new UIElement().addClass("kept"), plain = new UIElement().layout(l -> l.width(10).height(10));
        document.append(kept);
        document.append(plain);
        document.update(W, H);

        long wasKept = kept.box().innerRevision(), wasPlain = plain.box().innerRevision();
        kept.addClass("turned");
        plain.addClass("turned");
        document.update(W, H);
        assertEquals("a turn drew a kept picture again", wasKept, kept.box().innerRevision());
        assertNotEquals("a box with no picture of its own is drawn where it turned to", wasPlain, plain.box().innerRevision());

        kept.addClass("red");
        document.update(W, H);
        assertNotEquals("its new background never reached its picture", wasKept, kept.box().innerRevision());
    }

    /** A kept picture is as big as what it paints, at any angle: a size of its own at each would draw it again. */
    @Test
    public void whatAKeptBoxPaintsIsTheSameSizeAtEveryAngle() {
        document.styles().addStylesheet(StyleSheet.parse("""
                .kept { will-change: transform; width: 100px; height: 20px; }
                .child { position: absolute; left: 90px; top: 5px; width: 30px; height: 10px; background-color: red; }
                .turned { rotate: 40deg; }
                .bigger { width: 50px; }
                """, "turning"));
        UIElement kept = new UIElement().addClass("kept"), child = new UIElement().addClass("child");
        kept.append(child);
        document.append(kept);
        document.update(W, H);
        float[] ink = new float[4];
        kept.box().tree().restInk(kept.box(), ink);
        assertArrayEquals(new float[] {0f, 0f, 120f, 20f}, ink, 0.01f);

        kept.addClass("turned");
        document.update(W, H);
        kept.box().tree().restInk(kept.box(), ink);
        assertArrayEquals("the turn reached its size", new float[] {0f, 0f, 120f, 20f}, ink, 0.01f);

        child.addClass("bigger");
        document.update(W, H);
        kept.box().tree().restInk(kept.box(), ink);
        assertArrayEquals("found once, and never again", new float[] {0f, 0f, 140f, 20f}, ink, 0.01f);
    }

    private static final class HandPainted extends UIElement {
        @Override
        public void paintContent(CgUiPaintContext ctx, Box box) {
        }
    }
}
