package com.crystalgui.style.sheet;

/**
 * Where a rule was written, for what a warning says: {@code mymod:quests:12 '.price'}.
 *
 * @param sheet     the sheet's name, or what it is when it has none
 * @param line      the line its selectors start on, from 1
 * @param selectors its selectors as written; empty for an element's own inline style
 */
public record SourcePlace(String sheet, int line, String selectors) {

    /** An element's own inline style. */
    public static final SourcePlace INLINE = new SourcePlace("an inline style", 0, "");

    /** An attribute, or a {@code style} one, read by {@link DeclarationParser#parseAttribute}. */
    public static final SourcePlace ATTRIBUTE = new SourcePlace("an attribute", 0, "");

    /** The place, and the declaration there: {@code mymod:quests:12 '.price { color }'}. */
    public String of(String property) {
        return line == 0 ? sheet + " '" + property + "'"
                : sheet + ":" + line + " '" + selectors + " { " + property + " }'";
    }
}
