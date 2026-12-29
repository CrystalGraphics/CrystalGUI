package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;

import java.util.List;

import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-transitions/display-none-no-animations.html}. */
final class CssNoneNoAnimations extends CssPage {

    CssNoneNoAnimations() {
        super("css/css-transitions/display-none-no-animations.html",
                "#target { display: none; transition: 1s; color: red } #target.animated { transition: 1s; color: green }");
        css("Transitions and animations should not occur on display:none elements.", () -> {
            UIElement div = addDiv();
            div.setId("target");
            List<String> said = transitions(div);
            styleOf(div, "color");
            div.addClass("animated");
            styleOf(div, "color");
            assertEquals(0, div.getAnimations().size());
            frame(16);
            frame(16);
            assertEquals(List.of(), said);
        });
    }
}
