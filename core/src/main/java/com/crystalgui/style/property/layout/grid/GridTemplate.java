package com.crystalgui.style.property.layout.grid;

import dev.vfyjxf.taffy.style.GridRepetition;
import dev.vfyjxf.taffy.style.GridTemplateComponent;
import dev.vfyjxf.taffy.style.LengthPercentage;
import dev.vfyjxf.taffy.style.NamedGridLine;
import dev.vfyjxf.taffy.style.TrackSizingFunction;

import java.util.ArrayList;
import java.util.List;

/**
 * {@code grid-template-rows} / {@code -columns}: the tracks <b>in source order</b>, and the lines named
 * between them.
 *
 * <p>{@code components} is the whole template — a plain track is a
 * {@link GridTemplateComponent#single} and a {@code repeat(...)} is a repetition, in the order they
 * were written. That ordering is the thing to preserve: {@code 100px repeat(2, 1fr) 50px} is three
 * components and is not the same grid as {@code 100px 50px repeat(2, 1fr)}.</p>
 *
 * <p>It used to also carry a {@code simples} list of just the plain tracks, which was a lossy duplicate
 * of the same data — every reader that wanted the real template used the ordered list, Taffy included
 * ({@code gridTemplateRowsWithRepeat} takes precedence over its flat field), and the projection existed
 * only to be kept in step. A {@link NamedGridLine} carries the component index it sits before.</p>
 */
public record GridTemplate(List<GridTemplateComponent> components, List<NamedGridLine> names) {

    public GridTemplate {
        components = List.copyOf(components);
        names = List.copyOf(names);
    }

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
        if (from.components.size() != to.components.size()) return discrete;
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
        return GridTemplateComponent.repeat(switch (x.getType()) {
            case AUTO_FILL -> GridRepetition.autoFill(tracks);
            case AUTO_FIT -> GridRepetition.autoFit(tracks);
            default -> GridRepetition.count(x.getCount(), tracks);
        });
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
