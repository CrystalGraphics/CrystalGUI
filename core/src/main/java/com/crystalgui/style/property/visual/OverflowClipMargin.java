package com.crystalgui.style.property.visual;

import java.util.Locale;
import javax.annotation.Nullable;

import com.crystalgui.style.CssParsingUtil;
import com.crystalgui.style.property.visual.border.LengthPercent;

/**
 * CSS {@code overflow-clip-margin}: how far past a box {@code overflow: clip} lets its contents show.
 *
 * <pre>{@code
 * .card { overflow: clip; overflow-clip-margin: 8px; }              // 8px past the padding box
 * .card { overflow: clip; overflow-clip-margin: content-box 2px; }
 * }</pre>
 *
 * <p>A negative margin cuts inside the box. Read only where the overflow is {@code clip}: not {@code hidden}, {@code scroll} or {@code auto}.</p>
 *
 * @param box    the box measured from
 * @param margin how far past it, in pixels
 */
public record OverflowClipMargin(BoxOrigin box, float margin) {

    public static final OverflowClipMargin NONE = new OverflowClipMargin(BoxOrigin.PADDING_BOX, 0f);

    /** {@code [content-box | padding-box | border-box] || <length>}, or null. */
    @Nullable
    public static OverflowClipMargin parse(String raw) {
        BoxOrigin box = null;
        Float margin = null;
        for (String part : CssParsingUtil.splitTopLevelSpaces(raw.trim().toLowerCase(Locale.ROOT))) {
            BoxOrigin named = switch (part) {
                case "content-box" -> BoxOrigin.CONTENT_BOX;
                case "padding-box" -> BoxOrigin.PADDING_BOX;
                case "border-box" -> BoxOrigin.BORDER_BOX;
                default -> null;
            };
            if (named != null) {
                if (box != null) return null;
                box = named;
                continue;
            }
            LengthPercent length = LengthPercent.parse(part);
            if (margin != null || length == null || length.percent && length.value != 0f) return null;
            margin = length.value;
        }
        if (box == null && margin == null) return null;
        return new OverflowClipMargin(box == null ? BoxOrigin.PADDING_BOX : box, margin == null ? 0f : margin);
    }

    @Override
    public String toString() {
        return box.name().toLowerCase(Locale.ROOT).replace('_', '-') + " " + margin + "px";
    }
}
