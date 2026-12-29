package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;

import java.util.List;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-animations/animation-restarted-after-changing-iteration-count-after-completion.html}. */
final class CssRestartedCount extends CssPage {

    CssRestartedCount() {
        super("css/css-animations/animation-restarted-after-changing-iteration-count-after-completion.html",
                "@keyframes anim { to { margin-left: 100px } }");
        css("Setting 'animation-iteration-count: infinite' after a CSS Animation is completed restarts the animation.", () -> {
            UIElement target = addDiv("animation", "anim 0.1s linear");
            List<Animation> initial = target.getAnimations();
            assertEquals(1, initial.size());
            frame(16);
            frame(200);
            finished(initial.get(0));
            assertEquals(0, target.getAnimations().size());
            frame(16);
            style(target, "animation-iteration-count", "infinite");
            assertEquals(1, target.getAnimations().size());
        });
    }
}
