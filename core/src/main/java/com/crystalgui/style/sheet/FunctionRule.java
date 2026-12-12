package com.crystalgui.style.sheet;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

import com.crystalgui.core.CrystalGuiCore;
import com.crystalgui.style.CssParsingUtil;
import com.crystalgui.style.sheet.syntax.CssSyntax;
import com.crystalgui.style.sheet.syntax.CssToken;
import com.crystalgui.style.sheet.syntax.CssTokenizer;
import com.crystalgui.style.variable.CustomFunction;
import com.crystalgui.style.variable.VarText;

/**
 * Reads an {@code @function} rule: its prelude {@code --name(--a <length>: 1px, --b) returns <length>} and the
 * declarations of its body, the custom properties as locals and {@code result} as the value.
 */
final class FunctionRule {

    private FunctionRule() {
    }

    /** The function {@code prelude} (the text between the keyword and the brace) and {@code body} write, or empty. */
    static Optional<CustomFunction> parse(String prelude, String body, SourcePlace place) {
        String text = prelude.trim();
        int open = text.indexOf('(');
        if (open < 3 || !text.startsWith("--") || !CssSyntax.isName(text.substring(0, open))) {
            return refused(text, place, "it needs a name written with two hyphens and brackets: '@function --double(--x)'");
        }
        String name = text.substring(0, open);
        int close = matching(text, open);
        if (close < 0) return refused(name, place, "its brackets are not closed");
        List<CustomFunction.Parameter> parameters = new ArrayList<>();
        String inside = text.substring(open + 1, close).trim();
        if (!inside.isEmpty()) {
            List<String> each = CssParsingUtil.splitTopLevelCommas(inside);
            for (int i = 0; i < each.size(); i++) {
                String written = each.get(i).trim();
                // A trailing comma adds nothing
                if (written.isEmpty() && i == each.size() - 1) continue;
                CustomFunction.Parameter parameter = parameter(written);
                if (parameter == null) return refused(name, place, "'" + written + "' is not a parameter: a --name, a type and a default");
                for (CustomFunction.Parameter earlier : parameters) {
                    if (earlier.name().equals(parameter.name())) return refused(name, place, "'" + parameter.name() + "' is a parameter twice");
                }
                parameters.add(parameter);
            }
        }
        String after = text.substring(close + 1).trim();
        String returns = null;
        if (!after.isEmpty()) {
            if (!after.toLowerCase(Locale.ROOT).startsWith("returns")) return refused(name, place, "'" + after + "' follows the brackets: only 'returns <type>' can");
            returns = syntax(after.substring("returns".length()).trim());
            if (returns.isEmpty()) return refused(name, place, "'returns' needs a type");
        }
        List<CustomFunction.Step> steps = new ArrayList<>();
        String why = steps(body, steps, name, place);
        if (why != null) return refused(name, place, why);
        if (!hasResult(steps)) return refused(name, place, "it has no 'result'");
        return Optional.of(new CustomFunction(name, parameters, returns, steps));
    }

    private static boolean hasResult(List<CustomFunction.Step> steps) {
        for (CustomFunction.Step each : steps) {
            if (each instanceof CustomFunction.Result) return true;
            if (each instanceof CustomFunction.When when && hasResult(when.steps())) return true;
        }
        return false;
    }

    /** The body's steps added to {@code out}: declarations, and the {@code @media} and {@code @supports} blocks. Null, or why not. */
    private static String steps(String body, List<CustomFunction.Step> out, String name, SourcePlace place) {
        CssTokenizer tokens = new CssTokenizer(body, true);
        CssToken type = tokens.next();
        while (type != CssToken.EOF) {
            if (type.blank() || type == CssToken.SEMICOLON) {
                type = tokens.next();
                continue;
            }
            if (type == CssToken.AT_KEYWORD) {
                String at = tokens.text().toLowerCase(Locale.ROOT);
                int preludeStart = tokens.end();
                int depth = 0;
                while ((type = tokens.next()) != CssToken.EOF && !(type == CssToken.LEFT_BRACE && depth == 0)) {
                    if (type.opens()) depth++;
                    else if (type.closes()) depth--;
                }
                if (type == CssToken.EOF) return "'" + at + "' has no block";
                String prelude = body.substring(preludeStart, tokens.start()).trim();
                int from = tokens.end();
                int braces = 1;
                while ((type = tokens.next()) != CssToken.EOF) {
                    if (type.opens()) braces++;
                    else if (type.closes() && --braces == 0) break;
                }
                String inside = body.substring(from, type == CssToken.EOF ? body.length() : tokens.start());
                if (type != CssToken.EOF) type = tokens.next();
                if (at.equals("@media") || at.equals("@container")) {
                    List<CustomFunction.Step> inner = new ArrayList<>();
                    String why = steps(inside, inner, name, place);
                    if (why != null) return why;
                    out.add(new CustomFunction.When(prelude, at.equals("@container"), inner));
                } else if (at.equals("@supports")) {
                    if (SupportsCondition.holds(prelude)) {
                        String why = steps(inside, out, name, place);
                        if (why != null) return why;
                    }
                } else {
                    CrystalGuiCore.LOGGER.warn("{}:{} '{}' is left out of '@function {}': only '@media', '@container' and '@supports' can be in one",
                            place.sheet(), place.line(), at, name);
                }
                continue;
            }
            int start = tokens.start();
            int depth = 0;
            while (type != CssToken.EOF && !(type == CssToken.SEMICOLON && depth == 0)) {
                if (type.opens()) depth++;
                else if (type.closes() && depth > 0) depth--;
                type = tokens.next();
            }
            String declaration = body.substring(start, type == CssToken.EOF ? body.length() : tokens.start());
            int colon = declaration.indexOf(':');
            if (colon > 0) {
                String property = declaration.substring(0, colon).trim();
                String value = declaration.substring(colon + 1).trim();
                if (property.equalsIgnoreCase("result")) {
                    VarText made = VarText.parse(value);
                    if (made == null) return "'result: " + value + "' has a malformed var()";
                    out.add(new CustomFunction.Result(made));
                } else if (CssSyntax.isCustomProperty(property)) {
                    VarText made = VarText.parse(value);
                    if (made != null) out.add(new CustomFunction.Local(property, made));
                }
            }
        }
        return null;
    }

    private static CustomFunction.Parameter parameter(String written) {
        int colon = topLevelColon(written);
        String head = (colon < 0 ? written : written.substring(0, colon)).trim();
        String fallback = colon < 0 ? null : written.substring(colon + 1).trim();
        int space = 0;
        while (space < head.length() && !Character.isWhitespace(head.charAt(space))) space++;
        String name = head.substring(0, space);
        String type = head.substring(space).trim();
        if (!name.startsWith("--") || !CssSyntax.isName(name)) return null;
        VarText value = null;
        if (fallback != null) {
            if (fallback.isEmpty()) return null;
            value = VarText.parse(fallback);
            if (value == null) return null;
        }
        return new CustomFunction.Parameter(name, type.isEmpty() ? null : syntax(type), value);
    }

    /** A type as written: {@code <length>}, or {@code type(<length> | auto)}, which is the syntax inside. */
    private static String syntax(String type) {
        String t = type.trim();
        if (t.regionMatches(true, 0, "type(", 0, 5) && t.endsWith(")")) return t.substring(5, t.length() - 1).trim();
        return t;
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

    private static int matching(String text, int open) {
        int depth = 0;
        for (int i = open; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '(') depth++;
            else if (c == ')' && --depth == 0) return i;
        }
        return -1;
    }

    private static Optional<CustomFunction> refused(String name, SourcePlace place, String why) {
        CrystalGuiCore.LOGGER.warn("{}:{} Skipping '@function {}': {}", place.sheet(), place.line(), name, why);
        return Optional.empty();
    }
}
