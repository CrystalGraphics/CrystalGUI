package com.crystalgui.style.sheet;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

import com.crystalgui.core.CrystalGuiCore;
import com.crystalgui.style.CssParsingUtil;
import com.crystalgui.style.sheet.syntax.CssSyntax;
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
    static Optional<CustomFunction> parse(String prelude, List<CssSyntax.Declaration> body, SourcePlace place) {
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
            returns = after.substring("returns".length()).trim();
            if (returns.isEmpty()) return refused(name, place, "'returns' needs a type");
        }
        List<CustomFunction.Local> locals = new ArrayList<>();
        VarText result = null;
        for (CssSyntax.Declaration each : body) {
            if (each.name().equalsIgnoreCase("result")) {
                result = VarText.parse(each.value().trim());
                if (result == null) return refused(name, place, "'result: " + each.value() + "' has a malformed var()");
            } else if (each.isCustom()) {
                VarText value = VarText.parse(each.value().trim());
                if (value != null) locals.add(new CustomFunction.Local(each.name(), value));
            }
        }
        if (result == null) return refused(name, place, "it has no 'result'");
        return Optional.of(new CustomFunction(name, parameters, returns, locals, result));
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
        return new CustomFunction.Parameter(name, type.isEmpty() ? null : type, value);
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
