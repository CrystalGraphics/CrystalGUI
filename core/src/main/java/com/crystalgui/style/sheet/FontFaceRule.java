package com.crystalgui.style.sheet;

import com.crystalgraphics.api.font.CgFontCapabilities;
import com.crystalgraphics.storage.web.CgDataUrl;
import com.crystalgraphics.storage.web.CgWebUrl;
import com.crystalgraphics.text.font.CodePointCoverage;
import com.crystalgui.core.CrystalGuiCore;
import com.crystalgui.style.property.visual.text.FontStyleValue;
import com.crystalgui.style.sheet.syntax.CssSyntax;
import com.crystalgui.style.CssParsingUtil;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * One {@code @font-face} rule: a font file declared as one face of a family, with the weights and slants it draws.
 * Every face declared under one name makes that name a family {@code font-family} can use, matched as a browser
 * matches.
 *
 * <pre>{@code
 * @font-face { font-family: "Quest Serif"; src: url("mymod:QuestSerif-Regular.ttf"); }
 * @font-face { font-family: "Quest Serif"; src: url("mymod:QuestSerif-Bold.ttf"); font-weight: bold; }
 * @font-face { font-family: "Quest Serif"; src: url("mymod:QuestSerif-Italic.ttf"); font-style: italic; }
 * @font-face { font-family: "Quest Sans"; src: url("mymod:QuestSans-Variable.ttf"); font-weight: 100 900; }
 * // one face in two files: each is loaded once text needs a character of its range
 * @font-face { font-family: "Quest CJK"; src: url("mymod:Cjk-latin.woff2"); unicode-range: U+0-FF; }
 * @font-face { font-family: "Quest CJK"; src: url("mymod:Cjk-kana.woff2");  unicode-range: U+3040-30FF, U+4E??; }
 * .title { font-family: "Quest Serif"; font-weight: bold; }   // the Bold file, nothing synthesised
 * }</pre>
 *
 * <ul>
 *   <li>{@code src} is a list tried in order: {@code url("mymod:File.ttf")}, read from {@code assets/mymod/ui/fonts/}
 *       as {@code font-family} reads a path, or {@code local("Arial")}, an installed family. A {@code format()} other
 *       than TrueType, OpenType, a collection, WOFF or WOFF2 skips its source.</li>
 *   <li>Any other {@code url()} is read as a sheet's is ({@link SheetUrls}): relative to the sheet's folder or web
 *       address, with no {@code ui/fonts/} added; in a server's sheet a web address is fetched through that server and
 *       a file of this machine skips its source.</li>
 *   <li>{@code font-weight} is one weight or a range; {@code font-style} {@code normal}, {@code italic}, or
 *       {@code oblique} with an angle or a range. Left out, each is normal: a variable font needs its range written,
 *       {@code font-weight: 100 900}, or its other weights are synthesised.</li>
 *   <li>{@code unicode-range} limits a face to those characters. Rules of one family, weight and style then make one
 *       face: a character takes the last declared rule that has it, else the next {@code font-family} entry. Line
 *       height comes from the file covering a space.</li>
 *   <li>A rule with no {@code font-family} or no usable {@code src} is skipped with a warning. A descriptor CrystalGUI
 *       does not read, or an {@code unicode-range} it cannot, is ignored with one.</li>
 * </ul>
 *
 * @param family       the family name, as {@code font-family} names it
 * @param sources      the files to try, in order
 * @param capabilities the weights and slants this face draws
 * @param italic       {@code font-style: italic}: an italic design, which an {@code oblique} uses only when the family
 *                     has no other face. {@code oblique} declares a face that answers obliques
 * @param range        {@code unicode-range}; null for every character
 * @param place        where it is written
 */
public record FontFaceRule(String family, List<Source> sources, CgFontCapabilities capabilities, boolean italic,
                           @Nullable CodePointCoverage range, SourcePlace place) {

    /**
     * One entry of {@code src}.
     *
     * @param local {@code local(...)}: an installed family; else a font file's path
     * @param name  the family or the path
     */
    public record Source(boolean local, String name) {
    }

    private static final List<String> FORMATS = List.of("truetype", "opentype", "collection",
            "truetype-variations", "opentype-variations", "woff", "woff2", "woff-variations", "woff2-variations");
    private static final List<String> TECHS = List.of("variations", "features-opentype");

    /** The rule the descriptors make, or empty with a warning naming what is wrong. */
    static Optional<FontFaceRule> parse(List<CssSyntax.Declaration> descriptors, SourcePlace place,
                                        @Nullable String file) {
        String family = null;
        List<Source> sources = null;
        float minWeight = 400, maxWeight = 400, minSlope = 0, maxSlope = 0;
        boolean italic = false;
        CodePointCoverage unicodeRange = null;
        for (CssSyntax.Declaration each : descriptors) {
            String name = each.name().toLowerCase(Locale.ROOT);
            String value = each.value().trim();
            try {
                switch (name) {
                    case "font-family" -> family = familyName(value);
                    case "src" -> sources = sources(value, place, file);
                    case "font-weight" -> {
                        float[] range = weights(value);
                        minWeight = range[0];
                        maxWeight = range[1];
                    }
                    case "font-style" -> {
                        italic = value.equalsIgnoreCase("italic");
                        float[] range = slopes(value);
                        minSlope = range[0];
                        maxSlope = range[1];
                    }
                    case "unicode-range" -> {
                        // As CSS: a range that cannot be read costs the descriptor, not the rule
                        CodePointCoverage read = unicodeRange(value);
                        if (read != null) unicodeRange = read;
                        else CrystalGuiCore.LOGGER.warn("{} is '{}', which is not a list of U+ ranges — ignoring it",
                                place.of(name), value);
                    }
                    default -> CrystalGuiCore.LOGGER.warn("{} is not an @font-face descriptor CrystalGUI reads — ignoring it",
                            place.of(name));
                }
            } catch (IllegalArgumentException wrong) {
                CrystalGuiCore.LOGGER.warn("{} is '{}', which @font-face does not take ({}) — skipping the rule",
                        place.of(name), value, wrong.getMessage());
                return Optional.empty();
            }
        }
        if (family == null || sources == null || sources.isEmpty()) {
            CrystalGuiCore.LOGGER.warn("{}:{} Skipping an @font-face with no {}", place.sheet(), place.line(),
                    family == null ? "font-family" : "src it can load");
            return Optional.empty();
        }
        return Optional.of(new FontFaceRule(family, List.copyOf(sources),
                new CgFontCapabilities(minWeight, maxWeight, minSlope, maxSlope), italic, unicodeRange, place));
    }

    private static final Pattern RANGE = Pattern.compile("[uU]\\+([0-9a-fA-F?]{1,6})(?:-([0-9a-fA-F]{1,6}))?");

    /** {@code U+26}, {@code U+0-7F} and {@code U+4??}, comma separated; null where one is none of those. */
    @Nullable
    private static CodePointCoverage unicodeRange(String value) {
        CodePointCoverage.Builder ranges = new CodePointCoverage.Builder();
        for (String part : value.split(",")) {
            Matcher m = RANGE.matcher(part.trim());
            if (!m.matches()) return null;
            String first = m.group(1);
            boolean wild = first.indexOf('?') >= 0;
            // Wildcards trail, and take no end
            if (wild && (m.group(2) != null || !first.matches("[0-9a-fA-F]*\\?+"))) return null;
            int start = Integer.parseInt(first.replace('?', '0'), 16);
            int end = wild ? Integer.parseInt(first.replace('?', 'F'), 16)
                    : m.group(2) == null ? start : Integer.parseInt(m.group(2), 16);
            if (start > end || start > Character.MAX_CODE_POINT) return null;
            ranges.add(start, Math.min(end, Character.MAX_CODE_POINT));
        }
        CodePointCoverage read = ranges.build();
        return read.isEmpty() ? null : read;
    }

    /** A {@code <family-name>}: one string, or identifiers joined by single spaces. */
    static String familyName(String value) {
        String unquoted = unquote(value);
        if (unquoted != null) return unquoted;
        String[] words = value.trim().split("\\s+");
        for (String word : words) {
            if (word.isEmpty() || !Character.isLetter(word.charAt(0)) && word.charAt(0) != '-' && word.charAt(0) != '_') {
                throw new IllegalArgumentException("a family name is a string, or words");
            }
        }
        return String.join(" ", words);
    }

    private static List<Source> sources(String value, SourcePlace place, @Nullable String file) {
        List<Source> out = new ArrayList<>();
        for (String part : CssParsingUtil.splitTopLevelCommas(value)) {
            Source source = source(part.trim());
            if (source == null) continue;
            if (source.local() || file == null) {
                out.add(source);
                continue;
            }
            String found = located(source.name(), file);
            if (!found.isEmpty()) out.add(new Source(false, found));
            else CrystalGuiCore.LOGGER.warn("{} names '{}', which this sheet may not — skipping the source",
                    place.of("src"), source.name());
        }
        return out;
    }

    // namespace:File, FontFamilyCache's font id; "file:///..." is none
    private static final Pattern FONT_ID = Pattern.compile("[a-z0-9_.-]{2,}:(?!/).+");

    /** What a {@code url()} in the sheet {@code file} names, or empty where that sheet may not name it. */
    private static String located(String path, String file) {
        if (!CgWebUrl.is(path) && !CgDataUrl.is(path) && FONT_ID.matcher(path).matches()) return path;
        String found = SheetUrls.against(path, file);
        if (found.equals(path) || found.isEmpty() || CgWebUrl.is(found)) return found;
        // A relative path, now namespace:folder/name: spelled as the asset itself, or ui/fonts/ would be added to it
        int colon = found.indexOf(':');
        return "assets/" + found.substring(0, colon) + "/" + found.substring(colon + 1);
    }

    /** One {@code src} entry, or null for one whose format or technology cannot be read. */
    @Nullable
    private static Source source(String entry) {
        String lower = entry.toLowerCase(Locale.ROOT);
        boolean local = lower.startsWith("local(");
        if (!local && !lower.startsWith("url(")) {
            throw new IllegalArgumentException("each source is url(\"mymod:File.ttf\") or local(\"Family\")");
        }
        int close = closing(entry, entry.indexOf('('));
        String inside = entry.substring(entry.indexOf('(') + 1, close).trim();
        String rest = entry.substring(close + 1).trim().toLowerCase(Locale.ROOT);
        if (local) {
            if (!rest.isEmpty()) throw new IllegalArgumentException("local() takes nothing after it");
            return new Source(true, familyName(inside));
        }
        while (!rest.isEmpty()) {
            boolean format = rest.startsWith("format(");
            if (!format && !rest.startsWith("tech(")) throw new IllegalArgumentException("after url() comes format() or tech()");
            int end = closing(rest, rest.indexOf('('));
            List<String> allowed = format ? FORMATS : TECHS;
            for (String word : CssParsingUtil.splitTopLevelCommas(rest.substring(rest.indexOf('(') + 1, end))) {
                String plain = unquote(word.trim());
                if (!allowed.contains(plain != null ? plain : word.trim())) return null;
            }
            rest = rest.substring(end + 1).trim();
        }
        String path = unquote(inside);
        return new Source(false, path != null ? path : inside);
    }

    private static int closing(String text, int open) {
        int depth = 0;
        char quote = 0;
        for (int i = open; i < text.length(); i++) {
            char c = text.charAt(i);
            if (quote != 0) {
                if (c == quote) quote = 0;
            } else if (c == '"' || c == '\'') {
                quote = c;
            } else if (c == '(') {
                depth++;
            } else if (c == ')' && --depth == 0) {
                return i;
            }
        }
        throw new IllegalArgumentException("a bracket is never closed");
    }

    private static float[] weights(String value) {
        String[] words = value.toLowerCase(Locale.ROOT).trim().split("\\s+");
        if (words.length > 2) throw new IllegalArgumentException("one weight, or a range of two");
        float low = weight(words[0]);
        float high = words.length == 2 ? weight(words[1]) : low;
        return new float[]{Math.min(low, high), Math.max(low, high)};
    }

    private static float weight(String word) {
        if (word.equals("normal")) return 400;
        if (word.equals("bold")) return 700;
        float weight = Float.parseFloat(word);
        if (!(weight >= 1 && weight <= 1000)) throw new IllegalArgumentException("a weight is from 1 to 1000");
        return weight;
    }

    private static float[] slopes(String value) {
        String lower = value.toLowerCase(Locale.ROOT).trim();
        if (lower.equals("normal")) return new float[]{0, 0};
        if (lower.equals("italic")) return new float[]{CgFontCapabilities.ITALIC_SLOPE, CgFontCapabilities.ITALIC_SLOPE};
        if (lower.equals("oblique")) return new float[]{CgFontCapabilities.ITALIC_SLOPE, CgFontCapabilities.ITALIC_SLOPE};
        if (!lower.startsWith("oblique ")) throw new IllegalArgumentException("normal, italic or oblique");
        String[] angles = lower.substring("oblique ".length()).trim().split("\\s+");
        if (angles.length > 2) throw new IllegalArgumentException("one angle, or a range of two");
        float low = angle(angles[0]);
        float high = angles.length == 2 ? angle(angles[1]) : low;
        return new float[]{Math.min(low, high), Math.max(low, high)};
    }

    private static float angle(String text) {
        float degrees = FontStyleValue.degrees(text);
        if (degrees < -90 || degrees > 90) throw new IllegalArgumentException("an angle is from -90deg to 90deg");
        return degrees;
    }

    @Nullable
    private static String unquote(String s) {
        if (s.length() >= 2 && (s.charAt(0) == '"' || s.charAt(0) == '\'') && s.charAt(s.length() - 1) == s.charAt(0)) {
            return s.substring(1, s.length() - 1);
        }
        return null;
    }
}
