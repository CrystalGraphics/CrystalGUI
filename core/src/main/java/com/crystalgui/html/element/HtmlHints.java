package com.crystalgui.html.element;

import com.crystalgraphics.api.paint.CgCssColors;
import com.crystalgui.html.tree.HtmlNode;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The CSS that a tag's own attributes stand for where a rule cannot say it, because their value has to be read first:
 * a width, a legacy colour, a list's first number. Weaker than any rule of the page. {@code html.css} has the rest.
 *
 * <pre>{@code
 * HtmlHints.of(HtmlNode.element("td", new HtmlAttribute("bgcolor", "red")));   // background-color: #ff0000;
 * }</pre>
 *
 * <p>The HTML Standard's <a href="https://html.spec.whatwg.org/multipage/rendering.html">presentational hints</a>.</p>
 */
final class HtmlHints {

    private static final Pattern DIMENSION = Pattern.compile("\\s*\\+?(\\d+(?:\\.\\d+)?)\\.?(%)?.*", Pattern.DOTALL);
    private static final Pattern INTEGER = Pattern.compile("\\s*([+-]?\\d+).*", Pattern.DOTALL);

    private final HtmlNode node;
    private final StringBuilder css = new StringBuilder();

    private HtmlHints(HtmlNode node) {
        this.node = node;
    }

    static String of(HtmlNode node) {
        HtmlHints hints = new HtmlHints(node);
        hints.read();
        return hints.css.toString();
    }

    private void read() {
        switch (node.name()) {
            case "body" -> {
                // The first of the two that is there
                pixels(node.attribute("marginheight") != null ? "marginheight" : "topmargin", "margin-block");
                pixels(node.attribute("marginwidth") != null ? "marginwidth" : "leftmargin", "margin-inline");
                color("bgcolor", "background-color");
                color("text", "color");
            }
            case "font" -> {
                color("color", "color");
                String face = node.attribute("face");
                if (face != null && !face.trim().isEmpty()) hint("font-family", face);
                String size = fontSize(node.attribute("size"));
                if (size != null) hint("font-size", size);
            }
            case "hr" -> rule();
            case "img", "embed", "iframe", "object", "video", "canvas" -> embedded();
            case "input" -> {
                if ("image".equalsIgnoreCase(node.attribute("type"))) embedded();
                // So many average letters, and what the widest needs over them
                Integer size = count(node.attribute("size"));
                if (size != null && size > 0) hint("contain-intrinsic-width", "calc(" + size + " * 0.525em + 2.175em)");
            }
            case "textarea" -> {
                Integer rows = count(node.attribute("rows")), cols = count(node.attribute("cols"));
                if (rows != null && rows > 0) hint("contain-intrinsic-height", "calc(" + rows + " * 1.125em)");
                // And its scroll bar
                if (cols != null && cols > 0) hint("contain-intrinsic-width", "calc(" + cols + " * 0.55em + 15px)");
            }
            case "select" -> {
                Integer rows = count(node.attribute("size"));
                if (rows != null && rows > 1) hint("height", "calc(" + rows + " * 1.275em + 2px)");
            }
            case "table" -> table();
            case "col", "colgroup" -> dimension("width", "width", true);
            case "thead", "tbody", "tfoot", "tr" -> {
                dimension("height", "height", true);
                color("bgcolor", "background-color");
            }
            case "td", "th" -> cell();
            case "ol" -> numbered();
            case "li" -> {
                Integer value = integer(node.attribute("value"));
                if (value != null) hint("counter-set", "list-item " + value);
            }
            default -> {
            }
        }
    }

    // ---------------------------------------------------------------- elements

    private void rule() {
        dimension("width", "width", true);
        color("color", "color");
        Integer size = count(node.attribute("size"));
        if (size == null) return;
        if (node.attribute("color") != null || node.attribute("noshade") != null) hint("border-width", size / 2f + "px");
        else if (size == 1) hint("border-bottom-width", "0");
        else if (size > 1) hint("height", size - 2 + "px");
    }

    private void embedded() {
        dimension("width", "width", true);
        dimension("height", "height", true);
        String width = dimension(node.attribute("width"), true), height = dimension(node.attribute("height"), true);
        boolean shaped = node.is("img") || node.is("video") || node.is("canvas") || node.is("input");
        // Its shape until it loads, when its own takes over
        if (shaped && width != null && height != null && width.endsWith("px") && height.endsWith("px")) {
            hint("aspect-ratio", "auto " + width.replace("px", "") + " / " + height.replace("px", ""));
        }
        dimension("hspace", "margin-inline", true);
        dimension("vspace", "margin-block", true);
        Integer border = count(node.attribute("border"));
        if (border != null && border > 0) hint("border", border + "px solid");
    }

    private void table() {
        dimension("width", "width", false);
        dimension("height", "height", true);
        pixels("cellspacing", "border-spacing");
        color("bgcolor", "background-color");
        color("bordercolor", "border-color");
        if (node.attribute("border") == null) return;
        int border = border(node);
        hint("border-width", border + "px");
        // Its `frame` says which sides, in the sheet
        if (border > 0 && node.attribute("frame") == null) hint("border-style", "outset");
    }

    /** How thick {@code table}'s {@code border} is: one that is no number is 1. */
    private static int border(HtmlNode table) {
        if (table.attribute("border") == null) return 0;
        Integer read = count(table.attribute("border"));
        return read == null ? 1 : read;
    }

    private void cell() {
        dimension("width", "width", false);
        dimension("height", "height", false);
        color("bgcolor", "background-color");
        HtmlNode table = node.parent();
        while (table != null && !table.is("table")) table = table.parent();
        if (table == null) return;
        Integer padding = count(table.attribute("cellpadding"));
        if (padding != null) hint("padding", padding + "px");
        if (border(table) > 0 && table.attribute("rules") == null) hint("border", "1px inset gray");
    }

    private void numbered() {
        Integer start = integer(node.attribute("start"));
        boolean reversed = node.attribute("reversed") != null;
        if (reversed && start == null) {
            start = 0;
            for (HtmlNode child : node.children()) if (child.is("li")) start++;
        }
        // The first item counts one on from it
        if (start != null) hint("counter-reset", "list-item " + (reversed ? start + 1 : start - 1));
    }

    // ---------------------------------------------------------------- hints

    private void hint(String property, String value) {
        css.append(property).append(": ").append(value).append(';');
    }

    private void dimension(String attribute, String property, boolean zero) {
        String value = dimension(node.attribute(attribute), zero);
        if (value != null) hint(property, value);
    }

    private void pixels(String attribute, String property) {
        Integer value = count(node.attribute(attribute));
        if (value != null) hint(property, value + "px");
    }

    private void color(String attribute, String property) {
        String color = color(node.attribute(attribute));
        if (color != null) hint(property, color);
    }

    // ---------------------------------------------------------------- the standard's rules for parsing each kind of value

    /** A dimension: digits, then a {@code %} or anything at all. Null for none. */
    @Nullable
    static String dimension(@Nullable String value, boolean zero) {
        Matcher read = DIMENSION.matcher(value == null ? "" : value);
        if (!read.matches() || !zero && Float.parseFloat(read.group(1)) == 0f) return null;
        return read.group(1) + (read.group(2) != null ? "%" : "px");
    }

    /** An integer and whatever follows it, or null. */
    @Nullable
    static Integer integer(@Nullable String value) {
        Matcher read = INTEGER.matcher(value == null ? "" : value);
        if (!read.matches()) return null;
        long number = read.group(1).length() > 12 ? (read.group(1).startsWith("-") ? Long.MIN_VALUE : Long.MAX_VALUE) : Long.parseLong(read.group(1));
        return (int) Math.max(-999_999_999L, Math.min(999_999_999L, number));
    }

    /** One that is not negative. */
    @Nullable
    private static Integer count(@Nullable String value) {
        Integer read = integer(value);
        return read == null || read < 0 ? null : read;
    }

    private static final String[] FONT_SIZES = {"x-small", "small", "medium", "large", "x-large", "xx-large", "xxx-large"};

    /** A legacy font size: 1 to 7, or steps from 3 with a sign. */
    @Nullable
    private static String fontSize(@Nullable String written) {
        Integer value = integer(written);
        if (value == null) return null;
        char first = written.trim().charAt(0);
        int size = first == '+' || first == '-' ? 3 + value : value;
        return FONT_SIZES[Math.max(1, Math.min(7, size)) - 1];
    }

    /** A legacy colour: a CSS name, or any text at all read as hex digits. Null for none. */
    @Nullable
    static String color(@Nullable String written) {
        String text = written == null ? "" : written.trim();
        if (text.isEmpty() || text.equalsIgnoreCase("transparent")) return null;
        if (text.chars().allMatch(Character::isLetter) && CgCssColors.parse(text) != null) return text.toLowerCase(Locale.ROOT);
        if (text.matches("#[0-9a-fA-F]{3}")) return text;

        StringBuilder digits = new StringBuilder();
        text.codePoints().limit(128).forEach(c -> digits.append(c > 0xFFFF ? "00" : String.valueOf((char) c)));
        if (digits.length() > 128) digits.setLength(128);
        if (digits.charAt(0) == '#') digits.deleteCharAt(0);
        for (int i = 0; i < digits.length(); i++) {
            if ("0123456789abcdefABCDEF".indexOf(digits.charAt(i)) < 0) digits.setCharAt(i, '0');
        }
        while (digits.length() == 0 || digits.length() % 3 != 0) digits.append('0');

        int third = digits.length() / 3;
        String[] parts = {digits.substring(0, third), digits.substring(third, 2 * third), digits.substring(2 * third)};
        if (third > 8) for (int i = 0; i < 3; i++) parts[i] = parts[i].substring(third - 8);
        while (parts[0].length() > 2 && parts[0].charAt(0) == '0' && parts[1].charAt(0) == '0' && parts[2].charAt(0) == '0') {
            for (int i = 0; i < 3; i++) parts[i] = parts[i].substring(1);
        }
        StringBuilder out = new StringBuilder("#");
        for (String part : parts) out.append(part.length() == 1 ? "0" + part : part.substring(0, 2));
        return out.toString();
    }
}
