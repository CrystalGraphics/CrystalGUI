package com.crystalgui.style.property.visual;

/** CSS {@code object-fit}: how an image or a view is sized in its own box. */
public enum ObjectFit {
    FILL, CONTAIN, COVER, NONE,
    /** Its own size, or {@code contain}'s where that is smaller. */
    SCALE_DOWN;

    /** The size this is, for {@code CgUiImagePainter.fit}; {@code scale-down} is {@code contain} where this overflows. */
    public DrawableFit size() {
        return switch (this) {
            case FILL -> DrawableFit.FILL;
            case CONTAIN -> DrawableFit.CONTAIN;
            case COVER -> DrawableFit.COVER;
            case NONE, SCALE_DOWN -> DrawableFit.NONE;
        };
    }
}
