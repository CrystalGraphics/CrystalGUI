package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;

import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-animations/animationevent-pseudoelement.html}. */
final class CssEventPseudo extends CssPage {

    CssEventPseudo() {
        super("css/css-animations/animationevent-pseudoelement.html",
                "@keyframes move { to { transform: translate(100px) } }");
        css("AnimationEvent should have the correct pseudoElement memeber", () -> {
            document.styles().addStylesheet(StyleSheet.parse("#target::before { content: ''; animation: move 1s }"));
            UIElement target = addDiv();
            target.setId("target");
            frame(16);
            frame(16);
            assertEquals("::before", heard(target).get(0).pseudoElement());
        });
    }
}
