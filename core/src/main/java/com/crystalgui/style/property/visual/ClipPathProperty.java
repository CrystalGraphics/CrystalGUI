package com.crystalgui.style.property.visual;

import java.util.ArrayList;
import java.util.List;
import com.crystalgui.style.property.FontRelative;
import com.crystalgraphics.svg.parse.SvgPathData;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.StyleValue;
import com.crystalgui.style.property.visual.border.LengthPercent;

import javax.annotation.Nullable;

/** {@code clip-path}, transitionable between two insets. @see ClipPath */
public final class ClipPathProperty extends StyleProperty<ClipPath> {

    public ClipPathProperty(String name) {
        super(name, ClipPath.class, ClipPath.NONE, Value::new);
        setAllowTransition(true);
        setInterpolator(ClipPathProperty::interpolate);
    }

    /** {@code t} of the way between two shapes, or whichever is nearer where there is nothing between them. */
    public static ClipPath interpolate(ClipPath from, ClipPath to, float t) {
        ClipPath nearer = t < 0.5f ? from : to;
        if (from.shape() != null && to.polygon() != null || to.shape() != null && from.polygon() != null) {
            ClipPath one = from.asShape(), other = to.asShape();
            return pairsUp(one, other) && from.box() == to.box() && one.shape() != null && other.shape() != null
                    ? ClipPath.shape(one.shape().mix(other.shape(), t)).in(from.box()) : nearer;
        }
        if (!pairsUp(from, to) || from.box() != to.box()) return nearer;
        if (from.shape() != null) return ClipPath.shape(from.shape().mix(to.shape(), t)).in(from.box());
        ClipPath.Polygon p = from.polygon(), q = to.polygon();
        if (p != null) {
            if (p.path() != null) {
                // An end is itself, spaced as it was written
                if (t == 0f || t == 1f) return t == 0f ? from : to;
                // In absolute commands, so `h 20` and `H 70` of one place mix
                String data = ClipPath.spaced(SvgPathData.mix(ClipPath.absolute(p.path()), ClipPath.absolute(q.path()), t));
                ClipPath read = ClipPath.parse((p.evenOdd() ? "path(evenodd, \"" : "path(\"") + data + "\")");
                return read == null ? nearer : read.in(from.box());
            }
            List<LengthPercent> corners = new ArrayList<>(p.corners().size());
            for (int i = 0; i < p.corners().size(); i++) {
                corners.add(LengthPercent.lerp(p.corners().get(i), q.corners().get(i), t));
            }
            LengthPercent radius = atLeastZero(LengthPercent.lerp(p.round(), q.round(), t));
            return ClipPath.polygon(new ClipPath.Polygon(p.evenOdd(), corners, p.outlines(), null, radius)).in(from.box());
        }
        ClipPath.Ellipse a = from.ellipse(), b = to.ellipse();
        if (a != null) {
            LengthPercent rx = atLeastZero(LengthPercent.lerp(a.radiusX(), b.radiusX(), t));
            LengthPercent ry = atLeastZero(LengthPercent.lerp(a.radiusY(), b.radiusY(), t));
            LengthPercent x = LengthPercent.lerp(a.centreX(), b.centreX(), t), y = LengthPercent.lerp(a.centreY(), b.centreY(), t);
            return ClipPath.ellipse(new ClipPath.Ellipse(a.circle(), rx, ry, a.extentX(), a.extentY(), x, y)).in(from.box());
        }
        ClipPath one = from.asInset(), other = to.asInset();
        LengthPercent top = LengthPercent.lerp(one.top(), other.top(), t);
        LengthPercent right = LengthPercent.lerp(one.right(), other.right(), t);
        LengthPercent bottom = LengthPercent.lerp(one.bottom(), other.bottom(), t);
        LengthPercent left = LengthPercent.lerp(one.left(), other.left(), t);
        List<LengthPercent> radii = new ArrayList<>(8);
        for (int i = 0; i < 8; i++) {
            radii.add(atLeastZero(LengthPercent.lerp(one.round().radii().get(i), other.round().radii().get(i), t)));
        }
        return ClipPath.edges(ClipPath.Reading.INSET, top, right, bottom, left, new ClipPath.Corners(radii)).in(from.box());
    }

    /**
     * Two shapes of one kind in one box, added: centres, radii, corners and edges are summed.
     *
     * <pre>{@code
     * add(circle(100px at 25px 25%), circle(10px at 25px 75%))   // circle(110px at 50px 100%)
     * }</pre>
     *
     * <p>Null where there is nothing to add: two kinds, a radius that is a keyword, {@code path()} or {@code shape()}.</p>
     */
    @Nullable
    public static ClipPath add(ClipPath under, ClipPath over) {
        if (!pairsUp(under, over) || under.box() != over.box() || under.shape() != null || over.shape() != null
                || under.reading() != over.reading()
                // rect()'s auto is a percentage here; Composition sums one that is all pixels
                || over.reading() == ClipPath.Reading.RECT) {
            return null;
        }
        ClipPath.Polygon p = under.polygon(), q = over.polygon();
        if (p != null) {
            if (p.path() != null) return null;
            List<LengthPercent> corners = new ArrayList<>(p.corners().size());
            for (int i = 0; i < p.corners().size(); i++) corners.add(p.corners().get(i).plus(q.corners().get(i)));
            return ClipPath.polygon(new ClipPath.Polygon(q.evenOdd(), corners, q.outlines(), null,
                    p.round().plus(q.round()))).in(over.box());
        }
        ClipPath.Ellipse a = under.ellipse(), b = over.ellipse();
        if (a != null) {
            return ClipPath.ellipse(new ClipPath.Ellipse(b.circle(), a.radiusX().plus(b.radiusX()),
                    a.radiusY().plus(b.radiusY()), b.extentX(), b.extentY(), a.centreX().plus(b.centreX()),
                    a.centreY().plus(b.centreY()))).in(over.box());
        }
        List<LengthPercent> radii = new ArrayList<>(8);
        for (int i = 0; i < 8; i++) radii.add(under.round().radii().get(i).plus(over.round().radii().get(i)));
        return ClipPath.edges(over.reading(), under.top().plus(over.top()), under.right().plus(over.right()),
                under.bottom().plus(over.bottom()), under.left().plus(over.left()), new ClipPath.Corners(radii)).in(over.box());
    }

    /**
     * Whether two shapes are of a kind to blend, whatever box each is measured in: a transition between two such runs,
     * and only swaps where the boxes differ.
     */
    public static boolean pairsUp(ClipPath from, ClipPath to) {
        if (from.isNone() || to.isNone() || from.ownsBox() || to.ownsBox()) return false;
        // Nothing lies between an `auto` edge of `clip`'s and a length
        if (from.autos() != to.autos()) return false;
        if (from.shape() != null || to.shape() != null) {
            from = from.asShape();
            to = to.asShape();
            return from.shape() != null && to.shape() != null && from.shape().pairsUp(to.shape());
        }
        ClipPath.Polygon p = from.polygon(), q = to.polygon();
        if (p != null || q != null) {
            if (p == null || q == null || p.evenOdd() != q.evenOdd() || (p.path() == null) != (q.path() == null)) return false;
            // In absolute commands, as they are blended
            if (p.path() != null) return SvgPathData.mix(ClipPath.absolute(p.path()), ClipPath.absolute(q.path()), 0.5f) != null;
            return p.corners().size() == q.corners().size();
        }
        ClipPath.Ellipse a = from.ellipse(), b = to.ellipse();
        if (a != null || b != null) {
            return a != null && b != null && a.circle() == b.circle() && a.radiusX() != null && b.radiusX() != null
                    && a.radiusY() != null && b.radiusY() != null;
        }
        return true;
    }

    /** The border box is where {@code clip-path} measures anyway, so naming it says nothing. */
    private static ClipPath inItsBox(ClipPath read) {
        return read != null && !read.ownsBox() && read.box() == ClipPath.GeometryBox.BORDER_BOX ? read.in(null) : read;
    }

    private static LengthPercent atLeastZero(LengthPercent length) {
        // A calc()'s value is only its pixels: what it comes to is known where it is resolved
        return length.isCalc() || length.value >= 0f ? length : length.percent ? LengthPercent.percent(0f) : LengthPercent.px(0f);
    }

    private static final class Value extends StyleValue<ClipPath> implements FontRelative<ClipPath> {
        private final String written;

        Value(String raw) {
            super(raw);
            written = raw;
        }

        @Override
        protected @Nullable ClipPath doCompute(String raw) {
            return inItsBox(ClipPath.parse(FontRelative.inPixels(raw, REFERENCE_FONT_SIZE)));
        }

        @Override
        public boolean isFontRelative() {
            return FontRelative.mentionsEm(written);
        }

        @Override
        public ClipPath resolveAgainst(float fontSize) {
            return inItsBox(ClipPath.parse(FontRelative.inPixels(written, fontSize)));
        }
    }
}
