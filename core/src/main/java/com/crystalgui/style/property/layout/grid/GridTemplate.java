package com.crystalgui.style.property.layout.grid;

import dev.vfyjxf.taffy.style.GridRepetition;
import dev.vfyjxf.taffy.style.GridTemplateComponent;
import dev.vfyjxf.taffy.style.LengthPercentage;
import dev.vfyjxf.taffy.style.SubgridLineNames;
import dev.vfyjxf.taffy.style.TrackSizingFunction;
import org.jetbrains.annotations.Nullable;

import com.crystalgui.style.property.layout.LengthMix;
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
        if (t == 0f || from.equals(to)) return from;
        if (t == 1f) return to;
        GridTemplate discrete = t < 0.5f ? from : to;
        if (from.subgrid != null || to.subgrid != null || from.components.size() != to.components.size()) return discrete;
        List<GridTemplateComponent> out = new ArrayList<>(from.components.size());
        for (int i = 0; i < from.components.size(); i++) {
            // A repeat() of another shape swaps the whole list
            GridTemplateComponent c = component(from.components.get(i), to.components.get(i), t);
            if (c == null) return discrete;
            out.add(c);
        }
        return new GridTemplate(out, discrete.names);
    }

    private static GridTemplateComponent component(GridTemplateComponent a, GridTemplateComponent b, float t) {
        if (a.isSingle() && b.isSingle()) return GridTemplateComponent.single(track(a.getSingle(), b.getSingle(), t));
        if (!a.isRepeat() || !b.isRepeat()) return null;
        GridRepetition x = a.getRepeat(), y = b.getRepeat();
        if (x.getType() != y.getType() || x.getCount() != y.getCount() || x.getTrackCount() != y.getTrackCount()) {
            return null;
        }
        List<TrackSizingFunction> tracks = new ArrayList<>(x.getTrackCount());
        for (int i = 0; i < x.getTrackCount(); i++) {
            TrackSizingFunction one = x.getTracks().get(i), other = y.getTracks().get(i);
            // A counted repeat() swaps such a track alone; auto-fill and auto-fit swap the whole list
            if ((x.getType() == GridRepetition.RepetitionType.AUTO_FILL || x.getType() == GridRepetition.RepetitionType.AUTO_FIT) && !blend(one, other)) {
                return null;
            }
            tracks.add(track(one, other, t));
        }
        return repeated(t < 0.5f ? x : y, tracks);
    }

    /** A {@code repeat()} of {@code tracks}, counted and named as {@code like} is. */
    private static GridTemplateComponent repeated(GridRepetition like, List<TrackSizingFunction> tracks) {
        GridRepetition repeat = switch (like.getType()) {
            case AUTO_FILL -> GridRepetition.autoFill(tracks);
            case AUTO_FIT -> GridRepetition.autoFit(tracks);
            default -> GridRepetition.count(like.getCount(), tracks);
        };
        return GridTemplateComponent.repeat(repeat.named(like.getLineNames()));
    }

    /**
     * {@code over} added to {@code under}, track by track: lengths, percentages and {@code fr}s are summed. Where the two
     * lists don't blend throughout, {@code over} replaces.
     */
    public static GridTemplate add(GridTemplate under, GridTemplate over) {
        if (under.subgrid != null || over.subgrid != null || !blendsThroughout(under, over)) return over;
        List<GridTemplateComponent> out = new ArrayList<>(over.components.size());
        for (int i = 0; i < over.components.size(); i++) {
            GridTemplateComponent a = under.components.get(i), b = over.components.get(i);
            if (a.isSingle()) {
                out.add(GridTemplateComponent.single(sum(a.getSingle(), b.getSingle())));
                continue;
            }
            GridRepetition x = a.getRepeat(), y = b.getRepeat();
            if (x.getType() != y.getType() || x.getCount() != y.getCount() || x.getTrackCount() != y.getTrackCount()) return over;
            List<TrackSizingFunction> tracks = new ArrayList<>(x.getTrackCount());
            for (int j = 0; j < x.getTrackCount(); j++) {
                TrackSizingFunction one = x.getTracks().get(j), other = y.getTracks().get(j);
                if (!blend(one, other)) return over;
                tracks.add(sum(one, other));
            }
            out.add(repeated(y, tracks));
        }
        return new GridTemplate(out, over.names);
    }

    private static TrackSizingFunction sum(TrackSizingFunction a, TrackSizingFunction b) {
        return switch (a.getType()) {
            case FIXED -> {
                LengthPercentage v = LengthMix.plus(a.getLengthValue(), b.getLengthValue());
                yield v == null ? b : TrackSizingFunction.fixed(v);
            }
            case FIT_CONTENT -> {
                LengthPercentage v = LengthMix.plus(a.getFitContentArgument(), b.getFitContentArgument());
                yield v == null ? b : TrackSizingFunction.fitContent(v);
            }
            case FLEX -> TrackSizingFunction.fr(a.getFlexValue() + b.getFlexValue());
            case MINMAX -> TrackSizingFunction.minmax(sum(a.getMinFunc(), b.getMinFunc()), sum(a.getMaxFunc(), b.getMaxFunc()));
            default -> b;
        };
    }

    /** Whether the two lists pair up, so that a transition between them runs: track for track, {@code repeat()}s of a shape. */
    public static boolean pairsUp(GridTemplate from, GridTemplate to) {
        if (from.subgrid != null || to.subgrid != null || from.components.size() != to.components.size()) return false;
        for (int i = 0; i < from.components.size(); i++) {
            GridTemplateComponent a = from.components.get(i), b = to.components.get(i);
            if (a.isSingle() && b.isSingle()) continue;
            if (!a.isRepeat() || !b.isRepeat()) return false;
            GridRepetition x = a.getRepeat(), y = b.getRepeat();
            if (x.getType() != y.getType() || x.getCount() != y.getCount() || x.getTrackCount() != y.getTrackCount()) return false;
            // An auto-fill or auto-fit with a track that does not blend swaps whole, so there is no transition
            if (x.getType() == GridRepetition.RepetitionType.AUTO_FILL || x.getType() == GridRepetition.RepetitionType.AUTO_FIT) {
                for (int j = 0; j < x.getTrackCount(); j++) {
                    if (!blend(x.getTracks().get(j), y.getTracks().get(j))) return false;
                }
            }
        }
        return true;
    }

    /**
     * Whether the line names agree and every track of one has something between it and its pair. Added or accumulated, two lists where one does
     * not swap whole, rather than track by track.
     */
    public static boolean blendsThroughout(GridTemplate from, GridTemplate to) {
        if (from.components.size() != to.components.size() || !from.names.equals(to.names)) return false;
        for (int i = 0; i < from.components.size(); i++) {
            GridTemplateComponent a = from.components.get(i), b = to.components.get(i);
            if (a.isSingle() != b.isSingle() || a.isSingle() && !blend(a.getSingle(), b.getSingle())) return false;
        }
        return true;
    }

    private static boolean blend(TrackSizingFunction a, TrackSizingFunction b) {
        if (a.getType() != b.getType()) return false;
        return a.getType() != TrackSizingFunction.Type.MINMAX
                || blend(a.getMinFunc(), b.getMinFunc()) && blend(a.getMaxFunc(), b.getMaxFunc());
    }

    /** A track between two, or whichever is nearer where there is nothing between them. None goes below zero. */
    private static TrackSizingFunction track(TrackSizingFunction a, TrackSizingFunction b, float t) {
        TrackSizingFunction nearer = t < 0.5f ? a : b;
        if (a.getType() != b.getType()) return nearer;
        return switch (a.getType()) {
            case FIXED -> {
                LengthPercentage v = length(a.getLengthValue(), b.getLengthValue(), t);
                yield v == null ? nearer : TrackSizingFunction.fixed(v);
            }
            case FIT_CONTENT -> {
                LengthPercentage v = length(a.getFitContentArgument(), b.getFitContentArgument(), t);
                yield v == null ? nearer : TrackSizingFunction.fitContent(v);
            }
            case FLEX -> TrackSizingFunction.fr(Math.max(0f, a.getFlexValue() + (b.getFlexValue() - a.getFlexValue()) * t));
            case MINMAX -> TrackSizingFunction.minmax(track(a.getMinFunc(), b.getMinFunc(), t),
                    track(a.getMaxFunc(), b.getMaxFunc(), t));
            default -> a;
        };
    }

    private static LengthPercentage length(LengthPercentage a, LengthPercentage b, float t) {
        LengthPercentage mixed = LengthMix.of(a, b, t);
        if (mixed == null || mixed.isCalc() || mixed.getValue() >= 0f) return mixed;
        return mixed.isPercent() ? LengthPercentage.percent(0f) : LengthPercentage.length(0f);
    }
}
