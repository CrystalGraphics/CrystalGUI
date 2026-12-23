package com.crystalgui.widget.svg;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.Test;

import com.crystalgraphics.platform.input.CgKeyCodes;
import com.crystalgraphics.platform.input.CgMouseCodes;
import com.crystalgraphics.svg.element.SvgGroup;
import com.crystalgraphics.svg.element.SvgShape;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.dom.UINode;
import com.crystalgraphics.svg.element.SvgText;
import com.crystalgui.ui.input.FocusPolicy;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.overlay.Tooltip;

/** What a pointer does to an svg: links, focus, and the events a picture's animation can begin on. */
public class SvgInteractionTest extends UiDocumentTestBase {

    private SvgElement load(String body) {
        document.styles().addStylesheet(StyleSheet.DEFAULT);
        document.styles().addStylesheet(StyleSheet.parse("svg { width: 100px; height: 100px; }"));
        SvgElement svg = SvgElement.parse("<svg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 100 100'>" + body + "</svg>");
        assertNotNull(svg);
        document.append(svg);
        frame();
        return svg;
    }

    @Test
    public void aClickInsideALinkGivesItsHref() {
        SvgElement svg = load("<a href='next'><rect width='50' height='50' fill='red'/></a>");
        List<String> opened = new ArrayList<>();
        svg.onLink(opened::add);
        float x = svg.box().x() + 10, y = svg.box().y() + 10;
        click(x, y);
        assertEquals(List.of("next"), opened);
        click(svg.box().x() + 80, svg.box().y() + 80);
        assertEquals("outside the link nothing opens", 1, opened.size());
    }

    @Test
    public void onClickHearsAShapeAGroupAndTheKeyboard() {
        SvgElement svg = load("<g id='land'><rect id='wood' width='50' height='50' fill='red' tabindex='0'/>"
                + "<rect x='50' width='50' height='50' fill='blue'/></g>");
        List<String> heard = new ArrayList<>();
        svg.onClick("wood", () -> heard.add("wood")).onClick("land", () -> heard.add("land"));
        float x = svg.box().x(), y = svg.box().y();

        click(x + 10, y + 10);
        assertEquals(List.of("wood", "land"), heard);
        click(x + 60, y + 10);
        assertEquals("the group hears the shape beside it", List.of("wood", "land", "land"), heard);
        heard.clear();

        document.focus().requestFocus(svg.element(svg.find("wood")));
        key(CgKeyCodes.KEY_RETURN, true);
        key(CgKeyCodes.KEY_RETURN, false);
        assertEquals(List.of("wood", "land"), heard);
    }

    @Test
    public void onlyALeftPressLetGoWhereItBeganIsAClick() {
        SvgElement svg = load("<a href='next'><rect id='a' width='50' height='50' fill='red'/></a>"
                + "<rect id='b' x='50' width='50' height='50' fill='blue'/>");
        List<String> heard = new ArrayList<>();
        svg.onClick("a", () -> heard.add("a")).onLink(heard::add);
        float x = svg.box().x() + 10, y = svg.box().y() + 10;

        press(x, y, CgMouseCodes.RIGHT_BUTTON);
        release(x, y, CgMouseCodes.RIGHT_BUTTON);
        press(x + 60, y);
        release(x, y);
        press(x, y);
        release(x + 60, y);
        assertEquals(List.of(), heard);
    }

    @Test
    public void aClickOnTextIsAClickUntilThePointerHasSelectedSome() {
        SvgElement svg = load("<g id='pay'><rect width='100' height='50' fill='red'/>"
                + "<text x='0' y='40' font-size='50' fill='white'>Pay</text></g>");
        List<String> heard = new ArrayList<>();
        svg.onClick("pay", () -> heard.add("pay"));
        float x = svg.box().x() + 8, y = svg.box().y() + 25;
        assertTrue(svg.shapeAt(8, 25) instanceof SvgText);
        click(x, y);
        assertEquals(List.of("pay"), heard);

        press(x, y);
        move(x + 40, y);
        release(x + 40, y);
        assertEquals("that was a selection", 1, heard.size());
    }

    @Test
    public void aShapeMadeInJavaIsHeardUntilItIsRemoved() {
        SvgElement svg = load("");
        SvgGroup group = new SvgGroup();
        SvgShape dot = SvgShape.rect(0, 0, 50, 50);
        List<String> heard = new ArrayList<>();
        svg.append(group).onClick(dot, () -> heard.add("dot"));
        group.append(dot);
        frame();
        click(svg.box().x() + 10, svg.box().y() + 10);
        assertEquals(List.of("dot"), heard);

        svg.remove(dot);
        frame();
        assertTrue(group.children().isEmpty());
        click(svg.box().x() + 10, svg.box().y() + 10);
        assertEquals(1, heard.size());
    }

    @Test
    public void aClickOnAPictureInAButtonPressesTheButton() {
        SvgElement svg = load("<rect id='a' width='50' height='100' fill='red'/><rect id='b' x='50' width='50' height='100' fill='blue'/>");
        Button outer = new Button(), inner = new Button("x");
        document.remove(svg);
        outer.append(svg, inner);
        document.append(outer);
        frame();
        List<String> heard = new ArrayList<>();
        outer.onPressed.connect(() -> heard.add("outer"));
        inner.onPressed.connect(() -> heard.add("inner"));
        int[] middle = centreOf(svg), inside = centreOf(inner);

        press(middle[0] - 20, middle[1]);
        assertTrue("what is round the pressed shape is :active", outer.isPressed() && svg.isPressed());
        release(middle[0] + 20, middle[1]);
        assertTrue(!outer.isPressed() && !svg.isPressed());
        assertEquals("one shape to another is still the button", List.of("outer"), heard);

        click(inside[0], inside[1]);
        assertEquals("a button inside takes its own", List.of("outer", "inner"), heard);

        press(middle[0], middle[1] + 300);
        release(middle[0], middle[1]);
        assertEquals("a press that began outside is no click", 2, heard.size());
    }

    @Test
    public void aTabindexMakesANodeFocusable() {
        SvgElement svg = load("<rect id='a' width='10' height='10' tabindex='0'/><rect id='b' width='10' height='10' tabindex='-1'/>"
                + "<rect id='c' width='10' height='10'/>");
        assertEquals(FocusPolicy.FOCUSABLE, ((UIElement) svg.find("a").host()).focusPolicy());
        assertEquals(FocusPolicy.CLICK, ((UIElement) svg.find("b").host()).focusPolicy());
        assertTrue(!((UIElement) svg.find("c").host()).focusPolicy().isFocusable());
    }

    @Test
    public void aFocusedShapesRingIsItsOutline() {
        SvgElement svg = load("<rect id='a' width='10' height='10' tabindex='0' style='outline: 3px solid red'/>"
                + "<rect id='b' width='10' height='10' tabindex='0' style='outline: none'/>");
        assertEquals(3f, SvgElement.focusRing(((UIElement) svg.find("a").host()).computedStyle()), 0f);
        assertEquals(0f, SvgElement.focusRing(((UIElement) svg.find("b").host()).computedStyle()), 0f);
    }

    @Test
    public void aTitleIsTheTooltipOfWhatItIsIn() {
        SvgElement svg = load("<title>Whole</title><rect width='50' height='50' fill='red'><title>Red</title></rect>");
        float x = svg.box().x(), y = svg.box().y();
        move(x + 10, y + 10);
        frame();
        assertEquals("Red", tip().getLabel().text());
        move(x + 80, y + 80);
        frame();
        assertEquals("Whole", tip().getLabel().text());
        frame();
        assertTrue("it is below the pointer, not the picture", tip().box().worldY() < y + 105);
        assertEquals(x + 80, tip().box().worldX(), 1f);
    }

    private Tooltip tip() {
        for (UINode child : document.children()) if (child instanceof Tooltip found) return found;
        throw new AssertionError("no tooltip was shown");
    }
}
