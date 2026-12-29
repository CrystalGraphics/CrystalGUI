package com.crystalgui.ui.box;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.assertNull;

import org.junit.Test;

import com.crystalgui.style.property.visual.anchor.PositionArea;
import com.crystalgui.style.property.visual.anchor.PositionTry;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;

/** CSS anchor positioning: where {@code position-area} puts a box, and what it tries when it does not fit. */
public class AnchorPositionTest extends UiDocumentTestBase {

    private UIElement anchor, tip;

    private void lay(String anchorAt, String tipCss) {
        document.styles().addStylesheet(StyleSheet.parse(
                ".anchor { position: absolute; width: 40px; height: 20px; anchor-name: --a; " + anchorAt + " }"
                        + ".tip { position: absolute; width: 60px; height: 30px; position-anchor: --a; " + tipCss + " }"));
        anchor = new UIElement().addClass("anchor");
        tip = new UIElement().addClass("tip");
        document.append(anchor);
        document.append(tip);
        document.update(400, 300);
    }

    private void assertTipAt(float x, float y) {
        assertEquals("x", x, tip.box().x(), 0.01f);
        assertEquals("y", y, tip.box().y(), 0.01f);
    }

    /** A fallback's insets and sizes are tried by laying the box out with them. */
    @Test
    public void aFallbackThatSizesAndInsetsIsLaidOutToTryIt() {
        document.styles().addStylesheet(StyleSheet.parse(
                "@position-try --above { top: auto; bottom: anchor(top); height: 20px; }"));
        lay("left: 100px; top: 260px;", "top: anchor(bottom); left: anchor(left); position-try-fallbacks: --above;");
        assertTipAt(100f, 240f);
        assertEquals(20f, tip.box().height(), 0.01f);
        document.styles().addStylesheet(StyleSheet.parse(".anchor { top: 100px; }"));
        document.update(400, 300);
        assertTipAt(100f, 120f);
        assertEquals("its own size again", 30f, tip.box().height(), 0.01f);
    }

    @Test
    public void aFallbackNarrowsABoxInItsArea() {
        document.styles().addStylesheet(StyleSheet.parse("@position-try --narrow { width: 20px; }"));
        lay("left: 360px; top: 100px;", "position-area: right; position-try-fallbacks: --narrow, left;");
        assertEquals("the one that fits keeps its own width", 60f, tip.box().width(), 0.01f);
        assertTipAt(300f, 95f);
    }

    /** Held against the page from inside static ancestors, it has a static position too, which `position-area` replaces. */
    @Test
    public void aBoxHeldAboveStaticAncestorsGoesToItsAnchorNotItsStaticPosition() {
        document.styles().addStylesheet(StyleSheet.parse(
                ".anchor { position: static; width: 100px; height: 40px; anchor-name: --a; } "
                        + ".tip { position: absolute; width: 60px; height: 30px; position-anchor: --a; position-area: right center; }"));
        anchor = new UIElement().addClass("anchor");
        tip = new UIElement().addClass("tip");
        anchor.append(tip);
        document.append(anchor);
        document.update(400, 300);
        document.update(400, 300);
        assertEquals(anchor.box().worldX() + 100f, tip.box().worldX(), 0.01f);
    }

    @Test
    public void importantBeatsATriedDeclaration() {
        document.styles().addStylesheet(StyleSheet.parse("@position-try --narrow { position-area: left; width: 20px; }"));
        lay("left: 360px; top: 100px;",
                "position-area: right; position-try-fallbacks: --narrow; width: 50px !important;");
        assertEquals(50f, tip.box().width(), 0.01f);
    }

    @Test
    public void anchorFunctionsPlaceAndSizeTheBox() {
        lay("left: 100px; top: 100px;", "top: calc(anchor(bottom) + 4px); left: anchor(--a left); width: anchor-size(width);");
        assertTipAt(100f, 124f);
        assertEquals(40f, tip.box().width(), 0.01f);
    }

    @Test
    public void fromTheFarSideAnInsetIsADistanceFromThatEdge() {
        lay("left: 100px; top: 100px;", "bottom: anchor(top); right: anchor(inside);");
        assertTipAt(80f, 70f);
    }

    @Test
    public void anAnchorFunctionWithNoAnchorTakesItsFallback() {
        lay("left: 100px; top: 100px;", "top: anchor(--nowhere bottom, 7px); left: 3px; margin-left: anchor-size(--nowhere width, 2px);");
        assertTipAt(5f, 7f);
    }

    @Test
    public void anAnchorThatMovesIsFollowedAtTheNextLayout() {
        lay("left: 100px; top: 100px;", "top: anchor(bottom); left: anchor(left);");
        document.styles().addStylesheet(StyleSheet.parse(".anchor { left: 50px; }"));
        document.update(400, 300);
        assertTipAt(50f, 120f);
    }

    @Test
    public void aScrollMovesAnAnchoredBoxBeforeAnyLayout() {
        document.styles().addStylesheet(StyleSheet.parse(
                ".pane { position: absolute; left: 100px; top: 100px; width: 100px; height: 100px; overflow: scroll; }"
                        + ".anchor { width: 40px; height: 20px; anchor-name: --a; } .filler { height: 500px; }"
                        + ".tip { position: absolute; width: 60px; height: 30px; top: anchor(--a bottom); left: 7px; }"));
        UIElement pane = new UIElement().addClass("pane");
        pane.append(new UIElement().addClass("anchor"));
        pane.append(new UIElement().addClass("filler"));
        tip = new UIElement().addClass("tip");
        document.append(pane);
        document.append(tip);
        document.update(400, 300);
        assertTipAt(7f, 120f);

        pane.scrollTo(0f, 15f);
        document.boxes().composeIfDirty();
        assertTipAt(7f, 105f);

        document.update(400, 300);
        assertTipAt(7f, 105f);

        pane.scrollTo(0f, 0f);
        document.boxes().composeIfDirty();
        assertTipAt(7f, 120f);
        document.update(400, 300);
        assertTipAt(7f, 120f);
    }

    @Test
    public void aboveIsCentredOnTheAnchor() {
        lay("left: 100px; top: 100px;", "position-area: top; margin-bottom: 4px;");
        assertTipAt(90f, 66f);
    }

    @Test
    public void belowAndSpanRightLinesUpTheLeftEdges() {
        lay("left: 100px; top: 100px;", "position-area: bottom span-right;");
        assertTipAt(100f, 120f);
    }

    @Test
    public void aFlipTakesItsMarginWithIt() {
        lay("left: 100px; top: 10px;", "position-area: top; margin-bottom: 4px; position-try-fallbacks: flip-block;");
        assertTipAt(90f, 34f);
    }

    @Test
    public void anotherAreaIsTriedInOrder() {
        lay("left: 100px; top: 10px;", "position-area: top; position-try: left, right;");
        assertTipAt(40f, 5f);
    }

    @Test
    public void matchParentUsesTheParentsAnchor() {
        lay("left: 100px; top: 100px;", "position-area: bottom span-right;");
        document.styles().addStylesheet(StyleSheet.parse(".tip { position-anchor: match-parent; }"
                + " .holder { position-anchor: --a; position: absolute; left: 0; top: 0; width: 400px; height: 300px; }"));
        UIElement holder = new UIElement().addClass("holder");
        document.append(holder);
        holder.append(tip);
        document.update(400, 300);
        assertTipAt(100f, 120f);
    }

    @Test
    public void aBoxThatNeedsAnAnchorIsHiddenWithoutOne() {
        lay("left: 100px; top: 100px;", "position-area: top; position-anchor: --nowhere;");
        assertFalse(tip.box().layoutHidden);
        document.styles().addStylesheet(StyleSheet.parse(".tip { position-visibility: anchor-valid; }"));
        document.update(400, 300);
        assertTrue(tip.box().layoutHidden);
    }

    @Test
    public void aNamedRuleIsTriedWithItsOwnAreaAndMargin() {
        document.styles().addStylesheet(StyleSheet.parse(
                "@position-try --under { position-area: bottom span-right; margin: 6px 0 0 2px; }"));
        lay("left: 100px; top: 10px;", "position-area: top; position-try-fallbacks: --nowhere, --under, left;");
        assertTipAt(102f, 36f);
    }

    /** A 200x150 window 100px into the document, holding the anchor and its tip. */
    private void layInWindow(String anchorAt, String tipCss) {
        document.styles().addStylesheet(StyleSheet.parse(
                ".window { position: absolute; left: 100px; top: 100px; width: 200px; height: 150px; }"
                        + ".anchor { position: absolute; width: 40px; height: 20px; anchor-name: --a; " + anchorAt + " }"
                        + ".tip { position: absolute; width: 60px; height: 30px; position-anchor: --a; " + tipCss + " }"));
        UIElement window = new UIElement().addClass("window");
        anchor = new UIElement().addClass("anchor");
        tip = new UIElement().addClass("tip");
        window.append(anchor);
        window.append(tip);
        document.append(window);
        document.update(400, 300);
    }

    @Test
    public void aFitIsMeasuredAgainstTheContainingBlock() {
        layInWindow("left: 60px; top: 10px;", "position-area: top; position-try-fallbacks: flip-block;");
        assertTipAt(50f, 30f);
    }

    @Test
    public void roomIsMeasuredInTheContainingBlock() {
        // 80px above and 50px below in the window; on the screen there is more below
        layInWindow("left: 60px; top: 80px;",
                "position-area: top; position-try-fallbacks: flip-block; position-try-order: most-height;");
        assertTipAt(50f, 50f);
    }

    @Test
    public void theAreasAreReadInEitherOrder() {
        assertEquals(PositionArea.parse("top span-right"), PositionArea.parse("span-right top"));
        assertEquals(PositionArea.parse("block-end"), PositionArea.parse("bottom"));
        assertEquals("center", PositionArea.parse("center").css().split(" ")[0]);
        assertNull(PositionArea.parse("left right"));
        assertNull(PositionTry.parse("flip-block, sideways"));
    }
}
