package com.crystalgui.widget.svg;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import org.joml.Vector3f;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import com.crystalgraphics.svg.SvgBounds;
import com.crystalgraphics.svg.SvgGeometry;
import com.crystalgraphics.svg.SvgPoint;
import com.crystalgraphics.svg.anim.SvgAnimation;
import com.crystalgraphics.svg.element.SvgShape;
import com.crystalgraphics.svg.element.SvgText;
import com.crystalgraphics.svg.element.SvgUse;
import com.crystalgraphics.svg.paint.SvgFilter;
import com.crystalgraphics.svg.paint.SvgFilterPrimitive;
import com.crystalgraphics.svg.paint.SvgGradient;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;

/** What an {@link SvgElement} offers Java: shapes by id, zooming, measuring, dragging, and its animations. */
public class SvgElementApiTest extends UiDocumentTestBase {

    private final List<String> warnings = new ArrayList<>();
    private final Handler hear = new Handler() {
        @Override
        public void publish(LogRecord record) {
            warnings.add(record.getMessage());
        }

        @Override
        public void flush() {
        }

        @Override
        public void close() {
        }
    };
    private final Logger log = Logger.getLogger("crystalgraphics.svg");

    @Before
    public void listen() {
        log.addHandler(hear);
    }

    @After
    public void stopListening() {
        log.removeHandler(hear);
    }

    /** 100 by 100 units in 200 by 200 pixels. */
    private SvgElement load(String body) {
        document.styles().addStylesheet(StyleSheet.DEFAULT);
        document.styles().addStylesheet(StyleSheet.parse("svg { width: 200px; height: 200px; }"));
        SvgElement svg = SvgElement.parse("<svg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 100 100'>" + body + "</svg>");
        assertNotNull(svg);
        document.append(svg);
        frame();
        return svg;
    }

    /** Where {@code x y} of the drawing is on the screen now. */
    private static float[] screen(SvgElement svg, float x, float y) {
        Vector3f at = svg.screenCTM(svg.svgDocument()).transformPosition(new Vector3f(x, y, 0f));
        return new float[] {at.x, at.y};
    }

    private void warned(String part) {
        assertTrue(part + " in " + warnings, warnings.stream().anyMatch(w -> w.contains(part)));
    }

    // -- by id

    @Test
    public void aShapeOrATextIsFoundByItsIdAndKeepsItsKindInAChain() {
        SvgElement svg = load("<rect id='bar' width='10' height='10'/><text id='name' x='5' y='50'>?</text>");
        svg.shape("bar").addClass("full").id("filled").width(40);
        assertEquals(40f, svg.shape("filled").width(), 0.01f);
        svg.text("name").content("Wolf").addClass("big");
        assertEquals("Wolf", svg.text("name").content());
        assertEquals(List.of(), warnings);
    }

    @Test
    public void anIdThatIsNotThereWarnsAndIsSafeToChange() {
        SvgElement svg = load("<g id='land'/>");
        svg.shape("bra").width(40);
        assertEquals("it answers too", 0f, svg.shape("bra").x(), 0f);
        assertEquals(0f, svg.lengthOf("bra"), 0f);
        warned("shape(\"bra\"): nothing in the drawing has that id");
        svg.shape("land");
        warned("shape(\"land\"): that is a <g>, not a shape");
        svg.text("bra").content("x");
        svg.image("bra").href("x.png");
        svg.play("bra").stop("bra").zoomTo("bra").remove("bra").append("bra", SvgShape.circle(0, 0, 1));
        assertEquals(1f, svg.zoom(), 0f);
    }

    @Test
    public void appendAndRemoveTakeAnId() {
        SvgElement svg = load("<g id='bars'/>");
        svg.append("bars", SvgShape.rect(0, 0, 10, 10).id("mon"));
        assertSame(svg.find("bars"), svg.find("mon").parent());
        svg.remove("mon");
        assertNull(svg.find("mon"));
    }

    // -- placing

    @Test
    public void movingTurningAndResizingKeepEachOther() {
        SvgElement svg = load("<circle id='gem' r='2'/><g id='at' transform='translate(10 0)'/>");
        svg.shape("gem").resize(2f).turn(90f).moveTo(60, 40);
        frame();
        Vector3f p = SvgGeometry.ctm(svg.find("gem")).transformPosition(new Vector3f(1f, 0f, 0f));
        assertEquals("one unit right, doubled, is two units down after the turn", 60f, p.x, 0.01f);
        assertEquals(42f, p.y, 0.01f);

        svg.find("at").moveTo(5, 5);
        frame();
        p = SvgGeometry.ctm(svg.find("at")).transformPosition(new Vector3f());
        assertEquals("what the file wrote stays", 15f, p.x, 0.01f);

        svg.shape("gem").transform("translate(1 2)");
        frame();
        p = SvgGeometry.ctm(svg.find("gem")).transformPosition(new Vector3f());
        assertEquals("a transform of its own starts again", 1f, p.x, 0.01f);
    }

    @Test
    public void aPathComesFromNumbers() {
        SvgElement svg = load("");
        svg.append(SvgShape.path(p -> p.move(10, 10).line(40, 10).line(40, 50).close()).id("roof"));
        frame();
        assertEquals(30f + 40f + 50f, svg.lengthOf("roof"), 0.1f);
    }

    @Test
    public void aGradientTakesItsColoursFromJava() {
        SvgElement svg = load("<defs id='paints'/><rect id='r' width='10' height='10' fill='url(#bar)'/>");
        svg.append("paints", SvgGradient.linear().id("bar").stop(0f, 0xFFFF5A4E).stop(1f, 0x80FFD257));
        frame();
        assertEquals(0xFFFF5A4E, svg.find("bar").children().get(0).svgStyle().stopColor());
        assertEquals(0x80FFD257, svg.find("bar").children().get(1).svgStyle().stopColor());
    }

    // -- zooming

    @Test
    public void zoomIsRoundTheMiddleAndPanLooksFurther() {
        SvgElement svg = load("");
        float[] middle = screen(svg, 50, 50), corner = screen(svg, 0, 0);
        svg.zoom(2f);
        assertEquals("the middle stays", middle[0], screen(svg, 50, 50)[0], 0.01f);
        assertEquals("25 is where 0 was", corner[0], screen(svg, 25, 25)[0], 0.01f);
        svg.pan(10, 0);
        assertEquals(middle[0], screen(svg, 60, 50)[0], 0.01f);
        assertEquals(middle[1], screen(svg, 60, 50)[1], 0.01f);
        svg.zoom(1f).pan(-10, 0);
        assertEquals(corner[0], screen(svg, 0, 0)[0], 0.01f);
    }

    @Test
    public void zoomToGlidesUntilTheShapeFillsItAndShowAllGoesBack() {
        SvgElement svg = load("<g transform='translate(50 50)'><rect id='wood' width='20' height='10'/></g>");
        float[] middle = screen(svg, 50, 50), corner = screen(svg, 0, 0);
        svg.zoomTo("wood");
        frame(0.1f);
        assertTrue("on its way", screen(svg, 60, 55)[0] > middle[0] + 1f);
        for (int i = 0; i < 10; i++) frame(0.1f);
        assertEquals("the shape's middle is in the middle", middle[0], screen(svg, 60, 55)[0], 0.05f);
        assertEquals("20 units of 100, with room round it", 0.85f * 5f, svg.zoom(), 0.01f);
        svg.showAll();
        for (int i = 0; i < 10; i++) frame(0.1f);
        assertEquals(corner[0], screen(svg, 0, 0)[0], 0.05f);
    }

    @Test
    public void zoomToBeforeTheFirstLayoutIsShownAtOnce() {
        document.styles().addStylesheet(StyleSheet.DEFAULT);
        document.styles().addStylesheet(StyleSheet.parse("svg { width: 200px; height: 200px; }"));
        SvgElement svg = SvgElement.parse("<svg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 100 100'>"
                + "<rect id='wood' x='60' y='60' width='20' height='20'/></svg>");
        svg.zoomTo("wood");
        document.append(svg);
        frame();
        frame();
        assertEquals(0.85f * 5f, svg.zoom(), 0.01f);
        assertEquals(svg.box().x() + 100f, screen(svg, 70, 70)[0], 0.05f);
    }

    @Test
    public void aPlayerZoomsRoundThePointerAndDragsNoFurtherThanTheEdge() {
        SvgElement svg = load("<rect id='all' width='100' height='100'/>").playersCanZoom(true);
        List<String> heard = new ArrayList<>();
        svg.onClick("all", () -> heard.add("click"));
        float x = svg.box().x() + 40, y = svg.box().y() + 40;   // 20 20 of the drawing
        move(x, y);
        frame();
        for (int i = 0; i < 4; i++) {
            wheel(x, y, 1);
            frame(0.2f);
        }
        assertEquals(Math.pow(1.25, 4), svg.zoom(), 0.01);
        assertEquals("what was under the pointer still is", x, screen(svg, 20, 20)[0], 0.3f);

        float before = screen(svg, 20, 20)[0];
        press(x, y);
        frame();
        move(x - 30, y);
        frame();
        assertEquals("the drawing goes with it", before - 30f, screen(svg, 20, 20)[0], 0.3f);
        move(x + 5000, y);
        frame();
        assertEquals("its edge stops at the element's", svg.box().x(), screen(svg, 0, 0)[0], 0.3f);
        release(x + 5000, y);
        assertEquals("a drag is no click", List.of(), heard);

        for (int i = 0; i < 20; i++) {
            wheel(x, y, -1);
            frame(0.2f);
        }
        assertEquals(1f, svg.zoom(), 0.001f);
        assertEquals(svg.box().x(), screen(svg, 0, 0)[0], 0.3f);
        click(x, y);
        assertEquals(List.of("click"), heard);
    }

    // -- measuring

    @Test
    public void measuringIsInTheDrawingsUnits() {
        SvgElement svg = load("<g transform='translate(0 20)'><path id='road' d='M10 0 H50 V30' fill='none' stroke='red' stroke-width='4'/></g>"
                + "<rect id='wood' x='60' y='60' width='20' height='10'/>");
        assertEquals(70f, svg.lengthOf("road"), 0.1f);
        SvgPoint at = svg.pointAt("road", 55);
        assertEquals(50f, at.x(), 0.1f);
        assertEquals(15f, at.y(), 0.1f);
        assertEquals("downwards, in degrees", 90f, at.angle(), 0.1f);
        SvgBounds box = svg.boundsOf("road");
        assertEquals("moved by its group", 20f, box.top(), 0.1f);
        assertEquals(30f, box.middleX(), 0.1f);
        assertTrue(svg.isOn("road", 30, 21));
        assertFalse(svg.isOn("road", 30, 30));
        assertSame(svg.find("wood"), svg.shapeAt(70, 65));
        assertNull(svg.shapeAt(5, 95));
    }

    // -- the pointer

    @Test
    public void clicksMovesAndHoversSayWhereInTheDrawing() {
        SvgElement svg = load("<rect id='grass' width='50' height='50'/>");
        List<String> heard = new ArrayList<>();
        svg.onClick("grass", (x, y) -> heard.add("click " + Math.round(x) + " " + Math.round(y)))
                .onMove((x, y) -> heard.add("move " + Math.round(x) + " " + Math.round(y)))
                .onHover("grass", () -> heard.add("in"), () -> heard.add("out"));
        float x = svg.box().x(), y = svg.box().y();
        move(x + 180, y + 180);
        frame();
        move(x + 40, y + 60);
        frame();
        assertTrue(heard.toString(), heard.contains("move 20 30") && heard.contains("in"));
        heard.clear();
        click(x + 40, y + 60);
        assertTrue(heard.toString(), heard.contains("click 20 30"));
        move(x + 180, y + 180);
        frame();
        assertTrue(heard.toString(), heard.contains("out"));
    }

    @Test
    public void aHeldShapeIsDraggedAndDropped() {
        SvgElement svg = load("<circle id='gem' r='10'/>");
        svg.shape("gem").moveTo(20, 20);
        frame();
        List<String> heard = new ArrayList<>();
        svg.onDrag("gem", (x, y) -> svg.shape("gem").moveTo(x, y), () -> heard.add("dropped")).onClick("gem", () -> heard.add("click"));
        float x = svg.box().x(), y = svg.box().y();
        click(x + 40, y + 40);
        assertEquals("a press that doesn't move is a click", List.of("click"), heard);
        press(x + 40, y + 40);
        move(x + 120, y + 100);
        frame();
        release(x + 120, y + 100);
        assertEquals(List.of("click", "dropped"), heard);
        assertEquals(60f, svg.boundsOf("gem").middleX(), 0.1f);
        assertEquals(50f, svg.boundsOf("gem").middleY(), 0.1f);
    }

    // -- animations

    @Test
    public void anAnimationIsPlayedStoppedAndHeard() {
        SvgElement svg = load("<rect id='r' width='10' height='10'>"
                + "<animate id='grow' attributeName='width' to='50' dur='1s' begin='indefinite' fill='freeze'/>"
                + "<animate id='next' attributeName='height' to='50' dur='1s' begin='grow.end' fill='freeze'/></rect>");
        List<String> heard = new ArrayList<>();
        svg.animation("grow").onBegin(() -> heard.add("begin")).onEnd(() -> heard.add("end"));
        frame(0.5f);
        assertEquals(List.of(), heard);
        svg.play("grow");
        frame(0.5f);
        assertEquals(List.of("begin"), heard);
        assertEquals(30f, svg.shape("r").width(), 1f);
        frame(0.6f);
        assertEquals(List.of("begin", "end"), heard);
        frame(1f);
        assertEquals("the next began by itself", 50f, svg.shape("r").height(), 0.5f);
        svg.play("grow");
        frame(0.1f);
        svg.stop("grow");
        assertEquals(List.of("begin", "end", "begin", "end"), heard);
    }

    // -- messages

    @Test
    public void whatNamesNothingSaysSoOnce() {
        SvgElement svg = load("<use href='#nod'/><linearGradient id='a' href='#b'/>"
                + "<rect id='r' width='10' height='10'><animate attributeName='width' to='5' dur='1s' begin='rign.end'/></rect>");
        svg.svgDocument().checkNames();
        svg.append(new SvgUse("nod"));
        svg.svgDocument().checkNames();
        warned("a use names #nod, and nothing in the drawing has that id");
        warned("a gradient names #b");
        warned("an animation's begin or end names #rign");
        assertEquals(warnings.toString(), 1, warnings.stream().filter(w -> w.contains("#nod")).count());
    }

    @Test
    public void anAnimationWhoseListsDisagreeSaysHow() {
        SvgElement svg = load("<rect width='10' height='10'><animate id='drop' attributeName='width' values='1;2;3' keyTimes='0;1' dur='1s'/></rect>");
        frame(0.1f);
        warned("<animate> drop does nothing: values has 3 and keyTimes has 2");
        svg.append(SvgShape.circle(0, 0, 5).id("c").append(SvgAnimation.animate("r").values("1", "5", "2").dur("1s")
                .calcMode("spline").keySplines("0 0 1 1")));
        frame(0.1f);
        warned("in <circle c> does nothing: keySplines has 1 and it needs 2");
        svg.append(new SvgFilter().append(new SvgFilterPrimitive("feGaussianBlur").attribute("stdDeviation", "2")
                .append(SvgAnimation.animate("kernelUnitLength").values("1", "5").dur("1s"))));
        frame(0.1f);
        warned("kernelUnitLength can't be animated");
    }

    @Test
    public void pathLengthAnimatesThroughTheCascade() {
        SvgElement svg = load("<path id='p' d='M0 0H10' pathLength='10'>"
                + "<animate attributeName='pathLength' from='20' to='40' dur='2s'/></path>");
        frame(1f);
        assertEquals(30f, svg.find("p").svgStyle().pathLength(), 0.5f);
    }

    @Test
    public void aPaintNothingHasPaintsNothing() {
        SvgElement svg = load("<rect id='r' width='10' height='10' fill='url(#nope)'/>");
        assertEquals("nope", svg.find("r").svgStyle().fill().server());
        assertEquals(0, svg.find("r").svgStyle().fill().argb());
    }

    @Test
    public void aViewOfTheFileIsShown() {
        SvgElement svg = load("<view id='tower' viewBox='60 0 40 40'/>");
        float left = svg.box().x();
        svg.showView("tower");
        assertEquals(left, screen(svg, 60, 0)[0], 0.01f);
        svg.showView(null);
        assertEquals(left, screen(svg, 0, 0)[0], 0.01f);
        svg.showView("tawer");
        warned("showView(\"tawer\")");
    }

    @Test
    public void aTextIsAsLongAsItsWords() {
        SvgElement svg = load("");
        svg.append(SvgText.text("Wolf").at(10, 50).id("name"));
        frame();
        float four = svg.lengthOf("name");
        svg.text("name").content("Wolfgang");
        frame();
        assertTrue(four > 0f && svg.lengthOf("name") > four);
    }
}
