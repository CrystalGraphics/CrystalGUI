package com.crystalgui.style;

import com.crystalgui.style.property.layout.dimension.CalcSize;
import java.util.ArrayList;
import java.util.List;

import com.crystalgui.style.property.layout.grid.GridAuto;
import com.crystalgui.style.property.layout.grid.GridTemplate;
import com.crystalgui.style.property.layout.length.LPSize;
import dev.vfyjxf.taffy.geometry.TaffySize;
import dev.vfyjxf.taffy.style.CalcExpression;
import dev.vfyjxf.taffy.style.GridRepetition;
import dev.vfyjxf.taffy.style.GridTemplateComponent;
import dev.vfyjxf.taffy.style.LengthPercentage;
import dev.vfyjxf.taffy.style.LengthPercentageAuto;
import dev.vfyjxf.taffy.style.TaffyDimension;
import dev.vfyjxf.taffy.style.TrackSizingFunction;

/**
 * A computed length in CSS pixels as the engine lays it out: times the element's effective zoom, as Blink's
 * {@code CSSLengthResolver::ZoomedComputedPixels} ({@code css_length_resolver.cc:156}). Percentages, keywords and
 * {@code fr} are untouched; a {@code calc()} keeps its percentages and zooms its lengths.
 *
 * <pre>{@code
 * float zoom = computed.effectiveZoom();
 * bridge.setWidth(ZoomedLengths.of(computed.get(LayoutProperties.WIDTH), zoom));
 * }</pre>
 *
 * <ul>
 *   <li>Answers its argument itself at zoom 1, so an unzoomed document allocates nothing.</li>
 *   <li>Layout, paint and text read through here; {@link ComputedStyle#get} still answers what was written, as
 *       {@code getComputedStyle} does.</li>
 * </ul>
 */
public final class ZoomedLengths {

    private ZoomedLengths() {
    }

    public static LengthPercentageAuto of(LengthPercentageAuto value, float zoom) {
        if (zoom == 1f) return value;
        if (value.isLength()) return LengthPercentageAuto.length(value.getValue() * zoom);
        if (value.isCalc()) return LengthPercentageAuto.calc(calc(value.getCalcExpression(), zoom));
        return value;
    }

    public static LengthPercentage of(LengthPercentage value, float zoom) {
        if (zoom == 1f) return value;
        if (value.isLength()) return LengthPercentage.length(value.getValue() * zoom);
        if (value.isCalc()) return LengthPercentage.calc(calc(value.getCalcExpression(), zoom));
        return value;
    }

    public static TaffyDimension of(TaffyDimension value, float zoom) {
        // A calc-size() is laid out as its keyword, and pinned after: @see com.crystalgui.ui.box.BoxTree
        if (CalcSize.measures(value)) {
            return of(((CalcSize) value.getCalcExpression()).basis(), zoom);
        }
        // A calc-size() with no percentage in it is a length, and stays one where the containing block has no size
        if (CalcSize.is(value)) {
            float pixels = ((CalcSize) value.getCalcExpression()).calculation().resolve(0f, Float.NaN);
            if (!Float.isNaN(pixels)) return TaffyDimension.length(Math.max(0f, pixels) * zoom);
        }
        if (zoom == 1f) return value;
        if (value.isLength()) return TaffyDimension.length(value.getValue() * zoom);
        if (value.isCalc()) return TaffyDimension.calc(calc(value.getCalcExpression(), zoom));
        return value;
    }

    public static LPSize of(LPSize value, float zoom) {
        if (zoom == 1f) return value;
        return new LPSize(new TaffySize<>(of(value.size().width, zoom), of(value.size().height, zoom)), value.rowNormal(),
                value.columnNormal());
    }

    public static GridTemplate of(GridTemplate value, float zoom) {
        if (zoom == 1f || value.components().isEmpty()) return value;
        List<GridTemplateComponent> out = new ArrayList<>(value.components().size());
        for (GridTemplateComponent c : value.components()) {
            out.add(c.isSingle() ? GridTemplateComponent.single(of(c.getSingle(), zoom))
                    : GridTemplateComponent.repeat(of(c.getRepeat(), zoom)));
        }
        return new GridTemplate(out, value.names());
    }

    public static GridAuto of(GridAuto value, float zoom) {
        if (zoom == 1f || value.values().isEmpty()) return value;
        return new GridAuto(tracks(value.values(), zoom));
    }

    public static TrackSizingFunction of(TrackSizingFunction track, float zoom) {
        if (zoom == 1f) return track;
        return switch (track.getType()) {
            case FIXED -> TrackSizingFunction.fixed(of(track.getLengthValue(), zoom));
            case FIT_CONTENT -> TrackSizingFunction.fitContent(of(track.getFitContentArgument(), zoom));
            case MINMAX -> TrackSizingFunction.minmax(of(track.getMinFunc(), zoom), of(track.getMaxFunc(), zoom));
            default -> track;
        };
    }

    private static GridRepetition of(GridRepetition repeat, float zoom) {
        List<TrackSizingFunction> tracks = tracks(repeat.getTracks(), zoom);
        GridRepetition zoomed = switch (repeat.getType()) {
            case COUNT -> GridRepetition.count(repeat.getCount(), tracks);
            case AUTO_FILL -> GridRepetition.autoFill(tracks);
            case AUTO_FIT -> GridRepetition.autoFit(tracks);
        };
        return zoomed.named(repeat.getLineNames());
    }

    private static List<TrackSizingFunction> tracks(List<TrackSizingFunction> tracks, float zoom) {
        List<TrackSizingFunction> out = new ArrayList<>(tracks.size());
        for (TrackSizingFunction t : tracks) out.add(of(t, zoom));
        return out;
    }

    /**
     * A border or outline width in device pixels: zoomed, then whole pixels, at least one where it is any at all, as
     * Blink's {@code StyleBuilderConverter::ClampLineWidth} ({@code style_builder_converter.cc:1964}). A 1px border is
     * one sharp device pixel at 125 %, not a blurred 1.25.
     */
    public static float lineWidth(float css, float zoom) {
        float device = css * zoom;
        if (device > 0f && device < 1f) return 1f;
        return (float) Math.floor(Math.max(0f, device));
    }

    /** An outline offset in device pixels, snapped as Blink's {@code ConvertOutlineOffset}: whole pixels, sign kept. */
    public static float offset(float css, float zoom) {
        float device = Math.abs(css * zoom);
        float snapped = device > 0f && device < 1f ? 1f : (float) Math.floor(device);
        return css < 0f ? -snapped : snapped;
    }

    // calc() is linear in its basis (piecewise, under min/max/clamp), so its lengths scale and its percentages do not
    private static CalcExpression calc(CalcExpression expression, float zoom) {
        return basis -> zoom * expression.resolve(basis / zoom);
    }
}
