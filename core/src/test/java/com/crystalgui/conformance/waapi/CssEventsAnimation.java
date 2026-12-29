package com.crystalgui.conformance.waapi;

import com.crystalgui.style.animation.Animation;
/** {@code css/css-transitions/events-008.html}. */
final class CssEventsAnimation extends CssPage {

    CssEventsAnimation() {
        super("css/css-transitions/events-008.html",
                "");
        leaveOut("transitionrun event has animation property and its value is the corresponding CSSTransition object", "events carry no animation object: getAnimations() and transitionProperty() give it");
        leaveOut("transitionstart event has animation property and its value is the corresponding CSSTransition object", "events carry no animation object: getAnimations() and transitionProperty() give it");
        leaveOut("transitionend event has animation property and its value is the corresponding CSSTransition object", "events carry no animation object: getAnimations() and transitionProperty() give it");
    }
}
