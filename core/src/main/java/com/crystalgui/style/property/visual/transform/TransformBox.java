package com.crystalgui.style.property.visual.transform;

/**
 * CSS {@code transform-box}. SVG's names mean what CSS says they do for an element that is not SVG:
 * {@code fill-box} is the content box, {@code stroke-box} and {@code view-box} the border box.
 */
public enum TransformBox {
    VIEW_BOX, CONTENT_BOX, BORDER_BOX, FILL_BOX, STROKE_BOX;

    public boolean isContent() {
        return this == CONTENT_BOX || this == FILL_BOX;
    }
}
