package com.crystalgui.style.property.visual.filter;

import com.crystalgraphics.api.paint.effect.CgFilter;
import com.crystalgui.render.image.CgUiImage;
import com.crystalgui.style.property.visual.shadow.Shadow;

import javax.annotation.Nullable;
import java.util.Locale;
import java.util.Objects;

/**
 * One computed CSS filter function: its amount, a drop shadow's {@link Shadow}, or a material.
 *
 * <pre>{@code
 * FilterFunction.blur(4f);                                                 // blur(4px)
 * FilterFunction.grayscale(1f);                                            // grayscale(1)
 * FilterFunction.hueRotate(90f);                                           // hue-rotate(90deg)
 * FilterFunction.dropShadow(Shadow.of(0f, 4f, 6f, 0f, 0x80000000, false)); // drop-shadow(0 4px 6px #00000080)
 * FilterFunction.dropShadow(Shadow.of(0f, 0f, 6f, 4f, 0xFFFFD700, false)); // drop-shadow(0 0 6px 4px gold)
 * FilterFunction.material(new CgUiImage.Material("mymod:glitch", "_Amount 1"));   // material(mymod:glitch, _Amount 1)
 * }</pre>
 *
 * <ul>
 *   <li>{@code amount} is a blur's sigma in pixels, a hue's degrees, or a fraction where 1 is 100%. It is held to the
 *       function's range: none but a hue is negative, and {@code grayscale}, {@code invert}, {@code opacity} and
 *       {@code sepia} stop at 1.</li>
 *   <li>A drop shadow's {@link Shadow#blur()} is its sigma, not the radius it is in {@code text-shadow}: use it as it
 *       is, never {@link Shadow#sigma()}. Its spread grows the shape before the blur, past CSS; its {@code inset} is ignored.</li>
 *   <li>A material is a {@code #domain ui} one of {@code Primitive Element}; its {@code Material { Reach }} is how far
 *       it draws past the element. It does nothing while it loads or where it fails.</li>
 * </ul>
 */
public record FilterFunction(Kind kind, float amount, @Nullable Shadow shadow,
                             @Nullable CgUiImage material) {

    /** The function, and the amount that changes nothing: what CSS interpolates from or to where a list has none. */
    public enum Kind {
        BLUR(0f, false), BRIGHTNESS(1f, false), CONTRAST(1f, false), DROP_SHADOW(0f, false), GRAYSCALE(0f, true),
        HUE_ROTATE(0f, false), INVERT(0f, true), OPACITY(1f, true), SATURATE(1f, false), SEPIA(0f, true),
        /** The element's picture drawn by a UI material. */
        MATERIAL(0f, false),
        /** {@code url(#id)}: a {@code filter} element of an {@code svg}. */
        REFERENCE(0f, false);

        final float neutral;
        /** Whether an amount past 1 means 1. */
        final boolean stopsAtOne;

        Kind(float neutral, boolean stopsAtOne) {
            this.neutral = neutral;
            this.stopsAtOne = stopsAtOne;
        }

        /** As CSS writes it: {@code hue-rotate}. */
        public String css() {
            return name().replace('_', '-').toLowerCase(Locale.ROOT);
        }
    }

    public FilterFunction {
        Objects.requireNonNull(kind, "kind");
        if ((kind == Kind.DROP_SHADOW) != (shadow != null)) {
            throw new IllegalArgumentException(kind + (shadow == null ? " takes a shadow" : " takes no shadow"));
        }
        if ((kind == Kind.MATERIAL || kind == Kind.REFERENCE) != (material != null)) {
            throw new IllegalArgumentException(kind + (material == null ? " takes a material" : " takes no material"));
        }
        if (!Float.isFinite(amount)) throw new IllegalArgumentException(kind + " of " + amount);
        if (kind != Kind.HUE_ROTATE) amount = Math.max(0f, amount);
        if (kind.stopsAtOne) amount = Math.min(1f, amount);
    }

    /** A Gaussian blur of {@code sigma} pixels. */
    public static FilterFunction blur(float sigma) {
        return of(Kind.BLUR, sigma);
    }

    /** 0 is black, 1 unchanged, more is brighter. */
    public static FilterFunction brightness(float amount) {
        return of(Kind.BRIGHTNESS, amount);
    }

    /** 0 is grey, 1 unchanged, more has more contrast. */
    public static FilterFunction contrast(float amount) {
        return of(Kind.CONTRAST, amount);
    }

    /** A shadow of everything the element draws, {@code shadow}'s blur its sigma. */
    public static FilterFunction dropShadow(Shadow shadow) {
        return new FilterFunction(Kind.DROP_SHADOW, 0f, Objects.requireNonNull(shadow, "shadow"), null);
    }

    /** The element's picture, after the functions before it, drawn by {@code material}. */
    public static FilterFunction material(CgUiImage material) {
        return new FilterFunction(Kind.MATERIAL, 0f, null, Objects.requireNonNull(material, "material"));
    }

    /** {@code url(#id)}: the {@code filter} of an {@code svg} with that id, for any element. */
    public static FilterFunction reference(String id) {
        return new FilterFunction(Kind.REFERENCE, 0f, null, CgUiImage.Picture.of("#" + Objects.requireNonNull(id, "id")));
    }

    /** The id in {@code url(#id)}, or null for any other function. */
    @Nullable
    public String referenceId() {
        String address = address();
        return address != null && address.startsWith("#") ? address.substring(1) : null;
    }

    /** A CSS {@code url()} as written, without its quotes; null for any other function. */
    @Nullable
    String address() {
        return kind == Kind.REFERENCE ? ((CgUiImage.Picture) material).path() : null;
    }

    /** CSS's {@code url()}: {@code #id} is an SVG filter element, and another file's is taken and does nothing. */
    static FilterFunction url(String address) {
        return new FilterFunction(Kind.REFERENCE, 0f, null, CgUiImage.Picture.of(address));
    }

    /** 0 is unchanged, 1 grey. */
    public static FilterFunction grayscale(float amount) {
        return of(Kind.GRAYSCALE, amount);
    }

    /** Every colour turned round the colour wheel: any number of degrees, either way. */
    public static FilterFunction hueRotate(float degrees) {
        return of(Kind.HUE_ROTATE, degrees);
    }

    /** 0 is unchanged, 1 inverted. */
    public static FilterFunction invert(float amount) {
        return of(Kind.INVERT, amount);
    }

    /** 0 is clear, 1 unchanged. */
    public static FilterFunction opacity(float amount) {
        return of(Kind.OPACITY, amount);
    }

    /** 0 is grey, 1 unchanged, more is more vivid. */
    public static FilterFunction saturate(float amount) {
        return of(Kind.SATURATE, amount);
    }

    /** 0 is unchanged, 1 sepia. */
    public static FilterFunction sepia(float amount) {
        return of(Kind.SEPIA, amount);
    }

    /** A function that is only its amount. */
    static FilterFunction of(Kind kind, float amount) {
        return new FilterFunction(kind, amount, null, null);
    }

    /** What stands in for {@code other} in a list that has no function there, to interpolate with it. */
    static FilterFunction neutralLike(FilterFunction other) {
        if (other.kind == Kind.REFERENCE) return other;
        return other.shadow == null ? of(other.kind, other.kind.neutral) : dropShadow(Shadow.neutralLike(other.shadow));
    }

    /** {@code a} accumulated with {@code b} (same kind): their amounts added from the amount that changes nothing. */
    static FilterFunction accumulate(FilterFunction a, FilterFunction b) {
        if (a.shadow != null) return dropShadow(Shadow.accumulate(a.shadow, b.shadow));
        return of(a.kind, a.amount + b.amount - a.kind.neutral);
    }

    /** Whether {@code accumulate} can combine this with {@code other}: one kind, no material, no reference. */
    boolean accumulatesWith(FilterFunction other) {
        return kind == other.kind && material == null && other.material == null
                && (shadow == null || other.shadow != null && shadow.inset() == other.shadow.inset());
    }

    /** Between two functions of one kind, held to its range. */
    static FilterFunction lerp(FilterFunction from, FilterFunction to, float t) {
        if (from.kind == Kind.REFERENCE) return t < 0.5f ? from : to;
        return from.shadow == null ? of(from.kind, from.amount + (to.amount - from.amount) * t)
                : dropShadow(Shadow.lerp(from.shadow, to.shadow, t));
    }

    /** Whether it is a material not loaded yet, which {@link #toCg} leaves out. */
    boolean isLoading() {
        if (material == null || kind == Kind.REFERENCE) return false;
        // A cross-fade's sides tell the canvas themselves
        CgFilter filter = MaterialFilterSource.filter(material);
        return filter.ops().get(0).source() instanceof MaterialFilterSource source && source.pending();
    }

    /** As CrystalGraphics draws it, {@code currentcolor} being {@code currentArgb}. */
    CgFilter toCg(int currentArgb) {
        return switch (kind) {
            case BLUR -> CgFilter.blur(amount);
            case BRIGHTNESS -> CgFilter.brightness(amount);
            case CONTRAST -> CgFilter.contrast(amount);
            case DROP_SHADOW -> CgFilter.dropShadow(shadow.x(), shadow.y(), shadow.blur(), shadow.blur(),
                    shadow.spread(), shadow.color().resolve(currentArgb));
            case GRAYSCALE -> CgFilter.grayscale(amount);
            case HUE_ROTATE -> CgFilter.hueRotate(amount);
            case INVERT -> CgFilter.invert(amount);
            case OPACITY -> CgFilter.opacity(amount);
            case SATURATE -> CgFilter.saturate(amount);
            case SEPIA -> CgFilter.sepia(amount);
            case REFERENCE -> CgFilter.NONE;
            case MATERIAL -> {
                CgFilter filter = MaterialFilterSource.filter(material);
                yield filter.ops().get(0).source() instanceof MaterialFilterSource source && source.definition() == null
                        ? CgFilter.NONE : filter;
            }
        };
    }
}
