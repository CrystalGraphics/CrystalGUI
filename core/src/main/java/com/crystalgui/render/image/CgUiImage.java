package com.crystalgui.render.image;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

import javax.annotation.Nullable;

import com.crystalgraphics.api.paint.CgPaint;
import com.crystalgraphics.api.paint.gradient.CgGradient;
import com.crystalgui.core.CrystalGuiCore;
import com.crystalgraphics.svg.SvgPicture;
import com.crystalgraphics.api.paint.CgColor;
import com.crystalgui.render.texture.asset.FileIconTheme;
import com.crystalgui.render.texture.asset.SystemIcons;

import dev.vfyjxf.taffy.style.CalcExpression;

/**
 * What a {@code background}, {@code overlay}, {@code mask} or {@code outline} holds: CSS's {@code <image>}. An
 * immutable value, compared by value, that writes itself back as the CSS it came from.
 *
 * <pre>{@code
 * element.generalStyle(g -> g.background(CgUiImage.color(0xFF203040)));
 * element.generalStyle(g -> g.overlay(CgUiImage.icon("crystalgui:files/folder")));        // follows the theme's variant
 * element.generalStyle(g -> g.background(CgUiImage.painted(new HueRing(hue))));    // drawn by hand
 * CgUiImage parsed = ImageValue.parse("linear-gradient(to right, #000, #FFF)");
 * String css = parsed.css();                                                       // the same text back
 * }</pre>
 *
 * <ul>
 *   <li>{@link #NONE} is CSS's {@code none}: nothing drawn.</li>
 *   <li>Every kind but {@link Paint} and an unnamed {@link Painted} has CSS; those two are built in Java and
 *       {@link #css} throws for them, naming the kind.</li>
 *   <li>A transition between two values interpolates where they allow it and cross-fades otherwise
 *       ({@link #interpolate}); one that names a material goes through that instead ({@link Change}).</li>
 * </ul>
 */
public sealed interface CgUiImage permits CgUiImage.None, CgUiImage.Color, CgUiImage.Gradient, CgUiImage.Grid,
        CgUiImage.Picture, CgUiImage.Sheet, CgUiImage.Icon, CgUiImage.Mark, CgUiImage.Painted, CgUiImage.Paint,
        CgUiImage.CrossFade, CgUiImage.Change, CgUiImage.Layers, CgUiImage.Material, CgUiImage.ImageSet, CgUiImage.Tiled,
        CgUiImage.Thumbnail {

    /** CSS's {@code none}. */
    None NONE = None.NONE;

    /** This value as CSS, which parses back to an equal value. */
    String css();

    /** Whether it covers any pixel at most once, so an element's opacity can fold into it rather than group it. */
    default boolean onePrimitive() {
        return true;
    }

    /** Whether it draws in the element's {@code color} ({@code currentColor}). */
    default boolean followsColor() {
        return false;
    }

    // ── Factories ─────────────────────────────────────────────────────────────

    static Color color(int argb) {
        return new Color(argb);
    }

    /** An icon by name, its light or dark drawing chosen by the theme when it is drawn. */
    static Icon icon(String name) {
        return new Icon(name, true, 0xFFFFFFFF, false, 0f, null);
    }

    /**
     * The icon named {@code name}, or null when its file is missing or CrystalGraphics cannot draw it: a typo is not
     * an invisible icon. Reads the file once (it is cached), so call it where an icon is chosen, not per frame.
     */
    @Nullable
    static Icon findIcon(@Nullable String name) {
        if (name == null || name.isEmpty()) return null;
        Icon icon = icon(name);
        if (SystemIcons.is(name)) return icon;
        try {
            return SvgPicture.of(icon.path(FileIconTheme.Variant.DARK)) != null ? icon : null;
        } catch (IllegalArgumentException refused) {
            CrystalGuiCore.LOGGER.warn("[svg] {} cannot be drawn: {}", name, refused.getMessage());
            return null;
        }
    }

    /** An SVG file, drawn as it is. */
    static Icon svg(String path) {
        return new Icon(path, false, 0xFFFFFFFF, false, 0f, null);
    }

    /**
     * A picture file on this computer as its own small icon, drawing {@code otherwise} until it has decoded, or if it
     * cannot. Set from Java; it has no CSS.
     *
     * <pre>{@code
     * long saved = Files.getLastModifiedTime(file).toMillis();
     * element.generalStyle(g -> g.background(CgUiImage.thumbnail(file.toString(), saved, CgUiImage.findIcon(icon))));
     * }</pre>
     *
     * <ul>
     *   <li>Cropped square from the middle, rounded by the element's corners, and decoded no larger than drawn. An
     *       SVG is drawn whole.</li>
     *   <li>Pass the file's modified time: a later one reads the file again.</li>
     *   <li>{@code image-animation: stopped} holds an animated one on its first frame.</li>
     * </ul>
     */
    static Thumbnail thumbnail(String path, long modified, CgUiImage otherwise) {
        return new Thumbnail(path, modified, otherwise);
    }

    static Mark mark(CgUiMark mark) {
        return new Mark(mark);
    }

    /** A painter set from Java; it has no CSS. */
    static Painted painted(CgUiPainter painter) {
        return new Painted(null, painter);
    }

    /** A CrystalGraphics paint set from Java; only a solid colour has CSS. */
    static Paint paint(CgPaint paint) {
        return new Paint(paint);
    }

    /** {@code layers} drawn first on top, as CSS stacks a comma list; one layer is itself. */
    static CgUiImage layers(List<CgUiImage> layers) {
        return layers.size() == 1 ? layers.get(0) : new Layers(layers);
    }

    /**
     * {@code from} at {@code 1 - t} and {@code to} at {@code t}: colours and like gradients mix, anything else
     * cross-fades.
     */
    static CgUiImage interpolate(CgUiImage from, CgUiImage to, float t) {
        if (t <= 0f) return from;
        if (t >= 1f) return to;
        if (from.equals(to)) return to;
        if (from instanceof Color a && to instanceof Color b) {
            return new Color(CgColor.lerpArgbPremultiplied(a.argb(), b.argb(), t));
        }
        if (from instanceof Gradient a && to instanceof Gradient b && a.sameShape(b)) return a.mix(b, t);
        // `none` is no image, so there is nothing to fade it with: it swaps halfway, as the web's does
        if (from == NONE && !(to instanceof Color) || to == NONE && !(from instanceof Color)) return t < 0.5f ? from : to;
        // A fade still running is the picture it is now, under the next one
        return new CrossFade(from, to, t);
    }

    // ── The kinds ─────────────────────────────────────────────────────────────

    /** Nothing. */
    enum None implements CgUiImage {
        NONE;

        @Override
        public String css() {
            return "none";
        }
    }

    /** {@link #thumbnail}. */
    record Thumbnail(String path, long modified, CgUiImage otherwise) implements CgUiImage {
        @Override
        public String css() {
            throw new UnsupportedOperationException("a thumbnail is set from Java: it has no CSS");
        }
    }

    /** A flat colour, straight {@code 0xAARRGGBB}. */
    record Color(int argb) implements CgUiImage {
        @Override
        public String css() {
            return CgColor.toHex(argb);
        }
    }

    /**
     * {@code material(<id>)}: a UI material paints it, its id as an asset names it, loaded at its first draw. Behind a
     * box ({@code background-image}, {@code overlay}, {@code outline}) a {@code Primitive Element} material over the
     * box, its UVs 0 to 1; on text ({@code fill-image}, {@code stroke-image}) a {@code Primitive Effect} one.
     *
     * <pre>{@code
     * .banner  { background-image: material(mymod:aurora); }
     * .inferno { fill-color: transparent; fill-image: material(mymod:fire); }
     * .badge   { background-image: material(mymod:neon, _Speed 2, _First var(--accent), GLOW on); }
     * }</pre>
     *
     * <pre>{@code
     * element.getStyle().backgroundImage(new CgUiImage.Material("mymod:neon", "_Speed 2, GLOW on"));
     * }</pre>
     *
     * <p>Arguments are {@code <name> <value>} pairs after the id: a property by the shader's name (a number, two or four
     * numbers, a colour, or {@code url()} of a resource for a sampler), a keyword {@code on} or {@code off}, or a
     * one-of's choice. They draw as a material file with {@code parent:} and those values would.</p>
     *
     * <ul>
     *   <li>Nothing is drawn until it has loaded; the element paints again then. A keyword set nothing built yet is
     *       built in the background and waited for the same way.</li>
     *   <li>An argument the material does not take is left out, with one warning; a name given twice refuses the whole
     *       declaration.</li>
     *   <li>As a {@code mask}, its alpha is read from what it draws, and it hides everything until it has loaded.</li>
     * </ul>
     */
    record Material(String id, String arguments) implements CgUiImage {
        public Material {
            Objects.requireNonNull(id, "id");
            if (MaterialArguments.pairs(arguments) == null) {
                throw new IllegalArgumentException("not <name> <value> pairs, each name once: " + arguments);
            }
        }

        /** The material as its file is. */
        public Material(String id) {
            this(id, "");
        }

        @Override
        public String css() {
            return arguments.isEmpty() ? "material(" + id + ")" : "material(" + id + ", " + arguments + ")";
        }
    }

    /**
     * CSS's {@code linear-gradient}, {@code radial-gradient} or {@code conic-gradient}. A corner direction, a radial's
     * extents and a centre in pixels depend on the box, so the paint is resolved for each box size it is drawn at
     * ({@link #paint}).
     */
    final class Gradient implements CgUiImage {

        /**
         * One colour at a fraction of the gradient's length, {@code NaN} spreading it evenly as CSS does; or, with
         * {@code pixels}, that many pixels along it. A {@code hint} is no colour: CSS's midpoint between the two beside
         * it, where they are half mixed. A {@code calc} of both units is worked out along the gradient's length instead.
         */
        public record Stop(float position, int argb, boolean pixels, boolean hint, @Nullable CalcExpression calc) {
            public Stop(float position, int argb) {
                this(position, argb, false, false, null);
            }

            public Stop(float position, int argb, boolean pixels) {
                this(position, argb, pixels, false, null);
            }

            /** This place, for another colour. */
            public Stop withArgb(int next) {
                return new Stop(position, next, pixels, hint, calc);
            }

            /** This place, as the midpoint between the colours beside it. */
            public Stop asHint() {
                return new Stop(position, 0, pixels, true, calc);
            }

            /** How far along a gradient {@code line} pixels long, as a fraction of it. */
            float along(float line) {
                // An unmeasured gradient asks with an endless line, which a sum cannot be worked out on
                if (calc != null) return calc.resolve(Math.min(line, 1e6f)) / Math.min(line, 1e6f);
                return pixels ? position / line : position;
            }
        }

        /** The positions and colours a gradient is drawn from, its hints and colour space written out as stops. */
        private record Ramp(float[] at, int[] argb) {
        }

        /** How many stops a hinted or mixed stretch is written as. */
        private static final int STRETCH = 16;

        /** CSS's {@code to <corner>}: its angle is the one whose perpendicular is the box's other diagonal. */
        public enum Corner { TOP_LEFT, TOP_RIGHT, BOTTOM_RIGHT, BOTTOM_LEFT }

        /** CSS's {@code <radial-extent>}: the side or corner the ending shape reaches. */
        public enum Extent { CLOSEST_SIDE, CLOSEST_CORNER, FARTHEST_SIDE, FARTHEST_CORNER }

        /**
         * Pixels, or a fraction of the box's width or height, and {@code offset} pixels past it:
         * {@code right 10px} is {@code new Length(1f, true, -10f)}.
         */
        public record Length(float value, boolean percent, float offset) {
            public static final Length CENTRE = new Length(0.5f, true);

            public Length(float value, boolean percent) {
                this(value, percent, 0f);
            }

            public float resolve(float reference) {
                return (percent ? value * reference : value) + offset;
            }

            /** Whether it is the same share of any box. */
            public boolean scales() {
                return percent && offset == 0f;
            }
        }

        /** A radial gradient's ending shape and centre; {@code sizeX} null takes the {@code extent}. */
        public record Radial(boolean circle, Extent extent, @Nullable Length sizeX, @Nullable Length sizeY,
                             Length centreX, Length centreY) {
            public static final Radial DEFAULT =
                    new Radial(false, Extent.FARTHEST_CORNER, null, null, Length.CENTRE, Length.CENTRE);
        }

        /**
         * {@code REPEATING} is CSS's {@code repeating-*-gradient()}. The others are gradients CSS does not have: {@code reflected-gradient()} (Photoshop's Reflected), {@code diamond-gradient()}
         * (its Diamond), and {@code distance-gradient()}, which text and pictures' effects run from the shape's edge
         * (Shape Burst) and a box draws as a linear one.
         */
        public enum Variant { NONE, REFLECTED, DIAMOND, DISTANCE, REPEATING }

        /** A conic gradient's start, in degrees clockwise from up, and its centre. */
        public record Conic(float fromDegrees, Length centreX, Length centreY) {
            public static final Conic DEFAULT = new Conic(0f, Length.CENTRE, Length.CENTRE);
        }

        private final float angle;
        @Nullable
        private final Corner corner;
        @Nullable
        private final Radial radial;
        @Nullable
        private final Conic conic;
        private final Variant variant;
        /** As written, positions {@code NaN} where CSS spreads them: what {@link #css} writes and equality compares. */
        private final List<Stop> declared;
        private final float[] positions;
        private final int[] colours;
        /** CSS's {@code in <space>}, as {@code color-mix()} writes one ({@code oklch longer hue}); null for sRGB. */
        @Nullable
        private final String space;
        /** Whether a stop is in pixels, so the positions depend on the box. */
        private final boolean measured;
        /** The last box's paint; not part of the value. */
        @Nullable
        private volatile Resolved resolved;

        private record Resolved(float width, float height, CgGradient paint) {
        }

        private Gradient(float angle, @Nullable Corner corner, @Nullable Radial radial, @Nullable Conic conic,
                         List<Stop> stops) {
            this(angle, corner, radial, conic, stops, Variant.NONE, null);
        }

        private Gradient(float angle, @Nullable Corner corner, @Nullable Radial radial, @Nullable Conic conic,
                         List<Stop> stops, Variant variant, @Nullable String space) {
            this.variant = variant;
            this.space = space;
            if (stops.size() < 2) throw new IllegalArgumentException("a gradient needs at least two stops");
            this.angle = Float.isNaN(angle) ? angle : ((angle % 360f) + 360f) % 360f;
            this.corner = corner;
            this.radial = radial;
            this.conic = conic;
            this.declared = List.copyOf(stops);
            boolean px = false;
            for (Stop stop : declared) px |= stop.calc() != null || stop.pixels() && stop.position() != 0f;
            this.measured = px;
            Ramp ramp = ramp(Float.MAX_VALUE);
            this.positions = ramp.at;
            this.colours = ramp.argb;
        }

        /** CSS's {@code in <space>}: colours mixed there between each pair of stops. */
        public Gradient in(String space) {
            return new Gradient(angle, corner, radial, conic, declared, variant, space);
        }

        /** Positions spread over a line {@code line} pixels long, a hinted or mixed stretch written out. */
        private Ramp ramp(float line) {
            float[] pos = spread(declared, line);
            boolean plain = space == null;
            for (Stop stop : declared) plain &= !stop.hint();
            if (plain) {
                int[] argb = new int[declared.size()];
                for (int i = 0; i < argb.length; i++) argb[i] = declared.get(i).argb();
                return new Ramp(pos, argb);
            }
            List<Stop> out = new ArrayList<>();
            out.add(new Stop(pos[0], declared.get(0).argb()));
            for (int from = 0, i = 1; i < declared.size(); i++) {
                if (declared.get(i).hint()) continue;
                float a = pos[from], b = pos[i];
                int first = declared.get(from).argb(), last = declared.get(i).argb();
                float half = i - from > 1 && b > a ? (pos[from + 1] - a) / (b - a) : 0.5f;
                if (half <= 0f) {
                    out.add(new Stop(a, last));
                } else if (half >= 1f) {
                    out.add(new Stop(b, first));
                } else if (b > a && (space != null || i - from > 1)) {
                    // CSS Images 4: a point p along is mixed p^(ln .5 / ln half) of the way. Sampled evenly in the mix,
                    // so the stops crowd where the colour moves fastest.
                    double power = Math.log(half) / Math.log(0.5);
                    for (int k = 1; k < STRETCH; k++) {
                        float t = k / (float) STRETCH;
                        out.add(new Stop(a + (b - a) * (float) Math.pow(t, power), mixed(first, last, t)));
                    }
                }
                out.add(new Stop(b, last));
                from = i;
            }
            float[] at = new float[out.size()];
            int[] argb = new int[out.size()];
            for (int i = 0; i < at.length; i++) {
                at[i] = out.get(i).position();
                argb[i] = out.get(i).argb();
            }
            return new Ramp(at, argb);
        }

        private int mixed(int first, int last, float t) {
            if (space == null) return CgColor.lerpArgbPremultiplied(first, last, t);
            return CgColor.cssArgb("color-mix(in " + space + ", " + CgColor.toHex(first) + ' '
                    + (100f - t * 100f) + "%, " + CgColor.toHex(last) + ' ' + t * 100f + "%)");
        }

        /** {@code linear-gradient(<angle>deg, ...)}: 0 to top, clockwise. */
        public static Gradient linear(float degrees, List<Stop> stops) {
            return new Gradient(degrees, null, null, null, stops);
        }

        /** {@code linear-gradient(to <corner>, ...)}. */
        public static Gradient linear(Corner corner, List<Stop> stops) {
            return new Gradient(Float.NaN, corner, null, null, stops);
        }

        /** {@code radial-gradient(...)}: the stops run from the centre out to the ending shape. */
        public static Gradient radial(Radial radial, List<Stop> stops) {
            return new Gradient(Float.NaN, null, radial, null, stops);
        }

        /** {@code conic-gradient(...)}: the stops run one clockwise turn round the centre, from its start. */
        public static Gradient conic(Conic conic, List<Stop> stops) {
            return new Gradient(Float.NaN, null, null, conic, stops);
        }

        public List<Stop> stops() {
            return declared;
        }

        /** Whether it reads the same whatever it spans: no corner, and no size or centre in pixels. */
        public boolean fitsAnySpan() {
            if (corner != null || measured) return false;
            if (radial != null && !(radial.centreX().scales() && radial.centreY().scales()
                    && (radial.sizeX() == null || radial.sizeX().scales())
                    && (radial.sizeY() == null || radial.sizeY().scales()))) {
                return false;
            }
            return conic == null || conic.centreX().scales() && conic.centreY().scales();
        }

        public Variant variant() {
            return variant;
        }

        /**
         * This gradient's stops as one of ours: from a linear one at an angle for {@code REFLECTED}, from a radial one
         * for {@code DIAMOND} (its centre kept, its size the box's half), from a plain linear one for {@code DISTANCE}.
         */
        public Gradient as(Variant variant) {
            return new Gradient(angle, corner, radial, conic, declared, variant, space);
        }

        /** Whether it is a {@code linear-gradient} at an angle or toward a side: one direction whatever the box. */
        public boolean linearAtAnAngle() {
            return radial == null && conic == null && corner == null && variant == Variant.NONE;
        }

        /** A linear gradient's angle in CSS degrees: 0 toward the top, 90 toward the right. NaN for any other. */
        public float angle() {
            return angle;
        }

        /** Each stop's position, 0 to 1, as CSS resolves them (unset ones spread evenly): a copy. */
        public float[] positions() {
            return positions.clone();
        }

        /** Each stop's colour, straight {@code 0xAARRGGBB}: a copy. */
        public int[] colours() {
            return colours.clone();
        }

        /** A length a paint can take: an infinite one far outside any box, a number that is none 0. */
        private static float clamped(float length) {
            return Float.isNaN(length) ? 0f : Math.max(-1e7f, Math.min(1e7f, length));
        }

        /** The gradient for a {@code width x height} box, remade only when the box changes what it is. */
        public CgGradient paint(float width, float height) {
            Resolved r = resolved;
            boolean anyBox = radial == null && corner == null && !measured
                    && (conic == null || conic.centreX().scales() && conic.centreY().scales());
            if (r != null && (anyBox || r.width == width && r.height == height)) return r.paint;
            // A box of no width or height draws nothing, and must not divide a centre into infinity
            width = Math.max(width, 1e-3f);
            height = Math.max(height, 1e-3f);
            CgGradient shape;
            // How long the gradient's line is over this box, for stops in pixels
            float line = 0f;
            if (variant == Variant.DIAMOND) {
                shape = CgGradient.diamond(radial.centreX().resolve(width) / width,
                        radial.centreY().resolve(height) / height, 0.5f, 0.5f);
            } else if (variant == Variant.REFLECTED) {
                shape = CgGradient.reflected(angleFor(width, height));
            } else if (radial != null) {
                // calc(infinity) is a place a sheet may write; a browser clamps it
                float cx = clamped(radial.centreX().resolve(width)), cy = clamped(radial.centreY().resolve(height));
                float[] radii = radii(width, height, cx, cy);
                line = radii[0];
                // A zero radius draws the last colour everywhere, as CSS does; the paint takes only positive radii
                shape = CgGradient.radial(cx / width, cy / height, Math.max(radii[0], 1e-3f) / width,
                        Math.max(radii[1], 1e-3f) / height);
            } else if (conic != null) {
                shape = CgGradient.conic(conic.centreX().resolve(width) / width, conic.centreY().resolve(height) / height,
                        conic.fromDegrees());
            } else {
                shape = CgGradient.linear(angleFor(width, height));
                double radians = Math.toRadians(angleFor(width, height));
                line = (float) (Math.abs(width * Math.sin(radians)) + Math.abs(height * Math.cos(radians)));
            }
            Ramp ramp = measured ? ramp(Math.max(line, 1e-3f)) : new Ramp(positions, colours);
            CgGradient paint = variant == Variant.REPEATING ? repeated(shape, ramp.at, ramp.argb)
                    : shape.stops(ramp.at, ramp.argb);
            resolved = new Resolved(width, height, paint);
            return paint;
        }

        /**
         * {@code shape} with the stretch between the first and last stop written out across it, as CSS repeats it.
         * Past a radial gradient's ending shape the last colour carries on. A stretch under 1/128 draws its last colour.
         */
        private CgGradient repeated(CgGradient shape, float[] positions, int[] colours) {
            int n = positions.length;
            float period = positions[n - 1] - positions[0];
            if (period < 1f / 128f) {
                return shape.stops(new float[]{0f, 1f}, new int[]{colours[n - 1], colours[n - 1]});
            }
            List<Stop> out = new ArrayList<>();
            float previous = 0f;
            int previousColour = 0;
            boolean any = false, done = false;
            for (int k = (int) Math.floor(-positions[0] / period) - 1; !done; k++) {
                for (int i = 0; i < n && !done; i++) {
                    float at = positions[i] + k * period;
                    if (any && at > 0f && previous < 0f) {
                        out.add(new Stop(0f, CgColor.lerpArgbPremultiplied(previousColour, colours[i], -previous / (at - previous))));
                    }
                    if (any && at >= 1f) {
                        float t = at == previous ? 1f : (1f - previous) / (at - previous);
                        out.add(new Stop(1f, CgColor.lerpArgbPremultiplied(previousColour, colours[i], t)));
                        done = true;
                    } else if (at >= 0f) {
                        out.add(new Stop(at, colours[i]));
                    }
                    previous = at;
                    previousColour = colours[i];
                    any = true;
                }
            }
            float[] at = new float[out.size()];
            int[] argb = new int[out.size()];
            for (int i = 0; i < at.length; i++) {
                at[i] = out.get(i).position();
                argb[i] = out.get(i).argb();
            }
            return shape.stops(at, argb);
        }

        /** The angle over a box: a declared one is itself; a corner's leaves the other diagonal at 50%. */
        public float angleFor(float width, float height) {
            if (corner == null) return angle;
            float diagonal = (float) Math.toDegrees(Math.atan2(height, width));
            return switch (corner) {
                case TOP_RIGHT -> diagonal;
                case BOTTOM_RIGHT -> 180f - diagonal;
                case BOTTOM_LEFT -> 180f + diagonal;
                case TOP_LEFT -> 360f - diagonal;
            };
        }

        /** The ending shape's radii in pixels: CSS Images 3 §3.5.2. */
        private float[] radii(float width, float height, float cx, float cy) {
            Radial r = Objects.requireNonNull(radial);
            if (r.sizeX() != null) {
                float rx = r.sizeX().resolve(width);
                return new float[]{rx, r.circle() || r.sizeY() == null ? rx : r.sizeY().resolve(height)};
            }
            float left = Math.abs(cx), right = Math.abs(width - cx), top = Math.abs(cy), bottom = Math.abs(height - cy);
            boolean closest = r.extent() == Extent.CLOSEST_SIDE || r.extent() == Extent.CLOSEST_CORNER;
            float sideX = closest ? Math.min(left, right) : Math.max(left, right);
            float sideY = closest ? Math.min(top, bottom) : Math.max(top, bottom);
            boolean toCorner = r.extent() == Extent.CLOSEST_CORNER || r.extent() == Extent.FARTHEST_CORNER;
            if (r.circle()) {
                float radius = toCorner ? (float) Math.hypot(sideX, sideY)
                        : closest ? Math.min(sideX, sideY) : Math.max(sideX, sideY);
                return new float[]{radius, radius};
            }
            if (!toCorner || sideX <= 0f || sideY <= 0f) return new float[]{sideX, sideY};
            // Through (sideX, sideY), keeping the side extent's aspect
            float rx = (float) Math.sqrt(2.0) * sideX;
            return new float[]{rx, rx * sideY / sideX};
        }

        boolean sameShape(Gradient other) {
            return variant == other.variant && Float.compare(angle, other.angle) == 0 && corner == other.corner
                    && Objects.equals(radial, other.radial) && Objects.equals(conic, other.conic)
                    && declared.size() == other.declared.size() && !measured && !other.measured
                    // Written-out stretches cannot slide into one another
                    && declared.size() == positions.length && other.declared.size() == other.positions.length;
        }

        /** Each stop mixed with {@code other}'s at {@code t}: one ramp sliding into another. */
        Gradient mix(Gradient other, float t) {
            List<Stop> stops = new ArrayList<>(declared.size());
            for (int i = 0; i < declared.size(); i++) {
                stops.add(new Stop(positions[i] + (other.positions[i] - positions[i]) * t,
                        CgColor.lerpArgbPremultiplied(colours[i], other.colours[i], t)));
            }
            return new Gradient(angle, corner, radial, conic, stops, variant, null);
        }

        /** CSS's rule for missing positions: first 0, last 1, the rest evenly between neighbours; never backwards. */
        private static float[] spread(List<Stop> in, float line) {
            float[] pos = new float[in.size()];
            for (int i = 0; i < pos.length; i++) pos[i] = in.get(i).along(line);
            if (Float.isNaN(pos[0])) pos[0] = 0f;
            if (Float.isNaN(pos[pos.length - 1])) pos[pos.length - 1] = 1f;
            for (int i = 1; i < pos.length - 1; ) {
                if (!Float.isNaN(pos[i])) {
                    i++;
                    continue;
                }
                int j = i;
                while (Float.isNaN(pos[j])) j++;
                float from = pos[i - 1], to = pos[j];
                for (int k = i; k < j; k++) pos[k] = from + (to - from) * (k - i + 1) / (j - i + 1);
                i = j;
            }
            for (int k = 1; k < pos.length; k++) pos[k] = Math.max(pos[k], pos[k - 1]);
            for (int k = 0; k < pos.length; k++) pos[k] = Math.max(0f, Math.min(1f, pos[k]));
            return pos;
        }

        @Override
        public String css() {
            String shape = radial != null ? "radial-gradient(" : conic != null ? "conic-gradient(" : "linear-gradient(";
            StringBuilder out = new StringBuilder(variant == Variant.NONE ? shape
                    : variant == Variant.REPEATING ? "repeating-" + shape
                    : variant.name().toLowerCase(Locale.ROOT) + "-gradient(");
            if (radial != null) {
                String head = radialCss(radial);
                if (!head.isEmpty()) out.append(head).append(", ");
            } else if (conic != null) {
                String head = conicCss(conic);
                if (!head.isEmpty()) out.append(head).append(", ");
            } else if (corner != null) {
                out.append("to ").append(corner.name().toLowerCase(Locale.ROOT).replace('_', ' ')).append(", ");
            } else if (angle != 180f) {
                out.append(number(angle)).append("deg, ");
            }
            if (space != null) {
                // After the shape's own words, or alone before the stops
                boolean shaped = out.charAt(out.length() - 1) != '(';
                if (shaped) out.setLength(out.length() - 2);
                out.append(shaped ? " in " : "in ").append(space).append(", ");
            }
            for (int i = 0; i < declared.size(); i++) {
                if (i > 0) out.append(", ");
                Stop s = declared.get(i);
                if (!s.hint()) {
                    out.append(CgColor.toHex(s.argb()));
                    if (Float.isNaN(s.position())) continue;
                    out.append(' ');
                }
                if (s.calc() != null) out.append(s.calc());
                else if (s.pixels()) out.append(number(s.position())).append("px");
                else out.append(percent(s.position())).append('%');
            }
            return out.append(')').toString();
        }

        private static String radialCss(Radial r) {
            List<String> words = new ArrayList<>();
            boolean impliedCircle = r.sizeX() != null && r.sizeY() == null;
            if (r.circle() != impliedCircle) words.add(r.circle() ? "circle" : "ellipse");
            if (r.sizeX() != null) {
                words.add(length(r.sizeX()));
                if (r.sizeY() != null) words.add(length(r.sizeY()));
            } else if (r.extent() != Extent.FARTHEST_CORNER) {
                words.add(r.extent().name().toLowerCase(Locale.ROOT).replace('_', '-'));
            }
            if (!r.centreX().equals(Length.CENTRE) || !r.centreY().equals(Length.CENTRE)) {
                words.add("at " + length(r.centreX()) + " " + length(r.centreY()));
            }
            return String.join(" ", words);
        }

        private static String conicCss(Conic c) {
            List<String> words = new ArrayList<>();
            if (c.fromDegrees() != 0f) words.add("from " + number(c.fromDegrees()) + "deg");
            if (!c.centreX().equals(Length.CENTRE) || !c.centreY().equals(Length.CENTRE)) {
                words.add("at " + length(c.centreX()) + " " + length(c.centreY()));
            }
            return String.join(" ", words);
        }

        private static String length(Length l) {
            if (l.offset() != 0f) {
                return "calc(" + percent(l.value()) + "%" + (l.offset() < 0f ? " - " : " + ") + number(Math.abs(l.offset())) + "px)";
            }
            return l.percent() ? percent(l.value()) + "%" : number(l.value()) + "px";
        }

        @Override
        public boolean equals(Object o) {
            return o instanceof Gradient g && variant == g.variant && Float.compare(angle, g.angle) == 0 && corner == g.corner
                    && Objects.equals(radial, g.radial) && Objects.equals(conic, g.conic) && declared.equals(g.declared)
                    && Objects.equals(space, g.space);
        }

        @Override
        public int hashCode() {
            return Objects.hash(angle, corner, radial, conic, declared, variant, space);
        }

        @Override
        public String toString() {
            return css();
        }
    }

    /**
     * {@code pattern(<url>[, <scale>][, <angle>][, <x> <y>][, fixed])}: ours, a picture repeated over a box, text or a
     * picture's effect, at its file's size times the scale, turned and shifted; {@code fixed} tiles it from the canvas,
     * as {@code background-attachment: fixed} holds a background. The picture is a whole file (CSS refuses an area, slices
     * or a tint), and the pattern has no natural size of its own.
     *
     * <pre>{@code
     * background-image: pattern(url(mymod:textures/scales.png), 0.5, 30deg);
     * }</pre>
     */
    record Tiled(Picture source, float scale, float angle, float phaseX, float phaseY, boolean fixed)
            implements CgUiImage {
        /** Clipped, with the border drawn over it: two draws that overlap. */
        @Override
        public boolean onePrimitive() {
            return false;
        }

        @Override
        public String css() {
            StringBuilder out = new StringBuilder("pattern(").append(source.css());
            if (scale != 1f) out.append(", ").append(scale);
            if (angle != 0f) out.append(", ").append(angle).append("deg");
            if (phaseX != 0f || phaseY != 0f) out.append(", ").append(phaseX).append("px ").append(phaseY).append("px");
            if (fixed) out.append(", fixed");
            return out.append(')').toString();
        }
    }

    /** {@code grid(cell, colour[, line width])}: a ruled grid, cells and lines in logical pixels. */
    record Grid(float cellX, float cellY, float lineWidth, int argb) implements CgUiImage {
        @Override
        public String css() {
            String cell = cellX == cellY ? number(cellX) : number(cellX) + " " + number(cellY);
            return "grid(" + cell + ", " + CgColor.toHex(argb) + (lineWidth == 1f ? "" : ", " + number(lineWidth)) + ")";
        }
    }

    /** How a nine-slice's edges and middle fill their span: CSS's {@code border-image-repeat}. */
    enum Repeat {
        STRETCH, REPEAT, ROUND, SPACE;

        public String css() {
            return name().toLowerCase(Locale.ROOT);
        }

        @Nullable
        public static Repeat parse(String keyword) {
            for (Repeat r : values()) if (r.css().equals(keyword)) return r;
            return null;
        }
    }

    /**
     * A texture: {@code image("path", ...)}, or a nine-slice {@code sprite("path", region, slices, ...)}.
     *
     * @param path       the texture's resource path
     * @param x          the region's left, in the reference size's pixels; with {@code w} 0, the whole texture
     * @param y          the region's top
     * @param w          the region's width, 0 for the whole texture
     * @param h          the region's height
     * @param slices     the nine-slice's left, top, right and bottom, null for a plain picture
     * @param repeatX    how a nine-slice's horizontal edges and middle fill their span
     * @param repeatY    the same down
     * @param tint       multiplied into the texture's colours
     * @param refW       the size the region and slices are written against, 0 for the texture's own (a resource pack
     *                   at another resolution keeps the same CSS)
     * @param refH       the same down
     * @param hollow     a nine-slice whose middle is not drawn
     * @param sliceScale the slices drawn at this many times their source size
     */
    record Picture(String path, int x, int y, int w, int h, @Nullable Slices slices, Repeat repeatX, Repeat repeatY,
                   int tint, int refW, int refH, boolean hollow, float sliceScale) implements CgUiImage {

        /** A nine-slice's insets from the region's sides. */
        public record Slices(int left, int top, int right, int bottom) {
        }

        /** {@code image("path")}: the whole texture, stretched. */
        public static Picture of(String path) {
            return new Picture(path, 0, 0, 0, 0, null, Repeat.STRETCH, Repeat.STRETCH, 0xFFFFFFFF, 0, 0, false, 1f);
        }

        public Picture region(int x, int y, int w, int h) {
            return new Picture(path, x, y, w, h, slices, repeatX, repeatY, tint, refW, refH, hollow, sliceScale);
        }

        public Picture slices(int left, int top, int right, int bottom) {
            return new Picture(path, x, y, w, h, new Slices(left, top, right, bottom), repeatX, repeatY, tint, refW, refH,
                    hollow, sliceScale);
        }

        public Picture repeat(Repeat x, Repeat y) {
            return new Picture(path, this.x, this.y, w, h, slices, x, y, tint, refW, refH, hollow, sliceScale);
        }

        public Picture tint(int argb) {
            return new Picture(path, x, y, w, h, slices, repeatX, repeatY, argb, refW, refH, hollow, sliceScale);
        }

        public Picture reference(int width, int height) {
            return new Picture(path, x, y, w, h, slices, repeatX, repeatY, tint, width, height, hollow, sliceScale);
        }

        public Picture hollow(boolean hollow) {
            return new Picture(path, x, y, w, h, slices, repeatX, repeatY, tint, refW, refH, hollow, sliceScale);
        }

        public Picture sliceScale(float scale) {
            return new Picture(path, x, y, w, h, slices, repeatX, repeatY, tint, refW, refH, hollow, scale);
        }

        @Override
        public String css() {
            if (hollow || sliceScale != 1f) {
                throw new IllegalStateException("a picture with a hollow middle or scaled slices was built in Java and"
                        + " has no CSS: " + path);
            }
            StringBuilder out = new StringBuilder(slices != null ? "sprite(" : "image(").append(quote(path));
            if (slices != null || w > 0) out.append(", ").append(quote(x + " " + y + " " + w + " " + h));
            if (slices != null) {
                out.append(", ").append(quote(slices.left() + " " + slices.top() + " " + slices.right() + " "
                        + slices.bottom()));
            }
            if (refW > 0) out.append(", ").append(quote(refW + " " + refH));
            if (slices != null && (repeatX != Repeat.STRETCH || repeatY != Repeat.STRETCH)) {
                out.append(", ").append(quote(repeatX == repeatY ? repeatX.css() : repeatX.css() + " " + repeatY.css()));
            }
            if (slices == null && tint != 0xFFFFFFFF) out.append(", ").append(CgColor.toHex(tint));
            return out.append(')').toString();
        }
    }

    /**
     * {@code asset("sheet", "element")}: a named entry of a sprite sheet ({@code ui/sprites/<sheet>.json}).
     *
     * @param sliceScale the entry's corners and tiles drawn at this many times the size the sheet says: an
     *                   {@code image-set()}'s option divides them by its resolution. Not written by {@link #css}
     */
    record Sheet(String sheet, String element, float sliceScale) implements CgUiImage {
        public Sheet(String sheet, String element) {
            this(sheet, element, 1f);
        }

        @Override
        public String css() {
            return "asset(" + quote(sheet) + ", " + quote(element) + ")";
        }
    }

    /**
     * An SVG: an icon by name ({@code icon("ns:name")}, its light or dark drawing chosen by the theme when drawn), or a
     * file by path. Fitted into its box and centred, never stretched.
     *
     * @param source       the icon's name, or the file's path
     * @param named        whether {@code source} is an icon name, resolved through the theme's variant
     * @param tint         what {@code currentColor} resolves to; white follows the element's {@code color}
     * @param monochrome   every colour in the file drawn in the tint: a silhouette
     * @param strokeHalfWidth a monochrome icon's stroke half-width in device pixels, 0 for the file's own
     * @param variant      a variant forced for this icon alone (an icon on an accented chip), or null for the theme's
     */
    record Icon(String source, boolean named, int tint, boolean monochrome, float strokeHalfWidth,
                @Nullable FileIconTheme.Variant variant) implements CgUiImage {

        public Icon tint(int argb) {
            return new Icon(source, named, argb, monochrome, strokeHalfWidth, variant);
        }

        public Icon monochrome(boolean monochrome) {
            return new Icon(source, named, tint, monochrome, strokeHalfWidth, variant);
        }

        public Icon strokeHalfWidth(float halfWidth) {
            return new Icon(source, named, tint, monochrome, halfWidth, variant);
        }

        public Icon variant(@Nullable FileIconTheme.Variant variant) {
            return new Icon(source, named, tint, monochrome, strokeHalfWidth, variant);
        }

        /** The file to draw where {@code themed} is the theme's drawing: a forced variant's own beats it. */
        public String path(FileIconTheme.Variant themed) {
            if (!named) return source;
            return FileIconTheme.toResourcePath(FileIconTheme.withVariant(source, variant != null ? variant : themed));
        }

        @Override
        public boolean onePrimitive() {
            return false;
        }

        /** An untinted icon takes the element's colour; a tinted one keeps its own. */
        @Override
        public boolean followsColor() {
            return tint == 0xFFFFFFFF && !SystemIcons.is(source);
        }

        @Override
        public String css() {
            if (!named && tint == 0xFFFFFFFF && !monochrome && strokeHalfWidth == 0f && variant == null) {
                return "url(" + quote(source) + ")";
            }
            if (!named || strokeHalfWidth != 0f || variant != null) {
                throw new IllegalStateException("an icon by path, with a stroke override or a forced variant was built"
                        + " in Java and has no CSS: " + source);
            }
            return "icon(" + quote(source) + (tint != 0xFFFFFFFF ? ", " + CgColor.toHex(tint) : "")
                    + (monochrome ? ", monochrome" : "") + ")";
        }
    }

    /** {@code shape("name")}: a built-in mark in the element's colour. */
    record Mark(CgUiMark mark) implements CgUiImage {
        @Override
        public boolean followsColor() {
            return true;
        }

        @Override
        public boolean onePrimitive() {
            return mark.name().startsWith("TRIANGLE");
        }

        @Override
        public String css() {
            return "shape(" + quote(mark.cssName()) + ")";
        }
    }

    /** A painter: {@code paint(name)} for one registered by name, or one set from Java (no name, no CSS). */
    record Painted(@Nullable String name, CgUiPainter painter, List<String> arguments) implements CgUiImage {

        public Painted(@Nullable String name, CgUiPainter painter) {
            this(name, painter, List.of());
        }

        @Override
        public boolean onePrimitive() {
            return painter.onePrimitive();
        }

        @Override
        public String css() {
            if (name == null) {
                throw new IllegalStateException("a " + painter.getClass().getSimpleName()
                        + " painter was set from Java and has no CSS; register it to write it as paint(name)");
            }
            return arguments.isEmpty() ? "paint(" + name + ")" : "paint(" + name + ", " + String.join(", ", arguments) + ")";
        }
    }

    /** A CrystalGraphics paint set from Java: filled into the box. Only a solid colour has CSS. */
    record Paint(CgPaint paint) implements CgUiImage {
        @Override
        public String css() {
            if (paint instanceof CgPaint.Solid solid && solid.intensity() == 1f) return CgColor.toHex(solid.argb());
            throw new IllegalStateException("a " + paint.getClass().getSimpleName() + " paint was set from Java and has"
                    + " no CSS");
        }
    }

    /** CSS's {@code cross-fade()}: {@code from} at {@code 1 - t} under {@code to} at {@code t}. */
    record CrossFade(CgUiImage from, CgUiImage to, float t) implements CgUiImage {
        @Override
        public boolean onePrimitive() {
            return false;
        }

        @Override
        public String css() {
            return "cross-fade(" + from.css() + " " + number((1f - t) * 100f) + "%, " + to.css() + ")";
        }
    }

    /**
     * {@code from} becoming {@code to}, {@code t} of the way, through a material: the value of a transition that names
     * one, as {@code transition: background-image 0.6s ease material(mymod:burn)}. Each end is drawn to a picture of
     * its own and the material mixes them; while it cannot draw, they cross-fade.
     *
     * <p>{@code t} is the eased progress as it is, past 0 or 1 where the easing overshoots. It has no CSS of its own:
     * {@link #css} writes the cross-fade it stands in for.</p>
     */
    record Change(CgUiImage from, CgUiImage to, float t, Material via) implements CgUiImage {
        @Override
        public boolean onePrimitive() {
            return false;
        }

        @Override
        public boolean followsColor() {
            return from.followsColor() || to.followsColor();
        }

        /** What it is where the material cannot draw. */
        public CrossFade faded() {
            return new CrossFade(from, to, Math.max(0f, Math.min(1f, t)));
        }

        @Override
        public String css() {
            return faded().css();
        }
    }

    /** A comma list, the first drawn on top. */
    record Layers(List<CgUiImage> layers) implements CgUiImage {
        public Layers {
            layers = List.copyOf(layers);
        }

        @Override
        public boolean onePrimitive() {
            return false;
        }

        @Override
        public String css() {
            StringBuilder out = new StringBuilder();
            for (CgUiImage layer : layers) {
                if (out.length() > 0) out.append(", ");
                out.append(layer.css());
            }
            return out.toString();
        }
    }

    /**
     * CSS's {@code image-set()}: one picture at several resolutions, the smallest at least the canvas's device scale
     * drawn, or the largest. Its natural size is the chosen image's divided by its resolution, as are a nine-slice's corners and tiles.
     *
     * <pre>{@code
     * background-image: image-set("hero.png" 1x, "hero@2x.png" 2x);
     * }</pre>
     */
    record ImageSet(List<Option> options) implements CgUiImage {

        /** One image and the device scale it is drawn for. */
        public record Option(CgUiImage image, float resolution) {
        }

        public ImageSet {
            if (options.isEmpty()) throw new IllegalArgumentException("image-set() of nothing");
            options = List.copyOf(options);
        }

        /** The option drawn at {@code deviceScale}. */
        public Option pick(float deviceScale) {
            Option best = null;
            for (Option option : options) {
                boolean covers = option.resolution >= deviceScale;
                if (best == null || (covers
                        ? best.resolution < deviceScale || option.resolution < best.resolution
                        : best.resolution < deviceScale && option.resolution > best.resolution)) {
                    best = option;
                }
            }
            return best;
        }

        @Override
        public boolean onePrimitive() {
            for (Option option : options) if (!option.image.onePrimitive()) return false;
            return true;
        }

        @Override
        public boolean followsColor() {
            for (Option option : options) if (option.image.followsColor()) return true;
            return false;
        }

        @Override
        public String css() {
            StringBuilder out = new StringBuilder("image-set(");
            for (int i = 0; i < options.size(); i++) {
                if (i > 0) out.append(", ");
                out.append(options.get(i).image.css()).append(' ').append(number(options.get(i).resolution)).append('x');
            }
            return out.append(')').toString();
        }
    }

    // ── Writing ───────────────────────────────────────────────────────────────

    /** A number as CSS writes it: no trailing {@code .0}. */
    static String number(float value) {
        if (value == (int) value) return Integer.toString((int) value);
        String s = Float.toString(value);
        return s.contains("E") ? String.format(Locale.ROOT, "%.4f", value) : s;
    }

    /** A fraction as a percentage, without the float's last digits: 0.3 is 30, not 30.000002. */
    static String percent(float fraction) {
        return number(Math.round(fraction * 1e6f) / 1e4f);
    }

    static String quote(String s) {
        return '"' + s + '"';
    }
}
