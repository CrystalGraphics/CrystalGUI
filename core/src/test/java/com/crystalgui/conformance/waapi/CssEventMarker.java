package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;

import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-animations/animationevent-marker-pseudoelement.html}. */
final class CssEventMarker extends CssPage {

    CssEventMarker() {
        super("css/css-animations/animationevent-marker-pseudoelement.html",
                "@keyframes move { to { transform: translate(100px) } } #target { display: list-item; list-style-position: inside }");
        css("AnimationEvent should have the correct pseudoElement memeber", () -> {
            document.styles().addStylesheet(StyleSheet.parse("#target::marker { content: ''; animation: move 1s }"));
            UIElement target = addDiv();
            target.setId("target");
            frame(16);
            frame(16);
            assertEquals("::marker", heard(target).get(0).pseudoElement());
        });
    }
}
