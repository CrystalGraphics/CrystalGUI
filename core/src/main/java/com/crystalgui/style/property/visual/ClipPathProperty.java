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
                LengthPercent each = LengthPercent.lerp(p.corners().get(i), q.corners().get(i), t);
                corners.add(each);
            }
            LengthPercent radius = LengthPercent.lerp(p.round(), q.round(), t);
            return ClipPath.polygon(new ClipPath.Polygon(p.evenOdd(), corners, p.outlines(), null, radius)).in(from.box());
        }
        ClipPath.Ellipse a = from.ellipse(), b = to.ellipse();
        if (a != null || b != null) {
            if (a == null || b == null || a.circle() != b.circle() || a.radiusX() == null || b.radiusX() == null
                    || a.radiusY() == null || b.radiusY() == null) return t < 0.5f ? from : to;
            LengthPercent rx = LengthPercent.lerp(a.radiusX(), b.radiusX(), t), ry = LengthPercent.lerp(a.radiusY(), b.radiusY(), t);
            LengthPercent x = LengthPercent.lerp(a.centreX(), b.centreX(), t), y = LengthPercent.lerp(a.centreY(), b.centreY(), t);
            return ClipPath.ellipse(new ClipPath.Ellipse(a.circle(), rx, ry, a.extentX(), a.extentY(), x, y)).in(from.box());
        }
        // `inset()` and `rect()` measure from different sides, so there is nothing between them
        if (from.reading() != to.reading()) return t < 0.5f ? from : to;
        LengthPercent top = LengthPercent.lerp(from.top(), to.top(), t), right = LengthPercent.lerp(from.right(), to.right(), t);
        LengthPercent bottom = LengthPercent.lerp(from.bottom(), to.bottom(), t), left = LengthPercent.lerp(from.left(), to.left(), t);
        List<LengthPercent> radii = new ArrayList<>(8);
        for (int i = 0; i < 8; i++) {
            LengthPercent each = LengthPercent.lerp(from.round().radii().get(i), to.round().radii().get(i), t);
            radii.add(each);
        }
        return ClipPath.edges(from.reading(), top, right, bottom, left, new ClipPath.Corners(radii)).in(from.box());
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
