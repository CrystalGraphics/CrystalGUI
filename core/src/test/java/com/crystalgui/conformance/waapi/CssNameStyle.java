package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;

import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-animations/style-animation-parsing.html}. */
final class CssNameStyle extends CssPage {

    CssNameStyle() {
        super("css/css-animations/style-animation-parsing.html",
                "");
        css("Test animation name being empty.", () -> {
            assertName("", "none");
        });
        css("Test a non-conflicting animation name.", () -> {
            assertName("myShorthandAnim", "myShorthandAnim");
        });
        css("Test an animation name that is the same as a possible animation fill-mode.", () -> {
            assertName("none", "none");
            assertName("forwards", "none");
            assertName("none forwards", "forwards");
        });
        css("Test an animation name that is the same as a possible animation direction.", () -> {
            assertName("normal", "none");
            assertName("reverse", "none");
            assertName("normal normal", "normal");
            assertName("normal reverse", "reverse");
        });
        css("Test an animation name that is the same as a possible running state.", () -> {
            assertName("running", "none");
            assertName("paused", "none");
            assertName("running running", "running");
            assertName("running paused", "paused");
        });
    }

    private void assertName(String animation, String name) {
        UIElement test = addDiv("animation", animation);
        assertEquals("'" + animation + "'", "[" + name + "]", styleOf(test, "animation-name"));
    }
}
