package com.crystalgui.ui.box;

import com.crystalgui.style.property.visual.OutlineStyle;
import com.crystalgui.render.InkOverflow;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.visual.shadow.ShadowGrammar;
import com.crystalgui.style.property.visual.shadow.ShadowList;
import com.crystalgui.style.property.visual.Overflow;
import com.crystalgui.style.property.visual.border.LengthPercent;
import com.crystalgui.style.property.visual.filter.FilterList;
import com.crystalgui.style.property.visual.transform.Transform;
import com.crystalgui.testsupport.UiDocumentTestBase;
import dev.vfyjxf.taffy.style.TaffyPosition;
import com.crystalgui.ui.dom.UIElement;

/**
 * <b>What a box paints, as opposed to what it measures.</b>
 *
 * <p>Ink bounds size every layer: an {@code opacity} or a mask allocates an offscreen for exactly this
 * rectangle, clears it and composites it back. A box that reaches further than its ink says loses
 * whatever falls outside — and only inside a layer, which is the failure worth pinning. Everything
 * here is about the rectangle, never about pixels.</p>
 */
public class InkBoundsTest extends UiDocumentTestBase {

    private static void inkIs(UIElement element, float x0, float y0, float x1, float y1) {
        Box box = element.box();
        assertEquals("ink left", x0, box.inkX0(), 0.01f);
        assertEquals("ink top", y0, box.inkY0(), 0.01f);
        assertEquals("ink right", x1, box.inkX1(), 0.01f);
        assertEquals("ink bottom", y1, box.inkY1(), 0.01f);
    }

    /** With nothing declared, a box's ink is its border box, in world coordinates. */
    @Test
    public void aPlainBoxInksItsOwnBorderBox() {
        UIElement element = new UIElement().layout(l -> l.width(40).height(20));
        document.append(element);
        document.update(W, H);

        inkIs(element, 0f, 0f, 40f, 20f);
        assertTrue(element.box().hasInk());
    }

    /**
     * A child that hangs outside its parent grows the parent's ink.
     *
     * <p>This is the case a border box cannot answer, and the reason ink bounds are composed
     * bottom-up rather than read per box.</p>
     */
    @Test
    public void anOverflowingChildGrowsItsParent() {
        UIElement parent = new UIElement().layout(l -> l.width(40).height(20));
        UIElement child = new UIElement().layout(l -> l
                .positionType(TaffyPosition.ABSOLUTE)
                .left(30).top(10).width(60).height(60));
        parent.append(child);
        document.append(parent);
        document.update(W, H);

        inkIs(parent, 0f, 0f, 90f, 70f);
    }

    /** …unless the parent clips, in which case the overspill is exactly what {@code overflow} removes. */
    @Test
    public void aClippingParentTruncatesIt() {
        UIElement parent = new UIElement().layout(l -> l.width(40).height(20));
        parent.generalStyle(g -> g.overflow(Overflow.HIDDEN));
        UIElement child = new UIElement().layout(l -> l
                .positionType(TaffyPosition.ABSOLUTE)
                .left(30).top(10).width(60).height(60));
        parent.append(child);
        document.append(parent);
        document.update(W, H);

        inkIs(parent, 0f, 0f, 40f, 20f);
    }

    /**
     * An outline is ink and is not layout — CSS puts it outside the border box and takes no space for
     * it, so a layer sized to the border box would clip a focus ring off its own element.
     */
    @Test
    public void anOutlineGrowsTheBoxItRings() {
        UIElement element = new UIElement().layout(l -> l.width(40).height(20));
        element.generalStyle(g -> g.outlineStyle(OutlineStyle.SOLID)
                .outlineWidth(LengthPercent.px(2f)).outlineOffset(LengthPercent.px(3f)));
        document.append(element);
        document.update(W, H);

        // The offset, plus the stroke that grows outward from it. @see BoxPainter#paintOutline
        inkIs(element, -5f, -5f, 45f, 25f);
    }

    /**
     * A widget that paints by hand says so, because nothing else can see it.
     *
     * @see UIElement#inkOverflow
     */
    @Test
    public void aDeclaredOverflowIsHonoured() {
        UIElement element = new HandPainted().layout(l -> l.width(40).height(20));
        document.append(element);
        document.update(W, H);

        inkIs(element, -4f, -4f, 44f, 24f);
    }

    /** And a declaration on a CHILD reaches the parent, like any other ink. */
    @Test
    public void aDeclaredOverflowReachesTheParent() {
        UIElement parent = new UIElement().layout(l -> l.width(40).height(20));
        parent.append(new HandPainted().layout(l -> l.width(40).height(20)));
        document.append(parent);
        document.update(W, H);

        inkIs(parent, -4f, -4f, 44f, 24f);
    }

    /**
     * A {@code filter} reaches past what it filters, which stays the size it was: the layer's bounds are the source's,
     * and the canvas adds the reach.
     */
    @Test
    public void aFilterReachesPastItsSource() {
        UIElement parent = new UIElement().layout(l -> l.width(200).height(200).paddingAll(50));
        UIElement card = new UIElement().layout(l -> l.width(40).height(20));
        parent.append(card);
        document.append(parent);
        card.generalStyle(g -> g.filter(FilterList.parse("drop-shadow(10px 0 2px red)")));
        document.update(W, H);

        inkIs(card, 50f, 44f, 106f, 76f);
        assertEquals("its source ends at its border box", 90f, card.box().sourceX1, 0.01f);

        card.generalStyle(g -> g.transform(Transform.rotate((float) (Math.PI / 2))));
        document.update(W, H);
        assertEquals("turned, its shadow falls below it: 80 + 6 + 10", 96f, card.box().inkY1(), 0.01f);

        card.generalStyle(g -> g.transform(Transform.IDENTITY).filter(FilterList.NONE));
        document.update(W, H);
        inkIs(card, 50f, 50f, 90f, 70f);
    }

    /** A box clips what it holds before its filter reaches past it; the box around it clips the result. */
    @Test
    public void aFilterIsOutsideItsOwnClipAndInsideItsParents() {
        UIElement parent = new UIElement().layout(l -> l.width(45).height(30));
        UIElement card = new UIElement().layout(l -> l.width(40).height(20));
        card.append(new UIElement().layout(l -> l.width(300).height(300)));
        parent.append(card);
        document.append(parent);
        card.generalStyle(g -> g.overflow(Overflow.HIDDEN).filter(FilterList.parse("blur(3px)")));
        document.update(W, H);
        inkIs(card, -9f, -9f, 49f, 29f);

        parent.generalStyle(g -> g.overflow(Overflow.HIDDEN));
        document.update(W, H);
        inkIs(parent, 0f, 0f, 45f, 30f);
    }

    /** A box laid out to nothing paints nothing, which is what lets the painter skip it outright. */
    @Test
    public void aZeroSizedBoxHasNoInk() {
        UIElement element = new UIElement().layout(l -> l.width(0).height(0));
        document.append(element);
        document.update(W, H);

        assertFalse(element.box().hasInk());
    }

    private static final class HandPainted extends UIElement {
        @Override
        public InkOverflow inkOverflow() {
            return InkOverflow.uniform(4f);
        }
    }

    /** An outer box-shadow reaches its offset, spread and one and a half blur radii; an inset one nowhere. */
    @Test
    public void anOuterBoxShadowGrowsTheInk() {
        UIElement element = new UIElement().layout(l -> l.width(40).height(20));
        element.generalStyle(g -> g.set(StylePropertyRegistry.BOX_SHADOW,
                ShadowList.parse("5px 10px 8px 2px black, inset 0 0 30px 20px red", ShadowGrammar.BOX)));
        document.append(element);
        document.update(W, H);

        inkIs(element, -9f, -4f, 59f, 44f);
    }
}
