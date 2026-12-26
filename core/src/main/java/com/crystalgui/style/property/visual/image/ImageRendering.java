package com.crystalgui.style.property.visual.image;

import com.crystalgraphics.api.texture.CgSampler;

/**
 * CSS {@code image-rendering}: how a picture file ({@code url()}, {@code image()}, {@code sprite()}) is scaled when it is
 * drawn larger or smaller than its pixels. Inherited.
 *
 * <pre>{@code
 * .slot  { background-image: image("mymod:textures/gui/slot.png"); }                   // auto: sharp enlarged, smooth shrunk
 * .art   { overlay: image("mymod:textures/gui/star.png"); image-rendering: smooth; }   // artwork: smooth enlarged too
 * .icons { image-rendering: pixelated; }                                              // sharp even when shrunk
 * }</pre>
 *
 * <ul>
 *   <li>{@code auto}, the initial value, keeps each pixel of an enlarged picture sharp, blended into the next over one
 *       screen pixel, and is {@code smooth} at its file's size or smaller. It is one filter, so a picture can be scaled
 *       past its own size without a jump. A browser's {@code auto} is smooth either way.</li>
 *   <li>{@code smooth} and {@code high-quality} filter between pixels.</li>
 *   <li>{@code pixelated} and {@code crisp-edges} read the nearest pixel at any size, as Chromium and Firefox do.</li>
 *   <li>Drawn smaller and filtered, a picture is decoded no larger than drawn. A nine-sliced, tiled or
 *       {@code border-image} picture is filtered from the whole file, so below half size it can still look grainy.</li>
 *   <li>Enlarged is counted in device pixels, so a GUI scale of 2 enlarges a picture drawn at its file's size.</li>
 *   <li>An {@code asset()} sprite sheet keeps the sampling its sheet declares.</li>
 *   <li>A {@code mask} is {@code smooth} under {@code auto} at any size.</li>
 * </ul>
 */
public enum ImageRendering {
    AUTO,
    SMOOTH,
    HIGH_QUALITY,
    CRISP_EDGES,
    PIXELATED;

    /** How a picture file's texels are read, at any size. */
    public CgSampler.Filter filter() {
        return switch (this) {
            case AUTO -> CgSampler.Filter.CRISP;
            case SMOOTH, HIGH_QUALITY -> CgSampler.Filter.BILINEAR;
            case CRISP_EDGES, PIXELATED -> CgSampler.Filter.NEAREST;
        };
    }
}
