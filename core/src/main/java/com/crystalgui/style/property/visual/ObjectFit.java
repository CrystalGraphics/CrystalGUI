package com.crystalgui.style.property.visual;

/** CSS {@code object-fit}: how an image or a view is sized in its own box. */
public enum ObjectFit {
    FILL, CONTAIN, COVER, NONE;

    /** The size this is, for {@code CgUiImagePainter.fit}. */
    public DrawableFit size() {
        return switch (this) {
            case FILL -> DrawableFit.FILL;
            case CONTAIN -> DrawableFit.CONTAIN;
            case COVER -> DrawableFit.COVER;
            case NONE -> DrawableFit.NONE;
        };
    }
}
