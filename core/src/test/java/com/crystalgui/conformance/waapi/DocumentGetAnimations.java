package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;

import java.util.List;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.Keyframe;
import com.crystalgui.ui.dom.ShadowRoot;
import com.crystalgui.ui.dom.UIElement;

final class DocumentGetAnimations extends WaapiPage {

    DocumentGetAnimations() {
        super("web-animations/interfaces/DocumentOrShadowRoot/getAnimations.html");
        test("Document.getAnimations() returns an empty sequence for non-animated content", () -> {
            assertEquals(0, document.getAnimations().size());
        });
        test("Document.getAnimations() returns script-generated animations", () -> {
            UIElement div = createDiv();
            frame(0);
            Animation a = animate(div, EffectTiming.of(100 * SEC), Keyframe.at(0).set("margin-left", "100px"), Keyframe.at(1).set("margin-left", "200px"));
            Animation b = animate(div, EffectTiming.of(100 * SEC), Keyframe.at(0).set("margin-left", "100px"), Keyframe.at(1).set("margin-left", "200px"));
            assertEquals(2, document.getAnimations().size());
            a.finish();
            b.finish();
            assertEquals(0, document.getAnimations().size());
        });
        test("Document.getAnimations() returns script-generated animations in the order they were created", () -> {
            UIElement div = createDiv();
            frame(0);
            Animation a = animate(div, EffectTiming.of(100 * SEC), Keyframe.at(0).set("margin-left", "100px"), Keyframe.at(1).set("margin-left", "200px"));
            Animation b = animate(div, EffectTiming.of(100 * SEC), Keyframe.at(0).set("margin-left", "100px"), Keyframe.at(1).set("margin-left", "200px"));
            assertEquals(List.of(a, b), document.getAnimations());
        });
        test("Document.getAnimations() does not return a disconnected node", () -> {
            UIElement div = new UIElement();
            Animation a = animate(div, EffectTiming.of(100 * SEC), Keyframe.at(0).set("margin-left", "100px"), Keyframe.at(1).set("margin-left", "200px"));
            assertEquals(0, document.getAnimations().size());
            document.append(div);
            frame(0);
            assertEquals(1, document.getAnimations().size());
        });
        test("ShadowRoot.getAnimations() return all animations in the shadow tree", () -> {
            UIElement div = createDiv(), childA = createDiv(), childB = createDiv(), grandChild = createDiv();
            ShadowRoot shadow = div.attachShadow(false);
            shadow.append(childA);
            shadow.append(childB);
            childB.append(grandChild);
            frame(0);
            Animation first = animate(grandChild, EffectTiming.of(100 * SEC), Keyframe.at(0).set("margin-left", "100px"), Keyframe.at(1).set("margin-left", "200px")), second = animate(childA, EffectTiming.of(100 * SEC), Keyframe.at(0).set("margin-left", "100px"), Keyframe.at(1).set("margin-left", "200px"));
            assertEquals(List.of(first, second), shadow.getAnimations());
        });
        test("Document.getAnimations() does NOT return animations in shadow trees", () -> {
            UIElement div = createDiv(), child = createDiv();
            div.attachShadow(false).append(child);
            frame(0);
            animate(child, EffectTiming.of(100 * SEC), Keyframe.at(0).set("margin-left", "100px"), Keyframe.at(1).set("margin-left", "200px"));
            assertEquals(List.of(), document.getAnimations());
        });
        test("ShadowRoot.getAnimations() does NOT return animations in parent document", () -> {
            UIElement div = createDiv();
            ShadowRoot shadow = div.attachShadow(false);
            frame(0);
            animate(div, EffectTiming.of(100 * SEC), Keyframe.at(0).set("margin-left", "100px"), Keyframe.at(1).set("margin-left", "200px"));
            assertEquals(List.of(), shadow.getAnimations());
        });
        leaveOut("Document.getAnimations() does not return an animation with a null target", "an effect here always has a target");
        leaveOut("Document.getAnimations() returns animations on elements inside same-origin iframes", "there are no frames within a document here");
        leaveOut("iframe.contentDocument.getAnimations() returns animations on elements inside same-origin Document", "there are no frames within a document here");
        leaveOut("Document.getAnimations() triggers a style change event");
    }
}
