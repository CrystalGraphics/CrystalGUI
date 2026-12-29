package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;

import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-animations/pending-style-changes-001.html}. */
final class CssPendingStyle extends CssPage {

    CssPendingStyle() {
        super("css/css-animations/pending-style-changes-001.html",
                "@keyframes anim {} .animate { animation: anim 10s }");
        css("Animatable::getAnimations() should be able to see a style-created CSS animation immediately", () -> {
            UIElement target = addDiv();
            assertEquals(0, target.getAnimations().size());
            target.addClass("animate");
            assertEquals(1, target.getAnimations().size());
            target.removeClass("animate");
        });
        css("Document::getAnimations() should be able to see a style-created CSS animation immediately", () -> {
            UIElement target = addDiv();
            assertEquals(0, document.getAnimations().size());
            target.addClass("animate");
            assertEquals(1, document.getAnimations().size());
            target.removeClass("animate");
        });
    }
}
