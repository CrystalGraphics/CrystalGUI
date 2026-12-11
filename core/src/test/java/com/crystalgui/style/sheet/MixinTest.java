package com.crystalgui.style.sheet;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;

/** {@code @mixin} and {@code @apply}: a named block of declarations put into a rule. */
public class MixinTest extends UiDocumentTestBase {

    private UIElement shown(String css) {
        document.styles().addStylesheet(StyleSheet.parse(css));
        UIElement e = new UIElement().addClass("x");
        document.append(e);
        document.update(400, 300);
        return e;
    }

    @Test
    public void aMixinsDeclarationsLandInTheRuleThatAppliesIt() {
        UIElement e = shown("@mixin --box(--w: 30px) { width: var(--w); height: 20px; }"
                + ".x { @apply --box(50px); }");
        assertEquals(50f, e.box().width(), 0.01f);
        assertEquals(20f, e.box().height(), 0.01f);
    }

    @Test
    public void aParameterTakesItsDefaultAndAMixinMayComeAfterItsUse() {
        UIElement e = shown(".x { @apply --late; } @mixin --late(--w: 33px) { width: var(--w); }");
        assertEquals(33f, e.box().width(), 0.01f);
    }

    @Test
    public void privateNamesShadowTheElementsAndNothingLeaks() {
        // --w is the element's and is 10px; the mixin's own --w, a parameter, is 40px inside it
        UIElement e = shown("@mixin --m(--w: 40px) { @private { --edge: 5px; } width: calc(var(--w) + var(--edge)); }"
                + ".x { --w: 10px; --edge: 1px; @apply --m(); height: var(--w); }");
        assertEquals("the mixin's --w and --edge", 45f, e.box().width(), 0.01f);
        assertEquals("the element's own --w is as it was", 10f, e.box().height(), 0.01f);
    }

    @Test
    public void contentsTakesTheCallersBlockOrItsOwn() {
        UIElement given = shown("@mixin --m { width: 10px; @contents { height: 11px; } }"
                + ".x { @apply --m { height: 22px; } }");
        assertEquals(22f, given.box().height(), 0.01f);
        UIElement none = shown("@mixin --m2 { width: 10px; @contents { height: 11px; } }.x { @apply --m2; }");
        assertEquals(11f, none.box().height(), 0.01f);
    }

    @Test
    public void aMixinAppliedFromAMixinWorksAndOneApplyingItselfIsLeftOut() {
        UIElement e = shown("@mixin --inner(--h) { height: var(--h); }"
                + "@mixin --outer { width: 12px; @apply --inner(14px); }.x { @apply --outer; }");
        assertEquals(12f, e.box().width(), 0.01f);
        assertEquals(14f, e.box().height(), 0.01f);
        UIElement loop = shown("@mixin --self { width: 9px; @apply --self; }.x { @apply --self; }");
        assertEquals("the application that comes round is left out, what came before it stays", 9f,
                loop.box().width(), 0.01f);
    }
}
