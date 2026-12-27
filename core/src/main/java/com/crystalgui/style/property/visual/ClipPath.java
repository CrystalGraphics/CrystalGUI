package com.crystalgui.style.property.visual;

import java.util.regex.Matcher;
import java.util.regex.Pattern;
import com.crystalgraphics.render.ui.svg.CgSvgPath;
import com.crystalgraphics.svg.parse.SvgPathData;
import com.crystalgui.style.CssParsingUtil;
import com.crystalgui.style.property.visual.border.LengthPercent;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Set;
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
 *   <li>Transitions between two shapes of one kind measured in one box, {@code inset()}, {@code rect()} and
 *       {@code xywh()} counting as one; {@code path()} and {@code shape()} blend with each other too, where their
 *       commands are the same. Anything else swaps halfway, {@code none} included.</li>
 *   <li>The box's own stroked {@code outline} rings the clip rather than the box, with the clip's corners, so a
 *       panel revealed by its clip keeps its rim on every edge of what shows. The web's clips the outline away.</li>
 * </ul>
 *
 * @param top     null unless this is {@code inset()}, {@code rect()} or {@code xywh()}
 * @param round   their corners
 * @param box     the box the shape is measured in, or null for the border box
 * @param ownsBox a box named alone, whose corners are the element's
 * @param reference the id in {@code url(#id)}, a {@code clipPath} of an {@code svg}. {@link #isNone} is true with one, so
 *                  check both. Any other address is kept after a space, which no id has, and clips nothing
 * @param autos     which of {@code clip}'s comma-written {@code rect()} edges are {@code auto}, a bit for each from the top.
 *                  Two that differ do not blend
 */
public record ClipPath(@Nullable LengthPercent top, @Nullable LengthPercent right,
                       @Nullable LengthPercent bottom, @Nullable LengthPercent left, Corners round,
                       @Nullable Ellipse ellipse, @Nullable Polygon polygon, Reading reading,
                       @Nullable Shape shape, @Nullable GeometryBox box, boolean ownsBox, @Nullable String reference, int autos) {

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
                if (read[i] == null || negative(read[i])) return null;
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

        /**
         * A length against the width (0), height (1) or diagonal (2); or, with no length, a plain value. A length's
         * {@code value} is what a control point is measured {@code from}: 0 as its command has it, 1 the start,
         * 2 the end, 3 the origin.
         */
        public record Number(@Nullable LengthPercent length, int axis, float value) {
            float resolve(float width, float height) {
                if (length == null) return value;
                return length.resolve(axis == 0 ? width : axis == 1 ? height
                        : (float) Math.sqrt((width * width + height * height) / 2f));
            }
        }

        Outlines resolve(float width, float height) {
            StringBuilder data = new StringBuilder();
            float x = 0f, y = 0f, startX = 0f, startY = 0f;
            for (Step step : steps) {
                char command = Character.toUpperCase(step.command());
                data.append(step.command());
                if (command == 'Z') {
                    x = startX;
                    y = startY;
                    continue;
                }
                List<Number> numbers = step.numbers();
                float[] v = new float[numbers.size()];
                for (int i = 0; i < v.length; i++) v[i] = numbers.get(i).resolve(width, height);
                boolean by = command != step.command();
                float ox = by ? x : 0f, oy = by ? y : 0f;
                float endX = command == 'V' ? x : ox + v[command == 'H' ? 0 : v.length - 2];
                float endY = command == 'H' ? y : oy + v[v.length - 1];
                if (command == 'C' || command == 'S' || command == 'Q') {
                    for (int i = 0; i < v.length - 2; i += 2) {
                        int from = (int) numbers.get(i).value();
                        if (from == 0) continue;
                        v[i] += (from == 1 ? x : from == 2 ? endX : 0f) - ox;
                        v[i + 1] += (from == 1 ? y : from == 2 ? endY : 0f) - oy;
                    }
                }
                for (float each : v) data.append(' ').append(each);
                x = endX;
                y = endY;
                if (command == 'M') {
                    startX = x;
                    startY = y;
                }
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

        /** The shape of {@code steps}, written the one way a blended one is. */
        static Shape of(boolean evenOdd, List<Step> steps) {
            StringBuilder out = new StringBuilder("shape(");
            if (evenOdd) out.append("evenodd ");
            for (int i = 0; i < steps.size(); i++) {
                Step step = steps.get(i);
                if (i > 0) out.append(", ");
                char command = Character.toUpperCase(step.command());
                List<Number> n = step.numbers();
                if (command == 'Z') {
                    out.append("close");
                    continue;
                }
                String way = i == 0 ? "from" : Character.isLowerCase(step.command()) ? "by" : "to";
                if (i > 0) {
                    out.append(switch (command) {
                        case 'M' -> "move ";
                        case 'L' -> "line ";
                        case 'H' -> "hline ";
                        case 'V' -> "vline ";
                        case 'C', 'Q' -> "curve ";
                        case 'S', 'T' -> "smooth ";
                        default -> "arc ";
                    });
                }
                out.append(way).append(' ');
                switch (command) {
                    case 'H', 'V' -> out.append(n.get(0).length());
                    case 'C' -> out.append(pairAt(n, 4)).append(" with ").append(control(n, 0)).append(" / ").append(control(n, 2));
                    case 'Q', 'S' -> out.append(pairAt(n, 2)).append(" with ").append(control(n, 0));
                    case 'A' -> {
                        out.append(pairAt(n, 5)).append(" of ").append(n.get(0).length());
                        if (n.get(0).axis() != 2) out.append(' ').append(n.get(1).length());
                        if (n.get(4).value() != 0f) out.append(" cw");
                        if (n.get(3).value() != 0f) out.append(" large");
                        if (n.get(2).value() != 0f) out.append(" rotate ").append(n.get(2).value()).append("deg");
                    }
                    default -> out.append(pairAt(n, 0));
                }
            }
            return new Shape(out.append(')').toString(), evenOdd, List.copyOf(steps));
        }

        private static String pairAt(List<Number> numbers, int at) {
            return numbers.get(at).length() + " " + numbers.get(at + 1).length();
        }

        /** A control point, with what it is measured from where that isn't the command's own default. */
        private static String control(List<Number> numbers, int at) {
            int from = (int) numbers.get(at).value();
            return pairAt(numbers, at) + (from == 0 ? "" : from == 1 ? " from start" : from == 2 ? " from end" : " from origin");
        }

        /** Whether the two have the same commands, so that one morphs into the other. */
        boolean pairsUp(Shape other) {
            if (evenOdd != other.evenOdd || steps.size() != other.steps.size()) return false;
            for (int i = 0; i < steps.size(); i++) {
                Step a = steps.get(i), b = other.steps.get(i);
                if (a.command() != b.command() || a.numbers().size() != b.numbers().size()) return false;
                for (int k = 0; k < a.numbers().size(); k++) {
                    Number x = a.numbers().get(k), y = b.numbers().get(k);
                    if ((x.length() == null) != (y.length() == null)) return false;
                    // A control measured from elsewhere is another point
                    if (x.length() != null && x.value() != y.value()) return false;
                    // Against another axis, a percentage is a different number
                    if (x.axis() != y.axis() && x.length() != null && x.length().percent && y.length().percent) return false;
                }
            }
            return true;
        }

        /** {@code t} of the way to {@code other}, which {@link #pairsUp}s with this. Part-way, an arc is {@code cw} or {@code large} if either end is. */
        Shape mix(Shape other, float t) {
            List<Step> out = new ArrayList<>(steps.size());
            for (int i = 0; i < steps.size(); i++) {
                Step a = steps.get(i), b = other.steps.get(i);
                List<Number> numbers = new ArrayList<>(a.numbers().size());
                for (int k = 0; k < a.numbers().size(); k++) {
                    Number x = a.numbers().get(k), y = b.numbers().get(k);
                    if (x.length() != null) {
                        int axis = x.length().percent ? x.axis() : y.axis();
                        numbers.add(new Number(LengthPercent.lerp(x.length(), y.length(), t), axis, x.value()));
                    } else {
                        boolean flag = Character.toUpperCase(a.command()) == 'A' && k >= 3;
                        float value = !flag ? x.value() + (y.value() - x.value()) * t
                                : t <= 0f ? x.value() : t >= 1f ? y.value() : Math.max(x.value(), y.value());
                        numbers.add(new Number(null, x.axis(), value));
                    }
                }
                out.add(new Step(a.command(), List.copyOf(numbers)));
            }
            return of(evenOdd, out);
        }

        /** {@code [nonzero | evenodd] from <x> <y>, <command>#}, or null. */
        @Nullable
        static Shape parse(String text) {
            List<String> parts = CssParsingUtil.splitTopLevelCommas(
                    text.substring("shape(".length(), text.length() - 1));
            if (parts.size() < 2) return null;
            Words head = new Words(parts.get(0));
            boolean evenOdd = head.take("evenodd");
            if (!evenOdd) head.take("nonzero");
            if (!head.take("from")) return null;
            List<Number> start = head.position();
            if (start == null || !head.done()) return null;
            List<Step> steps = new ArrayList<>();
            steps.add(new Step('M', start));
            for (int i = 1; i < parts.size(); i++) {
                Words words = new Words(parts.get(i));
                Step step = step(words);
                if (step == null || !words.done()) return null;
                steps.add(step);
            }
            return of(evenOdd, steps);
        }

        @Nullable
        private static Step step(Words words) {
            String name = words.next();
            if (name == null) return null;
            if (name.equals("close")) return new Step('Z', List.of());
            boolean by = words.take("by");
            if (!by && !words.take("to")) return null;
            return switch (name) {
                case "move" -> command('M', by, words.end(by));
                case "line" -> command('L', by, words.end(by));
                case "hline" -> command('H', by, words.along(by, 0, "left", "right", "x-"));
                case "vline" -> command('V', by, words.along(by, 1, "top", "bottom", "y-"));
                case "curve" -> curve(by, words);
                case "smooth" -> smooth(by, words);
                case "arc" -> arc(by, words);
                default -> null;
            };
        }

        @Nullable
        private static Step command(char letter, boolean by, @Nullable List<Number> numbers) {
            return numbers == null ? null : new Step(by ? Character.toLowerCase(letter) : letter, List.copyOf(numbers));
        }

        /** {@code curve to <p> with <c> [/ <c>]}: one control a quadratic, two a cubic. */
        @Nullable
        private static Step curve(boolean by, Words words) {
            List<Number> to = words.end(by);
            if (to == null || !words.take("with")) return null;
            List<Number> numbers = words.control(by);
            if (numbers == null) return null;
            boolean two = words.take("/");
            if (two) {
                List<Number> second = words.control(by);
                if (second == null) return null;
                numbers.addAll(second);
            }
            numbers.addAll(to);
            return command(two ? 'C' : 'Q', by, numbers);
        }

        /** {@code smooth to <p> [with <c>]}: the previous curve's control mirrored. */
        @Nullable
        private static Step smooth(boolean by, Words words) {
            List<Number> to = words.end(by);
            if (to == null) return null;
            if (!words.take("with")) return command('T', by, to);
            List<Number> numbers = words.control(by);
            if (numbers == null) return null;
            numbers.addAll(to);
            return command('S', by, numbers);
        }

        /** {@code arc to <p> of <r> [<r>]}, with {@code cw | ccw}, {@code large | small} and {@code rotate} in any order. */
        @Nullable
        private static Step arc(boolean by, Words words) {
            List<Number> to = words.end(by);
            if (to == null) return null;
            LengthPercent rx = null, ry = null;
            Float sweep = null, large = null, angle = null;
            while (!words.done()) {
                String word = words.next();
                switch (word) {
                    case "of" -> {
                        if (rx != null || (rx = words.length()) == null) return null;
                        ry = words.length();
                    }
                    case "cw", "ccw" -> {
                        if (sweep != null) return null;
                        sweep = word.equals("cw") ? 1f : 0f;
                    }
                    case "large", "small" -> {
                        if (large != null) return null;
                        large = word.equals("large") ? 1f : 0f;
                    }
                    case "rotate" -> {
                        String written = words.next();
                        if (angle != null || written == null || (angle = degrees(written)) == null) return null;
                    }
                    default -> {
                        return null;
                    }
                }
            }
            if (rx == null) return null;
            boolean two = ry != null;
            List<Number> numbers = new ArrayList<>();
            numbers.add(new Number(rx, two ? 0 : 2, 0f));
            numbers.add(new Number(two ? ry : rx, two ? 1 : 2, 0f));
            numbers.add(new Number(null, 0, angle == null ? 0f : angle));
            numbers.add(new Number(null, 0, large == null ? 0f : large));
            numbers.add(new Number(null, 0, sweep == null ? 0f : sweep));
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

        /** One comma part of {@code shape()}, read a word at a time; a {@code /} is a word of its own. */
        private static final class Words {
            private final List<String> words = new ArrayList<>();
            private int at;

            Words(String part) {
                for (String word : ClipPath.words(part)) {
                    int depth = 0, from = 0;
                    for (int i = 0; i < word.length(); i++) {
                        char c = word.charAt(i);
                        if (c == '(') depth++;
                        else if (c == ')') depth--;
                        else if (c == '/' && depth == 0) {
                            if (i > from) words.add(word.substring(from, i));
                            words.add("/");
                            from = i + 1;
                        }
                    }
                    if (from < word.length()) words.add(word.substring(from));
                }
            }

            /** The words as CSS writes them back: a command's default {@code from} is left out. */
            @Override
            public String toString() {
                return String.join(" ", words);
            }

            boolean done() {
                return at >= words.size();
            }

            @Nullable
            String next() {
                return done() ? null : words.get(at++);
            }

            boolean take(String word) {
                if (done() || !words.get(at).equals(word)) return false;
                at++;
                return true;
            }

            /** The next word as a length, or null, leaving it. */
            @Nullable
            LengthPercent length() {
                LengthPercent read = done() ? null : LengthPercent.parse(words.get(at));
                if (read != null) at++;
                return read;
            }

            /** A {@code <position>}: the words up to the next one that is part of the command. */
            @Nullable
            List<Number> position() {
                int from = at;
                while (!done() && !ENDS_POSITION.contains(words.get(at))) at++;
                LengthPercent[] read = ClipPath.position(words.subList(from, at));
                return read == null ? null : pair(read[0], read[1], 0);
            }

            /** Where a command goes: {@code to <position>}, or {@code by <x> <y>}. */
            @Nullable
            List<Number> end(boolean by) {
                if (!by) return position();
                LengthPercent x = length(), y = length();
                return x == null || y == null ? null : pair(x, y, 0);
            }

            /** A control point: after {@code to}, a position; or a pair, {@code from start | end | origin}. */
            @Nullable
            List<Number> control(boolean by) {
                int start = at;
                LengthPercent x = length(), y = length();
                if (x != null && y != null) {
                    if (take("from")) {
                        // The command's own default is dropped: one shape, however it is spelled
                        if (take(by ? "start" : "origin")) {
                            words.subList(at - 2, at).clear();
                            at -= 2;
                            return pair(x, y, 0);
                        }
                        if (take("start")) return pair(x, y, 1);
                        if (take("end")) return pair(x, y, 2);
                        return take("origin") ? pair(x, y, 3) : null;
                    }
                    if (by) return pair(x, y, 0);
                }
                if (by) return null;
                at = start;
                return position();
            }

            /** {@code hline}'s or {@code vline}'s one number; a side only after {@code to}. */
            @Nullable
            List<Number> along(boolean by, int axis, String start, String end, String logical) {
                String word = next();
                if (word == null) return null;
                if (!by && word.equals(logical + "start")) word = start;
                if (!by && word.equals(logical + "end")) word = end;
                LengthPercent length = by ? LengthPercent.parse(word) : side(word, start, end);
                return length == null ? null : new ArrayList<>(List.of(new Number(length, axis, 0f)));
            }

            private static List<Number> pair(LengthPercent x, LengthPercent y, int from) {
                return new ArrayList<>(List.of(new Number(x, 0, from), new Number(y, 1, from)));
            }
        }
    }

    private static final Set<String> ENDS_POSITION = Set.of("with", "of", "/", "cw", "ccw", "large", "small", "rotate");

    /**
     * CSS's {@code <position>} as a shape takes it, across then down: one, two or four words; null for anything else.
     */
    @Nullable
    private static LengthPercent[] position(List<String> words) {
        String[] w = new String[words.size()];
        for (int i = 0; i < w.length; i++) {
            w[i] = switch (words.get(i)) {
                case "x-start" -> "left";
                case "x-end" -> "right";
                case "y-start" -> "top";
                case "y-end" -> "bottom";
                default -> words.get(i);
            };
        }
        LengthPercent x = null, y = null;
        if (w.length == 1) {
            boolean down = w[0].equals("top") || w[0].equals("bottom");
            x = down ? LengthPercent.percent(0.5f) : side(w[0], "left", "right");
            y = down ? side(w[0], "top", "bottom") : LengthPercent.percent(0.5f);
        } else if (w.length == 2) {
            // Two keywords go either way round
            boolean swap = keyword(w[0]) && keyword(w[1])
                    && (w[0].equals("top") || w[0].equals("bottom") || w[1].equals("left") || w[1].equals("right"));
            x = side(w[swap ? 1 : 0], "left", "right");
            y = side(w[swap ? 0 : 1], "top", "bottom");
        } else if (w.length == 4) {
            for (int i = 0; i < 4; i += 2) {
                boolean across = w[i].equals("left") || w[i].equals("right");
                if (!across && !w[i].equals("top") && !w[i].equals("bottom")) return null;
                LengthPercent offset = LengthPercent.parse(w[i + 1]);
                if (offset != null && (w[i].equals("right") || w[i].equals("bottom"))) {
                    offset = LengthPercent.parse("calc(100% - " + w[i + 1] + ")");
                }
                if (offset == null || (across ? x : y) != null) return null;
                if (across) x = offset;
                else y = offset;
            }
        }
        return x == null || y == null ? null : new LengthPercent[] {x, y};
    }

    private static boolean keyword(String word) {
        return word.equals("left") || word.equals("right") || word.equals("top") || word.equals("bottom")
                || word.equals("center");
    }

    /** Below zero as written. A {@code calc()}'s result is clamped where it is used, not refused. */
    private static boolean negative(LengthPercent length) {
        return length.sameUnit(length) && length.value < 0f;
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
            null, null, false, null, 0);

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
        return new ClipPath(top, right, bottom, left, round, null, null, reading, null, null, false, null, 0);
    }

    public static ClipPath ellipse(Ellipse ellipse) {
        return new ClipPath(null, null, null, null, Corners.ZERO, ellipse, null, Reading.INSET, null, null, false, null, 0);
    }

    public static ClipPath polygon(Polygon polygon) {
        return new ClipPath(null, null, null, null, Corners.ZERO, null, polygon, Reading.INSET, null, null, false, null, 0);
    }

    public static ClipPath shape(Shape shape) {
        return new ClipPath(null, null, null, null, Corners.ZERO, null, null, Reading.INSET, shape, null, false, null, 0);
    }

    /** This shape measured in {@code box}. */
    public ClipPath in(@Nullable GeometryBox box) {
        return new ClipPath(top, right, bottom, left, round, ellipse, polygon, reading, shape, box, ownsBox, reference, autos);
    }

    /** {@code rect()} and {@code xywh()} as the {@code inset()} they come to, which is what they blend as. */
    public ClipPath asInset() {
        if (top == null || reading == Reading.INSET) return this;
        LengthPercent full = LengthPercent.percent(1f);
        ClipPath inset = reading == Reading.RECT
                ? edges(Reading.INSET, top, full.minus(right), full.minus(bottom), left, round)
                // `xywh()` holds y, width, height, x
                : edges(Reading.INSET, top, full.minus(left.plus(right)), full.minus(top.plus(bottom)), left, round);
        return inset.in(box);
    }

    /** A {@code path()} as the {@code shape()} of its commands, which is what the two blend as; anything else is itself. */
    ClipPath asShape() {
        if (polygon == null || polygon.path() == null) return this;
        String data = SvgPathData.mix(polygon.path(), polygon.path(), 0f);
        if (data == null) return this;
        List<Shape.Step> steps = new ArrayList<>();
        Matcher command = COMMAND.matcher(data);
        while (command.find()) {
            char letter = command.group(1).charAt(0), upper = Character.toUpperCase(letter);
            String[] given = command.group(2).trim().split(" +");
            List<Shape.Number> numbers = new ArrayList<>();
            for (int i = 0; upper != 'Z' && i < given.length; i++) {
                float value = Float.parseFloat(given[i]);
                // An arc's angle and two flags are numbers, not lengths
                boolean plain = upper == 'A' && i >= 2 && i <= 4;
                int axis = upper == 'V' || i % 2 == (upper == 'A' && i > 4 ? 0 : 1) ? 1 : 0;
                numbers.add(new Shape.Number(plain ? null : LengthPercent.px(value), plain ? 0 : axis, plain ? value : 0f));
            }
            // A shape starts `from` a point, whichever case the path's own M had
            steps.add(new Shape.Step(steps.isEmpty() ? 'M' : letter, List.copyOf(numbers)));
        }
        return steps.isEmpty() ? this : shape(Shape.of(polygon.evenOdd(), steps)).in(box);
    }

    private static final Pattern COMMAND = Pattern.compile("([MmLlHhVvCcSsQqTtAaZz])([^MmLlHhVvCcSsQqTtAaZz]*)");

    /** {@code url(#id)}: the {@code clipPath} of an {@code svg} with that id. */
    public static ClipPath reference(String id) {
        return new ClipPath(null, null, null, null, Corners.ZERO, null, null, Reading.INSET, null, null, false, id, 0);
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

    /** What {@code clip}'s alias puts before a {@code rect()} with an {@code auto} in it. */
    public static final String CLIPS = "-cg-clip-";

    /** {@code none}, a shape, a box, or a shape and a box, or null otherwise. */
    @Nullable
    public static ClipPath parse(String raw) {
        String written = raw.trim();
        if (written.equalsIgnoreCase("none")) return NONE;
        if (written.regionMatches(true, 0, "url(", 0, 4) && written.endsWith(")")) {
            String id = written.substring(4, written.length() - 1).trim().replace("\"", "").replace("'", "");
            if (id.startsWith("#")) return id.length() > 1 ? reference(id.substring(1)) : null;
            return id.isEmpty() ? null : reference(" " + id);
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
            return new ClipPath(zero, zero, zero, zero, Corners.ZERO, null, null, Reading.INSET, null, box, true, null, 0);
        }
        ClipPath read = function(function);
        return read == null || box == null ? read : read.in(box);
    }

    @Nullable
    private static ClipPath function(String written) {
        // Before lowercasing: a path's commands mean different things in each case
        if (written.regionMatches(true, 0, "path(", 0, 5)) return outline(written.substring(5, written.length() - 1));
        String text = written.toLowerCase(Locale.ROOT);
        boolean clips = text.startsWith(CLIPS);
        if (clips) text = text.substring(CLIPS.length());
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
        int autos = 0;
        for (int i = 0; i < parts.length; i++) {
            // `rect()`'s `auto` is that edge of the box: top and left at 0, right and bottom at the far side
            values[i] = reading == Reading.RECT && parts[i].equals("auto")
                    ? LengthPercent.percent(i == 1 || i == 2 ? 1f : 0f) : LengthPercent.parse(parts[i]);
            if (values[i] == null) return null;
            if (clips && parts[i].equals("auto")) autos |= 1 << i;
        }
        if (reading == Reading.XYWH && (negative(values[2]) || negative(values[3]))) return null;
        LengthPercent top = values[0];
        LengthPercent right = parts.length > 1 ? values[1] : top;
        LengthPercent bottom = parts.length > 2 ? values[2] : top;
        LengthPercent left = parts.length > 3 ? values[3] : right;
        // `xywh()` is written x, y, width, height
        if (reading == Reading.XYWH) return edges(reading, values[1], values[2], values[3], values[0], round);
        ClipPath read = edges(reading, top, right, bottom, left, round);
        return autos == 0 ? read : new ClipPath(top, right, bottom, left, round, null, null, reading, null, null, false, null, autos);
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
        // The web takes the whole of the data or none of it: a move first, and every command readable
        String trimmed = data.trim();
        if (trimmed.isEmpty() || Character.toUpperCase(trimmed.charAt(0)) != 'M'
                || SvgPathData.mix(data, data, 0f) == null) return null;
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
        return polygon(new Polygon(before.equals("evenodd"), List.copyOf(corners),
                List.copyOf(outlines), data, LengthPercent.ZERO));
    }

    /** Path data with its commands and numbers apart, {@code M 10 20 H 30}, as a browser writes it and a blend does. */
    static String spaced(String data) {
        String plain = SvgPathData.mix(data, data, 0f);
        return plain == null ? data : plain.replaceAll("([MmLlHhVvCcSsQqTtAaZz])", " $1 ").trim().replaceAll(" +", " ");
    }

    /** Path data with every command in its absolute form, as a browser blends it; unreadable data is itself. */
    static String absolute(String data) {
        String plain = SvgPathData.mix(data, data, 0f);
        if (plain == null) return data;
        StringBuilder out = new StringBuilder();
        float x = 0f, y = 0f, startX = 0f, startY = 0f;
        Matcher command = COMMAND.matcher(plain);
        while (command.find()) {
            char letter = command.group(1).charAt(0), upper = Character.toUpperCase(letter);
            out.append(upper);
            if (upper == 'Z') {
                x = startX;
                y = startY;
                continue;
            }
            String[] given = command.group(2).trim().split(" +");
            float toX = x, toY = y;
            for (int i = 0; i < given.length; i++) {
                float value = Float.parseFloat(given[i]);
                // An arc's radii, angle and flags are not places
                boolean place = upper != 'A' || i >= 5;
                boolean vertical = upper == 'V' || upper != 'H' && i % 2 == (upper == 'A' ? 0 : 1);
                if (place && Character.isLowerCase(letter)) value += vertical ? y : x;
                if (place && vertical) toY = value;
                else if (place) toX = value;
                out.append(i > 0 ? " " : "");
                if (upper == 'A' && (i == 3 || i == 4)) out.append(value != 0f ? '1' : '0');
                else out.append(value);
            }
            x = toX;
            y = toY;
            if (upper == 'M') {
                startX = x;
                startY = y;
            }
        }
        return out.toString();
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
                if (round == null || negative(round)) return null;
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
        // A circle takes one radius or none, an ellipse two or none
        if (circle ? at > 1 : at != 0 && at != 2) return null;
        LengthPercent[] radius = new LengthPercent[2];
        Extent[] extent = {Extent.CLOSEST_SIDE, Extent.CLOSEST_SIDE};
        for (int i = 0; i < at; i++) {
            Extent named = Extent.of(words[i]);
            if (named != null) {
                extent[i] = named;
            } else {
                radius[i] = LengthPercent.parse(words[i]);
                if (radius[i] == null || negative(radius[i])) return null;
            }
        }
        if (circle && at == 1) {
            radius[1] = radius[0];
            extent[1] = extent[0];
        }
        LengthPercent x = LengthPercent.percent(0.5f), y = LengthPercent.percent(0.5f);
        if (at < words.length) {
            LengthPercent[] centre = position(Arrays.asList(words).subList(at + 1, words.length));
            if (centre == null) return null;
            x = centre[0];
            y = centre[1];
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
        if (reference != null) {
            return "url(\"" + (reference.startsWith(" ") ? reference.substring(1) : "#" + reference) + "\")";
        }
        if (isNone()) return "none";
        if (ownsBox) return String.valueOf(box);
        String measured = box == null ? "" : " " + box;
        return written() + measured;
    }

    private String edge(int index, LengthPercent value) {
        return (autos & 1 << index) != 0 ? "auto" : value.toString();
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
        if (reading == Reading.RECT && autos != 0) {
            // As `clip`'s alias hands it on, which is what keeps an `auto` edge an `auto` one
            return CLIPS + "rect(" + edge(0, top) + " " + edge(1, right) + " " + edge(2, bottom) + " " + edge(3, left)
                    + round.written() + ")";
        }
        if (reading == Reading.RECT) return "rect(" + top + " " + right + " " + bottom + " " + left + round.written() + ")";
        if (reading == Reading.XYWH) return "xywh(" + left + " " + top + " " + right + " " + bottom + round.written() + ")";
        // As short as CSS writes it
        String t = top.toString(), r = right.toString(), b = bottom.toString(), l = left.toString();
        String sides = !l.equals(r) ? t + " " + r + " " + b + " " + l : !b.equals(t) ? t + " " + r + " " + b
                : !r.equals(t) ? t + " " + r : t;
        return "inset(" + sides + round.written() + ")";
    }
}
