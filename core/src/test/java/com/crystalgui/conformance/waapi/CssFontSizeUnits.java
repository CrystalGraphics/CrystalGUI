package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;

import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-transitions/transition-base-response-001.html}. */
final class CssFontSizeUnits extends CssPage {

    CssFontSizeUnits() {
        super("css/css-transitions/transition-base-response-001.html",
                "#target1 { transition: font-size steps(2, start) 1000s; font-size: 10px; width: 1em } #target1.change { font-size: 20px } #ref1 { width: 15px } #target2 { transition: font-size steps(2, start) 1000s; font-size: 10px; width: 1ex } #target2.change { font-size: 20px } #ref2 { font-size: 15px; width: 1ex } #target3 { transition: --x steps(2, start) 1000s; --x: 10px; width: var(--x) } #target3.change { --x: 20px; font-size: 20px } #ref3 { width: 20px }");
        css("em units respond to font-size transition", () -> {
            UIElement div = addDiv();
            div.setId("target1");
            UIElement ref = addDiv();
            ref.setId("ref1");
            styleOf(div, "width");
            div.addClass("change");
            assertEquals(styleOf(ref, "width"), styleOf(div, "width"));
        });
        css("ex units respond to font-size transition", () -> {
            UIElement div = addDiv();
            div.setId("target2");
            UIElement ref = addDiv();
            ref.setId("ref2");
            styleOf(div, "width");
            div.addClass("change");
            assertEquals(styleOf(ref, "width"), styleOf(div, "width"));
        });
        css("var() references respond to custom property transition", () -> {
            UIElement div = addDiv();
            div.setId("target3");
            UIElement ref = addDiv();
            ref.setId("ref3");
            styleOf(div, "width");
            div.addClass("change");
            assertEquals(styleOf(ref, "width"), styleOf(div, "width"));
        });
    }
}
