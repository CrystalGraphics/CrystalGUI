package com.crystalgui.ui.box;

import com.crystalgui.style.property.visual.shadow.ShadowList;
import com.crystalgui.render.CgUiPaintContext;
import com.crystalgraphics.api.text.CgStyleSpan;
import com.crystalgraphics.api.text.CgStyledText;
import com.crystalgraphics.api.text.CgTextLayout;

import java.util.List;

/**
 * Text that can flow into a line with its siblings: what a {@code display: block} container's inline run is made of.
 * The run shapes every child's characters as one paragraph, so words wrap across element boundaries.
 */
public interface InlineText {

    /**
     * The characters this contributes, its end spaces kept: a line's white space collapses across elements.
     *
     * @param afterSpace whether the line so far ends in a space, or is empty, so that a leading one is dropped
     */
    String inlineContent(boolean afterSpace);

    /**
     * Where the first character of this element's own words falls in {@link #inlineContent}: after generated words,
     * one before the start where the space they open with was dropped.
     */
    default int inlineOffset(boolean afterSpace) {
        return 0;
    }

    /** The spans styling {@code content}, shifted to start at {@code at} in the paragraph. Covers all of it. */
    List<CgStyleSpan> inlineSpans(int at, String content);

    /**
     * Draws the paragraph at ({@code x}, {@code y}) in the container's space with this element's text style: what the
     * run's first text is asked, so a shadow or stroke set on the block draws.
     */
    void inlineDraw(CgUiPaintContext ctx, CgTextLayout paragraph, float x, float y, List<Shadowed> shadows);

    /** The same words at the same place in one colour and nothing else: the selected ones, under a clip. */
    void inlineDrawSolid(CgUiPaintContext ctx, CgTextLayout paragraph, float x, float y, int argb);

    /** What this element's own {@code text-shadow} casts; empty for none. */
    ShadowList inlineShadow();

    /** A part of the paragraph casting a shadow of its own: characters {@code start} to {@code end}. */
    record Shadowed(int start, int end, ShadowList shadow) {
    }

    /** A request for the whole paragraph with this element's alignment, line height and wrapping. */
    CgTextLayout.Request inlineRequest(CgStyledText paragraph);

    /** {@code line-height} as this text's lines are laid, in CSS pixels; 0 for {@code normal}. */
    float inlineLineHeight();
}
