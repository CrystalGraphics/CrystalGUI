package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;

import com.crystalgui.style.sheet.StyleSheet;

/** {@code css/css-animations/keyframes-rule-caching.html}. */
final class CssKeyframesCaching extends CssPage {

    CssKeyframesCaching() {
        super("css/css-animations/keyframes-rule-caching.html",
                "");
        css("Modifying one sheet should not affect the other", () -> {
            StyleSheet first = StyleSheet.parse("@keyframes --anim { from { color: red } to { color: black } }");
            StyleSheet second = StyleSheet.parse("@keyframes --anim { from { color: red } to { color: black } }");
            first.keyframesRule("--anim").findRule("to").setProperty("color", "green");
            assertEquals("green", first.keyframesRule("--anim").findRule("to").style().get("color"));
            assertEquals("black", second.keyframesRule("--anim").findRule("to").style().get("color"));
        });
    }
}
