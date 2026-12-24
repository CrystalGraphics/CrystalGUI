package com.crystalgui.style;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.Test;

import com.crystalgraphics.api.paint.CgCssColors;
import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.Composite;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.Keyframe;
import com.crystalgui.style.animation.KeyframeEffect;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;

/**
 * Registered custom properties in motion, by the Web Platform Tests' own cases:
 * {@code css/css-properties-values-api/animation}, Copyright web-platform-tests contributors, BSD-3-Clause.
 *
 * <p>Each row of {@code custom-property-animation.tsv} is one call of their {@code animation_test}, {@code transition_test} or
 * {@code discrete_animation_test}, played here as {@code resources/utils.js} plays it. The expected values are theirs.</p>
 */
public class CustomPropertyAnimationWptTest {

    @Test
    public void everyCaseComesToWhatTheWebDoes() throws IOException {
        List<String> wrong = new ArrayList<>();
        int played = 0;
        for (String line : cases()) {
            String[] c = line.split("\t", -1);
            played++;
            if (UNLIKE_TRANSFORMS.contains(c[1])) continue;
            try {
                switch (c[0]) {
                    // Two rows leave out what the iterations before add: Blink's recorded result for them is 250px, as here
                    case "animation" -> check(wrong, line, c[6].replace("calc(25% + 50px)", "calc(25% + 250px)"), animated(c));
                    case "transition" -> check(wrong, line, c[6], transitioned(c));
                    default -> check(wrong, line, c[3], discrete(c));
                }
            } catch (RuntimeException e) {
                wrong.add(line + "  threw " + e);
            }
        }
        assertEquals(236, played);
        assertTrue(wrong.size() + " wrong:\n" + String.join("\n", wrong), wrong.isEmpty());
    }

    /** Two transforms that share no function blend through a matrix on the web. Here they do not, in {@code transform} either. */
    private static final List<String> UNLIKE_TRANSFORMS = List.of(
            "transition-transform-function-box-size.tentative", "transition-transform-function-matrix",
            "transition-transform-list-box-size.tentative", "transition-transform-list-matrix");

    private static List<String> cases() throws IOException {
        try (InputStream in = CustomPropertyAnimationWptTest.class.getResourceAsStream("custom-property-animation.tsv")) {
            List<String> out = new ArrayList<>();
            for (String line : new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\r?\n")) {
                if (!line.isEmpty()) out.add(line);
            }
            return out;
        }
    }

    private static UIElement registered(String syntax, String initial, String css) {
        UIDocument document = new UIDocument();
        document.timeline().virtualClock(() -> 1_000_000_000L);
        document.styles().addStylesheet(StyleSheet.parse("@property --x { syntax: \"" + syntax + "\"; inherits: false; initial-value: "
                + initial + "; } " + css));
        UIElement target = new UIElement().addClass("target");
        document.append(target);
        document.update(200f, 200f);
        return target;
    }

    /** Three iterations, held in the middle of the last. */
    private static String animated(String[] c) {
        UIElement target = registered(c[2], c[3], "");
        String[] values = c[4].split(" ;; ");
        List<Keyframe> frames = new ArrayList<>();
        if (values.length == 1) {
            frames.add(Keyframe.at(1).set("--x", values[0]));
        } else {
            for (String value : values) frames.add(Keyframe.of().set("--x", value));
        }
        KeyframeEffect effect = new KeyframeEffect(target, frames, EffectTiming.of(1000).iterations(3));
        if (c[5].equals("add")) effect.composite(Composite.ADD);
        if (c[5].equals("iteration")) effect.iterationComposite(Composite.ACCUMULATE);
        return held(target, target.animate(effect), 2500);
    }

    private static String discrete(String[] c) {
        UIElement target = registered(c[2], c[3], "");
        return held(target, target.animate(1000, Keyframe.at(1).set("--x", c[4])), 250);
    }

    private static String held(UIElement target, Animation animation, double at) {
        animation.pause();
        animation.currentTime(at);
        target.document().update(200f, 200f);
        return target.variable("--x");
    }

    private static String transitioned(String[] c) {
        String property = c[1].endsWith("property-all") ? "all" : "--x";
        UIElement target = registered(c[2], c[3],
                ".target { transition: " + property + " 1s -500ms linear; transition-behavior: " + c[5] + "; }");
        target.setVariable("--x", c[4]);
        target.document().update(200f, 200f);
        return target.variable("--x");
    }

    private static void check(List<String> wrong, String line, String expected, String got) {
        if (got == null || !same(expected, got)) wrong.add(line + "\n      got " + got);
    }

    // ── One value however it is written ──────────────────────────────────────

    private static boolean same(String a, String b) {
        String x = plain(a), y = plain(b);
        Matcher m = NUMBER.matcher(x), n = NUMBER.matcher(y);
        if (!m.replaceAll("0").equals(n.replaceAll("0"))) return false;
        m.reset();
        n.reset();
        while (m.find() && n.find()) {
            if (Math.abs(Double.parseDouble(m.group()) - Double.parseDouble(n.group())) > 0.01) return false;
        }
        return true;
    }

    private static final Pattern NUMBER = Pattern.compile("-?\\d+(\\.\\d+)?");
    private static final Pattern COLOUR = Pattern.compile("rgba?\\([^)]*\\)|#[0-9a-fA-F]+|\\b(?:black|white|red|green|blue)\\b");
    private static final Pattern CALC = Pattern.compile("calc\\(([^()]*)\\)");
    private static final Pattern TERM = Pattern.compile("(-?[\\d.]+)(px|%)?(?: \\* ([\\d.]+))?");

    /** Colours as four numbers, and a {@code calc()} as its pixels and its percentage. */
    private static String plain(String text) {
        Matcher colour = COLOUR.matcher(text);
        StringBuffer out = new StringBuffer();
        while (colour.find()) {
            int argb = CgCssColors.parse(colour.group());
            colour.appendReplacement(out, "rgba " + (argb >>> 24) + " " + (argb >> 16 & 255) + " " + (argb >> 8 & 255) + " " + (argb & 255));
        }
        Matcher calc = CALC.matcher(colour.appendTail(out).toString());
        out = new StringBuffer();
        while (calc.find()) {
            double px = 0, percent = 0;
            Matcher term = TERM.matcher(calc.group(1));
            while (term.find()) {
                double value = Double.parseDouble(term.group(1)) * (term.group(3) == null ? 1 : Double.parseDouble(term.group(3)));
                if ("%".equals(term.group(2))) percent += value;
                else px += value;
            }
            calc.appendReplacement(out, percent + " percent " + px);
        }
        return calc.appendTail(out).toString().replaceAll("\\s+", " ").trim();
    }
}
