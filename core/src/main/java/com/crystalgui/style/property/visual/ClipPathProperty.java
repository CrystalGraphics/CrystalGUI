package com.crystalgui.style.property.visual;

import java.util.ArrayList;
import java.util.List;
import com.crystalgui.style.property.FontRelative;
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

    static ClipPath interpolate(ClipPath from, ClipPath to, float t) {
        if (from.isNone() || to.isNone() || from.box() != to.box() || from.ownsBox() || to.ownsBox()
                || from.shape() != null || to.shape() != null) {
            return t < 0.5f ? from : to;
        }
        if (from.polygon() != null || to.polygon() != null) {
            ClipPath.Polygon p = from.polygon(), q = to.polygon();
            if (p == null || q == null || p.evenOdd() != q.evenOdd() || p.corners().size() != q.corners().size()
                    || !p.outlines().equals(q.outlines())) {
                return t < 0.5f ? from : to;
            }
            List<LengthPercent> corners = new ArrayList<>(p.corners().size());
            for (int i = 0; i < p.corners().size(); i++) {
                LengthPercent each = lerp(p.corners().get(i), q.corners().get(i), t);
                if (each == null) return t < 0.5f ? from : to;
                corners.add(each);
            }
            LengthPercent radius = lerp(p.round(), q.round(), t);
            if (radius == null) return t < 0.5f ? from : to;
            return ClipPath.polygon(new ClipPath.Polygon(p.evenOdd(), corners, p.outlines(), null, radius)).in(from.box());
        }
        ClipPath.Ellipse a = from.ellipse(), b = to.ellipse();
        if (a != null || b != null) {
            if (a == null || b == null || a.circle() != b.circle() || a.radiusX() == null || b.radiusX() == null
                    || a.radiusY() == null || b.radiusY() == null) return t < 0.5f ? from : to;
            LengthPercent rx = lerp(a.radiusX(), b.radiusX(), t), ry = lerp(a.radiusY(), b.radiusY(), t);
            LengthPercent x = lerp(a.centreX(), b.centreX(), t), y = lerp(a.centreY(), b.centreY(), t);
            if (rx == null || ry == null || x == null || y == null) return t < 0.5f ? from : to;
            return ClipPath.ellipse(new ClipPath.Ellipse(a.circle(), rx, ry, a.extentX(), a.extentY(), x, y)).in(from.box());
        }
        // `inset()` and `rect()` measure from different sides, so there is nothing between them
        if (from.reading() != to.reading()) return t < 0.5f ? from : to;
        LengthPercent top = lerp(from.top(), to.top(), t), right = lerp(from.right(), to.right(), t);
        LengthPercent bottom = lerp(from.bottom(), to.bottom(), t), left = lerp(from.left(), to.left(), t);
        List<LengthPercent> radii = new ArrayList<>(8);
        for (int i = 0; i < 8; i++) {
            LengthPercent each = lerp(from.round().radii().get(i), to.round().radii().get(i), t);
            if (each == null) return t < 0.5f ? from : to;
            radii.add(each);
        }
        if (top == null || right == null || bottom == null || left == null) return t < 0.5f ? from : to;
        return ClipPath.edges(from.reading(), top, right, bottom, left, new ClipPath.Corners(radii)).in(from.box());
    }

    /** Null when the units differ: a px and a % have no one intermediate. */
    @Nullable
    private static LengthPercent lerp(LengthPercent from, LengthPercent to, float t) {
        // Zero is zero in either unit, so `0` against `50%` still eases
        boolean fromZero = from.value == 0f, toZero = to.value == 0f;
        if (from.percent != to.percent && !fromZero && !toZero) return null;
        boolean percent = fromZero ? to.percent : from.percent;
        float value = from.value + (to.value - from.value) * t;
        return percent ? LengthPercent.percent(value) : LengthPercent.px(value);
    }

    private static final class Value extends StyleValue<ClipPath> implements FontRelative<ClipPath> {
        private final String written;

        Value(String raw) {
            super(raw);
            written = raw;
        }

        @Override
        protected @Nullable ClipPath doCompute(String raw) {
            return ClipPath.parse(FontRelative.inPixels(raw, REFERENCE_FONT_SIZE));
        }

        @Override
        public boolean isFontRelative() {
            return FontRelative.mentionsEm(written);
        }

        @Override
        public ClipPath resolveAgainst(float fontSize) {
            return ClipPath.parse(FontRelative.inPixels(written, fontSize));
        }
    }
}
