package com.crystalgui.style.sheet;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;

/** {@code @function}: a value computed from arguments, called as {@code --name(...)}. */
public class CustomFunctionTest extends UiDocumentTestBase {

    /** What a width that is unset is: the element fills the document. */
    private static final float UNSET = 400f;

    private float width(String css) {
        document.styles().addStylesheet(StyleSheet.parse(css));
        UIElement e = new UIElement().addClass("x");
        document.append(e);
        document.update(400, 300);
        return e.box().width();
    }

    @Test
    public void aFunctionIsCalledWhereAValueIsWritten() {
        assertEquals(40f, width("@function --double(--x <length>) returns <length> { result: calc(var(--x) * 2); }"
                + ".x { width: --double(20px); }"), 0.01f);
    }

    @Test
    public void aParameterTakesItsDefaultAndLocalsShadow() {
        assertEquals(15f, width("@function --pair(--a, --b: 5px) { --sum: calc(var(--a) + var(--b)); result: var(--sum); }"
                + ".x { width: --pair(10px); }"), 0.01f);
        assertEquals(30f, width("@function --pair2(--a, --b: 5px) { --sum: calc(var(--a) + var(--b)); result: var(--sum); }"
                + ".x { width: --pair2(10px, 20px); }"), 0.01f);
    }

    @Test
    public void aCallThatIsInvalidMakesTheValueUnset() {
        // Not a length; one argument too many; a missing one with no default: as a var() that comes to nothing, the
        // property is unset, so the 77px before it is not what it takes (the element fills its 400px parent)
        String base = ".x { width: 77px; } ";
        assertEquals(UNSET, width("@function --len(--x <length>) returns <length> { result: var(--x); }" + base
                + ".x { width: --len(red); }"), 0.01f);
        assertEquals(UNSET, width("@function --one(--x) { result: var(--x); }" + base + ".x { width: --one(1px, 2px); }"), 0.01f);
        assertEquals(UNSET, width("@function --need(--x) { result: var(--x); }" + base + ".x { width: --need(); }"), 0.01f);
    }

    @Test
    public void aFunctionReadsTheElementsVariablesAndCallsOthers() {
        assertEquals(60f, width("@function --half(--v) { result: calc(var(--v) / 2); }"
                + "@function --outer() { result: --half(var(--base)); }"
                + ".x { --base: 120px; width: --outer(); }"), 0.01f);
    }

    @Test
    public void aFunctionCallingItselfIsInvalid() {
        assertEquals(UNSET, width("@function --loop(--x) { result: --loop(var(--x)); }.x { width: 77px; }"
                + ".x { width: --loop(1px); }"), 0.01f);
    }

    @Test
    public void aFunctionsBodyHoldsMediaAndSupportsBlocksTheLastResultWinning() {
        assertEquals(30f, width("@function --pick() { result: 10px; @media (min-width: 300px) { result: 20px; }"
                + " @media (min-width: 9999px) { result: 99px; } @supports (width: 1px) { result: 30px; }"
                + " @supports (nonsense-property: 1) { result: 98px; } }.x { width: --pick(); }"), 0.01f);
        assertEquals(20f, width("@function --pick2() { result: 10px; @media (min-width: 300px) { result: 20px; } }"
                + ".x { width: --pick2(); }"), 0.01f);
    }

    @Test
    public void ifPicksTheFirstBranchThatHolds() {
        assertEquals(20f, width(".x { width: if(media(min-width: 9999px): 10px; media(min-width: 100px): 20px; else: 30px); }"), 0.01f);
        assertEquals(30f, width(".x { width: if(media(min-width: 9999px): 10px; else: 30px); }"), 0.01f);
        assertEquals(40f, width(".x { --mode: wide; width: if(style(--mode: wide): 40px; else: 5px); }"), 0.01f);
        assertEquals(5f, width(".x { --mode: narrow; width: if(style(--mode: wide) and media(min-width: 100px): 40px; else: 5px); }"), 0.01f);
        assertEquals("no branch holds and there is no else: the value is invalid", UNSET,
                width(".x { width: if(media(min-width: 9999px): 10px); }"), 0.01f);
    }

    @Test
    public void aValueAskingTheScreenIsWorkedOutAgainWhenTheDocumentIsResized() {
        document.styles().addStylesheet(StyleSheet.parse(
                "@function --by-size() { result: 20px; @media (min-width: 600px) { result: 60px; } }"
                + ".x { width: if(media(min-width: 600px): 100px; else: 50px); height: --by-size(); }"));
        UIElement e = new UIElement().addClass("x");
        document.append(e);
        document.update(400, 300);
        assertEquals(50f, e.box().width(), 0.01f);
        assertEquals(20f, e.box().height(), 0.01f);
        document.update(800, 300);
        assertEquals(100f, e.box().width(), 0.01f);
        assertEquals(60f, e.box().height(), 0.01f);
    }

    @Test
    public void aFunctionsBodyHoldsContainerBlocksAskedOfTheNearestContainer() {
        // The box is 200px wide in a 300px container: a (min-width: 250px) query holds of the container, not the box
        String css = "@function --pick() { result: 10px; @container (min-width: 250px) { result: 20px; }"
                + " @container (min-width: 999px) { result: 99px; } }"
                + ".c { container-type: inline-size; width: 300px; } .x { width: --pick(); }";
        document.styles().addStylesheet(StyleSheet.parse(css));
        UIElement c = new UIElement().addClass("c");
        UIElement e = new UIElement().addClass("x");
        c.append(e);
        document.append(c);
        document.update(400, 300);
        assertEquals(20f, e.box().width(), 0.01f);
    }

    @Test
    public void aContainerBlockIsAskedAgainWhenTheContainerChangesSize() {
        document.styles().addStylesheet(StyleSheet.parse("@function --pick() { result: 10px; @container (min-width: 250px) { result: 20px; } }"
                + ".c { container-type: inline-size; width: 300px; } .small { width: 100px; } .x { width: --pick(); }"));
        UIElement c = new UIElement().addClass("c");
        UIElement e = new UIElement().addClass("x");
        c.append(e);
        document.append(c);
        document.update(400, 300);
        assertEquals(20f, e.box().width(), 0.01f);
        c.addClass("small");
        document.update(400, 300);
        assertEquals("the container narrowed below the query", 10f, e.box().width(), 0.01f);
    }
}
