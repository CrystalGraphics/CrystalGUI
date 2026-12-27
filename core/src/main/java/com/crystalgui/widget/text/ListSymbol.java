package com.crystalgui.widget.text;

import com.crystalgraphics.api.canvas.CgCanvas;
import com.crystalgraphics.api.vector.CgStroke;
import com.crystalgraphics.api.vector.CgVectorPath;
import com.crystalgui.style.property.visual.compat.WebCompat;
import com.crystalgui.style.property.visual.text.GeneratedContent;
import com.crystalgui.style.Styleable;
import com.crystalgui.ui.dom.UIElement;
import org.jetbrains.annotations.Nullable;

/**
 * A bullet or a disclosure triangle, drawn as a shape on the web's starting values, as a browser does: a font's own
 * bullet is smaller, and some fonts have none. Blink's {@code ListMarker} and {@code TextFragmentPainter::PaintSymbol}.
 */
enum ListSymbol {
    DISC, CIRCLE, SQUARE, DISCLOSURE_OPEN, DISCLOSURE_CLOSED;

    /** {@code kCMarkerPaddingPx}, and the pixel Blink adds to it. */
    private static final float PADDING = 8f;

    /** What {@code text} is one of, or null: only a {@code ::marker} showing its list's own style is. */
    @Nullable
    static ListSymbol of(UIText text) {
        if (!text.isPseudo(GeneratedContent.MARKER)) return null;
        Styleable item = text.generatedFor();
        if (!(item instanceof UIElement element) || !element.getStyle().webDefaultsInside() || !text.getText().endsWith("\u00A0")) return null;
        return switch (element.computedStyle().get(WebCompat.LIST_STYLE_TYPE)) {
            case "disc" -> DISC;
            case "circle" -> CIRCLE;
            case "square" -> SQUARE;
            case "disclosure-open" -> DISCLOSURE_OPEN;
            case "disclosure-closed" -> DISCLOSURE_CLOSED;
            default -> null;
        };
    }

    static boolean inside(UIText text) {
        return text.generatedFor() instanceof UIElement item
                && "inside".equals(item.computedStyle().get(WebCompat.LIST_STYLE_POSITION));
    }

    private boolean discloses() {
        return this == DISCLOSURE_OPEN || this == DISCLOSURE_CLOSED;
    }

    private static float bullet(float ascent) {
        return (float) Math.floor(((int) ascent * 2 / 3 + 1) / 2);
    }

    /** How wide it is with the gap to the words after it. */
    float width(float ascent, float fontSize, boolean inside) {
        if (discloses()) return fontSize * 0.66f + (inside ? fontSize * 0.4f : PADDING);
        return inside ? bullet(ascent) + 1f + fontSize : (int) ascent * 2 / 3 + PADDING;
    }

    private static CgVectorPath circle(CgVectorPath.Builder path, float x, float y, float size) {
        return path.addCircle(x + size / 2f, y + size / 2f, size / 2f).build();
    }

    /** Draws it from {@code x}, on a line whose ascent starts at {@code y}. */
    void paint(CgCanvas canvas, float x, float y, float ascent, float fontSize, boolean inside, int argb) {
        CgVectorPath.Builder path = CgVectorPath.builder();
        if (discloses()) {
            float size = fontSize * 0.66f, top = y + ascent - size;
            if (this == DISCLOSURE_OPEN) {
                path.moveTo(x, top + 0.07f * size).lineTo(x + 0.5f * size, top + 0.93f * size).lineTo(x + size, top + 0.07f * size);
            } else {
                path.moveTo(x, top).lineTo(x + 0.86f * size, top + 0.5f * size).lineTo(x, top + size);
            }
            canvas.fill(path.close().build(), argb);
            return;
        }
        float size = bullet(ascent), left = inside ? x : x + 1f, top = y + 3 * ((int) ascent - (int) ascent * 2 / 3) / 2;
        switch (this) {
            case SQUARE -> canvas.fill(left, top, size, size, argb);
            case DISC -> canvas.fill(circle(path, left, top, size), argb);
            default -> canvas.stroke(circle(path, left, top, size), CgStroke.of(1f), argb);
        }
    }
}
