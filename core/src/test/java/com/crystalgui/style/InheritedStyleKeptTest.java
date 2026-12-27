package com.crystalgui.style;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertSame;

import org.junit.Test;

import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.ShadowRoot;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.dom.UISlot;

/**
 * A parent's restyle reaches its children only through what they inherit. When nothing inherited moved, a child
 * keeps the same {@link ComputedStyle}, which is what leaves its box, its layout and everything under it alone.
 */
public class InheritedStyleKeptTest extends UiDocumentTestBase {

    @Test
    public void aParentChangeNothingInheritsKeepsTheChildsStyle() {
        UIElement parent = new UIElement();
        UIElement child = new UIElement();
        parent.append(child);
        document.append(parent);
        document.update(W, H);

        ComputedStyle was = child.computedStyle();
        parent.generalStyle(g -> g.backgroundColor(0xFF00FF00));
        document.update(W, H);

        assertSame(was, child.computedStyle());
    }

    /** A re-match that lands on the values it already had is not a change: nothing downstream may relayout. */
    @Test
    public void aRematchLandingOnTheSameValuesKeepsTheStyle() {
        document.styles().addStylesheet(StyleSheet.parse(".a { background-color: #ff0000; } .b { background-color: #ff0000; }"));
        UIElement node = new UIElement();
        node.addClass("a");
        document.append(node);
        document.update(W, H);

        ComputedStyle was = node.computedStyle();
        node.removeClass("a");
        node.addClass("b");
        document.update(W, H);

        assertSame(was, node.computedStyle());
    }

    @Test
    public void anInheritedChangeStillReachesTheChild() {
        UIElement parent = new UIElement();
        UIElement child = new UIElement();
        parent.append(child);
        document.append(parent);
        document.update(W, H);

        ComputedStyle was = child.computedStyle();
        parent.generalStyle(g -> g.color(0xFF123456));
        document.update(W, H);

        assertNotSame(was, child.computedStyle());
        assertEquals(0xFF123456, (int) child.computedStyle().get(StylePropertyRegistry.COLOR));
    }

    /** What an element inherits is right the moment anything above it changes, read before any style pass. */
    @Test
    public void anInheritedValueIsNeverStale() {
        UIElement red = colored(0xFFFF0000), blue = colored(0xFF0000FF), middle = new UIElement(), leaf = new UIElement();
        document.append(red);
        document.append(blue);
        red.append(middle);
        middle.append(leaf);
        for (int i = 0; i < 2; i++) frame();
        assertEquals(0xFFFF0000, colorOf(leaf));

        StyleGroup.inlinePipeline(red.getStyle().getGeneralGroup(), g -> g.color(0xFF00FF00));
        assertEquals("a style two levels up", 0xFF00FF00, colorOf(leaf));

        middle.moveTo(blue, 0);
        assertEquals("another parent", 0xFF0000FF, colorOf(leaf));

        blue.remove(middle);
        red.append(middle);
        assertEquals("out and in again", 0xFF00FF00, colorOf(leaf));

        UIElement host = new UIElement();
        ShadowRoot shadow = host.attachShadow();
        UIElement inside = colored(0xFF123456);
        inside.append(new UISlot());
        shadow.append(inside);
        document.append(host);
        assertEquals(0xFF00FF00, colorOf(leaf));
        middle.moveTo(host, 0);
        assertEquals("through the slot it is given", 0xFF123456, colorOf(leaf));

        float before = leaf.computedStyle().effectiveZoom();
        document.styles().setZoom(1f, 2f);
        assertEquals(before * 2f, leaf.computedStyle().effectiveZoom(), 0.001f);
    }

    private static UIElement colored(int argb) {
        UIElement element = new UIElement();
        StyleGroup.inlinePipeline(element.getStyle().getGeneralGroup(), g -> g.color(argb));
        return element;
    }

    private static int colorOf(UIElement element) {
        return element.computedStyle().get(StylePropertyRegistry.COLOR);
    }
}
