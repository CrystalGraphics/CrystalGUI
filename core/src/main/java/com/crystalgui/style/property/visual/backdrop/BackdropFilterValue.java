package com.crystalgui.style.property.visual.backdrop;

import com.crystalgui.style.property.visual.filter.FilterList;
import com.crystalgui.render.image.MaterialArguments;
import com.crystalgui.style.property.visual.filter.MaterialFilterSource;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import javax.annotation.Nullable;

import com.crystalgraphics.api.paint.effect.CgBackdropFilter;
import com.crystalgraphics.api.paint.effect.CgFilter;
import com.crystalgui.core.CrystalGuiCore;
import com.crystalgui.render.image.CgUiImage;
import com.crystalgraphics.api.paint.CgColor;
import com.crystalgui.style.CssLength;
import com.crystalgui.style.CssParsingUtil;
import com.crystalgui.style.property.StyleValue;
import com.crystalgui.style.property.visual.color.ColorValue;
import com.crystalgui.style.property.visual.color.CurrentColorValue;
import com.crystalgui.style.property.visual.image.ImageValue;

/**
 * {@code backdrop-filter} — <b>what happens to whatever is behind the element</b>, as CSS writes it: filter
 * functions and materials applied in the order written, then this engine's glass.
 *
 * <pre>{@code
 * backdrop-filter: blur(8px) saturate(1.2);
 * background-color: #1C1D21CC;              // drawn OVER the filtered backdrop
 *
 * backdrop-filter: blur(8px) saturate(1.5) luminosity(0.1) tint(#401F1F23) bezel(8px) ior(1.5) noise(0.04);
 *
 * backdrop-filter: blur(4px) material(mymod:rain, _Amount 0.5);   // a UI material draws the pane
 *
 * backdrop-filter: material(mymod:ripple) blur(4px) material(mymod:frost) bezel(8px) ior(1.5);
 *
 * backdrop-filter: var(--glass) fallback(#191A1C);                // solid, in a theme whose --glass is none
 *
 * backdrop-filter: blur(3px) through();   // on a field in a glass card: sees what the card sees, past the card
 * }</pre>
 *
 * <p>CSS's filter functions mean here what they mean in CSS: {@code blur}, {@code brightness}, {@code contrast},
 * {@code grayscale}, {@code hue-rotate}, {@code invert}, {@code opacity}, {@code saturate}, {@code sepia}. Past CSS, as
 * steps of the chain: {@code tint} (a colour laid over by its alpha) and {@code luminosity} (Fluent's: the brightness of
 * the tint, its hue kept). The glass's lens: {@code bezel}, {@code ior}, {@code specular}, {@code glow}, {@code edge},
 * {@code edge-width}, {@code rim-ambient}, {@code chromatic}, {@code noise}; and {@code fallback}, what a pane paints
 * inside a kept layer. {@code through()} reads past the glass the element lies on to what that glass reads, so it
 * replaces the glass in its own rectangle. With no filter, as in {@code none fallback(#191A1C)}, it is all the element paints: a solid colour,
 * which captures nothing.</p>
 *
 * <p>{@code drop-shadow()} and {@code url()} are CSS a pane cannot draw: they are read, so the rest of the list applies,
 * and draw nothing. A {@code drop-shadow()} stays in the list, so it blends and is written back.</p>
 *
 * <p>A {@code material()}, with arguments, may stand anywhere in the list, any number of times: its
 * {@code _MainTex} is the backdrop as the functions before it made it, and what follows works on its output. The pane
 * stays clipped to the box and its corners, and the lens, light and grain go over what the whole chain made.</p>
 *
 * <p>A function not written does nothing: no lens function, no lens. Lengths take {@code px} ({@code 0} alone), ratios
 * a number or a percentage, hues {@code deg}, {@code rad} or {@code turn}. An unknown function warns and is ignored;
 * a list with nothing recognisable is a parse failure, since {@code none} already spells "no filter".</p>
 */
public class BackdropFilterValue extends StyleValue<CgBackdropFilter> {

    public BackdropFilterValue(String rawValue) {
        super(rawValue);
    }

    @Override
    protected @Nullable CgBackdropFilter doCompute(String rawValue) {
        return parse(rawValue);
    }

    /** A fourth length, which {@code filter}'s shadow takes here and the web's does not. */
    private static boolean spread(String shadow) {
        int lengths = 0;
        for (String word : CssParsingUtil.splitTopLevelSpaces(shadow)) {
            if (CssLength.parse(word) != null) lengths++;
        }
        return lengths > 3;
    }

    /** The filter {@code raw} declares, {@code NONE} for none, null when unreadable. */
    @Nullable
    public static CgBackdropFilter parse(String raw) {
        String value = raw == null ? "" : raw.trim();
        if (value.isEmpty()) return null;
        if (value.equalsIgnoreCase("none")) return CgBackdropFilter.NONE;
        List<CgFilter.Step> steps = new ArrayList<>();
        Lens lens = new Lens();
        Integer tint = null, fallback = null;
        boolean any = false, through = false;
        List<String> functions = CssParsingUtil.splitTopLevelSpaces(value);
        boolean none = functions.get(0).equalsIgnoreCase("none");
        // A theme's `none` in place of a filter, with the colour that replaces it
        if (none && (functions.size() != 2 || !functions.get(1).toLowerCase(Locale.ROOT).startsWith("fallback("))) return null;
        for (String function : none ? functions.subList(1, 2) : functions) {
            int open = function.indexOf('(');
            // Anything but a function, `none` among others, is not a filter list
            if (open < 0 || !function.endsWith(")")) return null;
            String name = function.substring(0, open).trim().toLowerCase(Locale.ROOT);
            String argument = function.substring(open + 1, function.length() - 1).trim();
            if (name.equals("material")) {
                // The image grammar's material(), arguments and all
                if (!(ImageValue.parse(function) instanceof CgUiImage.Material read)) return null;
                steps.add(MaterialFilterSource.filter(read).steps().get(0));
                any = true;
                continue;
            }
            if (name.equals("through")) {
                if (!argument.isEmpty()) return null;
                through = any = true;
                continue;
            }
            // Read and drawn as nothing: the backdrop hides its own shadow, and there is no SVG filter on a pane
            if (name.equals("drop-shadow") || name.equals("url")) {
                if (name.equals("url") ? CssParsingUtil.splitTopLevelSpaces(argument).size() != 1
                        : FilterList.parse(function) == null || spread(argument)) return null;
                if (name.equals("drop-shadow")) steps.addAll(FilterList.parse(function).toCg(0xFF000000).steps());
                any = true;
                continue;
            }
            // A length needs its unit, as in CSS: only zero goes without
            if ((name.equals("bezel") || name.equals("edge-width")) && bare(argument)) return null;
            Float n = number(argument);
            // What `filter` has too is read as `filter` reads it, and one that is wrong there refuses the value
            Float css = null;
            if (shared(name)) {
                FilterList one = FilterList.parse(function);
                if (one == null) return null;
                css = one.get(0).amount();
            }
            CgFilter.Step step = switch (name) {
                case "blur" -> step(CgFilter.Fn.BLUR, css, 0);
                case "brightness" -> step(CgFilter.Fn.BRIGHTNESS, css, 0);
                case "contrast" -> step(CgFilter.Fn.CONTRAST, css, 0);
                case "grayscale" -> step(CgFilter.Fn.GRAYSCALE, css, 0);
                case "invert" -> step(CgFilter.Fn.INVERT, css, 0);
                case "opacity" -> step(CgFilter.Fn.OPACITY, css, 0);
                case "saturate" -> step(CgFilter.Fn.SATURATE, css, 0);
                case "sepia" -> step(CgFilter.Fn.SEPIA, css, 0);
                case "hue-rotate" -> step(CgFilter.Fn.HUE_ROTATE, css, 0);
                case "tint" -> {
                    Integer colour = ColorValue.parseCssColor(argument);
                    if (colour != null) tint = colour;
                    yield colour == null ? null : step(CgFilter.Fn.TINT, 0f, colour);
                }
                // Its colour is the tint's, known once the whole list is read
                case "luminosity" -> n == null ? null
                        : step(CgFilter.Fn.LUMINOSITY, Math.max(0f, Math.min(1f, n)), 0);
                default -> null;
            };
            if (step != null) {
                steps.add(step);
                any = true;
            } else if (lens.apply(name, n)) {
                any = true;
            } else if (name.equals("fallback") && ColorValue.parseCssColor(argument) != null) {
                fallback = ColorValue.parseCssColor(argument);
                any = true;
            } else if (!isKnown(name)) {
                CrystalGuiCore.LOGGER.warn("Unknown backdrop-filter function {}() — ignored", name);
            }
        }
        if (!any) return null;
        for (int i = 0; i < steps.size(); i++) {
            CgFilter.Step luminosity = steps.get(i);
            if (luminosity.function() != CgFilter.Fn.LUMINOSITY) continue;
            steps.set(i, step(CgFilter.Fn.LUMINOSITY, luminosity.value(), tint == null ? 0 : tint));
        }
        CgBackdropFilter f;
        try {
            f = CgBackdropFilter.of(CgFilter.of(steps)).lens(lens.build()).through(through);
        } catch (IllegalArgumentException unsupported) {
            CrystalGuiCore.LOGGER.warn("backdrop-filter '{}' can't be drawn: {}", value, unsupported.getMessage());
            return null;
        }
        return fallback == null ? f : f.fallback(fallback);
    }

    /** Whether {@code filter} is a colour and no filter: {@code none fallback(#191A1C)}. */
    public static boolean solid(CgBackdropFilter filter) {
        return filter != CgBackdropFilter.NONE && filter.filter().steps().isEmpty()
                && filter.lens().equals(CgBackdropFilter.Lens.NONE);
    }

    /**
     * Between two backdrop filters, as {@code filter} transitions: steps paired by place, a missing step taken as one
     * that changes nothing, and the whole value discrete where a pair is of two kinds. The lens's numbers and the
     * fallback colour blend too, so a pane can grow its bezel or clear its blur.
     *
     * <pre>{@code
     * .pane       { backdrop-filter: blur(2px);               transition: backdrop-filter 0.3s; }
     * .pane:hover { backdrop-filter: blur(12px) saturate(1.4) bezel(16px) ior(1.6); }
     * }</pre>
     */
    public static CgBackdropFilter interpolate(CgBackdropFilter from, CgBackdropFilter to, float t) {
        if (from.equals(to) && held(from)) return from;
        // Where the lists differ in length an end is padded too, as Chrome keeps it
        boolean padded = from.filter().steps().size() != to.filter().steps().size();
        if (!padded && t == 0f && held(from)) return from;
        if (!padded && t == 1f && held(to)) return to;
        // Two colours blend; a colour and glass have nothing between them
        if (solid(from) && solid(to)) {
            return CgBackdropFilter.of(CgFilter.NONE)
                    .fallback(CgColor.lerpArgbPremultiplied(from.fallback(), to.fallback(), t));
        }
        if (solid(from) || solid(to)) return t < 0.5f ? from : to;
        List<CgFilter.Step> a = from.filter().steps(), b = to.filter().steps();
        int length = Math.max(a.size(), b.size());
        List<CgFilter.Step> steps = new ArrayList<>(length);
        for (int i = 0; i < length; i++) {
            CgFilter.Step x = i < a.size() ? a.get(i) : null;
            CgFilter.Step y = i < b.size() ? b.get(i) : null;
            // A material pairs with a material, or with nothing where the other list is shorter
            if (isMaterial(x) || isMaterial(y)) {
                if (x != null && !isMaterial(x) || y != null && !isMaterial(y)) return t < 0.5f ? from : to;
                // A material fades in from nothing, where a CSS image swaps with `none`
                CgUiImage one = image(x), other = image(y);
                CgUiImage faded = one == CgUiImage.NONE || other == CgUiImage.NONE
                        ? new CgUiImage.CrossFade(one, other, t) : CgUiImage.interpolate(one, other, t);
                steps.add(MaterialFilterSource.filter(faded).steps().get(0));
                continue;
            }
            if (x == null) x = neutral(y);
            if (y == null) y = neutral(x);
            if (x.function() != y.function()) return t < 0.5f ? from : to;
            if (x.function() == CgFilter.Fn.DROP_SHADOW) {
                float[] p = x.args(), q = y.args();
                steps.add(shadow(lerp(p[0], q[0], t), lerp(p[1], q[1], t), lerp(p[2], q[2], t), lerp(p[3], q[3], t),
                        CgColor.lerpArgbPremultiplied(x.color(), y.color(), t)));
                continue;
            }
            steps.add(step(x.function(), x.value() + (y.value() - x.value()) * t,
                    CgColor.lerpArgbPremultiplied(x.color(), y.color(), t)));
        }
        CgBackdropFilter.Lens l = from.lens(), m = to.lens();
        float lightX = lerp(l.lightX(), m.lightX(), t), lightY = lerp(l.lightY(), m.lightY(), t);
        if (lightX == 0f && lightY == 0f) {
            lightX = m.lightX();
            lightY = m.lightY();
        }
        CgBackdropFilter.Lens lens = new CgBackdropFilter.Lens(lerp(l.bezel(), m.bezel(), t), lerp(l.ior(), m.ior(), t),
                lerp(l.chromatic(), m.chromatic(), t), lerp(l.specular(), m.specular(), t), lerp(l.glow(), m.glow(), t),
                lerp(l.rim(), m.rim(), t), lerp(l.rimWidth(), m.rimWidth(), t), lerp(l.rimAmbient(), m.rimAmbient(), t),
                lerp(l.grain(), m.grain(), t), lightX, lightY);
        // `none` has no fallback of its own to blend from: it takes the other side's
        int fromFallback = from == CgBackdropFilter.NONE ? to.fallback() : from.fallback();
        int toFallback = to == CgBackdropFilter.NONE ? from.fallback() : to.fallback();
        return CgBackdropFilter.of(CgFilter.of(steps)).lens(lens)
                .fallback(CgColor.lerpArgbPremultiplied(fromFallback, toFallback, t))
                .through(t < 0.5f ? from.through() : to.through());
    }

    /**
     * {@code over} put on {@code under}, as {@code animation-composition} does: {@code add} lists both,
     * {@code accumulate} makes one function of each pair of one kind, {@code blur(40px)} and {@code blur(10px)} being
     * {@code blur(50px)}, and {@code over} replaces where a pair is of two
     * kinds. {@code none} on either side leaves the other, and a solid colour replaces.
     */
    public static CgBackdropFilter combine(CgBackdropFilter under, CgBackdropFilter over, boolean accumulate) {
        if (over.equals(CgBackdropFilter.NONE)) return under;
        if (under.equals(CgBackdropFilter.NONE) || solid(under) || solid(over)) return over;
        List<CgFilter.Step> a = under.filter().steps(), b = over.filter().steps();
        List<CgFilter.Step> steps = accumulate ? accumulated(a, b) : new ArrayList<>(a);
        if (steps == null) return over;
        if (!accumulate) steps.addAll(b);
        return CgBackdropFilter.of(CgFilter.of(steps)).lens(over.lens()).fallback(over.fallback())
                .through(over.through());
    }

    /** Pair by pair, what each is over the value that does nothing summed; null where a pair is of two kinds. */
    @Nullable
    private static List<CgFilter.Step> accumulated(List<CgFilter.Step> under, List<CgFilter.Step> over) {
        List<CgFilter.Step> out = new ArrayList<>(Math.max(under.size(), over.size()));
        for (int i = 0; i < Math.max(under.size(), over.size()); i++) {
            if (i >= under.size()) {
                out.add(over.get(i));
                continue;
            }
            if (i >= over.size()) {
                out.add(under.get(i));
                continue;
            }
            CgFilter.Step x = under.get(i), y = over.get(i);
            if (x.function() != y.function() || isMaterial(x) || x.function() == CgFilter.Fn.TINT) return null;
            // Past its range until the blend has taken it, as CSS clamps only what comes out
            if (x.function() == CgFilter.Fn.DROP_SHADOW) {
                float[] p = x.args(), q = y.args();
                out.add(shadow(p[0] + q[0], p[1] + q[1], p[2] + q[2], p[3] + q[3], summed(x.color(), y.color())));
                continue;
            }
            out.add(unheld(x.function(), x.value() + y.value() - neutral(x).value(), y.color()));
        }
        return out;
    }

    private static boolean isMaterial(@Nullable CgFilter.Step step) {
        return step != null && (step.function() == CgFilter.Fn.MATERIAL || step.function() == CgFilter.Fn.MIX);
    }

    private static CgUiImage image(@Nullable CgFilter.Step step) {
        return step == null ? CgUiImage.NONE : MaterialFilterSource.image(CgFilter.of(List.of(step)));
    }

    /** Whether no amount is past what its function takes, as an accumulated one can be. */
    private static boolean held(CgBackdropFilter filter) {
        for (CgFilter.Step step : filter.filter().steps()) {
            float value = step.value();
            boolean past = switch (step.function()) {
                case BLUR, BRIGHTNESS, CONTRAST, SATURATE -> value < 0f;
                case GRAYSCALE, INVERT, OPACITY, SEPIA -> value != fraction(value);
                default -> false;
            };
            if (past) return false;
        }
        return true;
    }

    /** {@link #step} with the amount as it is. */
    private static CgFilter.Step unheld(CgFilter.Fn function, float value, int color) {
        CgFilter filter = switch (function) {
            case BRIGHTNESS -> CgFilter.brightness(value);
            case CONTRAST -> CgFilter.contrast(value);
            case GRAYSCALE -> CgFilter.grayscale(value);
            case INVERT -> CgFilter.invert(value);
            case OPACITY -> CgFilter.opacity(value);
            case SATURATE -> CgFilter.saturate(value);
            case SEPIA -> CgFilter.sepia(value);
            default -> null;
        };
        return filter == null ? step(function, value, color) : filter.steps().get(0);
    }

    /** One step of the chain, as the parser makes it: {@code color} is a tint's or a luminosity's, else unused. */
    private static CgFilter.Step step(CgFilter.Fn function, float value, int color) {
        CgFilter filter = switch (function) {
            case BLUR -> CgFilter.blur(Math.max(0f, value));
            // Held to what CSS takes, for a blend that overshoots
            case BRIGHTNESS -> CgFilter.brightness(Math.max(0f, value));
            case CONTRAST -> CgFilter.contrast(Math.max(0f, value));
            case GRAYSCALE -> CgFilter.grayscale(fraction(value));
            case INVERT -> CgFilter.invert(fraction(value));
            case OPACITY -> CgFilter.opacity(fraction(value));
            case SATURATE -> CgFilter.saturate(Math.max(0f, value));
            case SEPIA -> CgFilter.sepia(fraction(value));
            case HUE_ROTATE -> CgFilter.hueRotate(value);
            case TINT -> CgFilter.tint(color);
            case LUMINOSITY -> CgFilter.luminosity(color, value);
            default -> throw new IllegalArgumentException("backdrop-filter has no step " + function);
        };
        return filter.steps().get(0);
    }

    /** Two colours added as CSS accumulates them: premultiplied, and held to their range. */
    private static int summed(int a, int b) {
        int alpha = Math.min(255, (a >>> 24) + (b >>> 24));
        if (alpha == 0) return 0;
        int argb = alpha << 24;
        for (int shift = 0; shift <= 16; shift += 8) {
            float sum = (a >> shift & 0xFF) * (a >>> 24) + (b >> shift & 0xFF) * (b >>> 24);
            argb |= Math.min(255, Math.round(sum / alpha)) << shift;
        }
        return argb;
    }

    /**
     * A {@code drop-shadow()} that names no colour is {@code currentcolor}: written in, so the cascade resolves it for
     * each element.
     */
    public static StyleValue<CgBackdropFilter> declared(String raw) {
        if (!raw.toLowerCase(Locale.ROOT).contains("drop-shadow(")) return new BackdropFilterValue(raw);
        List<String> functions = new ArrayList<>(CssParsingUtil.splitTopLevelSpaces(raw.trim()));
        for (int i = 0; i < functions.size(); i++) {
            String function = functions.get(i);
            if (!function.regionMatches(true, 0, "drop-shadow(", 0, 12)) continue;
            FilterList one = FilterList.parse(function);
            if (one != null && one.get(0).shadow().color().isCurrentColor()
                    && !function.toLowerCase(Locale.ROOT).contains("currentcolor")) {
                functions.set(i, "drop-shadow(currentcolor " + function.substring(12));
            }
        }
        String named = String.join(" ", functions);
        return CurrentColorValue.names(named)
                ? new CurrentColorValue<>(named, css -> new BackdropFilterValue(css).compute())
                : new BackdropFilterValue(raw);
    }

    private static CgFilter.Step shadow(float x, float y, float sigmaX, float sigmaY, int color) {
        return CgFilter.dropShadow(x, y, Math.max(0f, sigmaX), Math.max(0f, sigmaY), color).steps().get(0);
    }

    private static float fraction(float value) {
        return Math.max(0f, Math.min(1f, value));
    }

    /** The step of {@code like}'s kind that changes nothing: a tint with no alpha, a luminosity of 0, blur(0). */
    private static CgFilter.Step neutral(CgFilter.Step like) {
        return switch (like.function()) {
            case BRIGHTNESS, CONTRAST, OPACITY, SATURATE -> step(like.function(), 1f, 0);
            case TINT -> step(CgFilter.Fn.TINT, 0f, like.color() & 0x00FFFFFF);
            case LUMINOSITY -> step(CgFilter.Fn.LUMINOSITY, 0f, like.color());
            case DROP_SHADOW -> shadow(0f, 0f, 0f, 0f, 0);
            default -> step(like.function(), 0f, 0);
        };
    }

    private static float lerp(float from, float to, float t) {
        return from + (to - from) * t;
    }

    /** The declaration that reads back as {@code filter}: its steps in order, its lens, {@code none} for none. */
    public static String write(@Nullable CgBackdropFilter filter) {
        if (filter == null || filter == CgBackdropFilter.NONE) return "none";
        if (solid(filter)) return "none fallback(" + CgColor.toHex(filter.fallback()) + ")";
        List<String> out = new ArrayList<>();
        for (CgFilter.Step step : filter.filter().steps()) {
            float v = step.value();
            switch (step.function()) {
                case BLUR -> out.add("blur(" + trim(v) + "px)");
                case BRIGHTNESS -> out.add("brightness(" + trim(v) + ")");
                case CONTRAST -> out.add("contrast(" + trim(v) + ")");
                case GRAYSCALE -> out.add("grayscale(" + trim(v) + ")");
                case INVERT -> out.add("invert(" + trim(v) + ")");
                case OPACITY -> out.add("opacity(" + trim(v) + ")");
                case SATURATE -> out.add("saturate(" + trim(v) + ")");
                case SEPIA -> out.add("sepia(" + trim(v) + ")");
                case HUE_ROTATE -> out.add("hue-rotate(" + trim(v) + "deg)");
                case TINT -> out.add("tint(" + CgColor.toHex(step.color()) + ")");
                case LUMINOSITY -> out.add("luminosity(" + trim(v) + ")");
                case DROP_SHADOW -> out.add("drop-shadow(" + trim(v) + "px " + trim(step.args()[1]) + "px "
                        + trim(step.args()[2]) + "px " + CgColor.toHex(step.color()) + ")");
                case MATERIAL, MIX -> out.add(MaterialArguments.nearer(image(step), 0f).css());
                default -> throw new IllegalArgumentException("backdrop-filter has no spelling for " + step.function());
            }
        }
        CgBackdropFilter.Lens l = filter.lens(), none = CgBackdropFilter.Lens.NONE;
        addLength(out, "bezel", l.bezel(), none.bezel());
        addRatio(out, "ior", l.ior(), none.ior());
        addRatio(out, "specular", l.specular(), none.specular());
        addRatio(out, "glow", l.glow(), none.glow());
        addRatio(out, "edge", l.rim(), none.rim());
        addLength(out, "edge-width", l.rimWidth(), none.rimWidth());
        addRatio(out, "rim-ambient", l.rimAmbient(), none.rimAmbient());
        addRatio(out, "chromatic", l.chromatic(), none.chromatic());
        addRatio(out, "noise", l.grain(), none.grain());
        if (filter.fallback() != CgBackdropFilter.of(CgFilter.NONE).fallback()) {
            out.add("fallback(" + CgColor.toHex(filter.fallback()) + ")");
        }
        if (filter.through()) out.add("through()");
        return out.isEmpty() ? "blur(0px)" : String.join(" ", out);
    }

    /** The lens's functions, from no lens. */
    private static final class Lens {
        CgBackdropFilter.Lens lens = CgBackdropFilter.Lens.NONE;

        boolean apply(String name, @Nullable Float n) {
            if (n == null) return false;
            CgBackdropFilter.Lens l = lens;
            switch (name) {
                case "bezel" -> lens = l.refraction(Math.max(0f, n), l.ior());
                case "ior" -> lens = l.refraction(l.bezel(), Math.max(1f, n));
                case "specular" -> lens = l.highlight(Math.max(0f, n), l.glow(), l.rim(), l.rimWidth(), l.rimAmbient());
                case "glow" -> lens = l.highlight(l.specular(), Math.max(0f, n), l.rim(), l.rimWidth(), l.rimAmbient());
                case "edge" -> lens = l.highlight(l.specular(), l.glow(), Math.max(0f, n), l.rimWidth(), l.rimAmbient());
                case "edge-width" -> lens = l.highlight(l.specular(), l.glow(), l.rim(), Math.max(0f, n), l.rimAmbient());
                case "rim-ambient" -> lens = l.highlight(l.specular(), l.glow(), l.rim(), l.rimWidth(),
                        Math.max(0f, Math.min(1f, n)));
                case "chromatic" -> lens = l.chromatic(Math.max(0f, n));
                case "noise" -> lens = l.grain(Math.max(0f, n));
                default -> {
                    return false;
                }
            }
            return true;
        }

        CgBackdropFilter.Lens build() {
            return lens;
        }
    }

    private static boolean isKnown(String name) {
        return switch (name) {
            case "blur", "brightness", "contrast", "grayscale", "invert", "opacity", "saturate", "sepia", "hue-rotate",
                 "tint", "luminosity", "fallback" -> true;
            default -> false;
        };
    }

    /** The functions {@code filter} has too. */
    private static boolean shared(String name) {
        return switch (name) {
            case "blur", "brightness", "contrast", "grayscale", "invert", "opacity", "saturate", "sepia", "hue-rotate" -> true;
            default -> false;
        };
    }

    /** A number other than zero with no unit. */
    private static boolean bare(String argument) {
        try {
            return Float.parseFloat(argument.trim()) != 0f;
        } catch (NumberFormatException hasUnit) {
            return false;
        }
    }

    @Nullable
    private static Float number(String argument) {
        String text = argument.trim().toLowerCase(Locale.ROOT);
        try {
            if (text.endsWith("%")) return Float.parseFloat(text.substring(0, text.length() - 1).trim()) / 100f;
            if (text.endsWith("px")) text = text.substring(0, text.length() - 2);
            return Float.parseFloat(text.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }


    private static void addLength(List<String> out, String name, float value, float initial) {
        if (value != initial) out.add(name + "(" + trim(value) + "px)");
    }

    private static void addRatio(List<String> out, String name, float value, float initial) {
        if (value != initial) out.add(name + "(" + trim(value) + ")");
    }

    private static String trim(float value) {
        return value == Math.rint(value) ? String.valueOf((long) value) : String.valueOf(value);
    }
}
