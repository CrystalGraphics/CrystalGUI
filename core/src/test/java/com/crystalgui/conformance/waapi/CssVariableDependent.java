package com.crystalgui.conformance.waapi;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-animations/animation-css-variable-dependent-property.html}. */
final class CssVariableDependent extends CssPage {

    CssVariableDependent() {
        super("css/css-animations/animation-css-variable-dependent-property.html",
                "@property --c { syntax: '<color>'; inherits: true; initial-value: black } @keyframes color-shift { 0% { --c: black } 100% { --c: white } } #target { color: var(--c); animation: color-shift 1s linear 1 forwards paused }");
        css("Dependent property updates correctly", () -> {
            UIElement target = addDiv();
            target.setId("target");
            Animation animation = target.getAnimations().get(0);
            assertStyle(target, "color", "rgb(0, 0, 0)");
            animation.currentTime(500);
            assertStyle(target, "color", "rgb(128, 128, 128)");
            animation.currentTime(1000);
            assertStyle(target, "color", "rgb(255, 255, 255)");
        });
    }
}
