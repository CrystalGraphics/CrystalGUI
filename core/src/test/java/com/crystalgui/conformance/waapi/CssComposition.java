package com.crystalgui.conformance.waapi;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-animations/animation-composition.html}. */
final class CssComposition extends CssPage {

    CssComposition() {
        super("css/css-animations/animation-composition.html",
                "@keyframes anim { from { filter: blur(10px); width: 100px } 50% { filter: blur(15px); width: 228px } to { filter: blur(20px); width: 1337px } } .anim-target { animation: anim 1s; animation-fill-mode: forwards; animation-timing-function: linear; filter: blur(5px); width: 50px } .replace { animation-composition: replace } .add { animation-composition: add } .accumulate { animation-composition: accumulate }");
        css("animation-composition: replace of property filter", () -> {
            UIElement target = addDiv();
            target.addClass("anim-target");
            target.addClass("replace");
            Animation anim = target.getAnimations().get(0);
            anim.currentTime(0);
            frame(0);
            assertStyle(target, "filter", "blur(10px)");
            anim.currentTime(250);
            frame(0);
            assertStyle(target, "filter", "blur(12.5px)");
            anim.currentTime(500);
            frame(0);
            assertStyle(target, "filter", "blur(15px)");
            anim.currentTime(1000);
            frame(0);
            assertStyle(target, "filter", "blur(20px)");
        });
        css("animation-composition: add of property filter", () -> {
            UIElement target = addDiv();
            target.addClass("anim-target");
            target.addClass("add");
            Animation anim = target.getAnimations().get(0);
            anim.currentTime(0);
            frame(0);
            assertStyle(target, "filter", "blur(5px) blur(10px)");
            anim.currentTime(250);
            frame(0);
            assertStyle(target, "filter", "blur(5px) blur(12.5px)");
            anim.currentTime(500);
            frame(0);
            assertStyle(target, "filter", "blur(5px) blur(15px)");
            anim.currentTime(1000);
            frame(0);
            assertStyle(target, "filter", "blur(5px) blur(20px)");
        });
        css("animation-composition: accumulate of property filter", () -> {
            UIElement target = addDiv();
            target.addClass("anim-target");
            target.addClass("accumulate");
            Animation anim = target.getAnimations().get(0);
            anim.currentTime(0);
            frame(0);
            assertStyle(target, "filter", "blur(15px)");
            anim.currentTime(250);
            frame(0);
            assertStyle(target, "filter", "blur(17.5px)");
            anim.currentTime(500);
            frame(0);
            assertStyle(target, "filter", "blur(20px)");
            anim.currentTime(1000);
            frame(0);
            assertStyle(target, "filter", "blur(25px)");
        });
        css("animation-composition: replace of property width", () -> {
            UIElement target = addDiv();
            target.addClass("anim-target");
            target.addClass("replace");
            Animation anim = target.getAnimations().get(0);
            anim.currentTime(0);
            frame(0);
            assertStyle(target, "width", "100px");
            anim.currentTime(250);
            frame(0);
            assertStyle(target, "width", "164px");
            anim.currentTime(500);
            frame(0);
            assertStyle(target, "width", "228px");
            anim.currentTime(1000);
            frame(0);
            assertStyle(target, "width", "1337px");
        });
        css("animation-composition: add of property width", () -> {
            UIElement target = addDiv();
            target.addClass("anim-target");
            target.addClass("add");
            Animation anim = target.getAnimations().get(0);
            anim.currentTime(0);
            frame(0);
            assertStyle(target, "width", "150px");
            anim.currentTime(250);
            frame(0);
            assertStyle(target, "width", "214px");
            anim.currentTime(500);
            frame(0);
            assertStyle(target, "width", "278px");
            anim.currentTime(1000);
            frame(0);
            assertStyle(target, "width", "1387px");
        });
        css("animation-composition: accumulate of property width", () -> {
            UIElement target = addDiv();
            target.addClass("anim-target");
            target.addClass("accumulate");
            Animation anim = target.getAnimations().get(0);
            anim.currentTime(0);
            frame(0);
            assertStyle(target, "width", "150px");
            anim.currentTime(250);
            frame(0);
            assertStyle(target, "width", "214px");
            anim.currentTime(500);
            frame(0);
            assertStyle(target, "width", "278px");
            anim.currentTime(1000);
            frame(0);
            assertStyle(target, "width", "1387px");
        });
    }
}
