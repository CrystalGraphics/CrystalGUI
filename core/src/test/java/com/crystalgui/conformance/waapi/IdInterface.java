package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;

import com.crystalgui.style.animation.Animation;

final class IdInterface extends WaapiPage {

    IdInterface() {
        super("web-animations/interfaces/Animation/id.html");
        test("Animation.id initial value", () -> {
            Animation animation = plain();
            assertEquals("", animation.id());
        });
        test("Animation.id setter", () -> {
            Animation animation = plain();
            animation.id("anim");
            assertEquals("anim", animation.id());
        });
    }

    private Animation plain() {
        return animate(createDiv(), 100 * SEC);
    }
}
