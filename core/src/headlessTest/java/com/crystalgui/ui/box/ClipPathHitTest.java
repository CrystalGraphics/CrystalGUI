package com.crystalgui.ui.box;

import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertSame;

import org.junit.Test;

import com.crystalgui.headless.ColumnBoxes;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;

/** What an ancestor's {@code clip-path} cuts away can't be hit, positioned and stacked children included. */
public class ClipPathHitTest {

    @Test
    public void aStackedChildIsCutByAnAncestorsClipPath() {
        UIDocument document = new UIDocument();
        ColumnBoxes.install(document);
        document.styles().addStylesheet(StyleSheet.parse(".clipped { width: 100px; height: 100px; clip-path: inset(0 50px 0 0); }"
                + " .child { position: absolute; z-index: 2; left: 0px; top: 0px; width: 100px; height: 100px; }"));
        UIElement clipped = new UIElement().addClass("clipped");
        UIElement child = new UIElement().addClass("child");
        clipped.append(child);
        document.append(clipped);
        document.update(400f, 300f);
        Box root = clipped.box().host();
        assertSame(child.box(), root.hitTest(20f, 20f));
        assertNotSame(child.box(), root.hitTest(80f, 20f));
    }

    /** Inside and outside {@code circle()} and {@code ellipse()}, as drawn. */
    @Test
    public void aCircleAndAnEllipseCutTheHit() {
        com.crystalgui.ui.dom.UIDocument document = new com.crystalgui.ui.dom.UIDocument();
        document.styles().addStylesheet(com.crystalgui.style.sheet.StyleSheet.parse(
                ".c { width: 100px; height: 60px; align-self: flex-start; clip-path: circle(20px at 30px 30px); }"
                        + " .c.oval { clip-path: ellipse(closest-side closest-side); }"));
        com.crystalgui.ui.dom.UIElement card = new com.crystalgui.ui.dom.UIElement().addClass("c");
        document.append(card);
        document.update(300f, 300f);
        org.junit.Assert.assertSame(card.box(), document.boxes().hitTest(30f, 30f));
        org.junit.Assert.assertSame(card.box(), document.boxes().hitTest(48f, 30f));
        org.junit.Assert.assertNotSame(card.box(), document.boxes().hitTest(53f, 30f));
        org.junit.Assert.assertNotSame("the circle's own corner", card.box(), document.boxes().hitTest(46f, 46f));
        card.addClass("oval");
        document.update(300f, 300f);
        org.junit.Assert.assertSame(card.box(), document.boxes().hitTest(97f, 30f));
        org.junit.Assert.assertNotSame(card.box(), document.boxes().hitTest(5f, 5f));
    }

    @Test
    public void theShapesWriteBackWhatTheyRead() {
        for (String css : new String[] {"circle(20px at 30px 30px)", "circle()", "ellipse(10px 40% at top right)",
                "ellipse(farthest-side closest-side at 25% 75%)"}) {
            var read = com.crystalgui.style.property.visual.ClipPath.parse(css);
            org.junit.Assert.assertNotNull(css, read);
            org.junit.Assert.assertEquals(css, read, com.crystalgui.style.property.visual.ClipPath.parse(read.toString()));
        }
        org.junit.Assert.assertNull(com.crystalgui.style.property.visual.ClipPath.parse("circle(1px 2px)"));
        org.junit.Assert.assertNull(com.crystalgui.style.property.visual.ClipPath.parse("ellipse(1px 2px 3px)"));
    }

    /** Inside and outside {@code polygon()}: a triangle's own corners cut the hit. */
    @Test
    public void aPolygonCutsTheHit() {
        com.crystalgui.ui.dom.UIDocument document = new com.crystalgui.ui.dom.UIDocument();
        document.styles().addStylesheet(com.crystalgui.style.sheet.StyleSheet.parse(
                ".t { width: 100px; height: 100px; align-self: flex-start; clip-path: polygon(50% 0, 100% 100%, 0 100%); }"));
        com.crystalgui.ui.dom.UIElement card = new com.crystalgui.ui.dom.UIElement().addClass("t");
        document.append(card);
        document.update(300f, 300f);
        org.junit.Assert.assertSame(card.box(), document.boxes().hitTest(50f, 50f));
        org.junit.Assert.assertSame(card.box(), document.boxes().hitTest(5f, 98f));
        org.junit.Assert.assertNotSame(card.box(), document.boxes().hitTest(10f, 20f));
        org.junit.Assert.assertNotSame(card.box(), document.boxes().hitTest(90f, 20f));
        var read = com.crystalgui.style.property.visual.ClipPath.parse("polygon(evenodd, 0 0, 10px 0, 5px 100%)");
        org.junit.Assert.assertEquals(read, com.crystalgui.style.property.visual.ClipPath.parse(read.toString()));
        org.junit.Assert.assertNull(com.crystalgui.style.property.visual.ClipPath.parse("polygon(0 0, 1px)"));
    }

    @Test
    public void aSumInsideAShapeIsOneValue() {
        for (String css : new String[] {"polygon(0 0, calc(100% - 0%) 0, 50% 100%)", "inset(calc(2px + 2px) 0)",
                "circle(calc(10px + 5px) at 50% 50%)"}) {
            org.junit.Assert.assertNotNull(css, com.crystalgui.style.property.visual.ClipPath.parse(css));
        }
    }
}
