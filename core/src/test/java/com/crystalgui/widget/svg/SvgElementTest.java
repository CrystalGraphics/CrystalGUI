package com.crystalgui.widget.svg;

import com.crystalgraphics.svg.SvgNode;
import com.crystalgraphics.svg.SvgGeometry;
import com.crystalgraphics.svg.element.SvgImage;
import com.crystalgraphics.svg.anim.SvgAnimation;
import com.crystalgraphics.svg.element.SvgForeignObject;
import com.crystalgraphics.svg.element.SvgGroup;
import com.crystalgraphics.svg.element.SvgText;
import com.crystalgraphics.svg.element.SvgShape;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.joml.Matrix4f;
import org.junit.Test;

import com.crystalgraphics.api.vector.CgVectorPath;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.visual.border.LengthPercent;
import com.crystalgui.style.property.visual.svg.SvgProperties;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.text.UIText;

/** An {@code svg} and what is inside it: boxes, geometry from the cascade, and presentation attributes. */
public class SvgElementTest extends UiDocumentTestBase {

    private SvgElement owner;

    private LengthPercent radius(SvgShape shape) {
        return el(shape).computedStyle().get(SvgProperties.R);
    }

    private UIElement el(SvgNode node) {
        return owner.element(node);
    }

    private SvgElement svg() {
        document.styles().addStylesheet(StyleSheet.DEFAULT);
        document.styles().addStylesheet(StyleSheet.parse("svg { width: 100px; height: 50px; }"));
        SvgElement svg = new SvgElement().viewBox(0, 0, 100, 50);
        document.append(svg);
        owner = svg;
        return svg;
    }

    private CgVectorPath geometry(SvgShape shape, float vw, float vh) {
        return shape.geometry(shape.svgStyle(), vw, vh);
    }

    @Test
    public void theSvgHasABoxAndItsShapesHaveNone() {
        SvgElement svg = svg();
        SvgShape circle = SvgShape.circle(50, 25, 20);
        svg.append(circle);
        frame();
        assertNotNull(svg.box());
        assertNull("the svg draws its shapes", el(circle).box());
        assertEquals(100f, svg.box().width(), 0f);
        assertEquals(50f, svg.box().height(), 0f);
    }

    @Test
    public void withASizeOnOneSideTheOtherFollowsTheViewBox() {
        SvgElement svg = svg();
        document.styles().addStylesheet(StyleSheet.parse("svg { height: auto; width: 200px; }"));
        frame();
        assertEquals(200f, svg.box().width(), 0.5f);
        assertEquals(100f, svg.box().height(), 0.5f);
    }

    @Test
    public void aRectKeepsItsCornersAndAZeroSizeDrawsNothing() {
        SvgElement svg = svg();
        SvgShape plain = SvgShape.rect(10, 5, 40, 20), round = SvgShape.rect(0, 0, 40, 20).corners(6, 6),
                none = SvgShape.rect(0, 0, 0, 20);
        svg.append(plain);
        svg.append(round);
        svg.append(none);
        frame();
        assertEquals(50f, geometry(plain, 100, 50).maxX(), 1e-4f);
        assertEquals(25f, geometry(plain, 100, 50).maxY(), 1e-4f);
        assertTrue(geometry(round, 100, 50).verbCount() > geometry(plain, 100, 50).verbCount());
        assertTrue(geometry(none, 100, 50).isEmpty());
    }

    @Test
    public void aMathFunctionKeepsItsNumbersAndReadsEmFromTheFontSize() {
        document.styles().addStylesheet(StyleSheet.parse("circle { font-size: 40px; cx: calc(2em + 10%); }"));
        SvgElement svg = svg();
        SvgShape circle = SvgShape.circle(0, 25, 10);
        circle.presentation("r", "calc(5 * 4%)");
        circle.presentation("stroke-width", "calc(100 - 40)");
        circle.presentation("cy", "min(1e1, 2 * 10)");
        svg.append(circle);
        frame();
        assertEquals(90f, el(circle).computedStyle().get(SvgProperties.CX).resolve(100f), 1e-4f);
        assertEquals(20f, el(circle).computedStyle().get(SvgProperties.R).resolve(100f), 1e-4f);
        // Without a unit in it, the function is a number, which an attribute reads as pixels
        assertEquals(60f, el(circle).computedStyle().get(StylePropertyRegistry.STROKE_WIDTH).at(0).resolve(100f), 1e-4f);
        assertEquals(10f, el(circle).computedStyle().get(SvgProperties.CY).resolve(100f), 1e-4f);
    }

    @Test
    public void aSheetsRuleBeatsAPresentationAttribute() {
        document.styles().addStylesheet(StyleSheet.parse("circle { r: 30px; }"));
        SvgElement svg = svg();
        SvgShape circle = SvgShape.circle(50, 25, 10);
        svg.append(circle);
        frame();
        CgVectorPath path = geometry(circle, 100, 50);
        assertEquals(80f, path.maxX(), 1e-3f);
    }

    @Test
    public void percentagesAreOfTheViewport() {
        document.styles().addStylesheet(StyleSheet.parse("circle { cx: 50%; cy: 50%; r: 10%; }"));
        SvgElement svg = svg();
        SvgShape circle = SvgShape.circle(0, 0, 1);
        svg.append(circle);
        frame();
        CgVectorPath path = geometry(circle, 100, 50);
        float diagonal = (float) (Math.sqrt(100 * 100 + 50 * 50) / Math.sqrt(2));
        assertEquals(50f + 0.1f * diagonal, path.maxX(), 1e-2f);
        assertEquals(25f, (path.minY() + path.maxY()) / 2f, 1e-2f);
    }

    @Test
    public void aShapeInheritsTheSvgsFillAndStartsWithNoStroke() {
        SvgElement svg = svg();
        SvgShape rect = SvgShape.rect(0, 0, 10, 10);
        svg.append(rect);
        frame();
        var style = el(rect).computedStyle();
        assertEquals(0xFF000000, style.argb(StylePropertyRegistry.FILL_COLOR));
        assertEquals(0, style.get(StylePropertyRegistry.STROKE_COLOR).colors().get(0).resolve(0xFFFFFFFF));
        assertEquals(1f, style.get(StylePropertyRegistry.STROKE_WIDTH).at(0).value, 0f);
    }

    @Test
    public void aGroupsShapesAreItsChildren() {
        SvgElement svg = svg();
        SvgGroup group = new SvgGroup();
        group.append(SvgShape.line(0, 0, 10, 10));
        group.append(SvgShape.polygon(0, 0, 10, 0, 10, 10));
        svg.append(group);
        frame();
        assertNull(el(group).box());
        SvgNode line = group.children().get(0);
        assertEquals(2, geometry((SvgShape) line, 100, 50).verbCount());
        assertEquals(4, geometry((SvgShape) group.children().get(1), 100, 50).verbCount());
    }

    @Test
    public void aDashOffsetAnimatesAShapeThatTheSvgDrawsAgain() {
        long[] now = {0L};
        document.timeline().virtualClock(() -> now[0]);
        document.styles().addStylesheet(StyleSheet.parse(
                "@keyframes draw { from { stroke-dashoffset: 100px } to { stroke-dashoffset: 0px } }"
                        + " .line { stroke-dasharray: 100px; stroke-dashoffset: 100px; animation: draw 1s linear forwards; }"));
        SvgElement svg = svg();
        SvgShape shape = SvgShape.line(0, 0, 100, 0);
        shape.addClass("line");
        svg.append(shape);
        document.calculateStyle(0f);
        now[0] = 500_000_000L;
        document.calculateStyle(0.5f);
        var offset = SvgProperties.STROKE_DASHOFFSET;
        assertEquals(50f, el(shape).computedStyle().get(offset).value, 3f);
        now[0] = 2_000_000_000L;
        document.calculateStyle(1.5f);
        assertEquals(0f, el(shape).computedStyle().get(offset).value, 1f);
    }

    private SvgElement withShapes() {
        document.styles().addStylesheet(StyleSheet.parse(".ring { fill-color: transparent; stroke-color: red; stroke-width: 10px; }"
                + " .ring:hover { stroke-color: blue; } .none { pointer-events: none; }"));
        SvgElement svg = svg();
        SvgShape disc = SvgShape.circle(25, 25, 20);
        disc.addClass("disc");
        SvgShape ring = SvgShape.circle(75, 25, 20);
        ring.addClass("ring");
        SvgShape ghost = SvgShape.rect(40, 0, 20, 50);
        ghost.addClass("none");
        svg.append(disc);
        svg.append(ring);
        svg.append(ghost);
        frame();
        return svg;
    }

    @Test
    public void thePointerIsOverTheShapeItsFillOrStrokeCovers() {
        SvgElement svg = withShapes();
        UIElement inFill = svg.refineHit(svg.box().localToWorld().m30() + 25f, svg.box().localToWorld().m31() + 25f);
        assertTrue(inFill instanceof SvgTwin s && s.node() instanceof SvgShape && s.hasClass("disc"));
        UIElement inRingHole = svg.refineHit(svg.box().localToWorld().m30() + 75f, svg.box().localToWorld().m31() + 25f);
        assertTrue("a hollow ring has no middle", inRingHole == svg);
        UIElement onRingLine = svg.refineHit(svg.box().localToWorld().m30() + 95f, svg.box().localToWorld().m31() + 25f);
        assertTrue(onRingLine instanceof SvgTwin s && s.node() instanceof SvgShape && s.hasClass("ring"));
        UIElement overGhost = svg.refineHit(svg.box().localToWorld().m30() + 50f, svg.box().localToWorld().m31() + 45f);
        assertEquals("pointer-events: none lets it through", svg, overGhost);
        UIElement outside = svg.refineHit(svg.box().localToWorld().m30() + 2f, svg.box().localToWorld().m31() + 48f);
        assertEquals(svg, outside);
    }

    /** A picture 20 by 10 in an image 40 wide: drawn 40 by 20, so clicked and measured there. */
    @Test
    public void anImageWithOneSideIsClickedAndMeasuredAsDrawn() throws InterruptedException {
        SvgElement svg = svg();
        SvgImage image = new SvgImage("data:image/svg+xml,<svg xmlns='http://www.w3.org/2000/svg' width='20' height='10'/>")
                .at(0, 0, 40, 0);
        svg.append(image);
        for (int i = 0; i < 200 && SvgGeometry.box(image).height() == 0f; i++) {
            Thread.sleep(10);
            frame();
        }
        assertEquals(40f, SvgGeometry.box(image).width(), 0.01f);
        assertEquals(20f, SvgGeometry.box(image).height(), 0.01f);
        float ox = svg.box().localToWorld().m30(), oy = svg.box().localToWorld().m31();
        UIElement hit = svg.refineHit(ox + 30f, oy + 15f);
        assertTrue(hit instanceof SvgTwin s && s.node() == image);
    }

    /** {@code em} and {@code var()} in an attribute are the element's to say, and a rule still beats them. */
    @Test
    public void anAttributeReadsTheElementsFontAndVariables() {
        document.styles().addStylesheet(StyleSheet.parse("circle { font-size: 10px; --long: 30px; } .set { r: 4px; }"));
        SvgElement svg = svg();
        SvgShape circle = SvgShape.circle(25, 25, 1);
        svg.append(circle);
        SvgShape held = SvgShape.circle(25, 25, 1);
        svg.append(held);
        frame();
        CascadeDeclarations.presentation(el(circle), "r", "2em");
        CascadeDeclarations.presentation(el(held), "r", "var(--long)");
        frame();
        assertEquals(LengthPercent.px(20f), radius(circle));
        assertEquals(LengthPercent.px(30f), radius(held));
        el(held).addClass("set");
        frame();
        assertEquals(LengthPercent.px(4f), radius(held));
        CascadeDeclarations.presentation(el(circle), "r", "calc(50% - 10px)");
        frame();
        assertEquals(40f, radius(circle).resolve(100f), 0.01f);
    }

    /** A viewport unit in an attribute or in {@code style=""} is of the document's size. */
    @Test
    public void anAttributeReadsTheViewport() {
        SvgElement svg = svg();
        SvgShape attribute = SvgShape.circle(25, 25, 1), styled = SvgShape.circle(25, 25, 1);
        svg.append(attribute);
        svg.append(styled);
        frame();
        CascadeDeclarations.presentation(el(attribute), "r", "10vw");
        CascadeDeclarations.inline(el(styled), "r: 10vw");
        frame();
        assertEquals(LengthPercent.px(W / 10f), radius(attribute));
        assertEquals(radius(attribute), radius(styled));
    }

    @Test
    public void aShapeGetsHoverFromThePointerOverItsStroke() {
        SvgElement svg = withShapes();
        float ox = svg.box().localToWorld().m30(), oy = svg.box().localToWorld().m31();
        move(ox + 95f, oy + 25f);
        frame();
        SvgNode ring = svg.svgDocument().children().get(1);
        assertTrue(el(ring).isHovered());
        assertEquals(0xFF0000FF, el(ring).computedStyle().get(StylePropertyRegistry.STROKE_COLOR).colors().get(0).resolve(0));
        move(ox + 2f, oy + 48f);
        frame();
        assertTrue(!el(ring).isHovered());
    }

    @Test
    public void smilAnimatesAPropertyOnTheSvgsClock() {
        SvgElement svg = svg();
        SvgShape circle = SvgShape.circle(50, 50, 10);
        circle.append(SvgAnimation.animate("r").values("10", "30").dur(2f).begin(1f));
        svg.append(circle);
        frame();
        var r = SvgProperties.R;
        assertEquals("before begin: the cascade's value", 10f, el(circle).computedStyle().get(r).value, 0f);
        svg.setCurrentTime(2f);
        document.calculateStyle(0f);
        assertEquals(20f, el(circle).computedStyle().get(r).value, 0.5f);
        svg.setCurrentTime(10f);
        document.calculateStyle(0f);
        assertEquals("after the end, without freeze", 10f, el(circle).computedStyle().get(r).value, 0f);
    }

    @Test
    public void setAndFreezeHoldTheirLastValue() {
        SvgElement svg = svg();
        SvgShape rect = SvgShape.rect(0, 0, 10, 10);
        rect.append(SvgAnimation.set("opacity", "0.25").begin(0.5f));
        svg.append(rect);
        frame();
        assertEquals(1f, (float) el(rect).computedStyle().get(StylePropertyRegistry.OPACITY), 0f);
        svg.setCurrentTime(3f);
        document.calculateStyle(0f);
        assertEquals(0.25f, (float) el(rect).computedStyle().get(StylePropertyRegistry.OPACITY), 0f);
    }

    @Test
    public void animateMotionCarriesAnElementAlongItsPath() {
        SvgElement svg = svg();
        SvgShape dot = SvgShape.circle(0, 0, 3);
        dot.append(SvgAnimation.animateMotion("M0 0 L100 0").dur(2f));
        svg.append(dot);
        frame();
        var transform = StylePropertyRegistry.TRANSFORM;
        svg.setCurrentTime(1f);
        document.calculateStyle(0f);
        Matrix4f m = el(dot).computedStyle().get(transform).applyTo(new Matrix4f(), 0f, 0f, 1f, 1f, 0f, 0f);
        assertEquals(50f, m.m30(), 0.5f);
    }

    @Test
    public void animateMotionWithValuesMovesBetweenPointsAndAddsToTheTransform() {
        SvgElement svg = svg();
        SvgShape dot = SvgShape.circle(0, 0, 3);
        dot.append(SvgAnimation.animateMotion("").values("0,200", "0,100", "0,0").dur("4s"));
        svg.append(dot);
        frame();
        var transform = StylePropertyRegistry.TRANSFORM;
        svg.setCurrentTime(1f);
        document.calculateStyle(0f);
        Matrix4f m = el(dot).computedStyle().get(transform).applyTo(new Matrix4f(), 0f, 0f, 1f, 1f, 0f, 0f);
        assertEquals("a quarter of the way: halfway down the first segment", 150f, m.m31(), 0.5f);
    }

    @Test
    public void aForeignObjectHoldsLaidOutElementsScaledWithTheViewBox() {
        SvgElement svg = svg();
        svg.viewBox(0, 0, 25, 25);
        SvgForeignObject object = new SvgForeignObject().at(10, 10, 20, 20);
        svg.append(object);
        el(object).append(new UIText("hi"));
        frame();
        frame();
        assertTrue("it has a box of its own", el(object).box() != null);
        assertEquals(20f, el(object).box().width(), 0.5f);
        Matrix4f m = el(object).computedStyle().get(StylePropertyRegistry.TRANSFORM)
                .applyTo(new Matrix4f(), 0f, 0f, 1f, 1f, 0f, 0f);
        assertTrue("scaled up by the viewBox: a 25-unit viewBox in 100x50", m.m00() > 1f);
    }

    @Test
    public void aForeignObjectLeavesTheDrawingItsOwnSize() {
        document.styles().addStylesheet(StyleSheet.parse(".wide { width: 200px; align-self: flex-start; }"));
        SvgElement svg = SvgElement.parse("<svg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 100 50'/>");
        owner = svg;
        svg.addClass("wide");
        SvgForeignObject object = new SvgForeignObject().at(10, 10, 80, 30);
        svg.append(object);
        el(object).append(new UIText("hi"));
        document.append(svg);
        frame();
        frame();
        assertEquals(200f, svg.box().width(), 0.5f);
        assertEquals("the viewBox's shape", 100f, svg.box().height(), 0.5f);
        assertEquals("laid out in it", 80f, el(object).box().width(), 0.5f);
    }

    @Test
    public void aPatternsTileCutsItsDrawingUnlessToldNotTo() {
        SvgElement svg = SvgElement.parse("<svg xmlns='http://www.w3.org/2000/svg'><pattern id='cut'/>"
                + "<pattern id='spills' overflow='visible'/></svg>");
        document.append(svg);
        frame();
        assertFalse(svg.find("cut").svgStyle().overflowVisible());
        assertTrue(svg.find("spills").svgStyle().overflowVisible());
    }

    @Test
    public void aFilterStepsStyleIsReadFromItsAttributes() {
        SvgElement svg = SvgElement.parse("<svg xmlns='http://www.w3.org/2000/svg'><filter id='f'>"
                + "<feDiffuseLighting id='light' lighting-color='#ffd257' color-interpolation-filters='sRGB'/></filter></svg>");
        document.append(svg);
        frame();
        assertEquals(0xFFFFD257, svg.find("light").svgStyle().lightingColor());
        assertFalse(svg.find("light").svgStyle().linearRgb());
    }

    @Test
    public void coloursAddChannelByChannel() {
        SvgElement svg = svg();
        SvgShape rect = SvgShape.rect(0, 0, 10, 10);
        rect.addClass("red");
        document.styles().addStylesheet(StyleSheet.parse(".red { fill-color: #400000; }"));
        rect.append(SvgAnimation.animate("fill").by("#008000").dur(2f));
        svg.append(rect);
        frame();
        svg.setCurrentTime(1f);
        document.calculateStyle(0f);
        assertEquals("halfway: half the addend on top", 0xFF404000, el(rect).computedStyle().argb(StylePropertyRegistry.FILL_COLOR));
    }

    @Test
    public void aMotionTurnsByTheAngleItIsGiven() {
        SvgElement svg = svg();
        SvgShape dot = SvgShape.circle(0, 0, 3);
        dot.append(SvgAnimation.animateMotion("M0 0 L100 0").dur(2f).rotate("auto-reverse"));
        svg.append(dot);
        frame();
        svg.setCurrentTime(1f);
        document.calculateStyle(0f);
        Matrix4f m = el(dot).computedStyle().get(StylePropertyRegistry.TRANSFORM)
                .applyTo(new Matrix4f(), 0f, 0f, 1f, 1f, 0f, 0f);
        assertEquals("facing back", -1f, m.m00(), 0.01f);
    }

    @Test
    public void pathsOfOneShapeMorph() {
        SvgElement svg = svg();
        SvgShape path = SvgShape.path("M0 0 L10 0");
        path.append(SvgAnimation.animate("d").values("path('M0 0 L10 0')", "path('M0 0 L30 0')").dur(2f));
        svg.append(path);
        frame();
        svg.setCurrentTime(1f);
        document.calculateStyle(0f);
        assertEquals(20f, path.svgStyle().path().maxX(), 0.5f);
    }

    @Test
    public void aWidthAnimatesByBareNumbers() {
        SvgElement svg = svg();
        SvgShape rect = SvgShape.rect(0, 0, 10, 10);
        rect.append(SvgAnimation.animate("width").fromTo("10", "30").dur(2f));
        svg.append(rect);
        frame();
        svg.setCurrentTime(1f);
        document.calculateStyle(0f);
        assertEquals(20f, rect.svgStyle().width().value(), 0.5f);
    }

    @Test
    public void aScaleByStartsFromNoSize() {
        SvgElement svg = svg();
        SvgShape dot = SvgShape.circle(0, 0, 3);
        dot.append(SvgAnimation.animateTransform("scale").by("2").dur(2f));
        svg.append(dot);
        frame();
        svg.setCurrentTime(1f);
        document.calculateStyle(0f);
        Matrix4f m = el(dot).computedStyle().get(StylePropertyRegistry.TRANSFORM)
                .applyTo(new Matrix4f(), 0f, 0f, 1f, 1f, 0f, 0f);
        assertEquals(1f, m.m00(), 0.01f);
    }

    @Test
    public void anInheritedStopColourFollowsAnAnimationAbove() {
        SvgElement svg = SvgElement.parse("<svg xmlns='http://www.w3.org/2000/svg'><g stop-color='#ffff00'>"
                + "<animate attributeName='stop-color' from='#ff0000' to='#0000ff' dur='2s' fill='freeze'/>"
                + "<linearGradient id='g' stop-color='inherit'><stop id='s' offset='1' stop-color='inherit'/></linearGradient></g></svg>");
        document.styles().addStylesheet(StyleSheet.DEFAULT);
        document.append(svg);
        frame();
        svg.setCurrentTime(2f);
        frame();
        assertEquals(0xFF0000FF, svg.find("s").svgStyle().stopColor());
    }

    @Test
    public void attributesThatAreNotStyleAnimateToo() {
        SvgElement svg = SvgElement.parse("<svg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 100 100'>"
                + "<animate attributeName='viewBox' values='0 0 100 100;0 0 50 50' dur='2s' fill='freeze'/>"
                + "<polygon id='p' points='0,0 10,0 10,10'><animate attributeName='points' to='0,0 30,0 30,30' dur='2s' fill='freeze'/></polygon>"
                + "<rect id='r' class='a'><set attributeName='class' to='b c' begin='1s'/></rect>"
                + "<line id='l' x1='5' y1='20' x2='5' y2='14'><animate attributeName='y2' values='14;6' dur='2s' fill='freeze'/></line>"
                + "<circle id='c' display='none'><set attributeName='display' to='inline' begin='1s'/></circle></svg>");
        document.styles().addStylesheet(StyleSheet.DEFAULT);
        document.append(svg);
        frame();
        svg.setCurrentTime(2f);
        frame();
        assertEquals(50f, svg.svgDocument().viewBox()[2], 0.01f);
        assertEquals(30f, ((SvgShape) svg.find("p")).pointList()[2], 0.01f);
        assertEquals("[b, c]", svg.find("r").classes().toString());
        assertEquals(6f, ((SvgShape) svg.find("l")).y2(), 0.01f);
        assertEquals(20f, ((SvgShape) svg.find("l")).y1(), 0.01f);
        assertTrue(!svg.find("c").svgStyle().hidden());
    }

    @Test
    public void anAnimationMayNameTheRootByItsId() {
        SvgElement svg = SvgElement.parse("<svg xmlns='http://www.w3.org/2000/svg' id='top' viewBox='0 0 100 100'>"
                + "<set attributeName='viewBox' href='#top' to='0 0 10 10'/></svg>");
        document.styles().addStylesheet(StyleSheet.DEFAULT);
        document.append(svg);
        frame();
        svg.setCurrentTime(1f);
        frame();
        assertEquals(10f, svg.svgDocument().viewBox()[2], 0.01f);
    }

    @Test
    public void aStrokeWidthAnimatesByBareNumbersAndFreezes() {
        SvgElement svg = svg();
        SvgShape rect = SvgShape.rect(0, 0, 10, 10);
        rect.append(SvgAnimation.animate("stroke-width").fromTo("1", "60").dur(2f).fill("freeze"));
        svg.append(rect);
        frame();
        svg.setCurrentTime(5f);
        document.calculateStyle(0f);
        assertEquals(60f, rect.svgStyle().strokeWidth(100f), 0.01f);
    }

    @Test
    public void aFrozenMotionWithRepeatedKeyTimesStaysFinite() {
        String[] motions = {
                "values='-150 0; 150 0' keyTimes='0; 0.5; 0.5; 0.5; 0.5; 1' keyPoints='0; 0.2; 0.4; 0.6; 0.8; 1'",
                "values='-150 0; 150 0' keyTimes='0; 0.2; 0.4; 0.6; 0.8; 1' keyPoints='0; 0.5; 0.5; 0.5; 0.5; 1'",
                "path='M -105,0 L -25,-60 25,-60 105,0' keyPoints='0.8; 1; 0; 0.2' keyTimes='0; 0.25; 0.75; 1'",
                "from='-125,0' to='125,0' keyPoints='0.8; 1; 0; 0.2' keyTimes='0; 0.25; 0.75; 1'"};
        document.styles().addStylesheet(StyleSheet.DEFAULT);
        for (String motion : motions) {
            SvgElement svg = SvgElement.parse("<svg xmlns='http://www.w3.org/2000/svg'><circle id='c' r='3'>"
                    + "<animateMotion dur='4' calcMode='linear' fill='freeze' " + motion + "/></circle></svg>");
            document.append(svg);
            frame();
            svg.setCurrentTime(5f);
            frame();
            Matrix4f m = ((UIElement) svg.find("c").host()).computedStyle().get(StylePropertyRegistry.TRANSFORM)
                    .applyTo(new Matrix4f(), 0f, 0f, 1f, 1f, 0f, 0f);
            assertTrue(motion + " -> " + m.m30() + "," + m.m31(), Float.isFinite(m.m30()) && Float.isFinite(m.m31()));
        }
    }

    @Test
    public void aLinksOwnWordsInTextAreRunsOfIt() {
        SvgElement svg = SvgElement.parse("<svg xmlns='http://www.w3.org/2000/svg'><text>A <a href='x.svg'>link</a>"
                + " <a href='y.svg'><tspan>around</tspan></a> end</text></svg>");
        SvgText text = (SvgText) svg.svgDocument().children().get(0);
        assertEquals("A link around end", text.plainText());
    }
}
