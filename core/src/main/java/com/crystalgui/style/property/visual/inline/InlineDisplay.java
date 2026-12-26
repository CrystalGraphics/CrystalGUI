package com.crystalgui.style.property.visual.inline;

/**
 * How {@code display} puts a box among a block's lines, kept beside the layout's own {@code display}.
 *
 * <p>{@code INLINE} and {@code INLINE_BLOCK} only mean anything inside a {@code display: block} container; a flex or
 * grid container lays such a child out as any other, as CSS does.</p>
 *
 * @see com.crystalgui.style.property.visual.table.DisplayShorthand
 */
public enum InlineDisplay {
    NONE, INLINE, INLINE_BLOCK,
    /** {@code list-item}: a block with a {@code ::marker}. */
    LIST_ITEM,
    /**
     * {@code ruby}: one box in the line, its annotations over its base.
     *
     * <pre>{@code
     * .reading      { display: ruby; }
     * .reading .rt  { display: ruby-text; font-size: 50%; }
     * }</pre>
     */
    RUBY,
    /** {@code ruby-text}: the annotation of a {@code ruby}'s base. */
    RUBY_TEXT
}
