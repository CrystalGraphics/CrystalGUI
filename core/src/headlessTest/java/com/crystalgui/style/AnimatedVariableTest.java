package com.crystalgui.style;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import java.util.List;

import org.junit.Test;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.Keyframe;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.style.variable.TypedValue;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;

/** Registered custom properties in motion, and what uses them. The web's own cases are {@link CustomPropertyAnimationWptTest}. */
public class AnimatedVariableTest {

    private static final long START = 1_000_000_000L;
    private long now = START;
    private UIDocument document;
    private UIElement card;

    private void show(String css) {
        document = new UIDocument();
        document.timeline().virtualClock(() -> now);
        document.styles().addStylesheet(StyleSheet.parse(css));
        card = new UIElement().addClass("card");
        document.append(card);
        document.update(400f, 400f);
    }

    private static String registers(String name, String syntax, boolean inherits, String initial) {
        return "@property " + name + " { syntax: \"" + syntax + "\"; inherits: " + inherits + "; initial-value: " + initial + "; } ";
    }

    private String at(double seconds, String name) {
        now = START + (long) (seconds * 1e9);
        document.update(400f, 400f);
        return card.variable(name);
    }

    @Test
    public void valuesMixByTheirSyntax() {
        assertEquals("2.5", TypedValue.mix("<number>", "0", "10", 0.25f));
        assertEquals("45deg", TypedValue.mix("<angle>", "0deg", "0.25turn", 0.5f));
        assertEquals("#808080", TypedValue.mix("<color>", "#000000", "white", 0.5f));
        assertEquals("20px", TypedValue.mix("<length>", "0", "40px", 0.5f));
        assertEquals("calc(5px + 1em)", TypedValue.mix("<length>", "10px", "2em", 0.5f));
        assertEquals("5px 15px", TypedValue.mix("<length>+", "0px 10px", "10px 20px", 0.5f));
        assertEquals("rotate(45deg)", TypedValue.mix("<transform-function>", "rotate(0deg)", "rotate(90deg)", 0.5f));
        assertNull(TypedValue.mix("*", "0", "10", 0.5f));
        assertNull(TypedValue.mix("<length>+", "0px", "10px 20px", 0.5f));
        assertNull(TypedValue.mix("<custom-ident>", "a", "b", 0.5f));
        assertEquals("3", TypedValue.settle("<integer>", "2.5"));
    }

    @Test
    public void aKeyframeMovesOneAndWhatUsesItFollows() {
        show(registers("--wide", "<length>", false, "0px")
                + "@keyframes grow { from { --wide: 100px; } to { --wide: 200px; } }"
                + ".card { width: var(--wide); height: 5px; align-self: flex-start; animation: grow 2s linear; }");
        assertEquals("100px", at(0, "--wide"));
        assertEquals("150px", at(1, "--wide"));
        assertEquals("the box has this frame's value", 150f, card.box().width(), 0.5f);
        assertEquals("over: the initial value again", "0px", at(3, "--wide"));
        assertEquals(0f, card.box().width(), 0.5f);
    }

    @Test
    public void aClassTransitionsOneByName() {
        show(registers("--hours", "<integer>", false, "0")
                + ".card { transition: --hours 1s linear; } .card.on { --hours: 211; }");
        assertEquals("0", at(0, "--hours"));
        card.addClass("on");
        assertEquals("shown where it starts", "0", at(1, "--hours"));
        assertEquals("a whole number", "106", at(1.5, "--hours"));
        assertEquals("211", at(2.1, "--hours"));
        card.removeClass("on");
        at(3, "--hours");
        assertEquals("106", at(3.5, "--hours"));
        assertEquals("0", at(4.1, "--hours"));
    }

    @Test
    public void allCoversOneAndJavaSetsItToo() {
        show(registers("--turn", "<angle>", false, "0deg") + ".card { transition: all 1s linear; }");
        card.setVariable("--turn", "1turn");
        at(1, "--turn");
        assertEquals("180deg", at(1.5, "--turn"));
        assertEquals("1turn", at(2.5, "--turn"));
    }

    @Test
    public void oneWithNoTypeOrNoTransitionChangesAtOnce() {
        show(registers("--a", "<number>", false, "0") + "@property --b { syntax: \"*\"; inherits: false; }"
                + ".card { --b: 0; transition: --b 1s linear; } .card.on { --a: 10; --b: 10; }");
        card.addClass("on");
        assertEquals("10", at(0.1, "--a"));
        assertEquals("10", at(0.1, "--b"));
    }

    @Test
    public void anInheritedOneMovesWhatIsInside() {
        show(registers("--w", "<length>", true, "0px") + "@keyframes grow { from { --w: 0px; } to { --w: 100px; } }"
                + ".card { animation: grow 1s linear both; } .inner { width: var(--w); height: 5px; align-self: flex-start; }");
        UIElement inner = new UIElement().addClass("inner");
        card.append(inner);
        at(0.5, "--w");
        assertEquals(50f, inner.box().width(), 0.5f);
    }

    @Test
    public void anUnregisteredOneFlipsHalfway() {
        show("@keyframes flip { from { --x: a; } to { --x: b; } } .card { animation: flip 1s linear both; }");
        assertEquals("a", at(0.4, "--x"));
        assertEquals("b", at(0.6, "--x"));
    }

    @Test
    public void editingItsKeyframesKeepsIt() {
        show("");
        StyleSheet sheet = StyleSheet.parse(registers("--myNumber", "<number>", false, "0")
                + "@keyframes run { from { --myNumber: 0; } to { --myNumber: 10; } } .card { animation: run 1s linear both; }");
        document.styles().addStylesheet(sheet);
        at(0, "--myNumber");
        sheet.keyframesRule("run").findRule("to").setProperty("--myNumber", "20");
        assertEquals("10", at(0.5, "--myNumber"));
    }

    @Test
    public void compositionAddsToTheElementsOwn() {
        show(registers("--n", "<number>", false, "0") + "@keyframes more { from { --n: 0; } to { --n: 10; } }"
                + ".card { --n: 100; animation: more 1s linear both; animation-composition: add; }");
        assertEquals("105", at(0.5, "--n"));
    }

    @Test
    public void javaAnimatesOneByName() {
        show(registers("--n", "<number>", false, "0") + ".card { }");
        Animation run = card.animate(List.of(Keyframe.at(0).set("--n", "0"), Keyframe.at(1).set("--n", "4")),
                EffectTiming.of(1000).fill(EffectTiming.Fill.FORWARDS));
        at(0, "--n");
        assertEquals("2", at(0.5, "--n"));
        assertEquals("4", at(2, "--n"));
        run.cancel();
        assertEquals("0", at(2.1, "--n"));
    }

    @Test
    public void aStartingStyleGivesItSomewhereToStart() {
        show(registers("--n", "<number>", false, "0")
                + ".card { --n: 10; transition: --n 1s linear; } @starting-style { .card { --n: 0; } }");
        assertEquals("0", at(0, "--n"));
        assertEquals("5", at(0.5, "--n"));
    }

    /** Web Platform Tests' {@code registered-neutral-keyframe}: a start no keyframe sets is the element's own. */
    @Test
    public void aMissingStartIsItsOwnValue() {
        show("@property --x { syntax: \"*\"; inherits: false; } @keyframes test { to { --x: to; } }"
                + " .card { --x: underlying; animation: test 10s linear; }");
        assertEquals("underlying", at(2.5, "--x"));
        assertEquals("to", at(7.5, "--x"));
    }

    /** Web Platform Tests' {@code registered-var-to-registered-animating}: one animates to where another is now. */
    @Test
    public void oneCanFollowAnotherThatMoves() {
        show(registers("--test", "<number>", false, "0") + registers("--static", "<number>", false, "0")
                + registers("--moving", "<number>", false, "0") + ".card { --static: 100; }");
        Animation test = card.animate(100, Keyframe.at(0).set("--test", "var(--static)"), Keyframe.at(1).set("--test", "var(--moving)"));
        Animation moving = card.animate(100, Keyframe.at(0).set("--moving", "200"), Keyframe.at(1).set("--moving", "300"));
        test.pause();
        moving.pause();
        moving.currentTime(25);
        test.currentTime(25);
        assertEquals("131.25", at(0, "--test"));
        test.currentTime(75);
        assertEquals("193.75", at(0, "--test"));
        moving.currentTime(75);
        assertEquals("231.25", at(0, "--test"));
    }

    @Test
    public void turnedRoundItRunsBackFromWhereItIs() {
        show(registers("--n", "<number>", false, "0") + ".card { transition: --n 1s linear; } .card.on { --n: 10; }");
        card.addClass("on");
        at(0, "--n");
        at(0.4, "--n");
        card.removeClass("on");
        assertEquals("4", at(0.4, "--n"));
        assertEquals("2", at(0.6, "--n"));
        assertEquals("0", at(0.9, "--n"));
    }

    @Test
    public void aValueOfAnotherKindIsRefused() {
        show(registers("--n", "<number>", false, "7") + ".card { --n: red; }");
        assertEquals("7", at(0, "--n"));
    }

    @Test
    public void refusedAnInheritedOneIsItsContainers() {
        show(registers("--n", "<number>", true, "7") + ".card { --n: 3; } .inner { --n: red; }");
        UIElement inner = new UIElement().addClass("inner");
        card.append(inner);
        at(0, "--n");
        assertEquals("3", inner.variable("--n"));
    }
}
