package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;

import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-animations/animation-play-state-005.tentative.html}. */
final class CssPlayStateAfterEnd extends CssPage {

    CssPlayStateAfterEnd() {
        super("css/css-animations/animation-play-state-005.tentative.html",
                "@keyframes anim { from { transform: translateX(100px) } to { transform: translateX(200px) } }");
        css("CSS animation should not restart after resetting its animation-play-state", () -> {
            UIElement div = addDiv("animation", "anim 100ms");
            frame(16);
            frame(200);
            frame(16);
            style(div, "animation-play-state", "paused");
            styleOf(div, "animation-play-state");
            style(div, "animation-play-state", "running");
            styleOf(div, "animation-play-state");
            assertEquals(0, div.getAnimations().size());
            assertStyle(div, "transform", "none");
        });
    }
}
