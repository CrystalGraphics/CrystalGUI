package com.crystalgui.style.property.visual.image;

import com.crystalgraphics.svg.SvgPicture;
import com.crystalgui.render.image.MaterialArguments;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.Set;

import javax.annotation.Nullable;

import com.crystalgui.render.image.CgUiImage;
import com.crystalgui.render.image.CgUiImage.Gradient;
import com.crystalgui.render.image.CgUiMark;
import com.crystalgui.render.image.CgUiPainter;
import com.crystalgui.render.image.PaintInput;
import com.crystalgui.style.CssAngle;
import com.crystalgui.style.CssLength;
import com.crystalgui.style.CssMath;
import com.crystalgui.style.property.FontRelative;
import com.crystalgui.style.CssParsingUtil;
import com.crystalgui.style.property.StyleValue;
import com.crystalgui.style.property.visual.color.ColorValue;

import dev.vfyjxf.taffy.style.CalcExpression;

/**
 * Parses an image property ({@code background}, {@code overlay}, {@code mask}, {@code outline}) into a
 * {@link CgUiImage}, which writes itself back ({@link CgUiImage#css}).
 *
 * <pre>
 *   #RRGGBB, #RRGGBBAA, rgb(...), rgba(...)         a colour
 *   url(path), url("data:image/gif;base64,...")     a picture, still or animated; an .svg drawn as an icon
 *   image("path"[, "x y w h"][, "refW refH"][, #tint])
 *   sprite("path", "x y w h", "left top right bottom"[, "refW refH"][, "repeat round"])     a nine-slice
 *   asset("sheet", "element")                       a sprite sheet's entry
 *   icon("ns:name"[, #tint][, monochrome])          an SVG icon, its light or dark drawing chosen by the theme
 *   shape("chevron-down")                           a built-in mark
 *   linear-gradient(...), radial-gradient(...)       CSS's
 *   grid(cell[ cellY], colour[, line width])
 *   paint(name)                                     a registered painter
 *   cross-fade(a 40%, b)                            a in 40%, b in the rest
 *   a, b, c                                         layers, the first on top
 * </pre>
 *
 * <ul>
 *   <li>A path is a resource id ({@code mymod:textures/a.png}), a file or a {@code data:} URL. In a stylesheet that is
 *       a file, a relative {@code url()} is read from the sheet's own folder.</li>
 *   <li>{@code none} (and LSS's {@code empty}) is {@link CgUiImage#NONE}; a value that does not parse is null, a
 *       failed declaration. One unreadable layer fails the whole list.</li>
 *   <li>{@code icon()} of a file that is missing fails, so a typo is not an invisible icon.</li>
 * </ul>
 */
public class ImageValue extends StyleValue<CgUiImage> implements FontRelative<CgUiImage> {

    /** A gradient's {@code em} lengths. A value with none keeps its {@code url()}s as written. */
    private final boolean fontRelative;
    /** The last size resolved against: an element restyled at the same size builds no new gradient. */
    private volatile Resolved last;

    private record Resolved(float fontSize, CgUiImage image) {}

    public ImageValue(String rawValue) {
        super(rawValue);
        fontRelative = rawValue.contains("gradient(") && FontRelative.mentionsEm(rawValue);
    }

    @Override
    protected @Nullable CgUiImage doCompute(String rawValue) {
        return parse(isFontRelative() ? FontRelative.inPixels(rawValue, REFERENCE_FONT_SIZE) : rawValue);
    }

    @Override
    public boolean isFontRelative() {
        return fontRelative;
    }

    @Override
    public CgUiImage resolveAgainst(float fontSize) {
        Resolved known = last;
        if (known == null || known.fontSize() != fontSize) {
            last = known = new Resolved(fontSize, parse(FontRelative.inPixels(rawValue, fontSize)));
        }
        return known.image();
    }

    /** {@code css} as an image, or null when it does not read. */
    @Nullable
    public static CgUiImage parse(String css) {
        String value = css.trim();
        if (value.isEmpty()) return null;
        List<String> parts = CssParsingUtil.splitTopLevelCommas(value);
        if (parts.size() == 1) return layer(value);
        List<CgUiImage> layers = new ArrayList<>(parts.size());
        for (String part : parts) {
            CgUiImage layer = layer(part.trim());
            if (layer == null) return null;
            layers.add(layer);
        }
        return CgUiImage.layers(layers);
    }

    @Nullable
    private static CgUiImage layer(String value) {
        String lower = value.toLowerCase(Locale.ROOT);
        if (lower.equals("none") || lower.equals("empty")) return CgUiImage.NONE;
        if (!lower.startsWith("-webkit-image-set(")) return ImageKinds.parse(value);
        // The old spelling has no type() and holds no other image-set()
        if (lower.indexOf("image-set(", "-webkit-image-set(".length()) >= 0) return null;
        return ImageKinds.parse(value.substring("-webkit-".length()));
    }

    // ── Functions ─────────────────────────────────────────────────────────────

    /**
     * {@code material(<id>[, <name> <value>]*)}: the id names its namespace, {@code mymod:aurora},
     * in quotes or not. What a name takes is
     * the material's to say, once it has loaded.
     */
    @Nullable
    static CgUiImage parseMaterial(String args) {
        List<String> parts = CssParsingUtil.splitTopLevelCommas(args);
        if (parts.isEmpty()) return null;
        String id = parts.get(0).trim();
        char quote = id.isEmpty() ? 0 : id.charAt(0);
        if ((quote == '"' || quote == '\'') && id.length() > 1 && id.charAt(id.length() - 1) == quote) {
            id = id.substring(1, id.length() - 1).trim();
        }
        if (id.isEmpty() || id.indexOf(':') < 0 || id.indexOf(' ') >= 0) return null;
        StringBuilder arguments = new StringBuilder();
        for (int i = 1; i < parts.size(); i++) {
            if (i > 1) arguments.append(", ");
            String pair = parts.get(i).trim();
            if (pair.isEmpty()) return null;
            arguments.append(pair);
        }
        String written = arguments.toString();
        return MaterialArguments.pairs(written) == null ? null
                : new CgUiImage.Material(id, written);
    }

    /** {@code grid(<cell>[ <cellY>], <colour>[, <line width>])}, logical pixels, {@code px} accepted. */
    @Nullable
    static CgUiImage parseGrid(String args) {
        List<String> parts = CssParsingUtil.splitTopLevelCommas(args);
        if (parts.size() < 2 || parts.size() > 3) return null;
        String[] cells = parts.get(0).trim().split("\\s+");
        if (cells.length > 2) return null;
        Float cellX = number(cells[0]);
        Float cellY = cells.length == 2 ? number(cells[1]) : cellX;
        if (cellX == null || cellY == null || cellX <= 0f || cellY <= 0f) return null;
        Integer color = ColorValue.parseCssColor(parts.get(1).trim());
        if (color == null) return null;
        float line = 1f;
        if (parts.size() == 3) {
            Float parsed = number(parts.get(2).trim());
            if (parsed == null || parsed < 0f) return null;
            line = parsed;
        }
        return new CgUiImage.Grid(cellX, cellY, line, color);
    }

    /** {@code linear-gradient([<angle> | to <side> | to <corner>,] <stop>, <stop>...)}. */
    @Nullable
    static CgUiImage parseLinearGradient(String args) {
        List<String> parts = new ArrayList<>(CssParsingUtil.splitTopLevelCommas(args));
        String space = space(parts);
        if (parts.isEmpty()) return null;
        float angle = 180f;
        Gradient.Corner corner = null;
        int first = 0;
        String head = parts.get(0).trim().toLowerCase(Locale.ROOT);
        if (head.startsWith("to ")) {
            String[] words = head.substring(3).trim().split("\\s+");
            boolean top = false, bottom = false, left = false, right = false;
            for (String word : words) {
                switch (word) {
                    case "top" -> top = true;
                    case "bottom" -> bottom = true;
                    case "left" -> left = true;
                    case "right" -> right = true;
                    default -> {
                        return null;
                    }
                }
            }
            if (words.length > 2 || (top && bottom) || (left && right)) return null;
            if (words.length == 2) {
                if (!(top || bottom) || !(left || right)) return null;
                corner = top ? (left ? Gradient.Corner.TOP_LEFT : Gradient.Corner.TOP_RIGHT)
                        : (left ? Gradient.Corner.BOTTOM_LEFT : Gradient.Corner.BOTTOM_RIGHT);
            } else {
                angle = top ? 0f : right ? 90f : bottom ? 180f : 270f;
            }
            first = 1;
        } else {
            Float radians = CssAngle.parse(head);
            if (radians != null) {
                angle = (float) Math.toDegrees(radians);
                first = 1;
            }
        }
        List<Gradient.Stop> stops = stops(parts, first);
        if (stops == null) return null;
        return in(corner != null ? Gradient.linear(corner, stops) : Gradient.linear(angle, stops), space);
    }

    /** {@code repeating-linear-gradient()} and its radial and conic kin. */
    @Nullable
    static CgUiImage repeating(@Nullable CgUiImage once) {
        return once instanceof Gradient g ? g.as(Gradient.Variant.REPEATING) : null;
    }

    /** {@code reflected-gradient([<angle> | to <side>], <stop>...)}: ours, Photoshop's Reflected. */
    @Nullable
    static CgUiImage parseReflectedGradient(String args) {
        return parseLinearGradient(args) instanceof Gradient g ? g.as(Gradient.Variant.REFLECTED) : null;
    }

    /** {@code diamond-gradient([at <position>], <stop>...)}: ours, Photoshop's Diamond. */
    @Nullable
    static CgUiImage parseDiamondGradient(String args) {
        return parseRadialGradient(args) instanceof Gradient g ? g.as(Gradient.Variant.DIAMOND) : null;
    }

    /** {@code distance-gradient(<stop>...)}: ours, from the shape's edge to the step's reach. */
    @Nullable
    static CgUiImage parseDistanceGradient(String args) {
        return parseLinearGradient(args) instanceof Gradient g ? g.as(Gradient.Variant.DISTANCE) : null;
    }

    /** {@code pattern(<url>[, <scale>][, <angle>][, <x> <y>][, fixed])}: ours. */
    @Nullable
    static CgUiImage parsePattern(String args) {
        List<String> parts = CssParsingUtil.splitTopLevelCommas(args);
        if (parts.isEmpty()) return null;
        CgUiImage source = parse(parts.get(0).trim());
        // A plain .svg tiles as a file, from a tile the canvas draws, rather than as the icon url() makes of it
        if (source instanceof CgUiImage.Icon icon
                && icon.equals(new CgUiImage.Icon(icon.source(), false, 0xFFFFFFFF, false, 0f, null))) {
            source = CgUiImage.Picture.of(icon.source());
        }
        // Effect paints read the file alone, so an area, slices or a tint is refused rather than dropped
        if (!(source instanceof CgUiImage.Picture picture) || !picture.equals(CgUiImage.Picture.of(picture.path()))) {
            return null;
        }
        float scale = 1f, angle = 0f, x = 0f, y = 0f;
        boolean fixed = false;
        for (int i = 1; i < parts.size(); i++) {
            String part = parts.get(i).trim().toLowerCase(Locale.ROOT);
            Float radians = CssAngle.parse(part);
            String[] words = part.split("\\s+");
            if (part.equals("fixed")) {
                fixed = true;
            } else if (words.length == 2 && words[0].endsWith("px") && words[1].endsWith("px")) {
                x = Float.parseFloat(words[0].substring(0, words[0].length() - 2));
                y = Float.parseFloat(words[1].substring(0, words[1].length() - 2));
            } else if (part.matches("[0-9.]+")) {
                scale = Float.parseFloat(part);
            } else if (radians != null) {
                angle = (float) Math.toDegrees(radians);
            } else {
                return null;
            }
        }
        return scale > 0f ? new CgUiImage.Tiled(picture, scale, angle, x, y, fixed) : null;
    }

    /** {@code radial-gradient([circle | ellipse] [<extent> | <length>{1,2}] [at <position>], <stop>...)}. */
    @Nullable
    static CgUiImage parseRadialGradient(String args) {
        List<String> parts = new ArrayList<>(CssParsingUtil.splitTopLevelCommas(args));
        String space = space(parts);
        if (parts.isEmpty()) return null;
        Gradient.Radial radial = Gradient.Radial.DEFAULT;
        int first = 0;
        if (shapes(parts.get(0), false)) {
            radial = radialShape(parts.get(0).trim().toLowerCase(Locale.ROOT));
            if (radial == null) return null;
            first = 1;
        }
        List<Gradient.Stop> stops = stops(parts, first);
        return stops == null ? null : in(Gradient.radial(radial, stops), space);
    }

    /** {@code conic-gradient([from <angle>] [at <position>], <stop>...)}, a stop's position a percentage or an angle. */
    @Nullable
    static CgUiImage parseConicGradient(String args) {
        List<String> parts = new ArrayList<>(CssParsingUtil.splitTopLevelCommas(args));
        String space = space(parts);
        if (parts.isEmpty()) return null;
        Gradient.Conic conic = Gradient.Conic.DEFAULT;
        int first = 0;
        if (shapes(parts.get(0), true)) {
            conic = conicShape(parts.get(0).trim().toLowerCase(Locale.ROOT));
            if (conic == null) return null;
            first = 1;
        }
        List<Gradient.Stop> stops = whole(stops(parts, first, parts.size(), true));
        return stops == null ? null : in(Gradient.conic(conic, stops), space);
    }

    /** Whether a gradient's first part names its shape: it is no stop, or only a position, as a lone radius reads. */
    private static boolean shapes(String part, boolean conic) {
        List<Gradient.Stop> read = stops(List.of(part), 0, 1, conic);
        return read == null || read.get(0).hint();
    }

    @Nullable
    private static Gradient.Conic conicShape(String head) {
        String[] tokens = CssParsingUtil.splitTopLevelSpaces(head).toArray(new String[0]);
        if (tokens.length == 0) return null;
        int i = 0;
        float from = 0f;
        if (tokens[0].equals("from")) {
            if (tokens.length < 2) return null;
            Float degrees = CssAngle.parseDegrees(tokens[1]);
            if (degrees == null) return null;
            from = degrees;
            i = 2;
        }
        Gradient.Length[] centre = {Gradient.Length.CENTRE, Gradient.Length.CENTRE};
        if (i < tokens.length) {
            if (!tokens[i].equals("at")) return null;
            centre = centre(tokens, i);
            if (centre == null) return null;
        } else if (i == 0) {
            return null;
        }
        return new Gradient.Conic(from, centre[0], centre[1]);
    }

    @Nullable
    private static Gradient.Radial radialShape(String head) {
        String[] tokens = CssParsingUtil.splitTopLevelSpaces(head).toArray(new String[0]);
        if (tokens.length == 0) return null;
        int at = -1;
        for (int i = 0; i < tokens.length; i++) {
            if (tokens[i].equals("at")) {
                at = i;
                break;
            }
        }
        int sizeEnd = at < 0 ? tokens.length : at;
        Boolean circle = null;
        Gradient.Extent extent = null;
        List<Gradient.Length> sizes = new ArrayList<>(2);
        for (int i = 0; i < sizeEnd; i++) {
            String token = tokens[i];
            switch (token) {
                case "circle", "ellipse" -> {
                    if (circle != null) return null;
                    circle = token.equals("circle");
                }
                case "closest-side", "closest-corner", "farthest-side", "farthest-corner" -> {
                    if (extent != null || !sizes.isEmpty()) return null;
                    extent = Gradient.Extent.valueOf(token.replace('-', '_').toUpperCase(Locale.ROOT));
                }
                default -> {
                    Gradient.Length length = length(token);
                    if (length == null || extent != null || sizes.size() == 2) return null;
                    sizes.add(length);
                }
            }
        }
        if (circle == null) circle = sizes.size() == 1;
        if (circle && (sizes.size() == 2 || (sizes.size() == 1 && sizes.get(0).percent()))) return null;
        if (!circle && sizes.size() == 1) return null;
        Gradient.Length[] centre = {Gradient.Length.CENTRE, Gradient.Length.CENTRE};
        if (at >= 0) {
            centre = centre(tokens, at);
            if (centre == null) return null;
        }
        return new Gradient.Radial(circle, extent != null ? extent : Gradient.Extent.FARTHEST_CORNER,
                sizes.isEmpty() ? null : sizes.get(0), sizes.size() == 2 ? sizes.get(1) : null, centre[0], centre[1]);
    }

    /** {@code at <position>} from {@code tokens[at]}, the last tokens: its x and y, or null. */
    @Nullable
    private static Gradient.Length[] centre(String[] tokens, int at) {
        int count = tokens.length - at - 1;
        if (count == 4) {
            // `right 30% top 60px`: two sides, each with how far in from it
            Gradient.Length x = null, y = null;
            for (int i = at + 1; i < tokens.length; i += 2) {
                String side = tokens[i];
                Gradient.Length in = signed(tokens[i + 1]);
                boolean across = side.equals("left") || side.equals("right");
                boolean far = side.equals("right") || side.equals("bottom");
                if (in == null || !across && !side.equals("top") && !side.equals("bottom")) return null;
                if (far) {
                    in = in.percent() ? new Gradient.Length(1f - in.value(), true)
                            : in.value() == 0f ? new Gradient.Length(1f, true) : new Gradient.Length(1f, true, -in.value());
                }
                if ((across ? x : y) != null) return null;
                if (across) x = in;
                else y = in;
            }
            return new Gradient.Length[]{x, y};
        }
        if (count < 1 || count > 2) return null;
        String a = tokens[at + 1], b = count == 2 ? tokens[at + 2] : "center";
        // `top left` and `top` alone name the vertical first; two keywords read in either order, a length never moves
        if ((a.equals("top") || a.equals("bottom") || b.equals("left") || b.equals("right"))
                && length(a) == null && length(b) == null) {
            String swap = a;
            a = b;
            b = swap;
        }
        Gradient.Length x = position(a, "left", "right"), y = position(b, "top", "bottom");
        return x == null || y == null ? null : new Gradient.Length[]{x, y};
    }

    @Nullable
    private static Gradient.Length position(String token, String start, String end) {
        if (token.equals(start)) return new Gradient.Length(0f, true);
        if (token.equals("center")) return Gradient.Length.CENTRE;
        if (token.equals(end)) return new Gradient.Length(1f, true);
        return signed(token);
    }

    /** {@code <n>%} as a fraction, or {@code <n>px} / a bare number as pixels; negative is refused. */
    @Nullable
    private static Gradient.Length length(String token) {
        Gradient.Length length = signed(token);
        return length == null || length.value() < 0f ? null : length;
    }

    /** As {@link #length}, negative too: a centre may be outside the box. */
    @Nullable
    private static Gradient.Length signed(String token) {
        if (token.startsWith("calc(")) {
            // A share and pixels, as `calc(100% - 10px)`
            CalcExpression mixed = CssMath.mixed(token);
            if (mixed == null) return null;
            float offset = mixed.resolve(0f);
            return new Gradient.Length((mixed.resolve(100f) - offset) / 100f, true, offset);
        }
        boolean percent = token.endsWith("%");
        Float value = percent ? fraction(token.substring(0, token.length() - 1)) : number(token);
        return value == null ? null : new Gradient.Length(value, percent);
    }

    /** The stops from {@code parts[first]} on, or null: at least one colour, a hint only between two. */
    @Nullable
    private static List<Gradient.Stop> stops(List<String> parts, int first) {
        return whole(stops(parts, first, parts.size(), false));
    }

    @Nullable
    private static List<Gradient.Stop> whole(@Nullable List<Gradient.Stop> stops) {
        if (stops == null || stops.isEmpty()) return null;
        for (int i = 0; i < stops.size(); i++) {
            if (stops.get(i).hint() && (i == 0 || i == stops.size() - 1 || stops.get(i - 1).hint())) return null;
        }
        // One colour is the whole gradient, as CSS Images 4 has it
        return stops.size() == 1 ? List.of(stops.get(0), stops.get(0)) : stops;
    }

    private static final Pattern IN_SPACE = Pattern.compile("(?<![\\w-])in\\s+(srgb|srgb-linear|display-p3|a98-rgb"
            + "|prophoto-rgb|rec2020|xyz|xyz-d50|xyz-d65|lab|oklab|hsl|hwb|lch|oklch)"
            + "(\\s+(shorter|longer|increasing|decreasing)\\s+hue)?(?![\\w-])");

    /** A colour written outside the legacy sRGB forms, which CSS Color 4 blends in OKLab when no space is written. */
    private static final Pattern MODERN_COLOR = Pattern.compile("(?i)(?<![\\w-])(ok)?(lab|lch)\\(|(?<![\\w-])color\\(");

    /**
     * Takes CSS's {@code in <space>} out of the first part, which it may be all of; with none written, {@code oklab} for
     * stops in a newer colour form, else null.
     */
    @Nullable
    private static String space(List<String> parts) {
        if (parts.isEmpty()) return null;
        Matcher found = IN_SPACE.matcher(parts.get(0).toLowerCase(Locale.ROOT));
        boolean modern = parts.stream().anyMatch(part -> MODERN_COLOR.matcher(part).find());
        if (!found.find()) return modern ? "oklab" : null;
        String rest = (parts.get(0).substring(0, found.start()) + parts.get(0).substring(found.end())).trim();
        // `xyz` is another name for `xyz-d65`, and the shorter way round is what a hue takes anyway
        String space = (found.group(1).equals("xyz") ? "xyz-d65" : found.group(1))
                + (found.group(2) == null || found.group(3).equals("shorter") ? "" : " " + found.group(3) + " hue");
        // A hue's way round is only for a space with hues
        if (found.group(2) != null && !space.startsWith("hsl") && !space.startsWith("hwb") && !space.startsWith("lch")
                && !space.startsWith("oklch")) {
            parts.set(0, "in?");
            return null;
        }
        if (rest.isEmpty()) parts.remove(0);
        else parts.set(0, rest);
        // Writing the space it would take anyway is writing none
        return space.equals("srgb") && !modern ? null : space;
    }

    private static CgUiImage in(Gradient gradient, @Nullable String space) {
        return space == null ? gradient : gradient.in(space);
    }

    @Nullable
    private static List<Gradient.Stop> stops(List<String> parts, int first, int end) {
        return stops(parts, first, end, false);
    }

    /** The last space outside every bracket: {@code calc(50% + 4px)} and {@code rgba(...)} have their own. */
    private static int lastSpace(String text) {
        for (int i = text.length() - 1, depth = 0; i >= 0; i--) {
            char c = text.charAt(i);
            if (c == ')') depth++;
            else if (c == '(') depth--;
            else if (c == ' ' && depth == 0) return i;
        }
        return -1;
    }

    /** Where a stop is, its colour unset: a percentage, pixels, a {@code calc()} of them, a bare 0, or on a conic gradient an angle. */
    @Nullable
    private static Gradient.Stop stopAt(String token, boolean angles) {
        if (token.endsWith(")") && !angles) {
            CssLength length = CssLength.parse(token);
            if (length != null) {
                return switch (length.unit()) {
                    case PERCENT -> new Gradient.Stop(length.fraction(), 0);
                    case PX -> new Gradient.Stop(length.value(), 0, true);
                    default -> null;
                };
            }
            CalcExpression sum = CssMath.mixed(token);
            return sum == null ? null : new Gradient.Stop(0f, 0, false, false, sum);
        }
        // On a conic gradient an angle and a percentage are both shares of a turn, so math may mix them
        if (angles && token.endsWith(")")) token = CssMath.fold(anglesAsShares(token));
        if (token.endsWith("%")) {
            Float share = fraction(token.substring(0, token.length() - 1).trim());
            return share == null ? null : new Gradient.Stop(share, 0);
        }
        if (token.equals("0")) return new Gradient.Stop(0f, 0);
        if (angles) {
            Float degrees = CssAngle.parseDegrees(token);
            return degrees == null ? null : new Gradient.Stop(degrees / 360f, 0);
        }
        if (!token.endsWith("px")) return null;
        Float pixels = number(token);
        return pixels == null ? null : new Gradient.Stop(pixels, 0, true);
    }

    private static final Pattern ANGLE_TERM = Pattern.compile("(?<![\\w.#])([\\d.]+)(deg|grad|rad|turn)\\b");

    private static String anglesAsShares(String math) {
        return ANGLE_TERM.matcher(math).replaceAll(found ->
                CssAngle.parseDegrees(found.group()) / 3.6f + "%");
    }

    /**
     * Each a colour with an optional {@code <n>%}, or for a conic gradient an angle as a fraction of a turn, read off
     * the end: an {@code rgba(...)} has spaces of its own.
     */
    @Nullable
    private static List<Gradient.Stop> stops(List<String> parts, int first, int end, boolean angles) {
        List<Gradient.Stop> stops = new ArrayList<>();
        for (int i = first; i < end; i++) {
            String stop = parts.get(i).trim();
            Gradient.Stop hint = lastSpace(stop) < 0 ? stopAt(stop, angles) : null;
            if (hint != null) {
                stops.add(hint.asHint());
                continue;
            }
            // Up to CSS's two positions, `red 10px 20px`: two stops of one colour
            Gradient.Stop last = null, before = null;
            for (int n = 0; n < 2; n++) {
                int space = lastSpace(stop);
                if (space <= 0) break;
                Gradient.Stop at = stopAt(stop.substring(space + 1), angles);
                if (at == null) break;
                if (last == null) last = at;
                else before = at;
                stop = stop.substring(0, space).trim();
            }
            Integer color = ColorValue.parseCssColor(stop);
            if (color == null) return null;
            if (before != null) stops.add(before.withArgb(color));
            stops.add(last == null ? new Gradient.Stop(Float.NaN, color) : last.withArgb(color));
        }
        return stops;
    }

    /** {@code icon("ns:name"[, #tint][, monochrome])}; null when the file is missing or cannot be drawn. */
    @Nullable
    static CgUiImage parseIcon(String args) {
        List<String> parts = CssParsingUtil.splitTopLevelCommas(args);
        if (parts.isEmpty()) return null;
        String name = unquote(parts.get(0).trim());
        if (name.isEmpty()) return null;
        CgUiImage.Icon icon = CgUiImage.findIcon(name);
        if (icon == null) return null;
        for (int i = 1; i < parts.size(); i++) {
            String arg = unquote(parts.get(i).trim());
            if (arg.equalsIgnoreCase("monochrome")) {
                icon = icon.monochrome(true);
                continue;
            }
            Integer tint = ColorValue.parseCssColor(arg);
            if (tint == null) return null;
            icon = icon.tint(tint);
        }
        return icon;
    }

    /** {@code shape("name")}: one of {@link CgUiMark}'s. */
    @Nullable
    static CgUiImage parseShape(String args) {
        List<String> parts = CssParsingUtil.splitTopLevelCommas(args);
        if (parts.size() != 1) return null;
        CgUiMark mark = CgUiMark.parse(unquote(parts.get(0).trim()));
        return mark == null ? null : CgUiImage.mark(mark);
    }

    private static final Set<String> IMAGE_TYPES = Set.of("image/png", "image/apng", "image/jpeg", "image/gif",
            "image/webp", "image/svg+xml");

    /**
     * {@code image-set([<image> | <string>] <resolution>? type(<string>)?, ...)}: a bare string is a URL, a missing
     * resolution is {@code 1x}, an option of a {@code type()} nothing here reads is dropped, and of two at one
     * resolution the first wins.
     */
    @Nullable
    static CgUiImage parseImageSet(String args) {
        List<CgUiImage.ImageSet.Option> options = new ArrayList<>();
        Set<Float> taken = new HashSet<>();
        for (String part : CssParsingUtil.splitTopLevelCommas(args)) {
            List<String> tokens = CssParsingUtil.splitTopLevelSpaces(part.trim());
            if (tokens.isEmpty()) return null;
            String first = tokens.get(0);
            // A scheme chooses between pictures, not between the candidates of a set
            if (first.regionMatches(true, 0, "light-dark(", 0, 11)
                    || first.toLowerCase(Locale.ROOT).contains("image-set(")) {
                return null;
            }
            CgUiImage image = first.startsWith("\"") || first.startsWith("'") ? parseUrl(first) : layer(first);
            if (image == null || image == CgUiImage.NONE || image instanceof CgUiImage.ImageSet) return null;
            Float resolution = null;
            String type = null;
            for (String token : tokens.subList(1, tokens.size())) {
                String lower = token.toLowerCase(Locale.ROOT);
                if (type == null && lower.startsWith("type(") && lower.endsWith(")")
                        && STRING.matcher(lower.substring(5, lower.length() - 1).trim()).matches()) {
                    type = unquote(lower.substring(5, lower.length() - 1).trim());
                } else if (resolution == null && resolution(lower) != null) {
                    resolution = resolution(lower);
                } else {
                    return null;
                }
            }
            if (type != null && !IMAGE_TYPES.contains(type)) continue;
            float at = resolution == null ? 1f : resolution;
            // One of no resolution would be drawn without end
            if (at > 0f && taken.add(at)) options.add(new CgUiImage.ImageSet.Option(image, at));
        }
        return options.isEmpty() ? CgUiImage.NONE : new CgUiImage.ImageSet(options);
    }

    private static final Pattern STRING = Pattern.compile("\"(\\\\.|[^\"\\\\])*\"|'(\\\\.|[^'\\\\])*'");

    /** A CSS resolution as device pixels per logical pixel, or null: {@code 2x}, {@code 2dppx}, {@code 192dpi}. */
    @Nullable
    private static Float resolution(String token) {
        if (token.startsWith("calc(")) return computed(token);
        String unit = token.endsWith("dppx") ? "dppx" : token.endsWith("dpcm") ? "dpcm" : token.endsWith("dpi") ? "dpi"
                : token.endsWith("x") ? "x" : null;
        if (unit == null) return null;
        Float value = number(token.substring(0, token.length() - unit.length()));
        if (value == null || value < 0f) return null;
        return switch (unit) {
            case "dpi" -> value / 96f;
            case "dpcm" -> value * 2.54f / 96f;
            default -> value;
        };
    }

    private static final Pattern RESOLUTION = Pattern.compile("([\\d.]+)(dppx|dpcm|dpi|x)\\b");

    /** {@code calc()} of resolutions, worked out in {@code dppx}: a px stands in, so a bare number added is refused. */
    @Nullable
    private static Float computed(String calc) {
        Matcher found = RESOLUTION.matcher(calc);
        StringBuilder plain = new StringBuilder();
        boolean any = false;
        while (found.find()) {
            Float one = resolution(found.group());
            if (one == null) return null;
            found.appendReplacement(plain, one.floatValue() + "px");
            any = true;
        }
        found.appendTail(plain);
        if (!any) return null;
        String folded = CssMath.fold(plain.toString());
        if (!folded.endsWith("px")) return null;
        Float value = number(folded.substring(0, folded.length() - 2));
        // Below nothing is clamped, as CSS clamps math
        return value == null ? null : Math.max(value, 0f);
    }

    /** {@code url(path)}, quoted or not, as CSS writes it. */
    @Nullable
    static CgUiImage parseUrl(String args) {
        String text = args.trim();
        // CSS's url modifiers follow the quoted address, and none of them is taken
        if ((text.startsWith("\"") || text.startsWith("'")) && !text.endsWith(text.substring(0, 1))) return null;
        String path = unquote(text);
        return path.isEmpty() ? null : ofAddress(path);
    }

    /**
     * The picture at an address, as {@code url()} reads it: an {@code .svg} is drawn as shapes, sharp at any size, and
     * anything else is a picture made of pixels.
     *
     * <pre>{@code
     * CgUiImage lantern = ImageValue.ofAddress("mymod:textures/gui/lantern.svg");
     * CgUiImage gem = ImageValue.ofAddress("mymod:textures/gui/loot.svg#gem");       // one drawing in the file
     * CgUiImage avatar = ImageValue.ofAddress("https://example.com/avatar.webp");
     * }</pre>
     */
    public static CgUiImage ofAddress(String path) {
        // An SVG is a vector, drawn through the icon path: a file or address named .svg, or a data: URL of its type
        if (SvgPicture.named(path)) {
            return new CgUiImage.Icon(path, false, 0xFFFFFFFF, false, 0f, null);
        }
        return CgUiImage.Picture.of(path);
    }

    /** A path argument of {@code image()} or {@code sprite()}: a string, or a {@code url()}. */
    private static String path(String arg) {
        String value = arg.trim();
        if (value.length() > 5 && value.regionMatches(true, 0, "url(", 0, 4) && value.endsWith(")")) {
            value = value.substring(4, value.length() - 1).trim();
        }
        return unquote(value);
    }

    /** {@code image("path"[, "x y w h"][, "refW refH"][, #tint])}, the trailing arguments in any order. */
    @Nullable
    static CgUiImage parseImage(String args) {
        List<String> parts = CssParsingUtil.splitTopLevelCommas(args);
        if (parts.isEmpty()) return null;
        String first = parts.get(0).trim();
        boolean quoted = first.startsWith("\"") || first.startsWith("'");
        if (!quoted) {
            // CSS's `image(<color>)`: a solid colour
            Integer solid = ColorValue.parseCssColor(first);
            if (solid != null) return parts.size() == 1 ? CgUiImage.color(solid) : null;
            // A path names a namespace, a folder or an extension: a bare word is a mistake
            if (first.indexOf(':') < 0 && first.indexOf('.') < 0 && first.indexOf('/') < 0) return null;
        }
        CgUiImage.Picture picture = CgUiImage.Picture.of(path(parts.get(0)));
        for (int i = 1; i < parts.size(); i++) {
            String arg = unquote(parts.get(i).trim());
            int[] region = ints(arg, 4);
            if (region != null) {
                picture = picture.region(region[0], region[1], region[2], region[3]);
                continue;
            }
            int[] reference = ints(arg, 2);
            if (reference != null) {
                picture = picture.reference(reference[0], reference[1]);
                continue;
            }
            Integer tint = ColorValue.parseCssColor(arg);
            if (tint == null) return null;
            picture = picture.tint(tint);
        }
        return picture;
    }

    /** {@code sprite("path", "x y w h", "l t r b"[, "refW refH"][, "<repeat>[ <repeat>]"])}. */
    @Nullable
    static CgUiImage parseSprite(String args) {
        List<String> parts = CssParsingUtil.splitTopLevelCommas(args);
        if (parts.size() < 3) return null;
        int[] region = ints(unquote(parts.get(1).trim()), 4);
        int[] slices = ints(unquote(parts.get(2).trim()), 4);
        if (region == null || slices == null) return null;
        CgUiImage.Picture picture = CgUiImage.Picture.of(path(parts.get(0)))
                .region(region[0], region[1], region[2], region[3]).slices(slices[0], slices[1], slices[2], slices[3]);
        for (int i = 3; i < parts.size(); i++) {
            String arg = unquote(parts.get(i).trim());
            int[] reference = ints(arg, 2);
            if (reference != null) {
                picture = picture.reference(reference[0], reference[1]);
                continue;
            }
            CgUiImage.Repeat[] repeat = repeatPair(arg);
            if (repeat == null) return null;
            picture = picture.repeat(repeat[0], repeat[1]);
        }
        return picture;
    }

    /** {@code border-image-repeat}'s one or two keywords, the second defaulting to the first; null for neither. */
    @Nullable
    static CgUiImage.Repeat[] repeatPair(@Nullable String raw) {
        if (raw == null) return null;
        String[] words = raw.trim().toLowerCase(Locale.ROOT).split("\\s+");
        if (words.length == 0 || words.length > 2) return null;
        CgUiImage.Repeat x = CgUiImage.Repeat.parse(words[0]);
        if (x == null) return null;
        CgUiImage.Repeat y = words.length == 2 ? CgUiImage.Repeat.parse(words[1]) : x;
        return y == null ? null : new CgUiImage.Repeat[]{x, y};
    }

    /** {@code asset("sheet", "element")}. */
    @Nullable
    static CgUiImage parseAsset(String args) {
        List<String> parts = CssParsingUtil.splitTopLevelCommas(args);
        if (parts.size() != 2) return null;
        String sheet = unquote(parts.get(0).trim()), element = unquote(parts.get(1).trim());
        if (sheet.isEmpty() || element.isEmpty()) return null;
        return new CgUiImage.Sheet(sheet, element);
    }

    /** {@code paint(name)}: the painter registered under {@code name}, looked up when it draws. */
    @Nullable
    static CgUiImage parsePaint(String args) {
        List<String> parts = CssParsingUtil.splitTopLevelCommas(args);
        if (parts.isEmpty()) return null;
        String name = unquote(parts.get(0).trim());
        if (name.isEmpty()) return null;
        List<String> arguments = new ArrayList<>();
        for (int i = 1; i < parts.size(); i++) {
            String argument = parts.get(i).trim();
            if (argument.isEmpty()) return null;
            arguments.add(argument);
        }
        // A painter known now says what its arguments are; one registered later is asked when it draws
        CgUiPainter known = CgUiPainter.registered(name);
        if (known != null && !known.inputArguments().isEmpty()) {
            List<String> syntaxes = known.inputArguments();
            if (syntaxes.size() != arguments.size()) return null;
            for (int i = 0; i < syntaxes.size(); i++) if (!PaintInput.matches(syntaxes.get(i), arguments.get(i))) return null;
        }
        return new CgUiImage.Painted(name, new CgUiPainter.ByName(name), List.copyOf(arguments));
    }

    /** {@code cross-fade(<a> <p>%, <b>)}: {@code a} at {@code p}, {@code b} at the rest. */
    @Nullable
    static CgUiImage parseCrossFade(String args) {
        List<String> parts = CssParsingUtil.splitTopLevelCommas(args);
        if (parts.size() != 2) return null;
        // Each side may say its share, before or after; one that doesn't takes what the other leaves, or half
        float[] shares = {Float.NaN, Float.NaN};
        CgUiImage[] sides = new CgUiImage[2];
        for (int i = 0; i < 2; i++) {
            String side = parts.get(i).trim();
            int space = side.lastIndexOf(' ');
            String share = null;
            if (space > 0 && side.endsWith("%")) {
                share = side.substring(space + 1);
                side = side.substring(0, space).trim();
            } else if ((space = side.indexOf(' ')) > 0 && side.substring(0, space).endsWith("%")) {
                share = side.substring(0, space);
                side = side.substring(space + 1).trim();
            }
            if (share != null) {
                Float percent = number(share.substring(0, share.length() - 1));
                if (percent == null || percent < 0f || percent > 100f) return null;
                shares[i] = percent / 100f;
            }
            if ((sides[i] = faded(side)) == null) return null;
        }
        float first = !Float.isNaN(shares[0]) ? shares[0] : !Float.isNaN(shares[1]) ? 1f - shares[1] : 0.5f;
        // Two shares that don't make a whole are scaled to one
        if (!Float.isNaN(shares[0]) && !Float.isNaN(shares[1]) && shares[0] + shares[1] > 0f) {
            first = shares[0] / (shares[0] + shares[1]);
        }
        return new CgUiImage.CrossFade(sides[0], sides[1], 1f - first);
    }

    /** One side of a {@code cross-fade()}: an image, or a colour by name. */
    @Nullable
    private static CgUiImage faded(String value) {
        CgUiImage image = layer(value);
        if (image != null) return image;
        Integer solid = ColorValue.parseCssColor(value);
        return solid == null ? null : CgUiImage.color(solid);
    }

    // ── Tokens ────────────────────────────────────────────────────────────────

    /**
     * {@code <n>} percent as the float nearest {@code n / 100}. Divided as floats, a third of the stops land a step
     * off: 78.9% would be 0.78900003, not 0.789.
     */
    @Nullable
    private static Float fraction(String digits) {
        try {
            return (float) (Double.parseDouble(digits) / 100.0);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    @Nullable
    private static Float number(String raw) {
        try {
            return Float.parseFloat(raw.endsWith("px") ? raw.substring(0, raw.length() - 2) : raw);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** Exactly {@code count} integers separated by spaces, or null. */
    @Nullable
    private static int[] ints(String raw, int count) {
        String[] tokens = raw.trim().split("\\s+");
        if (tokens.length != count) return null;
        int[] out = new int[count];
        try {
            for (int i = 0; i < count; i++) out[i] = Integer.parseInt(tokens[i]);
        } catch (NumberFormatException e) {
            return null;
        }
        return out;
    }

    private static String unquote(String s) {
        if (s.length() >= 2 && (s.charAt(0) == '"' || s.charAt(0) == '\'') && s.charAt(s.length() - 1) == s.charAt(0)) {
            return s.substring(1, s.length() - 1);
        }
        return s;
    }
}
