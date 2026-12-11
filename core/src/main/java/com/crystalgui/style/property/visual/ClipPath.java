package com.crystalgui.style.property.visual;

import com.crystalgraphics.render.ui.svg.CgSvgPath;
import com.crystalgui.style.CssParsingUtil;
import com.crystalgui.style.property.visual.border.LengthPercent;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import javax.annotation.Nullable;

/**
 * CSS {@code clip-path}: what of a box and everything it hosts is drawn and takes the pointer.
 *
 * <pre>{@code
 * .panel  { clip-path: inset(0 0 0 0 round 8px); transition: clip-path 250ms ease-out; }
 * .shut   { clip-path: inset(0 0 50% 0 round 8px 8px 0 0); }
 * .badge  { clip-path: circle(closest-side); }
 * .gem    { clip-path: polygon(round 4px, 50% 0, 100% 50%, 50% 100%, 0 50%) content-box; }
 * .banner { clip-path: shape(from 0 0, hline to 100%, vline to 80%, curve to 0 80% with 50% 120%, close); }
 * }</pre>
 *
 * <p>The shapes are {@code inset()}, {@code rect()}, {@code xywh()}, {@code circle()}, {@code ellipse()},
 * {@code polygon()}, {@code path()} and {@code shape()}, each measured in the border box unless a box is named
 * beside it. A box named alone clips to that box with the element's own corners.</p>
 *
 * <ul>
 *   <li>Transitions between two shapes of one kind whose units agree (a zero agrees with either); anything else
 *       snaps, {@code none} and {@code shape()} included.</li>
 *   <li>The box's own stroked {@code outline} rings the clip rather than the box, with the clip's corners, so a
 *       panel revealed by its clip keeps its rim on every edge of what shows. The web's clips the outline away.</li>
 * </ul>
 *
 * @param top     null unless this is {@code inset()}, {@code rect()} or {@code xywh()}
 * @param round   their corners
 * @param box     the box the shape is measured in, or null for the border box
 * @param ownsBox a box named alone, whose corners are the element's
 * @param reference the id in {@code url(#id)}, a {@code clipPath} of an {@code svg}: only a shape inside one is clipped
 *                  by it, and {@link #isNone} holds for any other element
 */
public record ClipPath(@Nullable LengthPercent top, @Nullable LengthPercent right,
                       @Nullable LengthPercent bottom, @Nullable LengthPercent left, Corners round,
                       @Nullable Ellipse ellipse, @Nullable Polygon polygon, Reading reading,
                       @Nullable Shape shape, @Nullable GeometryBox box, boolean ownsBox, @Nullable String reference) {

    /** What the four lengths say: {@code inset()}'s distances from each side, or {@code rect()}'s or {@code xywh()}'s. */
    public enum Reading {
        INSET, RECT, XYWH
    }

    /**
     * The box a shape is measured in. SVG's names mean what CSS says they do for an element that is not SVG:
     * {@code fill-box} is the content box, {@code stroke-box} and {@code view-box} the border box.
     */
    public enum GeometryBox {
        BORDER_BOX, PADDING_BOX, CONTENT_BOX, MARGIN_BOX, HALF_BORDER_BOX;

        @Nullable
        static GeometryBox of(String word) {
            return switch (word) {
                case "border-box", "stroke-box", "view-box" -> BORDER_BOX;
                case "padding-box" -> PADDING_BOX;
                case "content-box", "fill-box" -> CONTENT_BOX;
                case "margin-box" -> MARGIN_BOX;
                case "half-border-box" -> HALF_BORDER_BOX;
                default -> null;
            };
        }

        @Override
        public String toString() {
            return name().toLowerCase(Locale.ROOT).replace('_', '-');
        }
    }

    /** Corner radii as {@code border-radius} writes them: across and down, from the top left clockwise. */
    public record Corners(List<LengthPercent> radii) {
        public static final Corners ZERO = new Corners(List.of(LengthPercent.ZERO, LengthPercent.ZERO,
                LengthPercent.ZERO, LengthPercent.ZERO, LengthPercent.ZERO, LengthPercent.ZERO,
                LengthPercent.ZERO, LengthPercent.ZERO));

        /** One radius everywhere. */
        public static Corners of(LengthPercent radius) {
            return new Corners(List.of(radius, radius, radius, radius, radius, radius, radius, radius));
        }

        public boolean isZero() {
            for (LengthPercent each : radii) {
                if (each.value != 0f) return false;
            }
            return true;
        }

        /** {@code <radius>{1,4} [/ <radius>{1,4}]}, or null. */
        @Nullable
        static Corners parse(String text) {
            String[] halves = text.split("/", -1);
            if (halves.length > 2) return null;
            LengthPercent[] across = four(words(halves[0]));
            LengthPercent[] down = halves.length == 2 ? four(words(halves[1])) : across;
            if (across == null || down == null) return null;
            List<LengthPercent> out = new ArrayList<>(8);
            for (int corner = 0; corner < 4; corner++) {
                out.add(across[corner]);
                out.add(down[corner]);
            }
            return new Corners(List.copyOf(out));
        }

        @Nullable
        private static LengthPercent[] four(String[] words) {
            if (words.length == 0 || words.length > 4) return null;
            LengthPercent[] read = new LengthPercent[words.length];
            for (int i = 0; i < words.length; i++) {
                read[i] = LengthPercent.parse(words[i]);
                if (read[i] == null || read[i].value < 0f) return null;
            }
            LengthPercent a = read[0], b = words.length > 1 ? read[1] : a;
            return new LengthPercent[]{a, b, words.length > 2 ? read[2] : a, words.length > 3 ? read[3] : b};
        }

        /** The {@code round ...} that reads back, or nothing for square corners. */
        String written() {
            if (isZero()) return "";
            if (equals(of(radii.get(0)))) return " round " + radii.get(0);
            StringBuilder out = new StringBuilder(" round");
            for (int i = 0; i < 8; i += 2) out.append(' ').append(radii.get(i));
            out.append(" /");
            for (int i = 1; i < 8; i += 2) out.append(' ').append(radii.get(i));
            return out.toString();
        }
    }

    /** Outlines in pixels: {@code points} as {@code x, y} pairs, outline {@code i} ending before {@code ends[i]}. */
    public record Outlines(float[] points, int[] ends, boolean evenOdd) {

        public boolean isEmpty() {
            return points.length == 0;
        }

        /** Whether {@code (x, y)} is inside, by the fill rule. */
        public boolean contains(float x, float y) {
            int winding = 0, from = 0;
            for (int to : ends) {
                for (int i = from; i < to; i += 2) {
                    int next = i + 2 < to ? i + 2 : from;
                    float x0 = points[i], y0 = points[i + 1], x1 = points[next], y1 = points[next + 1];
                    if (y0 <= y == y1 <= y) continue;
                    if (x0 + (y - y0) / (y1 - y0) * (x1 - x0) > x) winding += y1 > y0 ? 1 : -1;
                }
                from = to;
            }
            return evenOdd ? (winding & 1) != 0 : winding != 0;
        }
    }

    /**
     * {@code polygon()}, or {@code path()} flattened: corners as {@code x, y} pairs against the box, and the fill rule.
     *
     * @param round how far each corner of a {@code polygon()} is rounded
     * @param path  {@code path()}'s own data, or null for {@code polygon()}
     */
    public record Polygon(boolean evenOdd, List<LengthPercent> corners, List<Integer> outlines,
                          @Nullable String path, LengthPercent round) {

        /** Points a rounded corner is flattened to. */
        private static final int ARC = 8;

        /** One outline with sharp corners. */
        public Polygon(boolean evenOdd, List<LengthPercent> corners) {
            this(evenOdd, corners, List.of(0), null, LengthPercent.ZERO);
        }

        Outlines resolve(float width, float height) {
            float[] p = new float[corners.size()];
            for (int i = 0; i < p.length; i++) p[i] = corners.get(i).resolve(i % 2 == 0 ? width : height);
            int[] ends = new int[outlines.size()];
            for (int i = 0; i < ends.length; i++) ends[i] = i + 1 < ends.length ? outlines.get(i + 1) : p.length;
            float radius = round.resolve(width);
            if (radius <= 0f || path != null || p.length < 6) return new Outlines(p, ends, evenOdd);
            float[] rounded = rounded(p, radius);
            return new Outlines(rounded, new int[]{rounded.length}, evenOdd);
        }

        /** Each corner of one outline as an arc tangent to both its edges, no further than half way along either. */
        private static float[] rounded(float[] p, float radius) {
            int n = p.length / 2;
            float[] out = new float[n * (ARC + 1) * 2];
            int at = 0;
            for (int i = 0; i < n; i++) {
                float x = p[i * 2], y = p[i * 2 + 1];
                float ax = p[((i + n - 1) % n) * 2] - x, ay = p[((i + n - 1) % n) * 2 + 1] - y;
                float bx = p[((i + 1) % n) * 2] - x, by = p[((i + 1) % n) * 2 + 1] - y;
                float la = (float) Math.hypot(ax, ay), lb = (float) Math.hypot(bx, by);
                double angle = la <= 0f || lb <= 0f ? 0.0
                        : Math.acos(Math.max(-1.0, Math.min(1.0, (ax * bx + ay * by) / (la * (double) lb))));
                double tangent = Math.tan(angle / 2.0);
                double cut = angle < 1e-3 || angle > Math.PI - 1e-3 ? 0.0
                        : Math.min(radius / tangent, Math.min(la, lb) / 2.0);
                for (int step = 0; step <= ARC; step++) {
                    float t = step / (float) ARC;
                    if (cut <= 0.0) {
                        out[at++] = x;
                        out[at++] = y;
                        continue;
                    }
                    // A conic from one tangent point to the other, its weight the one that makes it a circle's arc
                    double w = Math.sin(angle / 2.0);
                    double sx = x + ax / la * cut, sy = y + ay / la * cut, ex = x + bx / lb * cut, ey = y + by / lb * cut;
                    double u = (1 - t) * (1 - t), v = 2 * w * t * (1 - t), e = t * t, sum = u + v + e;
                    out[at++] = (float) ((u * sx + v * x + e * ex) / sum);
                    out[at++] = (float) ((u * sy + v * y + e * ey) / sum);
                }
            }
            return out;
        }
    }

    /**
     * {@code shape()}: CSS's path commands, written as SVG path data once the box has a size.
     *
     * @param written the function as it was read, which reads back
     */
    public record Shape(String written, boolean evenOdd, List<Step> steps) {

        /** One SVG command letter and its numbers. */
        public record Step(char command, List<Number> numbers) {
        }

        /** A length against the width (0), height (1) or diagonal (2); or, with no length, a plain value. */
        public record Number(@Nullable LengthPercent length, int axis, float value) {
            float resolve(float width, float height) {
                if (length == null) return value;
                return length.resolve(axis == 0 ? width : axis == 1 ? height
                        : (float) Math.sqrt((width * width + height * height) / 2f));
            }
        }

        Outlines resolve(float width, float height) {
            StringBuilder data = new StringBuilder();
            for (Step step : steps) {
                data.append(step.command());
                for (Number number : step.numbers()) data.append(' ').append(number.resolve(width, height));
            }
            List<float[]> points = new ArrayList<>();
            List<Integer> ends = new ArrayList<>();
            for (CgSvgPath.Polyline line : CgSvgPath.parse(data.toString())) {
                if (line.points().size() < 2) continue;
                points.addAll(line.points());
                ends.add(points.size() * 2);
            }
            float[] p = new float[points.size() * 2];
            for (int i = 0; i < points.size(); i++) {
                p[i * 2] = points.get(i)[0];
                p[i * 2 + 1] = points.get(i)[1];
            }
            return new Outlines(p, ends.stream().mapToInt(Integer::intValue).toArray(), evenOdd);
        }

        /** {@code [nonzero | evenodd] from <x> <y>, <command>#}, or null. */
        @Nullable
        static Shape parse(String text) {
            List<String> parts = CssParsingUtil.splitTopLevelCommas(
                    text.substring("shape(".length(), text.length() - 1));
            if (parts.size() < 2) return null;
            String[] head = words(parts.get(0));
            boolean ruled = head.length > 0 && (head[0].equals("evenodd") || head[0].equals("nonzero"));
            int at = ruled ? 1 : 0;
            if (head.length != at + 3 || !head[at].equals("from")) return null;
            List<Step> steps = new ArrayList<>();
            List<Number> start = pair(head, at + 1);
            if (start == null) return null;
            steps.add(new Step('M', start));
            for (int i = 1; i < parts.size(); i++) {
                Step step = step(words(parts.get(i)));
                if (step == null) return null;
                steps.add(step);
            }
            return new Shape(text, ruled && head[0].equals("evenodd"), List.copyOf(steps));
        }

        @Nullable
        private static Step step(String[] w) {
            if (w.length == 1 && w[0].equals("close")) return new Step('Z', List.of());
            if (w.length < 3 || !w[1].equals("to") && !w[1].equals("by")) return null;
            boolean by = w[1].equals("by");
            return switch (w[0]) {
                case "move" -> positioned('M', by, w, 4);
                case "line" -> positioned('L', by, w, 4);
                case "hline" -> along('H', by, w, 0, "left", "right");
                case "vline" -> along('V', by, w, 1, "top", "bottom");
                case "curve" -> curve(by, w);
                case "smooth" -> smooth(by, w);
                case "arc" -> arc(by, w);
                default -> null;
            };
        }

        private static Step command(char letter, boolean by, List<Number> numbers) {
            return new Step(by ? Character.toLowerCase(letter) : letter, List.copyOf(numbers));
        }

        @Nullable
        private static Step positioned(char letter, boolean by, String[] w, int length) {
            if (w.length != length) return null;
            List<Number> to = pair(w, 2);
            return to == null ? null : command(letter, by, to);
        }

        @Nullable
        private static Step along(char letter, boolean by, String[] w, int axis, String start, String end) {
            if (w.length != 3) return null;
            LengthPercent length = by ? LengthPercent.parse(w[2]) : side(w[2], start, end);
            return length == null ? null : command(letter, by, List.of(new Number(length, axis, 0f)));
        }

        /** {@code curve to <p> with <c> [/ <c>]}: one control a quadratic, two a cubic. */
        @Nullable
        private static Step curve(boolean by, String[] w) {
            if (w.length != 7 && w.length != 10 || !w[4].equals("with") || w.length == 10 && !w[7].equals("/")) {
                return null;
            }
            List<Number> to = pair(w, 2), first = pair(w, 5), second = w.length == 10 ? pair(w, 8) : null;
            if (to == null || first == null || w.length == 10 && second == null) return null;
            List<Number> numbers = new ArrayList<>(first);
            if (second != null) numbers.addAll(second);
            numbers.addAll(to);
            return command(second != null ? 'C' : 'Q', by, numbers);
        }

        /** {@code smooth to <p> [with <c>]}: the previous curve's control mirrored. */
        @Nullable
        private static Step smooth(boolean by, String[] w) {
            if (w.length != 4 && (w.length != 7 || !w[4].equals("with"))) return null;
            List<Number> to = pair(w, 2), control = w.length == 7 ? pair(w, 5) : null;
            if (to == null || w.length == 7 && control == null) return null;
            List<Number> numbers = new ArrayList<>();
            if (control != null) numbers.addAll(control);
            numbers.addAll(to);
            return command(control != null ? 'S' : 'T', by, numbers);
        }

        /** {@code arc to <p> of <r> [<r>] [cw | ccw] [large | small] [rotate <angle>]}. */
        @Nullable
        private static Step arc(boolean by, String[] w) {
            if (w.length < 6 || !w[4].equals("of")) return null;
            List<Number> to = pair(w, 2);
            LengthPercent rx = LengthPercent.parse(w[5]);
            if (to == null || rx == null) return null;
            int at = 6;
            LengthPercent ry = at < w.length ? LengthPercent.parse(w[at]) : null;
            boolean two = ry != null;
            if (two) at++;
            float sweep = 0f, large = 0f, angle = 0f;
            while (at < w.length) {
                switch (w[at]) {
                    case "cw" -> sweep = 1f;
                    case "ccw" -> sweep = 0f;
                    case "large" -> large = 1f;
                    case "small" -> large = 0f;
                    case "rotate" -> {
                        if (++at >= w.length) return null;
                        Float read = degrees(w[at]);
                        if (read == null) return null;
                        angle = read;
                    }
                    default -> {
                        return null;
                    }
                }
                at++;
            }
            List<Number> numbers = new ArrayList<>();
            numbers.add(new Number(rx, two ? 0 : 2, 0f));
            numbers.add(new Number(two ? ry : rx, two ? 1 : 2, 0f));
            numbers.add(new Number(null, 0, angle));
            numbers.add(new Number(null, 0, large));
            numbers.add(new Number(null, 0, sweep));
            numbers.addAll(to);
            return command('A', by, numbers);
        }

        @Nullable
        private static Float degrees(String word) {
            String unit = word.endsWith("deg") ? "deg" : word.endsWith("grad") ? "grad" : word.endsWith("rad") ? "rad"
                    : word.endsWith("turn") ? "turn" : null;
            if (unit == null) return word.equals("0") ? 0f : null;
            try {
                float value = Float.parseFloat(word.substring(0, word.length() - unit.length()));
                return switch (unit) {
                    case "grad" -> value * 0.9f;
                    case "rad" -> (float) Math.toDegrees(value);
                    case "turn" -> value * 360f;
                    default -> value;
                };
            } catch (NumberFormatException malformed) {
                return null;
            }
        }

        @Nullable
        private static List<Number> pair(String[] w, int at) {
            if (at + 1 >= w.length) return null;
            LengthPercent x = side(w[at], "left", "right"), y = side(w[at + 1], "top", "bottom");
            return x == null || y == null ? null : List.of(new Number(x, 0, 0f), new Number(y, 1, 0f));
        }
    }

    /** How far a {@code circle()} or {@code ellipse()} with no length reaches. */
    public enum Extent {
        CLOSEST_SIDE, FARTHEST_SIDE, CLOSEST_CORNER, FARTHEST_CORNER;

        @Nullable
        static Extent of(String word) {
            return switch (word) {
                case "closest-side" -> CLOSEST_SIDE;
                case "farthest-side" -> FARTHEST_SIDE;
                case "closest-corner" -> CLOSEST_CORNER;
                case "farthest-corner" -> FARTHEST_CORNER;
                default -> null;
            };
        }

        public boolean farthest() {
            return this == FARTHEST_SIDE || this == FARTHEST_CORNER;
        }

        public boolean corner() {
            return this == CLOSEST_CORNER || this == FARTHEST_CORNER;
        }

        @Override
        public String toString() {
            return name().toLowerCase(Locale.ROOT).replace('_', '-');
        }
    }

    /** {@code circle()} or {@code ellipse()}: a centre, and each way a radius or, where it is null, an extent. */
    public record Ellipse(boolean circle, @Nullable LengthPercent radiusX, @Nullable LengthPercent radiusY,
                          Extent extentX, Extent extentY, LengthPercent centreX, LengthPercent centreY) {
    }

    /** {@code none}: nothing clipped. */
    public static final ClipPath NONE = new ClipPath(null, null, null, null, Corners.ZERO, null, null, Reading.INSET,
            null, null, false, null);

    public static ClipPath inset(LengthPercent top, LengthPercent right, LengthPercent bottom, LengthPercent left) {
        return inset(top, right, bottom, left, LengthPercent.ZERO);
    }

    public static ClipPath inset(LengthPercent top, LengthPercent right, LengthPercent bottom, LengthPercent left,
                                 LengthPercent round) {
        return edges(Reading.INSET, top, right, bottom, left, Corners.of(round));
    }

    /**
     * {@code rect()}: {@code top} and {@code bottom} measured down from the top edge, {@code right} and {@code left}
     * across from the left one. {@code xywh()} is read as {@code xywh(left top right bottom)}: a corner, then a size.
     */
    public static ClipPath edges(Reading reading, LengthPercent top, LengthPercent right, LengthPercent bottom,
                                 LengthPercent left, Corners round) {
        return new ClipPath(top, right, bottom, left, round, null, null, reading, null, null, false, null);
    }

    public static ClipPath ellipse(Ellipse ellipse) {
        return new ClipPath(null, null, null, null, Corners.ZERO, ellipse, null, Reading.INSET, null, null, false, null);
    }

    public static ClipPath polygon(Polygon polygon) {
        return new ClipPath(null, null, null, null, Corners.ZERO, null, polygon, Reading.INSET, null, null, false, null);
    }

    public static ClipPath shape(Shape shape) {
        return new ClipPath(null, null, null, null, Corners.ZERO, null, null, Reading.INSET, shape, null, false, null);
    }

    /** This shape measured in {@code box}. */
    public ClipPath in(@Nullable GeometryBox box) {
        return new ClipPath(top, right, bottom, left, round, ellipse, polygon, reading, shape, box, ownsBox, reference);
    }

    /** {@code url(#id)}: the {@code clipPath} of an {@code svg} with that id. */
    public static ClipPath reference(String id) {
        return new ClipPath(null, null, null, null, Corners.ZERO, null, null, Reading.INSET, null, null, false, id);
    }

    public boolean isNone() {
        return top == null && ellipse == null && polygon == null && shape == null;
    }

    /** Whether this is outlines of points rather than a rectangle or an ellipse. */
    public boolean isOutlined() {
        return polygon != null || shape != null;
    }

    /** The outlines over a {@code width x height} box, from its own top left; null unless {@link #isOutlined}. */
    @Nullable
    public Outlines outlines(float width, float height) {
        if (polygon != null) return polygon.resolve(width, height);
        return shape != null ? shape.resolve(width, height) : null;
    }

    /** {@code none}, a shape, a box, or a shape and a box, or null otherwise. */
    @Nullable
    public static ClipPath parse(String raw) {
        String written = raw.trim();
        if (written.equalsIgnoreCase("none")) return NONE;
        if (written.regionMatches(true, 0, "url(", 0, 4) && written.endsWith(")")) {
            String id = written.substring(4, written.length() - 1).trim().replace("\"", "").replace("'", "");
            return id.length() > 1 && id.startsWith("#") ? reference(id.substring(1)) : null;
        }
        GeometryBox box = null;
        String function = null;
        for (String part : CssParsingUtil.splitTopLevelSpaces(written)) {
            GeometryBox named = GeometryBox.of(part.toLowerCase(Locale.ROOT));
            if (named != null) {
                if (box != null) return null;
                box = named;
            } else {
                if (function != null || !part.endsWith(")")) return null;
                function = part;
            }
        }
        if (function == null) {
            if (box == null) return null;
            LengthPercent zero = LengthPercent.ZERO;
            return new ClipPath(zero, zero, zero, zero, Corners.ZERO, null, null, Reading.INSET, null, box, true, null);
        }
        ClipPath read = function(function);
        return read == null || box == null ? read : read.in(box);
    }

    @Nullable
    private static ClipPath function(String written) {
        // Before lowercasing: a path's commands mean different things in each case
        if (written.regionMatches(true, 0, "path(", 0, 5)) return outline(written.substring(5, written.length() - 1));
        String text = written.toLowerCase(Locale.ROOT);
        if (text.startsWith("circle(")) return round(true, text.substring(7, text.length() - 1));
        if (text.startsWith("ellipse(")) return round(false, text.substring(8, text.length() - 1));
        if (text.startsWith("polygon(")) return corners(text.substring(8, text.length() - 1));
        if (text.startsWith("shape(")) {
            Shape shape = Shape.parse(text);
            return shape == null ? null : shape(shape);
        }
        Reading reading = text.startsWith("inset(") ? Reading.INSET : text.startsWith("rect(") ? Reading.RECT
                : text.startsWith("xywh(") ? Reading.XYWH : null;
        if (reading == null) return null;
        String body = text.substring(text.indexOf('(') + 1, text.length() - 1).trim();
        Corners round = Corners.ZERO;
        int at = body.indexOf("round");
        if (at >= 0) {
            round = Corners.parse(body.substring(at + "round".length()));
            if (round == null) return null;
            body = body.substring(0, at).trim();
        }
        String[] parts = words(body);
        if (parts.length == 0 || parts.length > 4 || reading != Reading.INSET && parts.length != 4) return null;
        LengthPercent[] values = new LengthPercent[parts.length];
        for (int i = 0; i < parts.length; i++) {
            // `rect()`'s `auto` is that edge of the box: top and left at 0, right and bottom at the far side
            values[i] = reading == Reading.RECT && parts[i].equals("auto")
                    ? LengthPercent.percent(i == 1 || i == 2 ? 1f : 0f) : LengthPercent.parse(parts[i]);
            if (values[i] == null) return null;
        }
        LengthPercent top = values[0];
        LengthPercent right = parts.length > 1 ? values[1] : top;
        LengthPercent bottom = parts.length > 2 ? values[2] : top;
        LengthPercent left = parts.length > 3 ? values[3] : right;
        // `xywh()` is written x, y, width, height
        if (reading == Reading.XYWH) return edges(reading, values[1], values[2], values[3], values[0], round);
        return edges(reading, top, right, bottom, left, round);
    }

    /** {@code text} split at its spaces, those inside a {@code calc()} aside. */
    private static String[] words(String text) {
        return CssParsingUtil.splitFunctionList(text.trim()).toArray(new String[0]);
    }

    /** {@code [nonzero | evenodd,] "<SVG path data>"}, in pixels from the box's top left. */
    @Nullable
    private static ClipPath outline(String body) {
        int quote = body.indexOf('"') >= 0 ? body.indexOf('"') : body.indexOf('\'');
        if (quote < 0 || !body.trim().endsWith(String.valueOf(body.charAt(quote)))) return null;
        String before = body.substring(0, quote).replace(",", "").trim().toLowerCase(Locale.ROOT);
        if (!before.isEmpty() && !before.equals("evenodd") && !before.equals("nonzero")) return null;
        String data = body.substring(quote + 1, body.lastIndexOf(body.charAt(quote)));
        List<LengthPercent> corners = new ArrayList<>();
        List<Integer> outlines = new ArrayList<>();
        for (CgSvgPath.Polyline line : CgSvgPath.parse(data)) {
            if (line.points().size() < 2) continue;
            outlines.add(corners.size());
            for (float[] point : line.points()) {
                corners.add(LengthPercent.px(point[0]));
                corners.add(LengthPercent.px(point[1]));
            }
        }
        return corners.isEmpty() ? null : polygon(new Polygon(before.equals("evenodd"), List.copyOf(corners),
                List.copyOf(outlines), data, LengthPercent.ZERO));
    }

    /** {@code [nonzero | evenodd] [round <radius>], <x> <y>, <x> <y>, ...}. */
    @Nullable
    private static ClipPath corners(String body) {
        List<String> parts = CssParsingUtil.splitTopLevelCommas(body);
        if (parts.isEmpty()) return null;
        int first = 0;
        boolean evenOdd = false;
        LengthPercent round = LengthPercent.ZERO;
        String[] head = words(parts.get(0));
        if (head.length > 0 && (head[0].equals("evenodd") || head[0].equals("nonzero") || head[0].equals("round"))) {
            first = 1;
            int at = 0;
            if (!head[0].equals("round")) evenOdd = head[at++].equals("evenodd");
            if (at < head.length) {
                if (head.length != at + 2 || !head[at].equals("round")) return null;
                // A length: CSS takes no percentage here
                round = head[at + 1].contains("%") ? null : LengthPercent.parse(head[at + 1]);
                if (round == null || round.value < 0f) return null;
            }
        }
        List<LengthPercent> corners = new ArrayList<>();
        for (int i = first; i < parts.size(); i++) {
            String[] pair = words(parts.get(i));
            if (pair.length != 2) return null;
            for (String each : pair) {
                LengthPercent length = LengthPercent.parse(each);
                if (length == null) return null;
                corners.add(length);
            }
        }
        return corners.isEmpty() ? null
                : polygon(new Polygon(evenOdd, List.copyOf(corners), List.of(0), null, round));
    }

    /** {@code [<radius> [<radius>]] [at <position>]}, a radius a length, a percentage or an extent keyword. */
    @Nullable
    private static ClipPath round(boolean circle, String body) {
        String[] words = words(body);
        int at = 0;
        while (at < words.length && !words[at].equals("at")) at++;
        if (at > (circle ? 1 : 2)) return null;
        LengthPercent[] radius = new LengthPercent[2];
        Extent[] extent = {Extent.CLOSEST_SIDE, Extent.CLOSEST_SIDE};
        for (int i = 0; i < at; i++) {
            Extent named = Extent.of(words[i]);
            if (named != null) {
                extent[i] = named;
            } else {
                radius[i] = LengthPercent.parse(words[i]);
                if (radius[i] == null || radius[i].value < 0f) return null;
            }
        }
        // One radius is both ways
        if (at == 1) {
            radius[1] = radius[0];
            extent[1] = extent[0];
        }
        LengthPercent x = LengthPercent.percent(0.5f), y = LengthPercent.percent(0.5f);
        if (at < words.length) {
            int given = words.length - at - 1;
            if (given < 1 || given > 2) return null;
            String first = words[at + 1], second = given == 2 ? words[at + 2] : "center";
            // `top` or `bottom` first names the other axis
            if (first.equals("top") || first.equals("bottom") || second.equals("left") || second.equals("right")) {
                String swap = first;
                first = second;
                second = swap;
            }
            x = side(first, "left", "right");
            y = side(second, "top", "bottom");
            if (x == null || y == null) return null;
        }
        return ellipse(new Ellipse(circle, radius[0], radius[1], extent[0], extent[1], x, y));
    }

    @Nullable
    private static LengthPercent side(String word, String start, String end) {
        if (word.equals(start)) return LengthPercent.percent(0f);
        if (word.equals(end)) return LengthPercent.percent(1f);
        if (word.equals("center")) return LengthPercent.percent(0.5f);
        return LengthPercent.parse(word);
    }

    private static String radius(@Nullable LengthPercent length, Extent extent) {
        return length != null ? length.toString() : extent.toString();
    }

    @Override
    public String toString() {
        if (isNone()) return "none";
        if (ownsBox) return String.valueOf(box);
        String measured = box == null ? "" : " " + box;
        return written() + measured;
    }

    private String written() {
        if (shape != null) return shape.written();
        if (polygon != null && polygon.path() != null) {
            return (polygon.evenOdd() ? "path(evenodd, \"" : "path(\"") + polygon.path() + "\")";
        }
        if (polygon != null) {
            StringBuilder out = new StringBuilder("polygon(");
            if (polygon.evenOdd()) out.append("evenodd ");
            if (polygon.round().value != 0f) out.append("round ").append(polygon.round());
            if (out.length() > "polygon(".length()) out.append(", ");
            List<LengthPercent> p = polygon.corners();
            for (int i = 0; i < p.size(); i += 2) {
                if (i > 0) out.append(", ");
                out.append(p.get(i)).append(' ').append(p.get(i + 1));
            }
            return out.append(')').toString().replace(" , ", ", ");
        }
        if (ellipse != null) {
            String radii = radius(ellipse.radiusX(), ellipse.extentX())
                    + (ellipse.circle() ? "" : " " + radius(ellipse.radiusY(), ellipse.extentY()));
            return (ellipse.circle() ? "circle(" : "ellipse(") + radii + " at " + ellipse.centreX() + " "
                    + ellipse.centreY() + ")";
        }
        return switch (reading) {
            case INSET -> "inset(" + top + " " + right + " " + bottom + " " + left + round.written() + ")";
            case RECT -> "rect(" + top + " " + right + " " + bottom + " " + left + round.written() + ")";
            case XYWH -> "xywh(" + left + " " + top + " " + right + " " + bottom + round.written() + ")";
        };
    }
}
