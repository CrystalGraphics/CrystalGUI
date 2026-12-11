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
}
