package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

import java.util.List;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.DocumentTimeline;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.Keyframe;
import com.crystalgui.style.animation.KeyframeEffect;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.dom.UINode;

final class AnimatableGetAnimations extends WaapiPage {

    AnimatableGetAnimations() {
        super("web-animations/interfaces/Animatable/getAnimations.html");
        test("Returns an empty array for an element with no animations", () -> {
            UIElement div = createDiv();
            frame(0);
            assertEquals(List.of(), div.getAnimations());
        });
        test("Returns both animations for an element with two animations", () -> {
            UIElement div = createDiv();
            frame(0);
            Animation a = animate(div, 100 * SEC);
            Animation b = animate(div, 100 * SEC);
            assertEquals(List.of(a, b), div.getAnimations());
        });
        test("Returns only the animations specific to each sibling element", () -> {
            UIElement divA = createDiv(), divB = createDiv();
            Animation a = animate(divA, 100 * SEC), b = animate(divB, 100 * SEC);
            assertEquals(List.of(a), divA.getAnimations());
            assertEquals(List.of(b), divB.getAnimations());
        });
        test("Returns only the animations specific to each parent/child element", () -> {
            UIElement parent = createDiv(), child = createDiv();
            parent.append(child);
            Animation a = animate(parent, 100 * SEC), b = animate(child, 100 * SEC);
            assertEquals(List.of(a), parent.getAnimations());
            assertEquals(List.of(b), child.getAnimations());
        });
        test("Returns animations on descendants when subtree: true is specified", () -> {
            UIElement parent = createDiv(), child = createDiv(), a = createDiv(), b = createDiv();
            parent.append(child);
            child.append(a);
            child.append(b);
            Animation onB = animate(b, 100 * SEC), onChild = animate(child, 100 * SEC), onA = animate(a, 100 * SEC);
            List<Animation> expected = List.of(onB, onChild, onA);
            assertEquals(expected, parent.getAnimations(true));
            assertEquals(expected, child.getAnimations(true));
            assertEquals(List.of(onA), a.getAnimations(true));
        });
        test("Returns animations on pseudo-elements when subtree: true is specified", () -> {
            document.styles().addStylesheet(StyleSheet.parse("@keyframes anim {} .pseudo::before { animation: anim 100s; content: '' }"));
            UIElement div = createDiv();
            frame(0);
            div.addClass("pseudo");
            frame(0);
            assertEquals(0, div.getAnimations().size());
            assertEquals(1, div.getAnimations(true).size());
        });
        test("Returns animations on pseudo-element when it is specified", () -> {
            document.styles().addStylesheet(StyleSheet.parse("@keyframes anim {} .pseudo::before { animation: anim 100s; content: '' }"));
            UIElement div = createDiv();
            frame(0);
            div.addClass("pseudo");
            frame(0);
            assertEquals(0, div.getAnimations().size());
            assertEquals(1, div.getAnimations("::before").size());
        });
        test("Returns finished animations that fill forwards", () -> {
            UIElement div = createDiv();
            frame(0);
            Animation animation = animate(div, EffectTiming.of(100 * SEC).fill(EffectTiming.Fill.FORWARDS));
            animation.finish();
            assertEquals(List.of(animation), div.getAnimations());
        });
        test("Does not return finished animations that do not fill forwards", () -> {
            UIElement div = createDiv();
            frame(0);
            Animation animation = animate(div, 100 * SEC);
            animation.finish();
            assertEquals(List.of(), div.getAnimations());
        });
        test("Returns animations yet to reach their active phase", () -> {
            UIElement div = createDiv();
            frame(0);
            Animation animation = animate(div, EffectTiming.of(100 * SEC).delay(100 * SEC));
            assertEquals(List.of(animation), div.getAnimations());
        });
        test("Does not return reversed finished animations that do not fill backwards", () -> {
            UIElement div = createDiv();
            frame(0);
            Animation animation = animate(div, 100 * SEC);
            animation.playbackRate(-1);
            assertEquals(List.of(), div.getAnimations());
        });
        test("Returns reversed finished animations that fill backwards", () -> {
            UIElement div = createDiv();
            frame(0);
            Animation animation = animate(div, EffectTiming.of(100 * SEC).fill(EffectTiming.Fill.BACKWARDS));
            animation.playbackRate(-1);
            assertEquals(List.of(animation), div.getAnimations());
        });
        test("Returns reversed animations yet to reach their active phase", () -> {
            UIElement div = createDiv();
            frame(0);
            Animation animation = animate(div, 100 * SEC);
            animation.playbackRate(-1);
            animation.currentTime(200 * SEC);
            assertEquals(List.of(animation), div.getAnimations());
        });
        test("Does not return animations with zero playback rate in before phase", () -> {
            UIElement div = createDiv();
            frame(0);
            Animation animation = animate(div, EffectTiming.of(100 * SEC).delay(100 * SEC));
            animation.playbackRate(0);
            assertEquals(List.of(), div.getAnimations());
        });
        test("Does not return animations with zero playback rate in after phase", () -> {
            UIElement div = createDiv();
            frame(0);
            Animation animation = animate(div, 100 * SEC);
            animation.finish();
            animation.playbackRate(0);
            animation.currentTime(200 * SEC);
            assertEquals(List.of(), div.getAnimations());
        });
        test("Does not return an animation that has recently been made not current by setting the playback rate", () -> {
            UIElement div = createDiv();
            frame(0);
            Animation animation = new Animation(new KeyframeEffect(div, List.of(), EffectTiming.of(225)), new DocumentTimeline());
            animation.reverse();
            animation.pause();
            animation.playbackRate(-1);
            animation.updatePlaybackRate(1);
            assertEquals(List.of(), div.getAnimations());
        });
        test("Returns animations based on dynamic changes to individual animations' duration", () -> {
            UIElement div = createDiv();
            frame(0);
            Animation animation = animate(div, 100 * SEC);
            animation.finish();
            assertEquals(List.of(), div.getAnimations());
            animation.effect().updateTiming(animation.effect().timing().duration(200 * SEC));
            assertEquals(List.of(animation), div.getAnimations());
            animation.effect().updateTiming(animation.effect().timing().duration(0));
            assertEquals(List.of(), div.getAnimations());
        });
        test("Returns animations based on dynamic changes to individual animations' end delay", () -> {
            UIElement div = createDiv();
            frame(0);
            Animation animation = animate(div, 100 * SEC);
            animation.effect().updateTiming(animation.effect().timing().endDelay(-200 * SEC));
            assertEquals(List.of(), div.getAnimations());
            animation.effect().updateTiming(animation.effect().timing().endDelay(100 * SEC));
            assertEquals(List.of(animation), div.getAnimations());
        });
        test("Returns animations based on dynamic changes to individual animations' iteration count", () -> {
            UIElement div = createDiv();
            frame(0);
            Animation animation = animate(div, 100 * SEC);
            animation.finish();
            assertEquals(List.of(), div.getAnimations());
            animation.effect().updateTiming(animation.effect().timing().iterations(10));
            assertEquals(List.of(animation), div.getAnimations());
            animation.effect().updateTiming(animation.effect().timing().iterations(0));
            assertEquals(List.of(), div.getAnimations());
            animation.effect().updateTiming(animation.effect().timing().iterations(Double.POSITIVE_INFINITY));
            assertEquals(List.of(animation), div.getAnimations());
        });
        test("Returns animations based on dynamic changes to individual animations' current time", () -> {
            UIElement div = createDiv();
            frame(0);
            Animation animation = animate(div, EffectTiming.of(100 * SEC).delay(50 * SEC).endDelay(-50 * SEC));
            assertEquals(List.of(animation), div.getAnimations());
            animation.currentTime(50 * SEC);
            assertEquals(List.of(animation), div.getAnimations());
            animation.currentTime(100 * SEC);
            assertEquals(List.of(), div.getAnimations());
        });
        test("Does not return an animation that has been removed", () -> {
            UIElement div = createDiv();
            frame(0);
            Animation a = animate(div, EffectTiming.of(1).fill(EffectTiming.Fill.FORWARDS), Keyframe.at(1).set("opacity", "1"));
            Animation b = animate(div, EffectTiming.of(1).fill(EffectTiming.Fill.FORWARDS), Keyframe.at(1).set("opacity", "1"));
            finished(a);
            frames(2);
            assertEquals(List.of(b), div.getAnimations());
        });
        test("Returns an animation that has been persisted", () -> {
            UIElement div = createDiv();
            frame(0);
            Animation a = animate(div, EffectTiming.of(1).fill(EffectTiming.Fill.FORWARDS), Keyframe.at(1).set("opacity", "1"));
            Animation b = animate(div, EffectTiming.of(1).fill(EffectTiming.Fill.FORWARDS), Keyframe.at(1).set("opacity", "1"));
            a.persist();
            frames(3);
            assertEquals(List.of(a, b), div.getAnimations());
        });
        test("Finished animation with fill: both is not lost after yielding to event loop", () -> {
            UIElement div = createDiv();
            frame(0);
            Animation animation = animate(div, EffectTiming.of(1).fill(EffectTiming.Fill.BOTH), Keyframe.at(0).set("opacity", "0"), Keyframe.at(1).set("opacity", "1"));
            finished(animation);
            frames(2);
            assertEquals(1, div.getAnimations().size());
        });
        test("Finished animation with fill: none is not returned", () -> {
            UIElement div = createDiv();
            frame(0);
            Animation animation = animate(div, EffectTiming.of(1).fill(EffectTiming.Fill.NONE), Keyframe.at(0).set("opacity", "0"), Keyframe.at(1).set("opacity", "1"));
            finished(animation);
            frames(2);
            assertEquals(0, div.getAnimations().size());
        });
        test("Finished animation with fill: both on disconnected element is not lost after yielding to event loop", () -> {
            UIElement div = createDiv();
            frame(0);
            Animation animation = animate(div, EffectTiming.of(1).fill(EffectTiming.Fill.BOTH), Keyframe.at(0).set("opacity", "0"), Keyframe.at(1).set("opacity", "1"));
            finished(animation);
            UINode parent = div.parent();
            parent.remove(div);
            frames(2);
            parent.append(div);
            assertEquals(1, div.getAnimations().size());
        });
        test("The legacy Selectors Level 2 single-colon selectors can be used", () -> {
            document.styles().addStylesheet(StyleSheet.parse("@keyframes anim {} .pseudo::before { animation: anim 100s; content: '' }"));
            UIElement div = createDiv();
            frame(0);
            div.addClass("pseudo");
            frame(0);
            assertEquals(0, div.getAnimations().size());
            assertEquals(1, div.getAnimations(":before").size());
        });
        test("Throws SyntaxError for an invalid pseudo-element selector", () -> {
            UIElement div = createDiv();
            frame(0);
            assertThrows(IllegalArgumentException.class, () -> div.getAnimations(":invalid-pseudo"));
        });
        test("Throws SyntaxError for an empty selector", () -> {
            UIElement div = createDiv();
            frame(0);
            assertThrows(IllegalArgumentException.class, () -> div.getAnimations(""));
        });
        test("Does NOT cross shadow-tree boundaries when subtree: true is specified", () -> {
            UIElement host = createDiv(), elem = createDiv(), inner = createDiv();
            host.attachShadow(false).append(elem);
            elem.append(inner);
            frame(0);
            animate(inner, 100 * SEC);
            assertEquals(0, host.getAnimations(true).size());
            assertEquals(1, elem.getAnimations(true).size());
        });
        leaveOut("Returns animations on pseudo-element when it is specified with subtree: true", "a pseudo-element's list takes no subtree");
        leaveOut("Returns animations on functional pseudo-element when it is specified", "an effect here animates ::before, ::after and ::marker");
        leaveOut("Returns no animation when non-animatable pseudo-element is specified", "an effect here animates ::before, ::after and ::marker");
        leaveOut("Returns animations for a foreign element");
        leaveOut("Triggers a style change event");
    }
}
