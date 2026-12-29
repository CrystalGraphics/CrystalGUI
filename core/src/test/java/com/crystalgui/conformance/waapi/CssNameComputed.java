package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;

import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-animations/computed-style-animation-parsing.html}. */
final class CssNameComputed extends CssPage {

    CssNameComputed() {
        super("css/css-animations/computed-style-animation-parsing.html",
                "");
        css("Test animation name being empty.", () -> {
            assertName("", "none");
        });
        css("Test a non-conflicting animation name.", () -> {
            assertName("myShorthandAnim", "myShorthandAnim");
        });
        css("Test an animation name that is the same as a possible animation timing-function.", () -> {
            assertName("ease", "none");
            assertName("ease-in", "none");
            assertName("ease-in-out", "none");
            assertName("ease-out", "none");
            assertName("linear", "none");
            assertName("step-end", "none");
            assertName("step-start", "none");
            assertName("ease ease", "ease");
            assertName("ease linear", "linear");
        });
        css("Test an animation name that is the same as a possible animation iteration-count.", () -> {
            assertName("infinite", "none");
            assertName("infinite infinite", "infinite");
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
