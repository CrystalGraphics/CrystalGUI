package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertSame;

import java.util.concurrent.CompletionStage;

import com.crystalgui.style.animation.Animation;

final class ReadyInterface extends WaapiPage {

    ReadyInterface() {
        super("web-animations/interfaces/Animation/ready.html");
        test("A new ready promise is created when play()/pause() is called", () -> {
            Animation animation = plain();
            CompletionStage<Animation> original = animation.ready();
            ready(animation);
            assertSame(original, animation.ready());
            animation.pause();
            assertNotSame(original, animation.ready());
            CompletionStage<Animation> pausing = animation.ready();
            ready(animation);
            animation.play();
            assertNotSame(pausing, animation.ready());
        });
        test("Redundant calls to play() do not generate new ready promise objects", () -> {
            Animation animation = plain();
            ready(animation);
            CompletionStage<Animation> before = animation.ready();
            animation.play();
            assertSame(before, animation.ready());
        });
        test("The ready promise is fulfilled with its Animation", () -> {
            Animation animation = plain();
            ready(animation);
            assertSame(animation, animation.ready().toCompletableFuture().getNow(null));
        });
        test("The ready promise does not report an unhandledrejection when rejected", () -> {
            Animation animation = plain();
            animation.cancel();
            frames(2);
        });
    }

    private Animation plain() {
        return animate(createDiv(), 100 * SEC);
    }
}
