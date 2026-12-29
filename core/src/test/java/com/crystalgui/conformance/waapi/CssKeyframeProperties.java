package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;

import com.crystalgui.style.sheet.KeyframesRule;

/** {@code css/css-animations/parsing/keyframes-allowed-properties.html}. */
final class CssKeyframeProperties extends CssPage {

    CssKeyframeProperties() {
        super("css/css-animations/parsing/keyframes-allowed-properties.html",
                "@keyframes foo { from { margin-top: 10px; animation-timing-function: ease; animation-name: none; animation-duration: 1s; animation-iteration-count: 1; animation-direction: normal; animation-play-state: running; animation-delay: 0s; animation-fill-mode: none; animation: bar 1s infinite } }");
        css("@keyframes allows all non-animation properties and animation-timing-function", () -> {
            KeyframesRule.Frame frame = sheet.keyframesRule("foo").findRule("from");
            assertEquals(2, frame.style().size());
            assertEquals("10px", frame.style().get("margin-top"));
            assertEquals("ease", frame.style().get("animation-timing-function"));
        });
    }
}
