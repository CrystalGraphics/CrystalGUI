package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;

import com.crystalgui.style.sheet.KeyframesRule;
import com.crystalgui.style.sheet.StyleSheet;

/** {@code css/css-animations/parsing/keyframe-selectors.html}. */
final class CssKeyframeSelectors extends CssPage {

    CssKeyframeSelectors() {
        super("css/css-animations/parsing/keyframe-selectors.html",
                "");
        css("'0%' should be a valid keyframe selector", () -> {
            KeyframesRule rule = StyleSheet.parse("@keyframes --foo { from { left: 0px } }").keyframesRule("--foo");
            rule.appendRule("0% {}");
        });
        css("'10%' should be a valid keyframe selector", () -> {
            KeyframesRule rule = StyleSheet.parse("@keyframes --foo { from { left: 0px } }").keyframesRule("--foo");
            rule.appendRule("10% {}");
        });
        css("'100%' should be a valid keyframe selector", () -> {
            KeyframesRule rule = StyleSheet.parse("@keyframes --foo { from { left: 0px } }").keyframesRule("--foo");
            rule.appendRule("100% {}");
        });
        css("'from' should be a valid keyframe selector", () -> {
            KeyframesRule rule = StyleSheet.parse("@keyframes --foo { from { left: 0px } }").keyframesRule("--foo");
            rule.appendRule("from {}");
        });
        css("'to' should be a valid keyframe selector", () -> {
            KeyframesRule rule = StyleSheet.parse("@keyframes --foo { from { left: 0px } }").keyframesRule("--foo");
            rule.appendRule("to {}");
        });
        css("'entry 10%' should be a valid keyframe selector", () -> {
            KeyframesRule rule = StyleSheet.parse("@keyframes --foo { from { left: 0px } }").keyframesRule("--foo");
            rule.appendRule("entry 10% {}");
        });
        css("'exit 60%' should be a valid keyframe selector", () -> {
            KeyframesRule rule = StyleSheet.parse("@keyframes --foo { from { left: 0px } }").keyframesRule("--foo");
            rule.appendRule("exit 60% {}");
        });
        css("'-10%' should not be a valid keyframe selector", () -> {
            KeyframesRule rule = StyleSheet.parse("@keyframes --foo { from { left: 0px } }").keyframesRule("--foo");
            try {
                rule.appendRule("-10% {}");
                throw new AssertionError("taken");
            } catch (IllegalArgumentException refused) {
                assertEquals(1, rule.rules().size());
            }
        });
        css("'120%' should not be a valid keyframe selector", () -> {
            KeyframesRule rule = StyleSheet.parse("@keyframes --foo { from { left: 0px } }").keyframesRule("--foo");
            try {
                rule.appendRule("120% {}");
                throw new AssertionError("taken");
            } catch (IllegalArgumentException refused) {
                assertEquals(1, rule.rules().size());
            }
        });
    }
}
