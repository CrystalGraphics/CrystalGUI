package com.crystalgui.style.property;

import com.crystalgui.style.property.visual.ClipPath;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.Map;

import javax.annotation.Nullable;

/**
 * The other spellings a sheet may write for a property: {@code -webkit-transform} for {@code transform}, and the rest
 * of what Chromium accepts as an {@code alias_for}. {@link StylePropertyRegistry#byName} and {@link Shorthands#byName}
 * fall back to it, so an alias works wherever a property name is read: a declaration, a {@code transition} list, a
 * {@code @keyframes} block, an {@code @supports} test, an inline style.
 *
 * <pre>{@code
 * a { -webkit-transition: -webkit-transform 1s; -webkit-transform: scale(2) }   // the same as the unprefixed pair
 * PropertyAliases.target("-webkit-box-shadow");                                 // "box-shadow"
 * }</pre>
 *
 * <ul>
 *   <li>An alias is never a property of its own: it is not in {@link StylePropertyRegistry#all()}, has no cascade
 *       of its own, and is written back under its target's name.</li>
 *   <li>A name that is already a property or shorthand is never read as an alias.</li>
 *   <li>An alias of a property this engine lacks resolves to nothing, as its target would.</li>
 * </ul>
 */
public final class PropertyAliases {

    // Threads: immutable
    private static final Map<String, String> TARGETS = Map.ofEntries(
            Map.entry("-webkit-appearance", "appearance"),
            Map.entry("-webkit-app-region", "app-region"),
            Map.entry("-webkit-mask-clip", "mask-clip"),
            Map.entry("-webkit-mask-composite", "mask-composite"),
            Map.entry("-webkit-mask-image", "mask-image"),
            Map.entry("-webkit-mask-origin", "mask-origin"),
            Map.entry("-webkit-mask-repeat", "mask-repeat"),
            Map.entry("-webkit-mask-size", "mask-size"),
            Map.entry("-webkit-border-end-color", "border-inline-end-color"),
            Map.entry("-webkit-border-end-style", "border-inline-end-style"),
            Map.entry("-webkit-border-end-width", "border-inline-end-width"),
            Map.entry("-webkit-border-start-color", "border-inline-start-color"),
            Map.entry("-webkit-border-start-style", "border-inline-start-style"),
            Map.entry("-webkit-border-start-width", "border-inline-start-width"),
            Map.entry("-webkit-border-before-color", "border-block-start-color"),
            Map.entry("-webkit-border-before-style", "border-block-start-style"),
            Map.entry("-webkit-border-before-width", "border-block-start-width"),
            Map.entry("-webkit-border-after-color", "border-block-end-color"),
            Map.entry("-webkit-border-after-style", "border-block-end-style"),
            Map.entry("-webkit-border-after-width", "border-block-end-width"),
            Map.entry("-webkit-margin-end", "margin-inline-end"),
            Map.entry("-webkit-margin-start", "margin-inline-start"),
            Map.entry("-webkit-margin-before", "margin-block-start"),
            Map.entry("-webkit-margin-after", "margin-block-end"),
            Map.entry("-webkit-padding-end", "padding-inline-end"),
            Map.entry("-webkit-padding-start", "padding-inline-start"),
            Map.entry("-webkit-padding-before", "padding-block-start"),
            Map.entry("-webkit-padding-after", "padding-block-end"),
            Map.entry("-webkit-logical-width", "inline-size"),
            Map.entry("-webkit-logical-height", "block-size"),
            Map.entry("-webkit-min-logical-width", "min-inline-size"),
            Map.entry("-webkit-min-logical-height", "min-block-size"),
            Map.entry("-webkit-max-logical-width", "max-inline-size"),
            Map.entry("-webkit-max-logical-height", "max-block-size"),
            Map.entry("-webkit-print-color-adjust", "print-color-adjust"),
            Map.entry("-webkit-border-after", "border-block-end"),
            Map.entry("-webkit-border-before", "border-block-start"),
            Map.entry("-webkit-border-end", "border-inline-end"),
            Map.entry("-webkit-border-start", "border-inline-start"),
            Map.entry("-webkit-mask", "mask"),
            Map.entry("-webkit-mask-position", "mask-position"),
            Map.entry("-epub-caption-side", "caption-side"),
            Map.entry("-epub-text-combine", "-webkit-text-combine"),
            Map.entry("-epub-text-emphasis", "text-emphasis"),
            Map.entry("-epub-text-emphasis-color", "text-emphasis-color"),
            Map.entry("-epub-text-emphasis-style", "text-emphasis-style"),
            Map.entry("-epub-text-orientation", "-webkit-text-orientation"),
            Map.entry("-epub-text-transform", "text-transform"),
            Map.entry("-epub-word-break", "word-break"),
            Map.entry("-epub-writing-mode", "-webkit-writing-mode"),
            Map.entry("-webkit-align-content", "align-content"),
            Map.entry("-webkit-align-items", "align-items"),
            Map.entry("-webkit-align-self", "align-self"),
            Map.entry("-webkit-animation", "animation"),
            Map.entry("-webkit-animation-delay", "animation-delay"),
            Map.entry("-webkit-animation-direction", "animation-direction"),
            Map.entry("-webkit-animation-duration", "animation-duration"),
            Map.entry("-webkit-animation-fill-mode", "animation-fill-mode"),
            Map.entry("-webkit-animation-iteration-count", "animation-iteration-count"),
            Map.entry("-webkit-animation-name", "animation-name"),
            Map.entry("-webkit-animation-play-state", "animation-play-state"),
            Map.entry("-webkit-animation-timing-function", "animation-timing-function"),
            Map.entry("-webkit-backface-visibility", "backface-visibility"),
            Map.entry("-webkit-background-clip", "background-clip"),
            Map.entry("-webkit-background-origin", "background-origin"),
            Map.entry("-webkit-background-size", "background-size"),
            Map.entry("-webkit-border-bottom-left-radius", "border-bottom-left-radius"),
            Map.entry("-webkit-border-bottom-right-radius", "border-bottom-right-radius"),
            Map.entry("-webkit-border-radius", "border-radius"),
            Map.entry("-webkit-border-top-left-radius", "border-top-left-radius"),
            Map.entry("-webkit-border-top-right-radius", "border-top-right-radius"),
            Map.entry("-webkit-box-shadow", "box-shadow"),
            Map.entry("-webkit-box-sizing", "box-sizing"),
            Map.entry("-webkit-clip-path", "clip-path"),
            Map.entry("-webkit-column-count", "column-count"),
            Map.entry("-webkit-column-gap", "column-gap"),
            Map.entry("-webkit-column-rule", "column-rule"),
            Map.entry("-webkit-column-rule-color", "column-rule-color"),
            Map.entry("-webkit-column-rule-style", "column-rule-style"),
            Map.entry("-webkit-column-rule-width", "column-rule-width"),
            Map.entry("-webkit-column-span", "column-span"),
            Map.entry("-webkit-column-width", "column-width"),
            Map.entry("-webkit-columns", "columns"),
            Map.entry("-webkit-filter", "filter"),
            Map.entry("-webkit-flex", "flex"),
            Map.entry("-webkit-flex-basis", "flex-basis"),
            Map.entry("-webkit-flex-direction", "flex-direction"),
            Map.entry("-webkit-flex-flow", "flex-flow"),
            Map.entry("-webkit-flex-grow", "flex-grow"),
            Map.entry("-webkit-flex-shrink", "flex-shrink"),
            Map.entry("-webkit-flex-wrap", "flex-wrap"),
            Map.entry("-webkit-font-feature-settings", "font-feature-settings"),
            Map.entry("-webkit-hyphenate-character", "hyphenate-character"),
            Map.entry("-webkit-justify-content", "justify-content"),
            Map.entry("-webkit-opacity", "opacity"),
            Map.entry("-webkit-order", "order"),
            Map.entry("-webkit-perspective", "perspective"),
            Map.entry("-webkit-perspective-origin", "perspective-origin"),
            Map.entry("-webkit-shape-image-threshold", "shape-image-threshold"),
            Map.entry("-webkit-shape-margin", "shape-margin"),
            Map.entry("-webkit-shape-outside", "shape-outside"),
            Map.entry("-webkit-text-emphasis", "text-emphasis"),
            Map.entry("-webkit-text-emphasis-color", "text-emphasis-color"),
            Map.entry("-webkit-text-emphasis-position", "text-emphasis-position"),
            Map.entry("-webkit-text-emphasis-style", "text-emphasis-style"),
            Map.entry("-webkit-text-size-adjust", "text-size-adjust"),
            Map.entry("-webkit-transform", "transform"),
            Map.entry("-webkit-transform-origin", "transform-origin"),
            Map.entry("-webkit-transform-style", "transform-style"),
            Map.entry("-webkit-transition", "transition"),
            Map.entry("-webkit-transition-delay", "transition-delay"),
            Map.entry("-webkit-transition-duration", "transition-duration"),
            Map.entry("-webkit-transition-property", "transition-property"),
            Map.entry("-webkit-transition-timing-function", "transition-timing-function"),
            Map.entry("-webkit-user-select", "user-select"),
            Map.entry("word-wrap", "overflow-wrap"),
            Map.entry("font-stretch", "font-width"),
            Map.entry("grid-column-gap", "column-gap"),
            Map.entry("grid-row-gap", "row-gap"),
            Map.entry("grid-gap", "gap"),
            // Chromium's legacy names that are a standard property here with another grammar for a word or two
            Map.entry("-webkit-border-image", "border-image"),
            Map.entry("-webkit-text-stroke-color", "stroke-color"),
            Map.entry("-webkit-text-stroke-width", "stroke-width"),
            Map.entry("-webkit-text-fill-color", "fill-color"),
            Map.entry("-webkit-column-break-before", "break-before"),
            Map.entry("-webkit-column-break-after", "break-after"),
            Map.entry("-webkit-column-break-inside", "break-inside"),
            Map.entry("-webkit-mask-box-image", "mask-border"),
            Map.entry("-webkit-mask-box-image-source", "mask-border-source"),
            Map.entry("-webkit-mask-box-image-slice", "mask-border-slice"),
            Map.entry("-webkit-mask-box-image-width", "mask-border-width"),
            Map.entry("-webkit-mask-box-image-outset", "mask-border-outset"),
            Map.entry("-webkit-mask-box-image-repeat", "mask-border-repeat"),
            Map.entry("-webkit-transform-origin-x", "transform-origin-x"),
            Map.entry("-webkit-transform-origin-y", "transform-origin-y"),
            Map.entry("-webkit-transform-origin-z", "transform-origin-z"),
            Map.entry("-webkit-box-decoration-break", "box-decoration-break"),
            Map.entry("-webkit-line-break", "line-break"),
            Map.entry("-webkit-text-combine", "text-combine-upright"),
            Map.entry("-webkit-text-orientation", "text-orientation"),
            Map.entry("-webkit-writing-mode", "writing-mode"),
            Map.entry("-webkit-ruby-position", "ruby-position"),
            // the old flexible box: its axis and direction are LegacyBoxProperties', the rest are flexbox's
            Map.entry("-webkit-box-align", "align-items"),
            Map.entry("-webkit-box-pack", "justify-content"),
            Map.entry("-webkit-box-flex", "flex-grow"),
            Map.entry("-webkit-box-ordinal-group", "order"),
            // CSS 2's clip is rect(), which clip-path has: every box takes it, not only a positioned one
            Map.entry("clip", "clip-path"));

    private PropertyAliases() {
    }

    /** The property {@code name} is another spelling of, or null when it is not an alias. */
    @Nullable
    public static String target(String name) {
        return TARGETS.get(name);
    }

    /** {@code name}, or the property it is another spelling of (an alias of an alias is followed). */
    public static String canonical(String name) {
        for (String target = TARGETS.get(name); target != null; target = TARGETS.get(name)) name = target;
        return name;
    }

    /**
     * {@code value} as the property {@code name} reads it: where the old names say a word differently from the
     * standard one ({@code always} for {@code column}, {@code justify} for {@code space-between}).
     */
    public static String value(String name, String value) {
        if (name.startsWith("-webkit-column-break-") && value.equalsIgnoreCase("always")) return "column";
        if (name.equals("-webkit-box-pack") && value.equalsIgnoreCase("justify")) return "space-between";
        if (name.equals("clip")) return clip(value);
        // Chromium's prefixed perspective takes a bare number as pixels
        if (name.equals("-webkit-perspective") && value.matches("[\\d.]+")) return value + "px";
        if (name.equals("-webkit-transform")) return value.replaceAll("(?i)(perspective\\(\\s*[\\d.]+)(\\s*\\))", "$1px$2");
        return value;
    }

    /**
     * CSS 2's {@code clip}: {@code auto}, or {@code rect()} of four lengths or {@code auto}s, separated all by commas or
     * all by spaces. Anything else comes back as text {@code clip-path} refuses.
     */
    private static String clip(String value) {
        if (value.equalsIgnoreCase("auto")) return "none";
        // Read the same for every property, so not this one's to refuse
        if (CssWide.of(value) != null || value.contains("var(")) return value;
        Matcher rect = RECT.matcher(value.trim());
        if (!rect.matches()) return "not-a-clip";
        String inside = rect.group(1).trim();
        String[] edges = inside.split(inside.contains(",") ? "\\s*,\\s*" : "\\s+", -1);
        if (edges.length != 4) return "not-a-clip";
        for (String edge : edges) {
            if (edge.indexOf('%') >= 0 || !inside.contains(",") && edge.isEmpty() || edge.matches(".*\\s.*") && !edge.contains("("))
                return "not-a-clip";
        }
        String spaced = value.replace(',', ' ').trim();
        // `clip`'s `auto` does not blend with a length, as `clip-path`'s does: the parser is told which wrote it
        return inside.contains("auto") ? ClipPath.CLIPS + spaced : spaced;
    }

    private static final Pattern RECT = Pattern.compile("(?i)rect\\((.*)\\)", Pattern.DOTALL);

    /** Every alias with its target, for tools that list what a sheet may write. */
    public static Map<String, String> all() {
        return TARGETS;
    }
}
