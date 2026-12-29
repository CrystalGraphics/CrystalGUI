package com.crystalgui.style.animation;

import com.crystalgui.style.property.visual.text.FontWeight;
import com.crystalgui.style.property.visual.svg.SvgProperties;
import com.crystalgui.style.property.layout.dimension.CalcSize;
import com.crystalgui.style.property.layout.LayoutProperties;
import com.crystalgui.style.property.visual.motion.OffsetPoint;
import com.crystalgui.style.property.visual.motion.OffsetPath;
import com.crystalgui.style.property.visual.LayerList;
import com.crystalgui.style.property.visual.DrawableFit;
import com.crystalgui.style.property.visual.DrawableAlign;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.layout.grid.GridTemplate;
import com.crystalgui.style.property.visual.ClipPath;
import com.crystalgui.style.property.visual.text.VerticalAlign;
import com.crystalgui.style.property.visual.ClipPathProperty;
import com.crystalgui.style.property.visual.compat.WebCompat;
import com.crystalgraphics.api.paint.effect.CgBackdropFilter;
import com.crystalgui.style.CssLength;
import com.crystalgui.style.property.visual.backdrop.BackdropFilterValue;
import com.crystalgui.style.property.visual.border.image.BorderImageSides;
import com.crystalgui.style.property.visual.border.image.BorderImageSlice;
import com.crystalgui.style.property.visual.motion.OffsetRotate;
import com.crystalgui.style.property.visual.text.font.FontVariations;
import com.crystalgui.style.property.visual.text.TextIndent;
import com.crystalgui.style.property.layout.LengthMix;
import com.crystalgui.style.property.visual.ScrollbarColor;
import com.crystalgui.style.property.visual.rule.GapDecoration;
import com.crystalgui.style.property.visual.rule.RuleList;
import com.crystalgui.style.property.visual.table.BorderSpacing;
import org.joml.AxisAngle4f;
import org.joml.Quaternionf;
import com.crystalgui.style.property.visual.text.font.FontSizeAdjust;
import com.crystalgui.style.property.visual.transform.TransformPartProperty;
import com.crystalgui.style.variable.TypedValue;
import com.crystalgui.style.variable.VariableProperty;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.StyleValue;
import com.crystalgui.style.property.visual.border.LengthPercent;
import com.crystalgui.style.property.visual.color.ColorProperty;
import com.crystalgui.style.property.visual.color.StyleColor;
import com.crystalgui.style.property.visual.filter.FilterList;
import com.crystalgui.style.property.visual.shadow.ShadowList;
import com.crystalgui.style.property.visual.transform.Transform;
import dev.vfyjxf.taffy.style.LengthPercentageAuto;
import dev.vfyjxf.taffy.style.TaffyDimension;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * {@code animation-composition}: how an animation's value combines with the one under it.
 *
 * <p>{@code add} puts the effect after the underlying value: numbers, lengths and colours sum, a list (transform,
 * filter, shadows) is joined. {@code accumulate} is the same for those, but two lists combine item by item where the
 * items are of one kind: {@code translate(10px)} under {@code translate(20px)} is {@code translate(30px)}, and
 * {@code scale(2)} under {@code scale(3)} is {@code scale(4)}. Anything else replaces.</p>
 */
final class Composition {

    enum Mode {
        REPLACE, ADD, ACCUMULATE;

        static Mode of(@Nullable String word) {
            if (word == null) return REPLACE;
            return switch (word.toLowerCase(Locale.ROOT)) {
                case "add" -> ADD;
                case "accumulate" -> ACCUMULATE;
                default -> REPLACE;
            };
        }
    }

    private Composition() {
    }

    static Object combine(Mode mode, StyleProperty<?> property, @Nullable Object under, Object over) {
        if (mode == Mode.REPLACE) return over;
        boolean accumulate = mode == Mode.ACCUMULATE;
        if (under == null) return over;
        // `perspective: none` adds nothing to a length, nor a length to it
        if (property == StylePropertyRegistry.PERSPECTIVE && ((Float) over == 0f || (Float) under == 0f)) return over;
        // Ratios blend in log space, so they add there too: by multiplying
        if (property == LayoutProperties.ASPECT_RATIO) {
            float a = (Float) under, b = (Float) over;
            return a > 0f && b > 0f ? (Object) (a * b) : over;
        }
        // A line height's number and its length (kept negative) have nothing to add
        if (property == StylePropertyRegistry.LINE_HEIGHT && (Float.isNaN((Float) over) || Float.isNaN((Float) under)
                || Math.copySign(1f, (Float) over) != Math.copySign(1f, (Float) under))) return over;
        // `column-count: auto` is kept as 0, and is no count to add to
        if (property == StylePropertyRegistry.COLUMN_COUNT && ((Integer) over == 0 || (Integer) under == 0)) return over;
        if (over instanceof Float f && under instanceof Float u) return u + f;
        if (over instanceof ClipPath d && under instanceof ClipPath u && d.reading() == ClipPath.Reading.RECT
                && u.reading() == ClipPath.Reading.RECT && d.autos() == u.autos() && d.top() != null && u.top() != null && inPixels(d) && inPixels(u)) {
            // An `auto` edge is that edge of the box in both, so it stays one
            return new ClipPath(edge(u.top(), d.top(), d, 0), edge(u.right(), d.right(), d, 1), edge(u.bottom(), d.bottom(), d, 2),
                    edge(u.left(), d.left(), d, 3), d.round(), null, null, d.reading(), null, d.box(), d.ownsBox(), null, d.autos());
        }
        if (over instanceof FontWeight d && under instanceof FontWeight u) {
            return FontWeight.of(Math.min(1000f, u.value() + d.value()));
        }
        if (over instanceof VerticalAlign d && under instanceof VerticalAlign u && d.length() != null && u.length() != null) {
            return new VerticalAlign(null, u.length().plus(d.length()));
        }
        if (over instanceof GridTemplate d && under instanceof GridTemplate u) return GridTemplate.add(u, d);
        if (over instanceof ClipPath d && under instanceof ClipPath u) {
            // Two rects with different `auto` edges have nothing to add
            if (d.reading() == ClipPath.Reading.RECT && u.reading() == ClipPath.Reading.RECT && d.autos() != u.autos()) return over;
            ClipPath sum = ClipPathProperty.add(u, d);
            return sum != null ? sum : over;
        }
        if (over instanceof FontVariations d && under instanceof FontVariations u) return FontVariations.add(u, d);
        if (property == WebCompat.SHAPE_MARGIN || property == WebCompat.COLUMN_HEIGHT || property == SvgProperties.BASELINE_SHIFT) return WebCompat.addPixels((String) under, (String) over);
        if (over instanceof TextIndent d && under instanceof TextIndent u && d.hanging() == u.hanging()
                && d.eachLine() == u.eachLine()) {
            return new TextIndent(u.amount().plus(d.amount()), d.hanging(), d.eachLine());
        }
        if (property == WebCompat.SHAPE_OUTSIDE) return WebCompat.addShape((String) under, (String) over);
        if (property instanceof TransformPartProperty) return part(property.name, accumulate, (Transform) under, (Transform) over);
        if (over instanceof Integer i && under instanceof Integer u && !(property instanceof ColorProperty)) return u + i;
        if (over instanceof CssLength d && under instanceof CssLength u && addable(u, d)) return plus(u, d);
        if (over instanceof BorderSpacing d && under instanceof BorderSpacing u && addable(u.x(), d.x()) && addable(u.y(), d.y())) {
            return new BorderSpacing(plus(u.x(), d.x()), plus(u.y(), d.y()));
        }
        if (over instanceof RuleList<?> d && under instanceof RuleList<?> u) return GapDecoration.add(u, d);
        if (over instanceof ScrollbarColor d && under instanceof ScrollbarColor u) return ScrollbarColor.add(u, d);
        // `auto` turns with the path, so one with it and one without have nothing to add
        if (over instanceof OffsetRotate d && under instanceof OffsetRotate u && u.auto() == d.auto()) {
            return new OffsetRotate(d.auto(), u.degrees() + d.degrees());
        }
        if (over instanceof FontSizeAdjust d && under instanceof FontSizeAdjust u && d.metric().equals(u.metric())
                && !Float.isNaN(d.value()) && !Float.isNaN(u.value())) {
            FontSizeAdjust sum = FontSizeAdjust.parse(d.metric() + " " + String.format(Locale.ROOT, "%.6f", u.value() + d.value()));
            return sum != null ? sum : over;
        }
        if (over instanceof BorderImageSides d && under instanceof BorderImageSides u && u.top().kind() == d.top().kind()
                && u.right().kind() == d.right().kind() && u.bottom().kind() == d.bottom().kind()
                && u.left().kind() == d.left().kind()) {
            return new BorderImageSides(side(u.top(), d.top()), side(u.right(), d.right()), side(u.bottom(), d.bottom()),
                    side(u.left(), d.left()));
        }
        if (over instanceof BorderImageSlice d && under instanceof BorderImageSlice u && !u.isNone() && !d.isNone()
                && u.fill() == d.fill() && u.top().percent() == d.top().percent() && u.right().percent() == d.right().percent()
                && u.bottom().percent() == d.bottom().percent() && u.left().percent() == d.left().percent()) {
            return new BorderImageSlice(offset(u.top(), d.top()), offset(u.right(), d.right()),
                    offset(u.bottom(), d.bottom()), offset(u.left(), d.left()), d.fill());
        }
        if (over instanceof DrawableAlign d && under instanceof DrawableAlign u) return sum(u, d);
        if (over instanceof DrawableAlign.Axis d && under instanceof DrawableAlign.Axis u) {
            return new DrawableAlign.Axis(u.factor() + d.factor(), u.offset() + d.offset());
        }
        if (over instanceof OffsetPoint d && under instanceof OffsetPoint u && d.at() != null && u.at() != null) {
            return new OffsetPoint(sum(u.at(), d.at()), false);
        }
        if (over instanceof DrawableFit d && under instanceof DrawableFit u && d.mode() == u.mode() && d.width() != null
                && u.width() != null && (d.height() == null) == (u.height() == null)) {
            return new DrawableFit(d.mode(), u.width().plus(d.width()),
                    d.height() == null ? null : u.height().plus(d.height()));
        }
        // Layer by layer onto the value added, which says how many there are; the one under repeats to fit
        if (over instanceof LayerList<?> d && under instanceof LayerList<?> u) {
            int count = d.values().size();
            List<Object> layers = new ArrayList<>(count);
            for (int i = 0; i < count; i++) layers.add(combine(mode, property, u.at(i), d.at(i)));
            return new LayerList<>(layers);
        }
        if (over instanceof OffsetPath d && under instanceof OffsetPath u && d.ray() != null && u.ray() != null
                && OffsetPath.pairsUp(u, d)) {
            return d.turned(u.ray().degrees());
        }
        // Adding filter lists puts one after the other; glass keeps the lens and fallback on top
        if (over instanceof CgBackdropFilter d && under instanceof CgBackdropFilter u) {
            return BackdropFilterValue.combine(u, d, accumulate);
        }
        if (property instanceof VariableProperty variable) {
            String sum = accumulate ? TypedValue.accumulate(variable.syntax, (String) under, (String) over)
                    : TypedValue.add(variable.syntax, (String) under, (String) over);
            return sum != null ? sum : over;
        }
        if (property instanceof ColorProperty && over instanceof Integer c && under instanceof Integer u) {
            return StyleColor.addArgb(u, c);
        }
        if (over instanceof StyleColor d && under instanceof StyleColor u) {
            StyleColor sum = StyleColor.add(u, d);
            return sum != null ? sum : over;
        }
        if (over instanceof Transform t && under instanceof Transform u) return accumulate ? accumulate(u, t) : add(u, t);
        if (over instanceof FilterList f && under instanceof FilterList u) {
            return accumulate ? FilterList.accumulate(u, f) : FilterList.concat(u, f);
        }
        if (over instanceof ShadowList f && under instanceof ShadowList u) {
            return accumulate ? ShadowList.accumulate(u, f) : ShadowList.concat(u, f);
        }
        if (over instanceof TaffyDimension d && under instanceof TaffyDimension u) {
            TaffyDimension sum = CalcSize.is(u) && CalcSize.is(d) ? sizes(u, d) : LengthMix.plus(u, d);
            return sum != null ? sum : over;
        }
        if (over instanceof LengthPercentageAuto d && under instanceof LengthPercentageAuto u) {
            LengthPercentageAuto sum = LengthMix.plus(u, d);
            return sum != null ? sum : over;
        }
        if (over instanceof LengthPercent d && under instanceof LengthPercent u) return u.plus(d);
        return over;
    }

    /** Two {@code calc-size()}s of one basis, their calculations added; null for two bases. */
    @Nullable
    private static TaffyDimension sizes(TaffyDimension under, TaffyDimension over) {
        CalcSize a = (CalcSize) under.getCalcExpression(), b = (CalcSize) over.getCalcExpression();
        if (!Objects.equals(a.basis(), b.basis())) return null;
        return TaffyDimension.calc(new CalcSize("calc-size-sum(" + a + ", " + b + ")", a.basis(),
                (px, container) -> a.calculation().resolve(px, container) + b.calculation().resolve(px, container),
                (int) Math.min((long) a.spread() + b.spread(), Integer.MAX_VALUE)));
    }

    /**
     * Whether the value is made of colours, which add after their blend rather than at each end of it: a channel past
     * 255 at both ends still counts towards the middle.
     */
    static boolean ofColours(StyleProperty<?> property, Object value) {
        return property instanceof ColorProperty || value instanceof StyleColor || value instanceof ScrollbarColor
                || value instanceof RuleList<?> list && list.first() instanceof StyleColor;
    }

    private static boolean addable(CssLength under, CssLength over) {
        return under.unit() == over.unit() && under.value() >= 0f && over.value() >= 0f;
    }

    private static CssLength plus(CssLength under, CssLength over) {
        return new CssLength(under.value() + over.value(), over.unit());
    }

    /** A length added to a size that is a keyword, or a keyword to a length: {@code calc-size(auto, size + 100px)}. */
    @Nullable
    static TaffyDimension onKeyword(StyleProperty<?> property, TaffyDimension one, TaffyDimension other) {
        String keyword = keyword(one), length = length(other);
        if (keyword == null || length == null) {
            keyword = keyword(other);
            length = length(one);
        }
        if (keyword == null || length == null) return null;
        // A maximum's `auto` is CSS's `none`, which has no size to add to
        if (keyword.equals("auto") && (property == LayoutProperties.MAX_WIDTH || property == LayoutProperties.MAX_HEIGHT)) return null;
        StyleValue<?> sum = property.valueParser.parse("calc-size(" + keyword + ", size + " + length + ")");
        return sum == null ? null : (TaffyDimension) sum.compute();
    }

    @Nullable
    private static String keyword(TaffyDimension size) {
        if (size.isLength() || size.isPercent() || size.isCalc()) return null;
        return size.getType().name().toLowerCase(Locale.ROOT).replace('_', '-');
    }

    @Nullable
    private static String length(TaffyDimension size) {
        return size.isLength() ? size.getValue() + "px" : size.isPercent() ? size.getValue() * 100f + "%" : null;
    }

    private static DrawableAlign sum(DrawableAlign under, DrawableAlign over) {
        return DrawableAlign.of(under.xFactor() + over.xFactor(), under.xOffset() + over.xOffset(),
                under.yFactor() + over.yFactor(), under.yOffset() + over.yOffset());
    }

    /** Whether every edge of it that is not {@code auto} is in pixels. */
    private static boolean inPixels(ClipPath rect) {
        return (!rect.top().percent || (rect.autos() & 1) != 0) && (!rect.right().percent || (rect.autos() & 2) != 0)
                && (!rect.bottom().percent || (rect.autos() & 4) != 0) && (!rect.left().percent || (rect.autos() & 8) != 0);
    }

    private static LengthPercent edge(LengthPercent under, LengthPercent over, ClipPath rect, int index) {
        return (rect.autos() & 1 << index) != 0 ? over : under.plus(over);
    }

    private static BorderImageSides.Side side(BorderImageSides.Side under, BorderImageSides.Side over) {
        return new BorderImageSides.Side(over.kind(), under.value() + over.value(), under.pixels() + over.pixels());
    }

    private static BorderImageSlice.Offset offset(BorderImageSlice.Offset under, BorderImageSlice.Offset over) {
        return new BorderImageSlice.Offset(under.value() + over.value(), over.percent());
    }

    /**
     * {@code translate}, {@code rotate} and {@code scale} are one function each, so adding combines them rather than
     * listing both. Adding scales multiplies them; accumulating adds what each is over 1.
     */
    private static Transform part(String property, boolean accumulate, Transform under, Transform over) {
        if (!accumulate && property.equals("scale") && under.ops().size() == 1 && over.ops().size() == 1) {
            Transform.Op a = under.ops().get(0), b = over.ops().get(0);
            if (a.kind() == b.kind() && a.kind() == Transform.Kind.SCALE) {
                return Transform.IDENTITY.then(Transform.Op.scale(a.fx() * b.fx(), a.fy() * b.fy()));
            }
        }
        if (property.equals("rotate") && under.ops().size() == 1 && over.ops().size() == 1) {
            return Transform.IDENTITY.then(rotations(under.ops().get(0), over.ops().get(0)));
        }
        if (!accumulate && property.equals("scale") && under.ops().size() == 2 && over.ops().size() == 2) {
            Transform.Op a = under.ops().get(0), b = over.ops().get(0), c = under.ops().get(1), d = over.ops().get(1);
            if (a.kind() == Transform.Kind.SCALE && b.kind() == Transform.Kind.SCALE && c.kind() == Transform.Kind.SCALE_Z
                    && d.kind() == Transform.Kind.SCALE_Z) {
                return Transform.IDENTITY.then(Transform.Op.scale(a.fx() * b.fx(), a.fy() * b.fy()))
                        .then(Transform.Op.scaleZ(c.fx() * d.fx()));
            }
        }
        return accumulate(under, over);
    }

    /** Two rotations as the one they come to, as CSS composes {@code rotate}. */
    private static Transform.Op rotations(Transform.Op under, Transform.Op over) {
        Transform.Op same = pair(under, over);
        if (same != null) return same;
        AxisAngle4f turn = new AxisAngle4f(turned(under).mul(turned(over)));
        return Transform.Op.rotate3d(turn.x, turn.y, turn.z, turn.angle);
    }

    private static Quaternionf turned(Transform.Op op) {
        Quaternionf turn = new Quaternionf();
        return switch (op.kind()) {
            case ROTATE_X -> turn.rotationX(op.fx());
            case ROTATE_Y -> turn.rotationY(op.fx());
            case ROTATE_AXIS -> turn.fromAxisAngleRad(op.lx().value, op.ly().value, op.fy(), op.fx());
            default -> turn.rotationZ(op.fx());
        };
    }

    private static Transform add(Transform under, Transform over) {
        Transform sum = under;
        for (Transform.Op op : over.ops()) sum = sum.then(op);
        return sum;
    }

    /** Items of one kind combine in place; where one does not pair, the lists are joined. */
    private static Transform accumulate(Transform under, Transform over) {
        List<Transform.Op> a = under.ops(), b = over.ops();
        List<Transform.Op> out = new ArrayList<>(Math.max(a.size(), b.size()));
        for (int i = 0; i < Math.max(a.size(), b.size()); i++) {
            if (i >= a.size()) {
                out.add(b.get(i));
            } else if (i >= b.size()) {
                out.add(a.get(i));
            } else {
                Transform.Op both = pair(a.get(i), b.get(i));
                // A matrix that cannot be taken apart has nothing to add its parts to
                if (both == null && a.get(i).kind() == Transform.Kind.MATRIX_3D && b.get(i).kind() == Transform.Kind.MATRIX_3D) return over;
                // From the first pair that does not match, the rest of each list is one matrix
                if (both == null) {
                    Transform.Op rest = Transform.Op.accumulatedMatrix(a.subList(i, a.size()), b.subList(i, b.size()));
                    if (rest == null) return over;
                    out.add(rest);
                    break;
                }
                out.add(both);
            }
        }
        Transform sum = Transform.IDENTITY;
        for (Transform.Op op : out) sum = sum.then(op);
        return sum;
    }

    @Nullable
    private static Transform.Op pair(Transform.Op a, Transform.Op b) {
        if (a.kind() != b.kind()) return null;
        switch (a.kind()) {
            case TRANSLATE:
                return Transform.Op.translate(a.lx().plus(b.lx()), a.ly().plus(b.ly()));
            case SCALE:
                return Transform.Op.scale(a.fx() + b.fx() - 1f, a.fy() + b.fy() - 1f);
            case SCALE_Z:
                return Transform.Op.scaleZ(a.fx() + b.fx() - 1f);
            case ROTATE:
                return Transform.Op.rotate(a.fx() + b.fx());
            case MATRIX_3D:
                return Transform.Op.accumulatedMatrix(a, b);
            case PERSPECTIVE:
                // Nearness adds, as it blends: the reciprocal of the distance, none being 0
                if (a.fx() == 0f || b.fx() == 0f) return a.fx() == 0f ? b : a;
                return Transform.Op.perspective(1f / (1f / a.fx() + 1f / b.fx()));
            case SKEW:
                // Two functions to CSS, which have their matrices accumulated
                if (a.skewAs() != b.skewAs()) return Transform.Op.accumulatedMatrix(a, b);
                return new Transform.Op(a.kind(), a.lx(), a.ly(), a.fx() + b.fx(), a.fy() + b.fy(), null, a.skewAs());
            case TRANSLATE_Z:
                return Transform.Op.translateZ(a.fx() + b.fx());
            case ROTATE_X:
                return Transform.Op.rotateX(a.fx() + b.fx());
            case ROTATE_Y:
                return Transform.Op.rotateY(a.fx() + b.fx());
            case ROTATE_AXIS:
                // The same axis turns further; another axis cannot be added without a matrix
                // Within rounding: an axis is kept at unit length, so 1 2 3 and 2 4 6 differ in the last bit
                if (Math.abs(a.lx().value - b.lx().value) > 1e-4f || Math.abs(a.ly().value - b.ly().value) > 1e-4f
                        || Math.abs(a.fy() - b.fy()) > 1e-4f) return null;
                return new Transform.Op(a.kind(), a.lx(), a.ly(), a.fx() + b.fx(), a.fy());
            default:
                return null;
        }
    }
}
