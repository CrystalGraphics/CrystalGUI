package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;

import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-animations/animation-base-response-001.html}. */
final class CssBaseResponse extends CssPage {

    CssBaseResponse() {
        super("css/css-animations/animation-base-response-001.html",
                "@keyframes font_size_animation { from { font-size: 10px } to { font-size: 20px } } @keyframes var_animation { from { --x: 10px } to { --x: 20px } } #target1, #target2, #target3 { animation-duration: 1000s; animation-delay: -500s; animation-timing-function: steps(2, end) } #target1 { animation-name: font_size_animation; font-size: 1px; width: 1em } #target2 { animation-name: font_size_animation; font-size: 1px; width: 1ex } #ref2 { font-size: 15px; width: 1ex } #target3 { animation-name: var_animation; --x: 0px; width: var(--x) }");
        css("em units respond to font-size animation", () -> {
            UIElement target = addDiv();
            target.setId("target1");
            assertStyle(target, "width", "15px");
        });
        css("ex units respond to font-size animation", () -> {
            UIElement target = addDiv();
            target.setId("target2");
            UIElement ref = addDiv();
            ref.setId("ref2");
            frame(0);
            frame(0);
            assertEquals(computed(ref, "width"), computed(target, "width"));
        });
        css("var() references respond to custom property animation", () -> {
            UIElement target = addDiv();
            target.setId("target3");
            assertStyle(target, "width", "20px");
        });
    }
}
