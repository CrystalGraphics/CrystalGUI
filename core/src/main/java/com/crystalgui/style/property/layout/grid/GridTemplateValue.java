package com.crystalgui.style.property.layout.grid;

import com.crystalgui.style.sheet.syntax.CssTokenizer;
import com.crystalgui.style.CssLength;
import com.crystalgui.style.CssMath;
import com.crystalgui.style.property.StyleValue;
import dev.vfyjxf.taffy.style.CalcExpression;
import dev.vfyjxf.taffy.style.GridRepetition;
import dev.vfyjxf.taffy.style.GridTemplateComponent;
import dev.vfyjxf.taffy.style.LengthPercentage;
import dev.vfyjxf.taffy.style.SubgridLineNames;
import dev.vfyjxf.taffy.style.TrackSizingFunction;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Reads and writes {@code grid-template-rows} and {@code grid-template-columns}.
 *
 * <pre>{@code
 * GridTemplateValue.parse("[a b] 100px repeat(2, [c] 1fr 2fr)");
 * GridTemplateValue.parse("subgrid [name] repeat(auto-fill, [offer])");
 * GridTemplateValue.write(template);   // "none" for no tracks
 * }</pre>
 *
 * <p>{@link #parse} returns null for what CSS can't read, such as {@code repeat(2, 1fr, 2fr)}: only the count has a
 * comma.</p>
 */
public class GridTemplateValue extends StyleValue<GridTemplate> {


    public GridTemplateValue(String rawValue) {
        super(rawValue);
    }

    @Override
    protected @Nullable GridTemplate doCompute(String rawValue) {
        return parse(rawValue);
    }

    @Nullable
    public static GridTemplate parse(@Nullable String rawValue) {
        String value = rawValue == null ? "" : rawValue.trim();
        if (value.isEmpty() || value.equalsIgnoreCase("none")) return GridTemplate.EMPTY;
        List<String> tokens = tokenize(value);
        if (tokens == null) return null;
        if (tokens.get(0).equalsIgnoreCase("subgrid")) {
            SubgridLineNames names = subgrid(tokens.subList(1, tokens.size()));
            return names == null ? null : new GridTemplate(List.of(), List.of(), names);
        }
        Tracks tracks = tracks(tokens, true);
        if (tracks == null) return null;
        int repeating = 0;
        // outside: the tracks beside an auto repeat. inside: the ones it repeats
        boolean outsideFixed = true, insideFixed = true, insideFlexible = false;
        for (GridTemplateComponent component : tracks.components) {
            boolean auto = component.isAutoRepetition();
            if (auto) repeating++;
            for (TrackSizingFunction track : component.isSingle() ? List.of(component.getSingle())
                    : component.getRepeat().getTracks()) {
                if (!auto) outsideFixed &= isFixed(track);
                else {
                    insideFixed &= isFixed(track);
                    insideFlexible |= track.isFlexible();
                }
            }
        }
        // auto-fill counts how many fit, so every other track needs a size to count with. Its own need one too, or in
        // grid lanes their contents': a grid container makes no tracks of an intrinsic one
        if (repeating > 1 || repeating == 1 && (!outsideFixed || !insideFixed && insideFlexible)) return null;
        return new GridTemplate(tracks.components, tracks.names);
    }

    // Reading

    /** Split at spaces outside brackets, with each {@code [names]} on its own; null when brackets don't match. */
    @Nullable
    private static List<String> tokenize(String input) {
        List<String> tokens = new ArrayList<>();
        int from = 0, depth = 0;
        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);
            if (c == '(') depth++;
            else if (c == ')' && --depth < 0) return null;
            if (depth > 0) continue;
            if (c == '[') {
                add(tokens, input.substring(from, i));
                int close = input.indexOf(']', i);
                if (close < 0) return null;
                tokens.add(input.substring(i, close + 1));
                i = close;
                from = close + 1;
            } else if (Character.isWhitespace(c)) {
                add(tokens, input.substring(from, i));
                from = i + 1;
            }
        }
        add(tokens, input.substring(from));
        return depth == 0 ? tokens : null;
    }

    private static void add(List<String> tokens, String token) {
        if (!token.isBlank()) tokens.add(token.trim());
    }

    private record Tracks(List<GridTemplateComponent> components, List<List<String>> names) {
    }

    /** Tracks with at most one set of names on each line, and at least one track. */
    @Nullable
    private static Tracks tracks(List<String> tokens, boolean repeats) {
        List<GridTemplateComponent> components = new ArrayList<>();
        List<List<String>> names = new ArrayList<>();
        boolean named = false, any = false;
        for (String token : tokens) {
            if (token.startsWith("[")) {
                List<String> set = named ? null : names(token);
                if (set == null) return null;
                names.add(set);
                any |= !set.isEmpty();
                named = true;
                continue;
            }
            GridTemplateComponent component;
            if (isRepeat(token)) {
                component = repeats ? repeat(token) : null;
            } else {
                TrackSizingFunction track = track(token);
                component = track == null ? null : GridTemplateComponent.single(track);
            }
            if (component == null) return null;
            if (!named) names.add(List.of());
            named = false;
            components.add(component);
        }
        if (components.isEmpty()) return null;
        if (!named) names.add(List.of());
        return new Tracks(components, any ? names : List.of());
    }

    /** {@code [a b]} as its names, or null when one isn't a name. */
    @Nullable
    private static List<String> names(String token) {
        List<String> names = new ArrayList<>();
        for (String name : token.substring(1, token.length() - 1).trim().split("\\s+")) {
            if (name.isEmpty()) continue;
            if (!CssTokenizer.NAME.matcher(name).matches() || CssTokenizer.isReserved(name)
                    || name.equalsIgnoreCase("auto") || name.equalsIgnoreCase("span")) return null;
            names.add(name);
        }
        return names;
    }

    @Nullable
    private static SubgridLineNames subgrid(List<String> tokens) {
        if (tokens.isEmpty()) return SubgridLineNames.NONE;
        List<SubgridLineNames.Part> parts = new ArrayList<>();
        boolean filled = false;
        for (String token : tokens) {
            if (token.startsWith("[")) {
                List<String> names = names(token);
                if (names == null) return null;
                parts.add(SubgridLineNames.once(names));
                continue;
            }
            List<String> arguments = isRepeat(token) ? arguments(token) : List.of();
            List<String> lines = arguments.size() == 2 ? tokenize(arguments.get(1)) : null;
            if (lines == null || lines.isEmpty()) return null;
            boolean fill = arguments.get(0).equalsIgnoreCase("auto-fill");
            int count = fill ? SubgridLineNames.AUTO_FILL : count(arguments.get(0));
            if (count < 0 || fill && filled) return null;
            filled |= fill;
            List<List<String>> names = new ArrayList<>();
            for (String line : lines) {
                List<String> set = line.startsWith("[") ? names(line) : null;
                if (set == null) return null;
                names.add(set);
            }
            parts.add(new SubgridLineNames.Part(count, names));
        }
        return new SubgridLineNames(parts);
    }

    private static boolean isRepeat(String token) {
        return token.regionMatches(true, 0, "repeat(", 0, 7) && token.endsWith(")");
    }

    /** A whole number from 1, or -1. */
    private static int count(String text) {
        try {
            int count = Integer.parseInt(text);
            return count < 1 ? -1 : count;
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    @Nullable
    private static GridTemplateComponent repeat(String token) {
        List<String> arguments = arguments(token);
        List<String> tokens = arguments.size() == 2 ? tokenize(arguments.get(1)) : null;
        Tracks tracks = tokens == null ? null : tracks(tokens, false);
        if (tracks == null) return null;
        List<TrackSizingFunction> sizes = new ArrayList<>();
        for (GridTemplateComponent component : tracks.components) sizes.add(component.getSingle());
        GridRepetition repeat;
        if (arguments.get(0).equalsIgnoreCase("auto-fill")) repeat = GridRepetition.autoFill(sizes);
        else if (arguments.get(0).equalsIgnoreCase("auto-fit")) repeat = GridRepetition.autoFit(sizes);
        else {
            int count = count(arguments.get(0));
            if (count < 0) return null;
            repeat = GridRepetition.count(count, sizes);
        }
        return GridTemplateComponent.repeat(repeat.named(tracks.names));
    }

    @Nullable
    private static TrackSizingFunction track(String token) {
        String lower = token.toLowerCase(Locale.ROOT);
        switch (lower) {
            case "auto":
                return TrackSizingFunction.auto();
            case "min-content":
                return TrackSizingFunction.minContent();
            case "max-content":
                return TrackSizingFunction.maxContent();
            default:
        }
        if (lower.endsWith("fr")) {
            try {
                return TrackSizingFunction.flex(Float.parseFloat(lower.substring(0, lower.length() - 2)));
            } catch (NumberFormatException e) {
                return null;
            }
        }
        if (lower.startsWith("minmax(")) {
            List<String> arguments = arguments(token);
            if (arguments.size() != 2) return null;
            TrackSizingFunction min = track(arguments.get(0)), max = track(arguments.get(1));
            if (min == null || max == null || min.isFlexible() || min.isFitContent() || max.isFitContent()
                    || min.isMinmax() || max.isMinmax()) return null;
            return TrackSizingFunction.minmax(min, max);
        }
        if (lower.startsWith("fit-content(")) {
            List<String> arguments = arguments(token);
            LengthPercentage limit = arguments.size() == 1 ? length(arguments.get(0)) : null;
            return limit == null ? null : TrackSizingFunction.fitContent(limit);
        }
        LengthPercentage length = length(token);
        return length == null ? null : TrackSizingFunction.fixed(length);
    }

    /** Whether {@code track} is a length, or a {@code minmax()} with one: CSS's fixed-size. */
    private static boolean isFixed(TrackSizingFunction track) {
        return track.isFixed() || track.isMinmax() && (track.getMinFunc().isFixed() || track.getMaxFunc().isFixed());
    }

    /** What is between a function's brackets, split at its own commas. */
    private static List<String> arguments(String function) {
        List<String> out = new ArrayList<>();
        int depth = 0, from = function.indexOf('(') + 1, end = function.length() - 1;
        for (int i = from; i < end; i++) {
            char c = function.charAt(i);
            if (c == '(') depth++;
            else if (c == ')') depth--;
            else if (c == ',' && depth == 0) {
                out.add(function.substring(from, i).trim());
                from = i + 1;
            }
        }
        out.add(function.substring(from, Math.max(from, end)).trim());
        return out;
    }

    @Nullable
    private static LengthPercentage length(String value) {
        CssLength length = CssLength.parse(value);
        if (length == null) {
            // calc() mixing a percentage and a length stays an expression, which Taffy resolves against the container
            CalcExpression mixed = CssMath.mixed(value);
            return mixed == null ? null : LengthPercentage.calc(mixed);
        }
        if (length.unit() == CssLength.Unit.EM) return null;
        return length.unit() == CssLength.Unit.PERCENT ? LengthPercentage.percent(length.fraction())
                : LengthPercentage.length(length.value());
    }

    // Writing

    /** The CSS that gives {@code template}: {@code none} for no tracks. */
    public static String write(@Nullable GridTemplate template) {
        if (template == null) return "none";
        StringBuilder out = new StringBuilder();
        if (template.subgrid() != null) {
            out.append("subgrid");
            for (SubgridLineNames.Part part : template.subgrid().parts()) {
                boolean fill = part.count() == SubgridLineNames.AUTO_FILL;
                boolean repeated = fill || part.count() > 1 || part.lines().size() > 1;
                if (repeated) out.append(" repeat(").append(fill ? "auto-fill" : String.valueOf(part.count())).append(',');
                for (List<String> names : part.lines()) out.append(" [").append(String.join(" ", names)).append(']');
                if (repeated) out.append(')');
            }
            return out.toString();
        }
        if (template.components().isEmpty()) return "none";
        for (int i = 0; i < template.components().size(); i++) {
            line(out, template.names(), i);
            GridTemplateComponent component = template.components().get(i);
            word(out, component.isSingle() ? write(component.getSingle()) : write(component.getRepeat()));
        }
        line(out, template.names(), template.components().size());
        return out.toString();
    }

    private static void line(StringBuilder out, List<List<String>> names, int line) {
        if (line < names.size() && !names.get(line).isEmpty()) word(out, "[" + String.join(" ", names.get(line)) + "]");
    }

    private static void word(StringBuilder out, String word) {
        if (out.length() > 0) out.append(' ');
        out.append(word);
    }

    private static String write(GridRepetition repeat) {
        StringBuilder tracks = new StringBuilder();
        for (int i = 0; i < repeat.getTrackCount(); i++) {
            line(tracks, repeat.getLineNames(), i);
            word(tracks, write(repeat.getTracks().get(i)));
        }
        line(tracks, repeat.getLineNames(), repeat.getTrackCount());
        String count = switch (repeat.getType()) {
            case COUNT -> String.valueOf(repeat.getCount());
            case AUTO_FILL -> "auto-fill";
            case AUTO_FIT -> "auto-fit";
        };
        return "repeat(" + count + ", " + tracks + ")";
    }

    private static String write(TrackSizingFunction track) {
        return switch (track.getType()) {
            case AUTO -> "auto";
            case MIN_CONTENT -> "min-content";
            case MAX_CONTENT -> "max-content";
            case FLEX -> number(track.getFlexValue()) + "fr";
            case FIXED -> write(track.getFixedValue());
            case FIT_CONTENT -> "fit-content(" + write(track.getFitContentArgument()) + ")";
            case MINMAX -> "minmax(" + write(track.getMinFunc()) + ", " + write(track.getMaxFunc()) + ")";
        };
    }

    private static String write(LengthPercentage length) {
        if (length.isCalc()) return length.getCalcExpression().toString();
        return length.isPercent() ? number(length.getValue() * 100) + "%" : number(length.getValue()) + "px";
    }

    private static String number(float value) {
        return value == (int) value ? String.valueOf((int) value) : String.valueOf(value);
    }
}
