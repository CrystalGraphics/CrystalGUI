package com.crystalgui.style;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;

/** {@code @container}: asked of the nearest container above, and asked again when that changes size. */
public class ContainerQueryTest extends UiDocumentTestBase {

    private static final int RED = 0xFFFF0000, LIME = 0xFF00FF00, BLUE = 0xFF0000FF;

    private UIElement side, item;

    private void build(String rules) {
        document.styles().addStylesheet(StyleSheet.parse(
                ".side { width: 400px; container-type: inline-size; } .side.narrow { width: 150px; }"
                        + " .item { color: red; height: 10px; } " + rules));
        side = new UIElement().addClass("side");
        UIElement between = new UIElement();
        item = new UIElement().addClass("item");
        between.append(item);
        side.append(between);
        document.append(side);
        document.update(800, 600);
    }

    private int colour() {
        return item.computedStyle().get(StylePropertyRegistry.COLOR);
    }

    @Test
    public void itFollowsTheContainersSizeInOneUpdate() {
        build("@container (min-width: 300px) { .item { color: lime; } }");
        assertEquals(LIME, colour());
        side.addClass("narrow");
        document.update(800, 600);
        assertEquals(RED, colour());
        side.removeClass("narrow");
        document.update(800, 600);
        assertEquals(LIME, colour());
    }

    /** A host's frame settles it too, not only {@code update}. */
    @Test
    public void aFrameAppliesItToo() {
        build("@container (max-width: 200px) { .item { color: blue; } }");
        side.addClass("narrow");
        frame();
        assertEquals(BLUE, colour());
    }

    @Test
    public void aNameChoosesWhichContainer() {
        build(".side { container: sidebar / inline-size; } @container sidebar (min-width: 300px) { .item { color: lime; } }"
                + " @container other (min-width: 300px) { .item { color: blue; } }");
        assertEquals(LIME, colour());
    }

    @Test
    public void insideARuleToo() {
        build(".item { @container (max-width: 200px) { color: blue; } }");
        assertEquals(RED, colour());
        side.addClass("narrow");
        document.update(800, 600);
        assertEquals(BLUE, colour());
    }

    /** With nothing above it to ask, no query holds; a layout the rules change is applied the same update. */
    @Test
    public void noContainerNoAnswerAndTheLayoutFollows() {
        build(".side { container-type: normal; } @container (min-width: 1px) { .item { color: lime; } }");
        assertEquals(RED, colour());
        document.styles().addStylesheet(StyleSheet.parse(
                ".side { container-type: inline-size; } @container (min-width: 300px) { .item { height: 40px; } }"));
        document.update(800, 600);
        assertEquals(40f, item.box().height(), 0.01f);
    }
}
