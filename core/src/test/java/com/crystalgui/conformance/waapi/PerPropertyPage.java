package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.Composite;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.Keyframe;
import com.crystalgui.style.animation.KeyframeEffect;
import com.crystalgui.style.property.Shorthand;
import com.crystalgui.style.property.Shorthands;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.visual.transform.Transform;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.style.transition.TransitionSpec;

import org.joml.Matrix4f;

/**
 * The web's six {@code *-per-property} pages, over {@link PerPropertyTable}: {@code property-types.js}, type by type.
 *
 * <pre>{@code
 * new PerPropertyPage("interpolation", 1);   // interpolation-per-property-001.html
 * new PerPropertyPage("addition", 2);        // addition-per-property-002.html
 * }</pre>
 */
final class PerPropertyPage extends WaapiPage {

    private String property;
    private String setup;

    PerPropertyPage(String mode, int list) {
        super("web-animations/animation-model/animation-types/" + mode + "-per-property-00" + list + ".html");
        Composite composite = mode.equals("addition") ? Composite.ADD
                : mode.equals("accumulation") ? Composite.ACCUMULATE : null;
        for (String[] row : list == 1 ? PerPropertyTable.PROPERTIES_1 : PerPropertyTable.PROPERTIES_2) {
            List<String> options = Arrays.asList(row).subList(3, row.length);
            if (PerPropertyTable.NOT_IN_CHROME.contains(row[0])) {
                leaveOut(row[0], "Chrome has no such property");
                continue;
            }
            if (composite == null) interpolation(row[0], row[1], row[2], options);
            else composition(row[0], row[1], row[2], options, composite);
        }
    }

    /** A case of {@code property}, on its setup. */
    private void sample(String name, String property, String setup, Body body) {
        if (PerPropertyTable.CHROME_FAILS.contains(name)) {
            leaveOut(name, "Chrome fails it too");
            return;
        }
        test(name, () -> {
            this.property = property;
            this.setup = setup;
            body.run();
        });
    }

    // ── interpolation ──

    private void interpolation(String p, String type, String s, List<String> options) {
        switch (type) {
            case "discrete" -> {
                for (String option : options) discrete(p, s, option.split("\\|"));
            }
            case "length" -> lengths(p, s);
            case "percentage" -> percentage(p, s);
            case "lengthPercentageOrCalc" -> {
                lengths(p, s);
                percentage(p, s);
                mixed(p, s, "combination units \"px\" and \"%\"", "10px", "20%", "calc(10% + 5px)");
                mixed(p, s, "combination units \"%\" and \"em\"", "10%", "2em", "calc(5% + 10px)");
                mixed(p, s, "combination units \"em\" and \"rem\"", "1em", "2rem", "15px");
                mixed(p, s, "combination units \"px\" and \"calc\"", "10px", "calc(1em + 20%)", "calc(10% + 10px)");
                interpolates(p + " supports animating as a calc", p, s, "calc(10px + 10%)", "calc(1em + 1rem + 20%)",
                        "calc(15% + 15px)");
            }
            case "lengthPair" -> lengthPair(p, s, "30px");
            case "integer" -> interpolates(p + " supports animating as an integer", p, s, "-2", "2", "0");
            case "positiveInteger" -> interpolates(p + " supports animating as a positive integer", p, s, "1", "3", "2");
            case "positiveNumber" -> number(p, s);
            case "opacity" -> interpolates(p + " supports animating as a [0, 1] number", p, s, "0.3", "0.8", "0.55");
            case "visibility" -> visibility(p, s);
            case "color" -> colours(p, s);
            case "colorPair" -> colourPairs(p, s);
            case "transformList" -> transforms(p, s);
            case "rotateList" -> rotations(p, s);
            case "translateList" -> {
                halfway(p + " with two unspecified values", p, s, "200px", "400px", "300px");
                halfway(p + " with one unspecified value", p, s, "200px -200px", "400px 400px", "300px 100px");
                halfway(p + " with all three values specified", p, s, "200px -200px 600px", "400px 400px -200px",
                        "300px 100px 200px");
                halfway(p + " with combination of percentages and lengths", p, s, "0% -101px 600px",
                        "400px 50% -200px", "calc(0% + 200px) calc(25% - 50.5px) 200px");
            }
            case "scaleList" -> {
                halfway(p + " with two unspecified values", p, s, "3", "5", "4");
                halfway(p + " with one unspecified value", p, s, "3 3", "5 5", "4");
                halfway(p, p, s, "3 3 3", "5 5 5", "4 4 4");
            }
            case "filterList" -> filters(p, s);
            case "textShadowList" -> shadows(p, s, "", "");
            case "boxShadowList" -> shadows(p, s, " 0px", " 5px");
            case "position" -> {
                lengthPair(p, s, "30px 30px");
                interpolates(p + " supports animating as a position of percent", p, s, "10% 10%", "50% 50%", "30% 30%");
            }
            case "rect" -> interpolates(p + " supports animating as a rect", p, s, "rect(10px, 10px, 10px, 10px)",
                    "rect(50px, 50px, 50px, 50px)", "rect(30px, 30px, 30px, 30px)");
            case "dasharray" -> {
                percentage(p, s);
                number(p, s);
                interpolates(p + " supports animating as a dasharray (mismatched length)", p, s, "8, 16, 4",
                        "4, 8, 12, 16", "6px, 12px, 8px, 12px, 10px, 6px, 10px, 16px, 4px, 8px, 14px, 10px");
                interpolates(p + " supports animating as a dasharray (mixed lengths and percentages)", p, s,
                        "2, 50%, 6, 10", "6, 30%, 2, 2", "4px, 40%, 4px, 6px");
            }
            case "fontVariationSettings" -> {
                sample(p + " supports animation as float", p, s, () -> variation("\"wght\" 1.1", "\"wght\" 1.5",
                        0, "\"wght\" 1.1", 250, "\"wght\" 1.2", 750, "\"wght\" 1.4"));
                sample(p + " supports animation as float with multiple tags", p, s, () -> variation(
                        "\"wdth\" 1, \"wght\" 1.1", "\"wght\" 1.5, \"wdth\" 5", 0, "\"wdth\" 1, \"wght\" 1.1",
                        250, "\"wdth\" 2, \"wght\" 1.2", 750, "\"wdth\" 4, \"wght\" 1.4"));
                sample(p + " supports animation as float with multiple duplicate tags", p, s, () -> variation(
                        "\"wdth\" 1, \"wght\" 1.1", "\"wght\" 10, \"wdth\" 5, \"wght\" 1.5",
                        250, "\"wdth\" 2, \"wght\" 1.2", 750, "\"wdth\" 4, \"wght\" 1.4"));
            }
            default -> leaveOut(p + " " + type, "no check is written for " + type);
        }
    }

    private void discrete(String p, String s, String[] option) {
        String from = option[0], to = option[1];
        String first = option.length > 2 ? option[2] : from, last = option.length > 3 ? option[3] : to;
        String name = p + " uses discrete animation when animating between \"" + from + "\" and \"" + to + "\" with ";
        String curve = "cubic-bezier(0.68,0,1,0.01)";
        sample(name + "linear easing", p, s, () -> {
            Animation anim = play(target(), filled(), from, to);
            at(anim, 0, first);
            at(anim, 499, first);
            at(anim, 500, last);
            at(anim, 1000, last);
        });
        sample(name + "effect easing", p, s, () -> {
            Animation anim = play(target(), filled().easing(curve), from, to);
            at(anim, 0, first);
            at(anim, 940, first);
            at(anim, 960, last);
        });
        sample(name + "keyframe easing", p, s, () -> {
            Animation anim = target().animate(
                    Keyframe.indexed().values(property, from, to).easings(TransitionSpec.parseTimingFunction(curve)).build(), filled());
            at(anim, 0, first);
            at(anim, 940, first);
            at(anim, 960, last);
        });
    }

    private void interpolates(String name, String p, String s, String from, String to, String middle) {
        sample(name, p, s, () -> at(play(target(), filled(), from, to), 500, middle));
    }

    /** As {@link #interpolates}, without a fill, as the page's shorter tests have it. */
    private void halfway(String name, String p, String s, String from, String to, String middle) {
        sample(name, p, s, () -> at(play(target(), EffectTiming.of(1000), from, to), 500, middle));
    }

    private void lengths(String p, String s) {
        interpolates(p + " supports animating as a length", p, s, "10px", "50px", "30px");
        interpolates(p + " supports animating as a length of rem", p, s, "1rem", "5rem", "30px");
    }

    private void percentage(String p, String s) {
        interpolates(p + " supports animating as a percentage", p, s, "10%", "50%", "30%");
    }

    private void number(String p, String s) {
        interpolates(p + " supports animating as a positive number", p, s, "1.1", "1.5", "1.3");
    }

    private void mixed(String p, String s, String units, String from, String to, String middle) {
        interpolates(p + " supports animating as " + units, p, s, from, to, middle);
    }

    private void lengthPair(String p, String s, String middle) {
        interpolates(p + " supports animating as a length pair", p, s, "10px 10px", "50px 50px", middle);
        interpolates(p + " supports animating as a length pair of rem", p, s, "1rem 1rem", "5rem 5rem", middle);
    }

    private void visibility(String p, String s) {
        String name = p + " uses visibility animation when animating from ";
        sample(name + "\"visible\" to \"hidden\"", p, s, () -> {
            Animation anim = play(target(), filled(), "visible", "hidden");
            at(anim, 0, "visible");
            at(anim, 999, "visible");
            at(anim, 1000, "hidden");
        });
        sample(name + "\"hidden\" to \"visible\"", p, s, () -> {
            Animation anim = play(target(), filled(), "hidden", "visible");
            at(anim, 0, "hidden");
            at(anim, 1, "visible");
            at(anim, 1000, "visible");
        });
        sample(name + "\"hidden\" to \"collapse\"", p, s, () -> {
            Animation anim = play(target(), filled(), "hidden", "collapse");
            at(anim, 0, "hidden");
            at(anim, 499, "hidden");
            at(anim, 500, "collapse");
            at(anim, 1000, "collapse");
        });
        sample(name + "\"visible\" to \"hidden\" with easeInOutBack easing", p, s, () -> {
            Animation anim = play(target(), filled().easing("cubic-bezier(0.68, -0.55, 0.26, 1.55)"), "visible", "hidden");
            for (int time : new int[] { 0, 1, 330, 340, 620 }) at(anim, time, "visible");
            at(anim, 630, "hidden");
            at(anim, 1000, "hidden");
        });
    }

    private static final String[][] COLOUR_FORMS = {
            { "rgb()", "rgb(255, 0, 0)", "rgb(0, 0, 255)", "rgb(128, 0, 128)", "rgb(255, 128, 128)" },
            { "#RGB", "#ff0000", "#0000ff", "rgb(128, 0, 128)", "rgb(255, 128, 128)" },
            { "hsl()", "hsl(0,   100%, 50%)", "hsl(240, 100%, 50%)", "rgb(128, 0, 128)", "rgb(255, 128, 128)" },
            { "#RGBa", "#ff000066", "#0000ffcc", "rgba(85, 0, 170, 0.6)", "rgb(230, 128, 128)" },
            { "rgba()", "rgba(255, 0, 0, 0.4)", "rgba(0, 0, 255, 0.8)", "rgba(85, 0, 170, 0.6)", "rgb(230, 128, 128)" },
            { "hsla()", "hsla(0,   100%, 50%, 0.4)", "hsla(240, 100%, 50%, 0.8)", "rgba(85, 0, 170, 0.6)",
                    "rgb(230, 128, 128)" } };

    private void colours(String p, String s) {
        for (String[] form : COLOUR_FORMS) {
            halfway(p + " supports animating as color of " + form[0], p, s, form[1], form[2], form[3]);
        }
    }

    /** From, to, halfway, then at the start and halfway once composed onto grey and black. */
    private static final String[][] PAIR_FORMS = {
            { "rgb()", "rgb(255, 0, 0) rgb(0, 0, 255)", "rgb(0, 0, 255) rgb(0, 255, 0)",
                    "rgb(128, 0, 128) rgb(0, 128, 128)", "rgb(255, 128, 128) rgb(0, 0, 255)" },
            { "#RGB", "#ff0000 #00ff00", "#0000ff #ff0000", "rgb(128, 0, 128) rgb(128, 128, 0)",
                    "rgb(255, 128, 128) rgb(0, 0, 255)" },
            { "hsl()", "hsl(0, 100%, 50%) hsl(0, 100%, 50%)", "hsl(240, 100%, 50%) hsl(360, 100%, 50%)",
                    "rgb(128, 0, 128) rgb(255, 0, 0)", "rgb(255, 128, 128) rgb(255, 0, 0)" },
            { "#RGBa", "#ff000066 #ff000066", "#0000ffcc #00ff00cc", "rgba(85, 0, 170, 0.6) rgba(85, 170, 0, 0.6)",
                    "rgb(230, 128, 128) rgb(102, 0, 0)" },
            { "rgba()", "rgba(255, 0, 0, 0.4) rgba(255, 0, 0, 0.4)", "rgba(0, 0, 255, 0.8) rgba(0, 255, 0, 0.8)",
                    "rgba(85, 0, 170, 0.6) rgba(85, 170, 0, 0.6)", "rgb(230, 128, 128) rgb(0, 102, 0)" },
            { "hsla()", "hsla(0, 100%, 50%, 0.4) hsla(0, 100%, 50%, 0.4)",
                    "hsla(240, 100%, 50%, 0.8) hsla(360, 100%, 50%, 0.8)",
                    "rgba(85, 0, 170, 0.6) rgba(255, 0, 0, 0.6)", "rgb(230, 128, 128) rgb(102, 0, 0)" } };

    private void colourPairs(String p, String s) {
        for (String[] form : PAIR_FORMS) {
            halfway(p + " supports animating as color pair of " + form[0], p, s, form[1], form[2], form[3]);
        }
    }

    private void filters(String p, String s) {
        String n = p + ": ";
        String all = "brightness(%1$s) contrast(%1$s) grayscale(%1$s) invert(%1$s) opacity(%1$s) saturate(%1$s) sepia(%1$s)";
        String mismatch = n + "interpolate different length of filter-function-list";
        halfway(n + "blur function", p, s, "blur(10px)", "blur(50px)", "blur(30px)");
        halfway(n + "hue-rotate function with same unit(deg)", p, s, "hue-rotate(0deg)", "hue-rotate(100deg)",
                "hue-rotate(50deg)");
        halfway(n + "hue-rotate function with different unit(deg -> rad)", p, s, "hue-rotate(10deg)",
                "hue-rotate(100rad)", "hue-rotate(2869.79deg)");
        halfway(n + "drop-shadow function", p, s, "drop-shadow(10px 10px 10px rgba(255, 0, 0, 0.4))",
                "drop-shadow(50px 50px 50px rgba(0, 0, 255, 0.8))", "drop-shadow(rgba(85, 0, 170, 0.6) 30px 30px 30px)");
        halfway(n + "percentage or numeric-specifiable functions (number value)", p, s, String.format(all, "0.1"),
                String.format(all, "0.5"), String.format(all, "0.3"));
        halfway(n + "percentage or numeric-specifiable functions (percentage value)", p, s, String.format(all, "10%"),
                String.format(all, "50%"), String.format(all, "0.3"));
        halfway(mismatch + " with function which lacuna value is 1", p, s, "grayscale(0)",
                "grayscale(1) brightness(0) contrast(0) opacity(0) saturate(0)",
                "grayscale(0.5) brightness(0.5) contrast(0.5) opacity(0.5) saturate(0.5)");
        halfway(mismatch + " with function which lacuna value is 0", p, s, "opacity(1)",
                "opacity(0) grayscale(1) invert(1) sepia(1) blur(10px)",
                "opacity(0.5) grayscale(0.5) invert(0.5) sepia(0.5) blur(5px)");
        halfway(mismatch + " with drop-shadow function", p, s, "blur(0px)",
                "blur(10px) drop-shadow(10px 10px 10px rgba(0, 0, 255, 0.8))",
                "blur(5px) drop-shadow(rgba(0, 0, 255, 0.4) 5px 5px 5px)");
        halfway(n + "interpolate from none", p, s, "none", "blur(10px)", "blur(5px)");
        sample(n + "url function (interpoalte as discrete)", p, s, () -> {
            String from = "blur(0px) url(\"#f1\")", to = "blur(10px) url(\"#f2\")";
            Animation anim = play(target(), EffectTiming.of(1000), from, to);
            at(anim, 499, from);
            at(anim, 500, to);
        });
    }

    /** {@code text-shadow}, or {@code box-shadow} with its spread. */
    private void shadows(String p, String s, String none, String spread) {
        String n = p + ": ";
        String zero = none.isEmpty() ? "" : " 0px";
        String grey = "rgb(100, 100, 100) 10px 10px 10px" + zero;
        String half = "rgba(100, 100, 100, 0.5) 5px 5px 5px" + zero;
        String black = "rgb(0, 0, 0) 0px 0px 0px" + zero;
        String pale = "rgb(200, 200, 200) 20px 20px 20px" + (none.isEmpty() ? "" : " 20px");
        String wide = "rgb(150, 150, 150) 15px 15px 15px" + (none.isEmpty() ? "" : " 10px");
        interpolates(n + "from none to other", p, s, "none", grey, half);
        interpolates(n + "from other to none", p, s, grey, "none", half);
        interpolates(n + "single shadow", p, s, black, grey, "rgb(50, 50, 50) 5px 5px 5px" + zero);
        interpolates(n + "shadow list", p, s, black + ", " + pale, grey + ", " + grey,
                "rgb(50, 50, 50) 5px 5px 5px" + zero + ", " + wide);
        // The two pages name these two the other way round from each other
        String longer = none.isEmpty() ? "shorter" : "longer", shorter = none.isEmpty() ? "longer" : "shorter";
        interpolates(n + "mismatched list length (from " + longer + " to " + shorter + ")", p, s,
                none.isEmpty() ? pale : grey + ", " + grey, none.isEmpty() ? grey + ", " + grey : pale, wide + ", " + half);
        interpolates(n + "mismatched list length (from " + shorter + " to " + longer + ")", p, s,
                none.isEmpty() ? grey + ", " + grey : pale, none.isEmpty() ? pale : grey + ", " + grey, wide + ", " + half);
        String all = none.isEmpty() ? "" : " 10px";
        sample(n + "with currentcolor", p, s, () -> {
            UIElement target = target();
            inline(target, "color", "rgb(0, 255, 0)");
            Animation anim = play(target, filled(), "currentcolor 0px 0px 0px" + zero, "currentcolor 10px 10px 10px" + all);
            at(anim, 500, "rgb(0, 255, 0) 5px 5px 5px" + spread);
        });
    }

    private void variation(String from, String to, Object... samples) {
        Animation anim = play(target(), filled(), from, to);
        for (int i = 0; i < samples.length; i += 2) at(anim, (Integer) samples[i], (String) samples[i + 1]);
    }

    private void transforms(String p, String s) {
        String n = p + ": ";
        matrices(n + "translate", p, s, "translate(200px, -200px)", "translate(400px, 400px)", 1, 0, 0, 1, 300, 100);
        matrices(n + "rotate", p, s, "rotate(45deg)", "rotate(135deg)", turn(90, 0, 0));
        matrices(n + "scale", p, s, "scale(3)", "scale(5)", 4, 0, 0, 4, 0, 0);
        matrices(n + "skew", p, s, "skew(30deg, 60deg)", "skew(60deg, 30deg)", 1, 1, 1, 1, 0, 0);
        matrices(n + "rotate and translate", p, s, "translateX(100px) rotate(45deg)",
                "translateX(200px) rotate(135deg)", turn(90, 150, 0));
        matrices(n + "translate and rotate", p, s, "rotate(45deg) translateX(100px)",
                "rotate(135deg) translateX(200px)", turn(90, 0, 150));
        matrices(n + "extend shorter list (from)", p, s, "rotate(0deg)", "rotate(1080deg) translateX(100px)",
                -1, 0, 0, -1, -50, 0);
        matrices(n + "extend shorter list (to)", p, s, "rotate(0deg) translateX(100px)", "rotate(1080deg)",
                -1, 0, 0, -1, -50, 0);
        matrices(n + "mismatch order of translate and rotate", p, s, "rotate(90deg) translateX(100px)",
                "translateX(200px) rotate(180deg)", turn(135, 100, 50));
        matrices(n + "matrix", p, s, "matrix(0, 1, -1, 0, 0, 100)", "matrix(-1, 0, 0, -1, 200, 0)", turn(135, 100, 50));
        matrices(n + "rotate3d", p, s, "rotate3d(1, 1, 0, 0deg)", "rotate3d(1, 1, 0, 90deg)", rotate3d(1, 1, 0, 45));
        matrices(n + "matrix3d", p, s, matrix3d(rotate3d(1, 1, 0, 45)), matrix3d(rotate3d(1, 1, 0, 135)),
                rotate3d(1, 1, 0, 90));
        matrices(n + "mismatched 3D transforms", p, s, "scale(0.3)",
                "matrix3d(0.5, 0, 0, 0, 0, 0.5, 0, 0, 0, 0, 1, 0, 0, 0, 1, 1)",
                0.4, 0, 0, 0, 0, 0.4, 0, 0, 0, 0, 1, 0, 0, 0, 0.5, 1);
        matrices(n + "rotateY", p, s, "rotateY(60deg)", "none", rotate3d(0, 1, 0, 30));
        steps(n + "non-invertible matrices", p, s, "matrix(-1, 0, 0, -1, 200, 0)", "matrix( 1, 1, 0,  0, 0, 100)",
                new double[] { -1, 0, 0, -1, 200, 0 }, new double[] { 1, 1, 0, 0, 0, 100 });
        steps(n + "non-invertible matrices in matched transform lists", p, s,
                "translate(50px) matrix(-1, 0, 0, -1, 200, 0) rotate(90deg)",
                "translate(100px) matrix( 1, 1, 0,  0, 0, 100) rotate(180deg)",
                new double[] { 0, -1, 1, 0, 250, 0 }, new double[] { -1, -1, 0, 0, 100, 100 });
        steps(n + "non-invertible matrices in mismatched transform lists", p, s,
                "translate(50px) matrix(-1, 0, 0, -1, 200, 0) scale(2)",
                "translate(100px) matrix( 1, 1, 0,  0, 0, 100) skew(45deg)",
                new double[] { -2, 0, 0, -2, 250, 0 }, new double[] { 1, 1, 1, 1, 100, 100 });
        matrices(n + "perspective", p, s, "perspective(0)", "perspective(10px)",
                1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1, -0.55, 0, 0, 0, 1);
    }

    private void matrices(String name, String p, String s, String from, String to, double... middle) {
        sample(name, p, s, () -> matrixAt(play(target(), EffectTiming.of(1000), from, to), 500, middle));
    }

    /** The page's non-invertible cases: they swap halfway. */
    private void steps(String name, String p, String s, String from, String to, double[] first, double[] last) {
        sample(name, p, s, () -> {
            Animation anim = play(target(), filled(), from, to);
            matrixAt(anim, 0, first);
            matrixAt(anim, 499, first);
            matrixAt(anim, 500, last);
            matrixAt(anim, 1000, last);
        });
    }

    private void rotations(String p, String s) {
        halfway(p + " without rotation axes", p, s, "45deg", "135deg", "90deg");
        halfway(p + " with rotation axes", p, s, "0 1 0 0deg", "0 1 0 90deg", "y 45deg");
        sample(p + " with rotation axes and range over 360 degrees", p, s,
                () -> at(play(target(), EffectTiming.of(1000), "0 1 0 0deg", "0 1 0 720deg"), 250, "y 180deg"));
        halfway(p + " with different rotation axes", p, s, "0 1 0 0deg", "0 1 1 90deg", "0 0.707107 0.707107 45deg");
    }

    // ── addition and accumulation ──

    private void composition(String p, String type, String s, List<String> options, Composite composite) {
        boolean add = composite == Composite.ADD;
        switch (type) {
            case "discrete" -> {
                for (String option : options) {
                    String[] pair = option.split("\\|");
                    String from = pair[0], to = pair[1];
                    String first = pair.length > 2 ? pair[2] : from, last = pair.length > 3 ? pair[3] : to;
                    sample(p + ": \"" + to + "\" onto \"" + from + "\"", p, s, () -> onto(from, to, last, composite));
                    sample(p + ": \"" + from + "\" onto \"" + to + "\"", p, s, () -> onto(to, from, first, composite));
                }
            }
            case "length" -> composedLengths(p, s, composite);
            case "percentage" -> composed(p + ": percentage", p, s, "60%", "70%", "100%", composite, 0, "130%");
            case "lengthPercentageOrCalc" -> {
                // The page runs the length and percentage checks with addition, whatever it was asked for
                composedLengths(p, s, Composite.ADD);
                composed(p + ": percentage", p, s, "60%", "70%", "100%", Composite.ADD, 0, "130%");
                composed(p + ": units \"%\" onto \"px\"", p, s, "10px", "10%", "50%", composite, 0, "calc(10% + 10px)");
                composed(p + ": units \"px\" onto \"%\"", p, s, "10%", "10px", "50px", composite, 0, "calc(10% + 10px)");
                composed(p + ": units \"rem\" onto \"%\"", p, s, "10%", "2rem", "5rem", composite, 0, "calc(10% + 20px)");
                composed(p + ": units \"%\" onto \"rem\"", p, s, "2rem", "10%", "50%", composite, 0, "calc(10% + 20px)");
                composed(p + ": units \"rem\" onto \"em\"", p, s, "2em", "2rem", "5rem", composite, 0, "40px");
                composed(p + ": units \"em\" onto \"rem\"", p, s, "2rem", "2em", "5em", composite, 0, "40px");
                composed(p + ": units \"calc\" onto \"px\"", p, s, "10px", "calc(2em + 20%)", "calc(5rem + 50%)",
                        composite, 0, "calc(20% + 30px)");
                composed(p + ": calc", p, s, "calc(10px + 10%)", "calc(20px + 20%)", "calc(2em + 3rem + 40%)",
                        composite, 0, "calc(30% + 30px)");
            }
            case "lengthPair" -> composedPair(p, s, composite, "20px");
            case "integer" -> composed(p + ": integer", p, s, "-1", "-2", "2", composite, 0, "-3");
            case "positiveInteger" -> composed(p + ": positive integer", p, s, "1", "2", "5", composite, 0, "3");
            case "positiveNumber" -> composed(p + ": positive number", p, s, "1.1", "1.1", "1.5", composite, 0, "2.2");
            case "opacity" -> {
                composed(p + ": [0, 1] number", p, s, "0.3", "0.3", "0.8", composite, 0, "0.6");
                composed(p + ": [0, 1] number (clamped)", p, s, "0.8", "0.3", "0.8", composite, 0, "1");
            }
            case "visibility" -> {
                composed(p + ": onto \"visible\"", p, s, "visible", "visible", "hidden", composite,
                        0, "visible", 1000, "hidden");
                composed(p + ": onto \"hidden\"", p, s, "hidden", "hidden", "visible", composite,
                        0, "hidden", 1000, "visible");
            }
            case "color" -> {
                for (String[] form : COLOUR_FORMS) {
                    String name = p + " supports animating as color of " + form[0];
                    if (form[0].equals("rgb()")) {
                        composed(name + " with overflowed  from and to values", p, s, "rgb(128, 128, 128)", form[1],
                                form[2], composite, 0, form[4], 500, "rgb(255, 128, 255)");
                    } else {
                        composed(name, p, s, "rgb(128, 128, 128)", form[1], form[2], composite, 0, form[4]);
                    }
                }
            }
            case "colorPair" -> {
                String grey = "rgb(128, 128, 128) rgb(0, 0, 0)";
                for (String[] form : PAIR_FORMS) {
                    String name = p + " supports animating as color pair of " + form[0];
                    String from = form[1], to = form[2];
                    // Two of the composed cases use other colours than the interpolated ones
                    if (form[0].equals("rgb()")) to = "rgb(0, 0, 255) rgb(255, 0, 0)";
                    if (form[0].equals("#RGB")) from = "#ff0000 #0000ff";
                    if (form[0].equals("rgba()")) from = "rgba(255, 0, 0, 0.4) rgba(0, 255, 0, 0.4)";
                    if (form[0].equals("rgba()")) to = "rgba(0, 0, 255, 0.8) rgba(255, 0, 0, 0.8)";
                    if (form[0].equals("rgb()")) {
                        composed(name + " with overflowed  from and to values", p, s, grey, from, to, composite,
                                0, form[4], 500, "rgb(255, 128, 255) rgb(128, 0, 128)");
                    } else {
                        composed(name, p, s, grey, from, to, composite, 0, form[4]);
                    }
                }
            }
            case "transformList" -> composedTransforms(p, s, composite);
            case "rotateList" -> composedRotations(p, s, composite);
            case "translateList" -> {
                if (add) {
                    composedFilled(p, p, s, "100px", "-200px", "500px", composite, "-100px", "600px");
                    underTransform(p + " with underlying transform", p, s, "translateY(100px)", "100px", "-200px",
                            "500px", composite, "-100px", "600px");
                    composedFilled(p + " with underlying percentage value", p, s, "50%", "-200px", "500px", composite,
                            "calc(50% - 200px)", "calc(50% + 500px)");
                } else {
                    composedFilled(p, p, s, "100px", "-200px", "500px", composite, "-100px", "600px");
                    underTransform(p + " with transform", p, s, "translateY(100px)", "100px", "-200px", "500px",
                            composite, "-100px", "600px");
                }
            }
            case "scaleList" -> {
                composedFilled(p + " with two unspecified values", p, s, "2", "-3", "5", composite,
                        add ? "-6" : "-2", add ? "10" : "6");
                composedFilled(p + " with one unspecified value", p, s, "2 2", "-3 -3", "5 5", composite,
                        add ? "-6" : "-2", add ? "10" : "6");
                composedFilled(p, p, s, "2 2 2", "-1 -2 -3", "4 5 6", composite,
                        add ? "-2 -4 -6" : "0 -1 -2", add ? "8 10 12" : "5 6 7");
            }
            case "filterList" -> {
                if (add) {
                    composed(p + ": blur on blur", p, s, "blur(10px)", "blur(20px)", "blur(50px)", composite,
                            0, "blur(10px) blur(20px)");
                    composed(p + ": different filter functions", p, s, "blur(10px)", "brightness(80%)",
                            "brightness(40%)", composite, 0, "blur(10px) brightness(0.8)");
                } else {
                    composed(p + ": same ordered filter functions", p, s, "blur(10px) brightness(0.3)",
                            "blur(20px) brightness(0.1)", "blur(20px) brightness(0.1)", composite,
                            0, "blur(30px) brightness(0)");
                    composed(p + ": mismatched ordered filter functions", p, s, "blur(10px) brightness(1.3)",
                            "brightness(1.2) blur(20px)", "brightness(1.2) blur(20px)", composite,
                            0, "brightness(1.2) blur(20px)");
                }
            }
            case "textShadowList", "boxShadowList" -> {
                boolean box = type.equals("boxShadowList");
                String black = "rgb(0, 0, 0) 0px 0px 0px" + (box ? " 0px" : "");
                String grey = "rgb(120, 120, 120) 10px 10px 10px" + (box ? add ? " 0px" : " 10px" : "");
                String doubled = "rgb(240, 240, 240) 20px 20px 20px" + (box ? " 20px" : "");
                composed(p + ": shadow", p, s, add ? black : grey, grey, grey, composite,
                        0, add ? black + ", " + grey : doubled);
            }
            case "position" -> {
                composedPair(p, s, composite, "20px 20px");
                composed(p + ": position of percentage", p, s, "60% 60%", "70% 70%", "100% 100%", composite,
                        0, "130% 130%");
            }
            case "rect" -> composed(p + ": rect", p, s, "rect(100px, 100px, 100px, 100px)",
                    "rect(10px, 10px, 10px, 10px)", "rect(10px, 10px, 10px, 10px)", composite,
                    0, "rect(110px, 110px, 110px, 110px)");
            case "dasharray" -> composed(p + ": dasharray", p, s, "6, 30%, 2px", "1, 2, 3, 4, 5", "6, 7, 8, 9, 10",
                    composite, 0, "1px, 2px, 3px, 4px, 5px");
            case "fontVariationSettings" -> composed(
                    p + " with composite type " + composite.name().toLowerCase(Locale.ROOT), p, s, "\"wght\" 1",
                    "\"wght\" 1.1", "\"wght\" 1.5", composite, 250, "\"wght\" 2.2", 750, "\"wght\" 2.4");
            default -> leaveOut(p + " " + type, "no check is written for " + type);
        }
    }

    /** Two animations of one value each, the second composed onto the first. */
    private void onto(String under, String over, String expected, Composite composite) {
        UIElement target = target();
        play(target, EffectTiming.of(1000), under, under);
        Animation anim = play(target, EffectTiming.of(1000), over, over);
        composite(anim, composite);
        at(anim, 0, expected);
    }

    private void composed(String name, String p, String s, String under, String from, String to, Composite composite,
                          Object... samples) {
        sample(name, p, s, () -> {
            UIElement target = target();
            inline(target, property, under);
            Animation anim = play(target, samples.length > 2 ? filled() : EffectTiming.of(1000), from, to);
            composite(anim, composite);
            for (int i = 0; i < samples.length; i += 2) at(anim, (Integer) samples[i], (String) samples[i + 1]);
        });
    }

    private void composedFilled(String name, String p, String s, String under, String from, String to,
                                Composite composite, String first, String last) {
        composed(name, p, s, under, from, to, composite, 0, first, 1000, last);
    }

    private void underTransform(String name, String p, String s, String transform, String under, String from, String to,
                                Composite composite, String first, String last) {
        composed(name, p, s.isEmpty() ? "transform: " + transform : s + ";transform: " + transform, under, from, to,
                composite, 0, first, 1000, last);
    }

    private void composedLengths(String p, String s, Composite composite) {
        composed(p + ": length", p, s, "10px", "10px", "50px", composite, 0, "20px");
        composed(p + ": length of rem", p, s, "1rem", "1rem", "5rem", composite, 0, "20px");
    }

    private void composedPair(String p, String s, Composite composite, String expected) {
        composed(p + ": length pair", p, s, "10px 10px", "10px 10px", "50px 50px", composite, 0, expected);
        composed(p + ": length pair of rem", p, s, "1rem 1rem", "1rem 1rem", "5rem 5rem", composite, 0, expected);
    }

    private void composedRotations(String p, String s, Composite composite) {
        composedFilled(p + " without rotation axes", p, s, "45deg", "-90deg", "90deg", composite, "-45deg", "135deg");
        String transform = composite == Composite.ADD ? "rotate(20deg)" : "translateX(100px)";
        String under = composite == Composite.ADD ? "y -45deg" : "1 0 0 -45deg";
        String from = composite == Composite.ADD ? "0 1 0 90deg" : "1 0 0 90deg";
        String to = composite == Composite.ADD ? "0 1 0 180deg" : "1 0 0 180deg";
        String axis = composite == Composite.ADD ? "y " : "x ";
        underTransform(p + " with underlying transform", p, s, transform, under, from, to, composite,
                axis + "45deg", axis + "135deg");
        sample(p + " with different rotation axes", p, s, () -> {
            boolean add = composite == Composite.ADD;
            Animation anim = play(target(), filled(), "0 1 0 0deg", add ? "1 1 1 270deg" : "1 0 1 180deg");
            composite(anim, composite);
            at(anim, 500, add ? "0.57735 0.57735 0.57735 135deg" : "0.707107 0 0.707107 90deg");
        });
    }

    private void composedTransforms(String p, String s, Composite composite) {
        String n = p + ": ";
        boolean add = composite == Composite.ADD;
        ontoMatrices(n + "translate", p, s, "translateX(100px)", "translateX(-200px)", "translateX(500px)", composite,
                new double[] { 1, 0, 0, 1, -100, 0 }, new double[] { 1, 0, 0, 1, 600, 0 });
        ontoMatrices(n + "rotate", p, s, "rotate(45deg)", "rotate(-90deg)", "rotate(90deg)", composite,
                turn(-45, 0, 0), turn(135, 0, 0));
        ontoMatrices(n + "scale", p, s, "scale(2)", "scale(-3)", "scale(5)", composite,
                new double[] { add ? -6 : -2, 0, 0, add ? -6 : -2, 0, 0 },
                new double[] { add ? 10 : 6, 0, 0, add ? 10 : 6, 0, 0 });
        double t10 = tan(10), t20 = tan(20), t30 = tan(30);
        ontoMatrices(n + "skew", p, s, "skew(10deg, 10deg)", "skew(-30deg, 20deg)", "skew(20deg, -30deg)", composite,
                add ? new double[] { 1 + t10 * t20, t10 + t20, -t30 + t10, 1 - t10 * t30, 0, 0 }
                        : new double[] { 1, t30, -t20, 1, 0, 0 },
                add ? new double[] { 1 - t10 * t30, t10 - t30, t20 + t10, 1 + t10 * t20, 0, 0 }
                        : new double[] { 1, -t20, t30, 1, 0, 0 });
        ontoMatrices(n + "rotate on translate", p, s, "translateX(100px)", "rotate(90deg)", "rotate(180deg)", composite,
                new double[] { 0, 1, -1, 0, 100, 0 }, new double[] { -1, 0, 0, -1, 100, 0 });
        ontoMatrices(n + "translate on rotate", p, s, "rotate(90deg)", "translateX(100px)", "translateX(200px)",
                composite, new double[] { 0, 1, -1, 0, add ? 0 : 100, add ? 100 : 0 },
                new double[] { 0, 1, -1, 0, add ? 0 : 200, add ? 200 : 0 });
        double c45 = Math.cos(Math.PI / 4) * 100;
        if (add) {
            ontoMatrices(n + "rotate on rotate and translate", p, s, "rotate(45deg) translateX(100px)",
                    "rotate(-90deg)", "rotate(90deg)", composite, turn(-45, c45, c45), turn(135, c45, c45));
        } else {
            ontoMatrices(n + "rotate and translate on rotate", p, s, "rotate(45deg)", "rotate(45deg) translateX(0px)",
                    "rotate(45deg) translateX(100px)", composite, turn(90, 0, 0), turn(90, 0, 100));
            ontoMatrices(n + "rotate on rotate and translate", p, s, "rotate(45deg) translateX(100px)", "rotate(45deg)",
                    "rotate(45deg)", composite, turn(90, 0, 100), turn(90, 0, 100));
        }
        ontoMatrices(n + "matrix", p, s, "matrix(0, 1, -1, 0, 0, 0)", "matrix(1, 0, 0, 1, 100, 0)",
                "matrix(1, 0, 0, 1, 200, 0)", composite, new double[] { 0, 1, -1, 0, add ? 0 : 100, add ? 100 : 0 },
                new double[] { 0, 1, -1, 0, add ? 0 : 200, add ? 200 : 0 });
        ontoMatrices(n + "rotate3d", p, s, "rotate3d(1, 1, 0, 45deg)", "rotate3d(1, 1, 0, -90deg)",
                "rotate3d(1, 1, 0, 90deg)", composite, rotate3d(1, 1, 0, -45), rotate3d(1, 1, 0, 135));
        ontoMatrices(n + "matrix3d", p, s, matrix3d(rotate3d(1, 1, 0, 45)), matrix3d(rotate3d(1, 1, 0, -90)),
                matrix3d(rotate3d(1, 1, 0, 90)), composite, rotate3d(1, 1, 0, -45), rotate3d(1, 1, 0, 135));
        if (add) {
            ontoMatrices(n + "non-invertible matrices", p, s, "translateX(50px)", "matrix(-1, 0, 0, -1, 200, 0)",
                    "matrix( 1, 1, 0,  0, 0, 100)", composite, new double[] { -1, 0, 0, -1, 250, 0 },
                    new double[] { 1, 1, 0, 0, 50, 100 });
            ontoMatrices(n + "non-invertible matrices in matched transform lists", p, s, "translateX(50px)",
                    "matrix(-1, 0, 0, -1, 200, 0) rotate(90deg)", "matrix( 1, 1, 0,  0, 0, 100) rotate(180deg)",
                    composite, new double[] { 0, -1, 1, 0, 250, 0 }, new double[] { -1, -1, 0, 0, 50, 100 });
            ontoMatrices(n + "non-invertible matrices in mismatched transform lists", p, s, "translateX(50px)",
                    "matrix(-1, 0, 0, -1, 200, 0) scale(2)", "matrix( 1, 1, 0,  0, 0, 100) skew(45deg)", composite,
                    new double[] { -2, 0, 0, -2, 250, 0 }, new double[] { 1, 1, 1, 1, 50, 100 });
            return;
        }
        sample(n + "none", p, s, () -> {
            double[] m = { 1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1, 0, 0, 0, 1, 1 };
            UIElement target = target();
            inline(target, property, matrix3d(m));
            Animation anim = play(target, filled(), "none", "none");
            composite(anim, composite);
            matrixAt(anim, 0, m);
            matrixAt(anim, 1000, m);
        });
        pileUp(n + "non-invertible matrices (non-invertible onto invertible)", p, s, "matrix(-1, 0, 0, -1, 200, 0)",
                "matrix( 1, 1, 0,  0, 0, 100)", 1, 1, 0, 0, 0, 100);
        pileUp(n + "non-invertible matrices (invertible onto non-invertible)", p, s, "matrix( 1, 1, 0,  0, 0, 100)",
                "matrix(-1, 0, 0, -1, 200, 0)", -1, 0, 0, -1, 200, 0);
        String a = "translate(50px) matrix(-1, 0, 0, -1, 200, 0) ", b = "translate(100px) matrix( 1, 1, 0,  0, 0, 100) ";
        pileUp(n + "non-invertible matrices in matched transform lists (non-invertible onto invertible)", p, s,
                a + "rotate(90deg)", b + "rotate(180deg)", -1, -1, 0, 0, 100, 100);
        pileUp(n + "non-invertible matrices in matched transform lists (invertible onto non-invertible)", p, s,
                b + "rotate(180deg)", a + "rotate(90deg)", 0, -1, 1, 0, 250, 0);
        pileUp(n + "non-invertible matrices in mismatched transform lists (non-invertible onto invertible)", p, s,
                a + "scale(2)", b + "skew(45deg)", 1, 1, 1, 1, 100, 100);
        pileUp(n + "non-invertible matrices in mismatched transform lists (invertible onto non-invertible)", p, s,
                b + "skew(45deg)", a + "scale(2)", -2, 0, 0, -2, 250, 0);
    }

    /** {@code over} accumulated onto an animation of {@code under}. */
    private void pileUp(String name, String p, String s, String under, String over, double... expected) {
        sample(name, p, s, () -> {
            UIElement target = target();
            play(target, EffectTiming.of(1000), under, under);
            Animation anim = play(target, EffectTiming.of(1000), over, over);
            composite(anim, Composite.ACCUMULATE);
            matrixAt(anim, 0, expected);
        });
    }

    private void ontoMatrices(String name, String p, String s, String under, String from, String to, Composite composite,
                              double[] first, double[] last) {
        sample(name, p, s, () -> {
            UIElement target = target();
            inline(target, property, under);
            Animation anim = play(target, filled(), from, to);
            composite(anim, composite);
            matrixAt(anim, 0, first);
            matrixAt(anim, 1000, last);
        });
    }

    // ── helpers ──

    private static EffectTiming filled() {
        return EffectTiming.of(1000).fill(EffectTiming.Fill.BOTH);
    }

    private static void composite(Animation anim, Composite composite) {
        ((KeyframeEffect) anim.effect()).composite(composite);
    }

    private Animation play(UIElement target, EffectTiming timing, String from, String to) {
        return target.animate(Keyframe.indexed().values(property, from, to).build(), timing);
    }

    /** A div with the page's font size, and what the property's setup gives it. */
    private UIElement target() {
        document.styles().addStylesheet(StyleSheet.parse(":root { font-size: 10px }"));
        return styled();
    }

    private UIElement styled() {
        UIElement element = createDiv();
        inline(element, "font-size", "10px");
        for (String each : setup.split(";")) {
            int colon = each.indexOf(':');
            if (colon > 0) inline(element, each.substring(0, colon).trim(), each.substring(colon + 1).trim());
        }
        return element;
    }

    /** That the target computes the property as an element given {@code expected} does, at {@code time}. */
    private void at(Animation anim, double time, String expected) {
        anim.currentTime(time);
        UIElement target = (UIElement) ((KeyframeEffect) anim.effect()).target();
        UIElement reference = styled();
        inline(reference, property, expected);
        frame(0);
        same(shown(reference), shown(target), time);
    }

    private String shown(UIElement element) {
        Shorthand shorthand = Shorthands.byName(property);
        StringBuilder out = new StringBuilder();
        if (shorthand == null) out.append(value(element, StylePropertyRegistry.byName(property)));
        else shorthand.longhands().forEach(each -> out.append(value(element, each)).append(';'));
        String shown = asWritten(out.toString().toLowerCase(Locale.ROOT));
        // A browser's computed values name the colour, and a line height in pixels: the font size here is 10
        if (shown.contains("currentcolor") && !property.equals("color")) {
            int argb = element.computedStyle().get(StylePropertyRegistry.COLOR);
            shown = shown.replace("currentcolor", String.format("#%06x", argb & 0xFFFFFF));
        }
        if (property.equals("line-height")) {
            float height = element.computedStyle().get(StylePropertyRegistry.LINE_HEIGHT);
            if (height > 0f) shown = String.valueOf(-height * 10f);
        }
        return shown;
    }

    private static String value(UIElement element, StyleProperty<?> property) {
        return String.valueOf((Object) element.computedStyle().get(property));
    }

    private static final Pattern INSET_RECT = Pattern.compile(
            "inset\\(([\\d.]+px) calc\\(100% - ([\\d.]+px)\\) calc\\(100% - ([\\d.]+px)\\) ([\\d.]+px|auto)\\)");

    /** One spelling for values CSS holds equal: an axis turn, a length with no percentage, a {@code rect()}. */
    private static String asWritten(String value) {
        value = value.replace("3d(1.0, 0.0, 0.0, ", "x(").replace("3d(0.0, 1.0, 0.0, ", "y(");
        value = value.replaceAll("calc\\(0(\\.0)?% \\+ ([\\d.]+px)\\)", "$2");
        // An `auto` left edge is written as 0% once a rect has been through a blend
        value = value.replace("-cg-clip-rect(", "rect(").replace(" 0.0%)", " auto)");
        return INSET_RECT.matcher(value).replaceAll("rect($1 $2 $3 $4)");
    }

    private static final Pattern NUMBER = Pattern.compile("-?\\d+(\\.\\d+)?(e-?\\d+)?");

    /** Equal text, its numbers to within a hundredth. */
    private static void same(String expected, String actual, double time) {
        List<Double> a = new ArrayList<>(), b = new ArrayList<>();
        if (strip(expected, a).equals(strip(actual, b)) && a.size() == b.size()) {
            // A colour's channel may differ by the half unit a browser rounds away
            double within = expected.contains("color[") ? 0.501 : 0.011;
            boolean close = true;
            for (int i = 0; i < a.size(); i++) close &= Math.abs(a.get(i) - b.get(i)) <= within;
            if (close) return;
        }
        // We cross-fade a mask's image as we do a background's, where Chrome flips it halfway
        if (actual.startsWith("crossfade") && !expected.startsWith("crossfade")) throw new AssertionError("taken");
        assertEquals("at " + time + "ms", expected, actual);
    }

    private static String strip(String text, List<Double> numbers) {
        Matcher found = NUMBER.matcher(text);
        StringBuilder out = new StringBuilder();
        while (found.find()) {
            numbers.add(Double.parseDouble(found.group()));
            found.appendReplacement(out, "#");
        }
        found.appendTail(out);
        return out.toString();
    }

    /** Six entries compare the plane's part of the matrix, sixteen the whole of it. */
    private void matrixAt(Animation anim, double time, double[] expected) {
        anim.currentTime(time);
        frame(0);
        UIElement target = (UIElement) ((KeyframeEffect) anim.effect()).target();
        Transform transform = target.computedStyle().get(StylePropertyRegistry.TRANSFORM);
        float[] m = transform.applyTo(new Matrix4f(), 0f, 0f, target.box().width(), target.box().height(), 0f, 0f)
                .get(new float[16]);
        float[] actual = expected.length == 16 ? m : new float[] { m[0], m[1], m[4], m[5], m[12], m[13] };
        float[] wanted = new float[expected.length];
        for (int i = 0; i < wanted.length; i++) wanted[i] = (float) expected[i];
        assertArrayEquals("at " + time + "ms: " + Arrays.toString(actual), wanted, actual, 0.01f);
    }

    private static double tan(double degrees) {
        return Math.tan(Math.toRadians(degrees));
    }

    /** {@code matrix()} of a turn of {@code degrees}, moved to {@code x, y}; {@code (0, d)} turns the move too. */
    private static double[] turn(double degrees, double x, double y) {
        double cos = Math.cos(Math.toRadians(degrees)), sin = Math.sin(Math.toRadians(degrees));
        boolean turned = x == 0 && y != 0;
        return new double[] { cos, sin, -sin, cos, turned ? y * cos : x, turned ? y * sin : y };
    }

    private static double[] rotate3d(double x, double y, double z, double degrees) {
        double length = Math.sqrt(x * x + y * y + z * z);
        float[] m = new Matrix4f().rotate((float) Math.toRadians(degrees), (float) (x / length), (float) (y / length),
                (float) (z / length)).get(new float[16]);
        double[] out = new double[16];
        for (int i = 0; i < 16; i++) out[i] = m[i];
        return out;
    }

    private static String matrix3d(double[] m) {
        StringBuilder out = new StringBuilder("matrix3d(");
        for (int i = 0; i < m.length; i++) out.append(i == 0 ? "" : ", ").append(String.format(Locale.ROOT, "%.7f", m[i]));
        return out.append(')').toString();
    }
}
