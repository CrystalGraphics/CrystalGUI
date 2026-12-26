package com.crystalgui.style.variable;

import java.util.regex.Pattern;
import com.crystalgui.style.sheet.syntax.CssSyntax;
import com.crystalgui.style.sheet.syntax.CssToken;
import com.crystalgui.style.sheet.syntax.CssTokenizer;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * A value's text with its {@code var()} references found, read once and substituted for each set of variables.
 *
 * <pre>{@code
 * VarText text = VarText.parse("1px solid var(--line, #444)");
 * text.names();                                        // --line
 * text.substitute(name -> null);                       // "1px solid #444"
 * text.substitute(Map.of("--line", "gold")::get);      // "1px solid gold"
 * VarText.parse("var(line)");                          // null: no such reference
 *
 * VarText pick = VarText.parse("light-dark(#222, #eee)");
 * pick.substitute(Map.of(VarText.SCHEME, "dark")::get);    // "#eee": the element's theme is dark
 * }</pre>
 *
 * <ul>
 *   <li>A {@code var()} inside a string or an unquoted {@code url()} is text.</li>
 *   <li>A fallback is everything after the first comma, commas and nothing at all included, and may hold a
 *       {@code var()}. It is substituted only when it is used.</li>
 *   <li>What is substituted never joins the text beside it: {@code var(--n)px} is never {@code 10px}.</li>
 *   <li>{@code light-dark(a, b)} is {@code a} when {@link #SCHEME} is {@code light}, or has no value, and {@code b}
 *       otherwise. Either half may hold a {@code var()}.</li>
 * </ul>
 *
 * <p>Substitution is ported from Blink's {@code StyleCascade::ResolveTokensInto} and {@code AppendDataWithFallback}
 * ({@code style_cascade.cc}, BSD-3-Clause).</p>
 */
public final class VarText {

    /** The longest a substituted value gets, Blink's {@code kMaxVariableBytes}: a chain can double at every link. */
    static final int MAX_LENGTH = 2_097_152;

    /** The name {@code light-dark()} looks up: {@code light} or {@code dark}. Not a custom property, so no rule sets it. */
    public static final String SCHEME = "color-scheme";

    /** Fallbacks nested deeper than this make the value malformed. */
    private static final int MAX_NESTING = 64;

    /** Where a reference's value comes from. */
    @FunctionalInterface
    public interface Lookup {
        /** The variable's text, or null when it has none. */
        @Nullable
        String get(String name);

        /** Whether the last answer ends the substitution, its fallback included: a name in its own cycle. */
        default boolean stopped() {
            return false;
        }

        /** What {@code inherit(--name)} reads: the same name one frame out. Where there is no frame, {@link #get}. */
        @Nullable
        default String inherit(String name) {
            return get(name);
        }

        /** What {@code attr(name)} reads: the attribute of the element being styled; null for none. */
        @Nullable
        default String attribute(String name) {
            return null;
        }
    }

    private record Reference(String name, @Nullable VarText fallback) {
    }

    private record Choice(VarText light, VarText dark) {
    }

    /** One {@code condition: value} of an {@code if()}; the condition of {@code else} is null. */
    private record Branch(@Nullable String condition, VarText value) {
    }

    /** {@code if(condition: value; ...; else: value)}: the first value whose condition holds. */
    private record If(List<Branch> branches) {
    }

    /** {@code inherit(--name, fallback)}: the name one frame out, as a function's body sees the caller's. */
    private record Inherit(String name, @Nullable VarText fallback) {
    }

    /** {@code attr(name type(syntax), fallback)}: an attribute of the element being styled. */
    private record Attr(String name, @Nullable String syntax, @Nullable VarText fallback) {
    }

    /** {@code --name(arguments)}: a custom function called. */
    private record Call(String name, List<VarText> arguments) {
    }

    private final String text;
    /** The text between references, and each {@link Reference} or {@link Choice}. */
    // Threads: replaced whole by a refresh, read through a local
    private volatile Object[] parts;
    private volatile String[] names;
    /** Whether a function is called anywhere in it, a fallback or argument included: its names depend on what is declared. */
    private final boolean calls;
    private volatile int version;

    private VarText(String text, List<Object> parts, Set<String> names) {
        this.text = text;
        this.parts = parts.toArray();
        this.names = names.toArray(new String[0]);
        this.calls = containsCall(this.parts);
        this.version = calls ? CustomFunctions.version() : -1;
    }

    private static boolean containsCall(Object[] parts) {
        for (Object part : parts) {
            if (part instanceof Call) return true;
            if (part instanceof Reference reference && reference.fallback() != null && reference.fallback().calls) return true;
            if (part instanceof Choice choice && (choice.light().calls || choice.dark().calls)) return true;
            if (part instanceof If conditional) {
                for (Branch each : conditional.branches()) if (each.value().calls) return true;
            }
        }
        return false;
    }

    /** Reads it again where a function was declared since: the names a call has depend on its function's body. */
    private void refresh() {
        if (!calls) return;
        int now = CustomFunctions.version();
        if (version == now) return;
        VarText fresh = parse(text);
        synchronized (this) {
            if (version == now) return;
            if (fresh != null) {
                parts = fresh.parts;
                names = fresh.names;
            }
            version = now;
        }
    }

    /** Whether {@code value} could hold a reference; one that could not needs no {@link #parse}. */
    public static boolean mayReference(String value) {
        int at = value.indexOf('(');
        while (at >= 0) {
            if (at >= 3 && value.regionMatches(true, at - 3, "var", 0, 3)) return true;
            if (at >= 10 && value.regionMatches(true, at - 10, "light-dark", 0, 10)) return true;
            if (at >= 7 && value.regionMatches(true, at - 7, "inherit", 0, 7)) return true;
            if (at >= 4 && value.regionMatches(true, at - 4, "attr", 0, 4)) return true;
            if (isDashed(value, at)) return true;
            if (at >= 2 && value.regionMatches(true, at - 2, "if", 0, 2) && (at == 2 || !CssTokenizer.isNameChar(value.charAt(at - 3)))) return true;
            at = value.indexOf('(', at + 1);
        }
        return false;
    }

    /** Whether the name before the parenthesis at {@code at} starts with two hyphens: a custom function's. */
    private static boolean isDashed(String value, int at) {
        int from = at;
        while (from > 0 && CssTokenizer.isNameChar(value.charAt(from - 1))) from--;
        return at - from >= 3 && value.charAt(from) == '-' && value.charAt(from + 1) == '-';
    }

    /** Reads {@code value}, or answers null when a {@code var()} in it is malformed. */
    @Nullable
    public static VarText parse(String value) {
        return parse(value, 0);
    }

    @Nullable
    private static VarText parse(String value, int nesting) {
        if (nesting > MAX_NESTING) return null;
        List<Object> parts = new ArrayList<>();
        Set<String> names = new LinkedHashSet<>();
        if (!mayReference(value)) {
            parts.add(value);
            return new VarText(value, parts, names);
        }
        CssTokenizer tokens = new CssTokenizer(value, false);
        int from = 0;
        while (tokens.next() != CssToken.EOF) {
            String function = tokens.type() == CssToken.FUNCTION ? tokens.text().toLowerCase(Locale.ROOT) : "";
            if (function.equals("light-dark(")) {
                if (tokens.start() > from) parts.add(value.substring(from, tokens.start()));
                Choice choice = choice(value, tokens, nesting);
                if (choice == null) return null;
                names.add(SCHEME);
                for (String each : choice.light().names) names.add(each);
                for (String each : choice.dark().names) names.add(each);
                parts.add(choice);
                from = tokens.end();
                continue;
            }
            if (function.equals("if(")) {
                if (tokens.start() > from) parts.add(value.substring(from, tokens.start()));
                List<Branch> branches = branches(value, tokens, nesting);
                if (branches == null) return null;
                for (Branch each : branches) {
                    names.addAll(each.value().names());
                    if (each.condition() != null) {
                        java.util.regex.Matcher variable = Pattern.compile("--[\\w-]+").matcher(each.condition());
                        while (variable.find()) names.add(variable.group());
                    }
                }
                // Always evaluated, even with no variable in it
                names.add("--if");
                parts.add(new If(branches));
                from = tokens.end();
                continue;
            }
            if (function.startsWith("--") && function.length() > 3) {
                if (tokens.start() > from) parts.add(value.substring(from, tokens.start()));
                String callee = function.substring(0, function.length() - 1);
                List<VarText> arguments = arguments(value, tokens, nesting);
                if (arguments == null) return null;
                for (VarText each : arguments) names.addAll(each.names());
                names.addAll(CustomFunctions.free(callee));
                // A call with no variable in it still has to be evaluated, so it counts as a reference
                names.add(callee);
                parts.add(new Call(callee, arguments));
                from = tokens.end();
                continue;
            }
            if (function.equals("attr(")) {
                if (tokens.start() > from) parts.add(value.substring(from, tokens.start()));
                int open = tokens.end();
                int depth = 0;
                do {
                    tokens.next();
                    if (tokens.type() == CssToken.EOF) return null;
                    if (tokens.type() == CssToken.RIGHT_PARENTHESIS && depth == 0) break;
                    if (tokens.type().opens()) depth++;
                    else if (tokens.type().closes()) depth--;
                } while (true);
                String inside = value.substring(open, tokens.start()).trim();
                int comma = topLevelComma(inside);
                String head = (comma < 0 ? inside : inside.substring(0, comma)).trim();
                VarText fallback = null;
                if (comma >= 0) {
                    fallback = parse(inside.substring(comma + 1).trim(), nesting + 1);
                    if (fallback == null) return null;
                    for (String each : fallback.names) names.add(each);
                }
                java.util.regex.Matcher shape = ATTR_HEAD.matcher(head);
                if (!shape.matches()) return null;
                Conditions.readsAttribute(shape.group(1));
                parts.add(new Attr(shape.group(1), shape.group(2), fallback));
                from = tokens.end();
                continue;
            }
            boolean inherit = function.equals("inherit(");
            if (!function.equals("var(") && !inherit) continue;
            if (tokens.start() > from) parts.add(value.substring(from, tokens.start()));
            do tokens.next(); while (tokens.type().blank());
            String name = tokens.text();
            if (tokens.type() != CssToken.IDENT || !CssSyntax.isCustomProperty(name)) return null;
            do tokens.next(); while (tokens.type().blank());
            VarText fallback = null;
            if (tokens.type() == CssToken.COMMA) {
                int start = tokens.end();
                int depth = 0;
                while (true) {
                    tokens.next();
                    if (tokens.type() == CssToken.EOF) break;
                    if (tokens.type() == CssToken.RIGHT_PARENTHESIS && depth == 0) break;
                    if (tokens.type().opens()) depth++;
                    else if (tokens.type().closes()) depth--;
                }
                fallback = parse(value.substring(start, tokens.start()).trim(), nesting + 1);
                if (fallback == null) return null;
                for (String each : fallback.names) names.add(each);
            } else if (tokens.type() != CssToken.RIGHT_PARENTHESIS && tokens.type() != CssToken.EOF) {
                return null;
            }
            names.add(name);
            parts.add(inherit ? new Inherit(name, fallback) : new Reference(name, fallback));
            from = tokens.end();
        }
        if (from < value.length()) parts.add(value.substring(from));
        return new VarText(value, parts, names);
    }

    private static final Pattern ATTR_HEAD =
            Pattern.compile("([-\\w]+)(?:\\s+type\\((.*)\\))?", Pattern.DOTALL);

    private static int topLevelComma(String text) {
        int depth = 0;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '(' || c == '[' || c == '{') depth++;
            else if (c == ')' || c == ']' || c == '}') depth--;
            else if (c == ',' && depth == 0) return i;
        }
        return -1;
    }

    /** {@code if(}'s branches, {@code tokens} left on its {@code )}; null when one is malformed or there are none. */
    @Nullable
    private static List<Branch> branches(String value, CssTokenizer tokens, int nesting) {
        List<Branch> out = new ArrayList<>();
        int start = tokens.end();
        int depth = 0;
        while (true) {
            tokens.next();
            if (tokens.type() == CssToken.EOF) return null;
            boolean end = tokens.type() == CssToken.RIGHT_PARENTHESIS && depth == 0;
            if (end || tokens.type() == CssToken.SEMICOLON && depth == 0) {
                String text = value.substring(start, tokens.start()).trim();
                if (!text.isEmpty()) {
                    int colon = topLevelColon(text);
                    if (colon < 0) return null;
                    String condition = text.substring(0, colon).trim();
                    VarText branch = parse(text.substring(colon + 1).trim(), nesting + 1);
                    if (branch == null || condition.isEmpty()) return null;
                    out.add(new Branch(condition.equalsIgnoreCase("else") ? null : condition, branch));
                }
                start = tokens.end();
                if (end) return out.isEmpty() ? null : out;
                continue;
            }
            if (tokens.type().opens()) depth++;
            else if (tokens.type().closes()) depth--;
        }
    }

    private static int topLevelColon(String text) {
        int depth = 0;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '(' || c == '[') depth++;
            else if (c == ')' || c == ']') depth--;
            else if (c == ':' && depth == 0) return i;
        }
        return -1;
    }

    /**
     * A call's arguments, {@code tokens} left on its {@code )}. Null when one is malformed: empty, holding a {@code !} or
     * {@code ;} of its own, starting {@code --name:} (which CSS keeps for named arguments), or with braces that are not
     * around all of it.
     */
    @Nullable
    private static List<VarText> arguments(String value, CssTokenizer tokens, int nesting) {
        List<VarText> out = new ArrayList<>();
        int start = tokens.end();
        int depth = 0;
        // {...} is one argument whatever commas it holds, and is written without its braces
        boolean braced = false, closed = false, any = false;
        while (true) {
            tokens.next();
            if (tokens.type() == CssToken.EOF) return null;
            boolean end = tokens.type() == CssToken.RIGHT_PARENTHESIS && depth == 0;
            if (end || tokens.type() == CssToken.COMMA && depth == 0) {
                String text = value.substring(start, tokens.start()).trim();
                if (!any) return end && out.isEmpty() ? out : null;
                if (braced) {
                    if (!closed) return null;
                    text = text.substring(text.indexOf('{') + 1, text.lastIndexOf('}')).trim();
                    if (text.isEmpty()) return null;
                } else if (NAMED_ARGUMENT.matcher(text).lookingAt()) {
                    return null;
                }
                VarText argument = parse(text, nesting + 1);
                if (argument == null) return null;
                out.add(argument);
                if (end) return out;
                start = tokens.end();
                braced = closed = any = false;
                continue;
            }
            if (!tokens.type().blank()) {
                char c = value.charAt(tokens.start());
                if (closed) return null;
                if (c == '{' && depth == 0) {
                    if (any) return null;
                    braced = true;
                }
                if (depth == 0 && (c == '!' || c == ';') || braced && depth == 1 && c == '!') return null;
                any = true;
            }
            if (tokens.type().opens()) depth++;
            else if (tokens.type().closes()) {
                depth--;
                if (braced && depth == 0 && value.charAt(tokens.start()) == '}') closed = true;
            }
        }
    }

    private static final Pattern NAMED_ARGUMENT = Pattern.compile("--[\\w-]+\\s*:");

    private static boolean isString(String half) {
        return half.startsWith("\"") || half.startsWith("'");
    }

    /** {@code light-dark(}'s two halves, {@code tokens} left on its {@code )}; null when there aren't exactly two. */
    @Nullable
    private static Choice choice(String value, CssTokenizer tokens, int nesting) {
        int start = tokens.end();
        int comma = -1;
        int depth = 0;
        while (true) {
            tokens.next();
            if (tokens.type() == CssToken.EOF) return null;
            if (tokens.type() == CssToken.RIGHT_PARENTHESIS && depth == 0) break;
            if (tokens.type() == CssToken.COMMA && depth == 0) {
                if (comma >= 0) return null;
                comma = tokens.start();
            }
            if (tokens.type().opens()) depth++;
            else if (tokens.type().closes()) depth--;
        }
        if (comma < 0) return null;
        VarText light = parse(value.substring(start, comma).trim(), nesting + 1);
        VarText dark = parse(value.substring(comma + 1, tokens.start()).trim(), nesting + 1);
        if (light == null || dark == null || light.text.isEmpty() || dark.text.isEmpty()) return null;
        // A colour or a picture, never a bare string
        if (isString(light.text) || isString(dark.text)) return null;
        return new Choice(light, dark);
    }

    /** The text as written. */
    public String text() {
        return text;
    }

    /** Every variable it names, its fallbacks' included, each once. */
    public List<String> names() {
        refresh();
        return List.of(names);
    }

    int nameCount() {
        refresh();
        return names.length;
    }

    String name(int index) {
        return names[index];
    }

    /**
     * Whether its answer can depend on the screen: an {@code if()} asking {@code media()}, or a call to a function,
     * whose body may. Such a value is worked out again when the document's size changes.
     */
    public boolean readsScreen() {
        for (Object part : parts) {
            if (part instanceof Call || part instanceof Attr) return true;
            if (part instanceof If conditional) {
                for (Branch each : conditional.branches()) {
                    if (each.condition() != null && each.condition().toLowerCase(Locale.ROOT).contains("media(")) return true;
                    if (each.value().readsScreen()) return true;
                }
            }
            if (part instanceof Reference reference && reference.fallback() != null && reference.fallback().readsScreen()) return true;
            if (part instanceof Choice choice && (choice.light().readsScreen() || choice.dark().readsScreen())) return true;
        }
        return false;
    }

    /** Whether it names any variable. */
    public boolean hasReferences() {
        refresh();
        return names.length > 0;
    }

    /** The text with every reference filled in, or null when one has no value and no fallback that does. */
    @Nullable
    public String substitute(Lookup lookup) {
        refresh();
        if (names.length == 0) return text;
        StringBuilder out = new StringBuilder();
        return append(out, lookup) ? out.toString() : null;
    }

    private boolean append(StringBuilder out, Lookup lookup) {
        refresh();
        boolean whole = true;
        for (Object part : parts) {
            if (part instanceof String literal) {
                whole &= join(out, literal);
                continue;
            }
            if (part instanceof Choice choice) {
                VarText chosen = "dark".equals(lookup.get(SCHEME)) ? choice.dark() : choice.light();
                StringBuilder half = new StringBuilder();
                whole &= chosen.append(half, lookup) && join(out, half);
                continue;
            }
            if (part instanceof If conditional) {
                VarText chosen = null;
                for (Branch each : conditional.branches()) {
                    if (each.condition() == null || Conditions.holds(each.condition(), lookup)) {
                        chosen = each.value();
                        break;
                    }
                }
                StringBuilder branch = new StringBuilder();
                whole &= chosen != null && chosen.append(branch, lookup) && join(out, branch);
                continue;
            }
            if (part instanceof Call call) {
                List<String> given = new ArrayList<>();
                for (VarText each : call.arguments()) {
                    StringBuilder argument = new StringBuilder();
                    // An argument that comes to nothing is passed as nothing: its parameter takes its default
                    given.add(each.append(argument, lookup) ? argument.toString() : null);
                }
                String result = CustomFunctions.call(call.name(), given, lookup);
                whole &= result != null && join(out, result);
                continue;
            }
            if (part instanceof Attr attr) {
                String raw = lookup.attribute(attr.name());
                if (raw == null) raw = Conditions.attribute(attr.name());
                String got = raw == null ? null : attr.syntax() == null ? raw.trim() : TypedValue.compute(attr.syntax(), raw);
                if (got != null) {
                    whole &= join(out, got);
                } else if (attr.fallback() != null) {
                    StringBuilder fallback = new StringBuilder();
                    whole &= attr.fallback().append(fallback, lookup) && join(out, fallback);
                } else {
                    whole = false;
                }
                continue;
            }
            if (part instanceof Inherit inherit) {
                String got = lookup.inherit(inherit.name());
                if (got != null) {
                    whole &= join(out, got);
                } else if (inherit.fallback() != null) {
                    StringBuilder fallback = new StringBuilder();
                    whole &= inherit.fallback().append(fallback, lookup) && join(out, fallback);
                } else {
                    whole = false;
                }
                continue;
            }
            Reference reference = (Reference) part;
            String value = lookup.get(reference.name());
            if (lookup.stopped()) {
                whole = false;
            } else if (value != null) {
                whole &= join(out, value);
            } else if (reference.fallback() != null) {
                StringBuilder fallback = new StringBuilder();
                whole &= reference.fallback().append(fallback, lookup) && join(out, fallback);
            } else {
                whole = false;
            }
            // Not stopped at the first failure, as in Blink: a cycle through a later reference is still a cycle
        }
        return whole;
    }

    /** Appends {@code piece}, apart from what is there when the two would read as one token. */
    private static boolean join(StringBuilder out, CharSequence piece) {
        if (out.length() + piece.length() > MAX_LENGTH) return false;
        if (out.length() > 0 && piece.length() > 0) {
            char last = out.charAt(out.length() - 1);
            char first = piece.charAt(0);
            boolean open = CssTokenizer.isNameChar(last) || last == '#' || last == '@' || last == '+' || last == '.'
                    || last == '/';
            if (open && (CssTokenizer.isNameChar(first) || first == '(' || first == '%' || first == '.'
                    || first == '*' || first == '/')) {
                out.append(' ');
            }
        }
        out.append(piece);
        return true;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof VarText && ((VarText) other).text.equals(text);
    }

    @Override
    public int hashCode() {
        return text.hashCode();
    }

    @Override
    public String toString() {
        return text;
    }
}
