package com.crystalgui.style.property.visual.text;

import com.crystalgui.style.property.visual.image.ImageValue;
import com.crystalgui.style.property.StyleValue;
import com.crystalgui.style.sheet.syntax.CssToken;
import com.crystalgui.style.sheet.syntax.CssTokenizer;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;

/**
 * CSS {@code content} on {@code ::before} and {@code ::after}: strings, {@code attr()}, {@code counter()},
 * {@code counters()}, the quote words and pictures ({@code url()}, {@code image-set()} or a gradient), side by side; {@code none} and {@code normal}
 * generate nothing, and {@code ""} generates an empty string.
 *
 * <pre>{@code
 * text.coins::before { content: "$ "; color: gold; }
 * text.loot::after   { content: " (" attr(rarity, "common") ")"; }   // an attribute the element's Java declares
 * text.step::before  { counter-increment: step; content: counter(step, upper-roman) ". "; }
 * text.speech::before { content: open-quote; }
 * panel.new::before  { content: url(new-badge.png); }                // a container's, not a text element's
 * }</pre>
 *
 * The alternative text after a {@code /} is read and dropped: nothing here speaks.
 *
 * @param pieces what is generated, in order, or null for nothing
 */
public record GeneratedContent(@Nullable List<Piece> pieces) {

    public enum Kind { STRING, ATTR, COUNTER, COUNTERS, OPEN_QUOTE, CLOSE_QUOTE, NO_OPEN_QUOTE, NO_CLOSE_QUOTE, URL, IMAGE }

    /**
     * @param value     a string's text, a URL, or the name of an attribute or counter
     * @param extra     an {@code attr()}'s fallback or a {@code counters()}'s separator
     * @param style     how a counter's number is written
     */
    public record Piece(Kind kind, String value, String extra, CounterFormat style) {
        boolean isPicture() {
            return kind == Kind.URL || kind == Kind.IMAGE;
        }

        static Piece of(Kind kind, String value) {
            return new Piece(kind, value, "", CounterStyle.DECIMAL);
        }
    }

    /** Where counters and quotes stand at the point in the document being written. */
    public interface Counting {
        /** {@code name}'s values, outermost first; never empty. */
        int[] counter(String name);

        /** The opening mark, going one quote deeper. */
        String openQuote(boolean written);

        /** The closing mark, coming one quote out. */
        String closeQuote(boolean written);
    }

    public static final GeneratedContent NONE = new GeneratedContent(null);

    /** The two pseudo-elements, as the names their styles are kept under: no {@code ::highlight()} can say them. */
    public static final String BEFORE = "::before", AFTER = "::after", MARKER = "::marker";

    /**
     * The string generated for an element whose attributes {@code attributes} reads; null for nothing, and for a
     * picture. Counters and quotes are left out: {@link #text(Function, Counting)} writes them.
     */
    @Nullable
    public String text(Function<String, String> attributes) {
        return text(attributes, null);
    }

    @Nullable
    public String text(Function<String, String> attributes, @Nullable Counting counting) {
        if (pieces == null || picture() != null) return null;
        StringBuilder out = new StringBuilder();
        for (Piece piece : pieces) {
            switch (piece.kind()) {
                case STRING -> out.append(piece.value());
                case ATTR -> {
                    String value = attributes.apply(piece.value());
                    // An attribute never set holds "", which is as good as absent
                    out.append(value != null && !value.isEmpty() ? value : piece.extra());
                }
                case COUNTER, COUNTERS -> {
                    if (counting == null) break;
                    int[] values = counting.counter(piece.value());
                    int from = piece.kind() == Kind.COUNTER ? values.length - 1 : 0;
                    for (int i = from; i < values.length; i++) {
                        if (i > from) out.append(piece.extra());
                        out.append(piece.style().format(values[i]));
                    }
                }
                case OPEN_QUOTE, NO_OPEN_QUOTE -> {
                    if (counting != null) out.append(counting.openQuote(piece.kind() == Kind.OPEN_QUOTE));
                }
                case CLOSE_QUOTE, NO_CLOSE_QUOTE -> {
                    if (counting != null) out.append(counting.closeQuote(piece.kind() == Kind.CLOSE_QUOTE));
                }
                case URL, IMAGE -> {
                }
            }
        }
        return out.toString();
    }

    /** The {@code url()}'s address where the content is a picture, else null. */
    @Nullable
    public String picture() {
        return pieces != null && pieces.size() == 1 && pieces.get(0).isPicture() ? pieces.get(0).value() : null;
    }

    /**
     * Where a picture stands beside anything else, the content cut into what each box shows, in order: a picture
     * alone, or the text between two. Null where one box shows it all.
     *
     * <pre>{@code
     * GeneratedContent.parse("url(coin.png) \"40\"").runs();   // the picture, then "40"
     * }</pre>
     */
    @Nullable
    public List<GeneratedContent> runs() {
        if (pieces == null || pieces.size() < 2 || pieces.stream().noneMatch(Piece::isPicture)) return null;
        List<GeneratedContent> out = new ArrayList<>();
        int from = 0;
        for (int i = 0; i <= pieces.size(); i++) {
            if (i < pieces.size() && !pieces.get(i).isPicture()) continue;
            if (i > from) out.add(new GeneratedContent(pieces.subList(from, i)));
            if (i < pieces.size()) out.add(new GeneratedContent(pieces.subList(i, i + 1)));
            from = i + 1;
        }
        return out;
    }

    public boolean readsAttributes() {
        if (pieces != null) {
            for (Piece piece : pieces) {
                if (piece.kind() == Kind.ATTR) return true;
            }
        }
        return false;
    }

    /** Whether what is written depends on the elements before this one. */
    public boolean counts() {
        if (pieces != null) {
            for (Piece piece : pieces) {
                switch (piece.kind()) {
                    case COUNTER, COUNTERS, OPEN_QUOTE, CLOSE_QUOTE, NO_OPEN_QUOTE, NO_CLOSE_QUOTE -> {
                        return true;
                    }
                    default -> {
                    }
                }
            }
        }
        return false;
    }

    @Nullable
    public static GeneratedContent parse(String raw) {
        String value = raw.trim();
        if (value.equalsIgnoreCase("none") || value.equalsIgnoreCase("normal")) return NONE;
        List<Piece> pieces = new ArrayList<>();
        boolean alternative = false;
        int i = 0;
        while (i < value.length()) {
            char c = value.charAt(i);
            if (Character.isWhitespace(c)) {
                i++;
                continue;
            }
            if (c == '/' && !alternative && !pieces.isEmpty()) {
                // What follows is read as strictly as what came before, then dropped
                GeneratedContent spoken = parse(value.substring(i + 1));
                if (spoken == null || spoken.pieces == null) return null;
                for (Piece piece : spoken.pieces) {
                    if (piece.kind() != Kind.STRING && piece.kind() != Kind.ATTR && piece.kind() != Kind.COUNTER
                            && piece.kind() != Kind.COUNTERS) return null;
                }
                break;
            }
            if (c == '"' || c == '\'') {
                StringBuilder out = new StringBuilder();
                i = CssStrings.read(value, i + 1, c, out);
                if (i < 0) return null;
                pieces.add(Piece.of(Kind.STRING, out.toString()));
                continue;
            }
            int end = i;
            while (end < value.length() && (Character.isLetter(value.charAt(end)) || value.charAt(end) == '-')) end++;
            if (end == i) return null;
            String word = value.substring(i, end).toLowerCase(Locale.ROOT);
            if (end < value.length() && value.charAt(end) == '(') {
                int close = closing(value, end);
                if (close < 0) return null;
                Piece piece = function(word, value.substring(end + 1, close).trim());
                if (piece == null) return null;
                pieces.add(piece);
                i = close + 1;
                continue;
            }
            Kind quote = switch (word) {
                case "open-quote" -> Kind.OPEN_QUOTE;
                case "close-quote" -> Kind.CLOSE_QUOTE;
                case "no-open-quote" -> Kind.NO_OPEN_QUOTE;
                case "no-close-quote" -> Kind.NO_CLOSE_QUOTE;
                default -> null;
            };
            if (quote == null) return null;
            pieces.add(Piece.of(quote, ""));
            i = end;
        }
        if (pieces.isEmpty()) return null;
        return new GeneratedContent(List.copyOf(pieces));
    }

    /** The {@code )} that closes the one opened at {@code open}, past any string, or -1. */
    private static int closing(String value, int open) {
        int depth = 0;
        for (int i = open; i < value.length(); i++) {
            char c = value.charAt(i);
            if (c == '"' || c == '\'') {
                i = CssStrings.read(value, i + 1, c, new StringBuilder()) - 1;
                if (i < 0) return -1;
            } else if (c == '(') {
                depth++;
            } else if (c == ')' && --depth == 0) {
                return i;
            }
        }
        return -1;
    }

    /** The words CSS keeps from naming a counter or its style. */
    private static boolean reserved(String word) {
        return word.matches("(?i)initial|inherit|unset|default|revert|revert-layer");
    }

    @Nullable
    private static Piece function(String name, String inside) {
        List<String> args = arguments(inside);
        String first = args.get(0);
        switch (name) {
            case "url": {
                // Not by argument: a data: URL has commas of its own
                String address = unquoted(inside) != null ? unquoted(inside) : inside;
                return address.isEmpty() ? null : Piece.of(Kind.URL, address);
            }
            case "attr": {
                if (args.size() > 2 || !first.matches("[\\w-]+")) return null;
                String fallback = args.size() > 1 ? unquoted(args.get(1)) : "";
                return fallback == null ? null : new Piece(Kind.ATTR, first, fallback, CounterStyle.DECIMAL);
            }
            case "counter":
            case "counters": {
                boolean all = name.equals("counters");
                int styleAt = all ? 2 : 1;
                String counter = identifier(first);
                if (counter == null || counter.equalsIgnoreCase("none") || reserved(counter)
                        || args.size() < styleAt || args.size() > styleAt + 1) {
                    return null;
                }
                String separator = all ? unquoted(args.get(1)) : "";
                String written = args.size() > styleAt ? args.get(styleAt) : null;
                if (written != null && reserved(written)) return null;
                // A predefined style is known now; any other identifier is a sheet's @counter-style, found when it is used
                CounterFormat style = written == null ? CounterStyle.DECIMAL
                        : written.startsWith("symbols(") ? CounterStyles.resolve(written)
                        : CounterStyle.of(written) != null
                        ? CounterStyle.of(written)
                        : written.matches("-?[A-Za-z_][\\w-]*") ? new CounterStyles.Named(written) : null;
                return separator == null || style == null ? null
                        : new Piece(all ? Kind.COUNTERS : Kind.COUNTER, counter, separator, style);
            }
            case "image-set", "-webkit-image-set", "linear-gradient", "radial-gradient", "conic-gradient",
                 "repeating-linear-gradient", "repeating-radial-gradient", "repeating-conic-gradient": {
                String written = name + "(" + inside + ")";
                return ImageValue.parse(written) == null ? null : Piece.of(Kind.IMAGE, written);
            }
            default:
                return null;
        }
    }

    /** The name {@code text} is as one CSS identifier, its escapes read, else null. */
    @Nullable
    private static String identifier(String text) {
        CssTokenizer tokens = new CssTokenizer(text, false);
        if (tokens.next() != CssToken.IDENT) return null;
        String name = tokens.text();
        return tokens.next() == CssToken.EOF ? name : null;
    }

    private static List<String> arguments(String inside) {
        List<String> out = new ArrayList<>();
        int from = 0;
        for (int i = 0; i < inside.length(); i++) {
            char c = inside.charAt(i);
            if (c == '"' || c == '\'') {
                int end = CssStrings.read(inside, i + 1, c, new StringBuilder());
                if (end < 0) break;
                i = end - 1;
            } else if (c == ',') {
                out.add(inside.substring(from, i).trim());
                from = i + 1;
            }
        }
        out.add(inside.substring(from).trim());
        return out;
    }

    /** What {@code text} says when it is one whole string, else null. */
    @Nullable
    private static String unquoted(String text) {
        if (text.isEmpty() || text.charAt(0) != '"' && text.charAt(0) != '\'') return null;
        StringBuilder out = new StringBuilder();
        return CssStrings.read(text, 1, text.charAt(0), out) == text.length() ? out.toString() : null;
    }

    @Override
    public String toString() {
        if (pieces == null) return "none";
        StringBuilder out = new StringBuilder();
        for (Piece piece : pieces) {
            if (!out.isEmpty()) out.append(' ');
            String style = piece.style() == CounterStyle.DECIMAL ? "" : ", " + piece.style().css();
            switch (piece.kind()) {
                case STRING -> out.append(CssStrings.write(piece.value()));
                case ATTR -> out.append("attr(").append(piece.value())
                        .append(piece.extra().isEmpty() ? "" : ", " + CssStrings.write(piece.extra())).append(')');
                case COUNTER -> out.append("counter(").append(piece.value()).append(style).append(')');
                case COUNTERS -> out.append("counters(").append(piece.value()).append(", ")
                        .append(CssStrings.write(piece.extra())).append(style).append(')');
                case URL -> out.append("url(").append(CssStrings.write(piece.value())).append(')');
                case IMAGE -> out.append(piece.value());
                default -> out.append(piece.kind().name().toLowerCase(Locale.ROOT).replace('_', '-'));
            }
        }
        return out.toString();
    }

    public static final class Value extends StyleValue<GeneratedContent> {
        public Value(String raw) {
            super(raw);
        }

        @Override
        @Nullable
        protected GeneratedContent doCompute(String raw) {
            return GeneratedContent.parse(raw);
        }
    }
}
