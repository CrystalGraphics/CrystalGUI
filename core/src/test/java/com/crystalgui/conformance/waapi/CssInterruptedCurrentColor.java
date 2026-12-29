package com.crystalgui.conformance.waapi;

/** {@code css/css-transitions/currentcolor-interrupted-transition.html}. */
final class CssInterruptedCurrentColor extends CssPage {

    CssInterruptedCurrentColor() {
        super("css/css-transitions/currentcolor-interrupted-transition.html",
                "");
        leaveOut("1 interrupted transition(s) involving currentcolor resolve correctly", "Chrome fails it too");
        leaveOut("2 interrupted transition(s) involving currentcolor resolve correctly", "Chrome fails it too");
        leaveOut("3 interrupted transition(s) involving currentcolor resolve correctly", "Chrome fails it too");
        leaveOut("60 interrupted transition(s) involving currentcolor resolve correctly", "Chrome fails it too");
    }
}
