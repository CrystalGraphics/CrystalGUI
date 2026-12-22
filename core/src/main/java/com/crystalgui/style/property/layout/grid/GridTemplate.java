package com.crystalgui.style.property.layout.grid;

import dev.vfyjxf.taffy.style.GridRepetition;
import dev.vfyjxf.taffy.style.GridTemplateComponent;
import dev.vfyjxf.taffy.style.LengthPercentage;
import dev.vfyjxf.taffy.style.SubgridLineNames;
import dev.vfyjxf.taffy.style.TrackSizingFunction;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * {@code grid-template-rows} or {@code grid-template-columns}: a track list, {@code none} or {@code subgrid}.
 *
 * <pre>{@code
 * GridTemplateValue.parse("[start] 100px [middle] repeat(2, 1fr) [end]");
 * // components: 100px, repeat(2, 1fr)      names: [start], [middle], [end]
 *
 * GridTemplateValue.parse("subgrid [name] [price]");   // subgrid: the names; no components
 * }</pre>
 *
 * @param components the tracks and {@code repeat()}s, as written: {@code 100px repeat(2, 1fr)} isn't
 *                   {@code repeat(2, 1fr) 100px}
 * @param names      the names of the line before each component and of the last line; empty when none is named. Names
 *                   inside a {@code repeat()} are the repetition's own
 * @param subgrid    what follows {@code subgrid}, or null for a grid with its own tracks
 */
public record GridTemplate(List<GridTemplateComponent> components, List<List<String>> names,
                           @Nullable SubgridLineNames subgrid) {

    public GridTemplate {
        components = List.copyOf(components);
        names = List.copyOf(names);
    }

    public GridTemplate(List<GridTemplateComponent> components, List<List<String>> names) {
        this(components, names, null);
    }

    /** {@code none}. */
    public static final GridTemplate EMPTY = new GridTemplate(List.of(), List.of());

    /**
     * Between two templates, as CSS Grid transitions them: track by track when both have as many components and each
     * pair can blend, the whole template at once otherwise. Two lengths, two percentages or two {@code fr}s blend, and
     * so do {@code minmax()} and {@code fit-content()} by their arguments, and a {@code repeat()} with one of the same
     * kind and count. Line names change halfway.
     *
     * <pre>{@code
     * .drawer      { grid-template-columns: 0px 1fr;   transition: grid-template-columns 0.25s; }
     * .drawer.open { grid-template-columns: 240px 1fr; }
     * }</pre>
     *
     * <p>{@code 100px} and {@code 50%}, or {@code 2fr} and {@code auto}, do not blend: the whole template changes
     * halfway.</p>
     */
    public static GridTemplate interpolate(GridTemplate from, GridTemplate to, float t) {
        if (t <= 0f || from.equals(to)) return from;
        if (t >= 1f) return to;
        GridTemplate discrete = t < 0.5f ? from : to;
        if (from.subgrid != null || to.subgrid != null || from.components.size() != to.components.size()) return discrete;
        List<GridTemplateComponent> out = new ArrayList<>(from.components.size());
        for (int i = 0; i < from.components.size(); i++) {
            GridTemplateComponent c = component(from.components.get(i), to.components.get(i), t);
            if (c == null) return discrete;
            out.add(c);
        }
        return new GridTemplate(out, discrete.names);
    }

    private static GridTemplateComponent component(GridTemplateComponent a, GridTemplateComponent b, float t) {
        if (a.isSingle() && b.isSingle()) {
            TrackSizingFunction track = track(a.getSingle(), b.getSingle(), t);
            return track == null ? null : GridTemplateComponent.single(track);
        }
        if (!a.isRepeat() || !b.isRepeat()) return null;
        GridRepetition x = a.getRepeat(), y = b.getRepeat();
        if (x.getType() != y.getType() || x.getCount() != y.getCount() || x.getTrackCount() != y.getTrackCount()) {
            return null;
        }
        List<TrackSizingFunction> tracks = new ArrayList<>(x.getTrackCount());
        for (int i = 0; i < x.getTrackCount(); i++) {
            TrackSizingFunction track = track(x.getTracks().get(i), y.getTracks().get(i), t);
            if (track == null) return null;
            tracks.add(track);
        }
        GridRepetition repeat = switch (x.getType()) {
            case AUTO_FILL -> GridRepetition.autoFill(tracks);
            case AUTO_FIT -> GridRepetition.autoFit(tracks);
            default -> GridRepetition.count(x.getCount(), tracks);
        };
        return GridTemplateComponent.repeat(repeat.named((t < 0.5f ? x : y).getLineNames()));
    }

    private static TrackSizingFunction track(TrackSizingFunction a, TrackSizingFunction b, float t) {
        if (a.getType() != b.getType()) return null;
        return switch (a.getType()) {
            case FIXED -> {
                LengthPercentage v = length(a.getLengthValue(), b.getLengthValue(), t);
                yield v == null ? null : TrackSizingFunction.fixed(v);
            }
            case FIT_CONTENT -> {
                LengthPercentage v = length(a.getFitContentArgument(), b.getFitContentArgument(), t);
                yield v == null ? null : TrackSizingFunction.fitContent(v);
            }
            case FLEX -> TrackSizingFunction.fr(a.getFlexValue() + (b.getFlexValue() - a.getFlexValue()) * t);
            case MINMAX -> {
                TrackSizingFunction min = track(a.getMinFunc(), b.getMinFunc(), t);
                TrackSizingFunction max = track(a.getMaxFunc(), b.getMaxFunc(), t);
                yield min == null || max == null ? null : TrackSizingFunction.minmax(min, max);
            }
            default -> a;
        };
    }

    private static LengthPercentage length(LengthPercentage a, LengthPercentage b, float t) {
        if (a == null || b == null) return null;
        float v = a.getValue() + (b.getValue() - a.getValue()) * t;
        if (a.isLength() && b.isLength()) return LengthPercentage.length(v);
        if (a.isPercent() && b.isPercent()) return LengthPercentage.percent(v);
        return a.equals(b) ? a : null;
    }
}
