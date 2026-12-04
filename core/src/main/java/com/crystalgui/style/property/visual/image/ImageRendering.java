package com.crystalgui.style.property.visual.image;

/**
 * CSS {@code image-rendering}: how a picture from {@code image()} is scaled when it is drawn larger or smaller than its
 * pixels. Inherited.
 *
 * <pre>{@code
 * .art  { overlay: image("mymod:textures/gui/star.png"); image-rendering: smooth; }   // artwork, drawn at any size
 * .slot { background-image: image("mymod:textures/gui/slot.png"); }                   // pixel art: its pixels sharp
 * }</pre>
 *
 * <ul>
 *   <li>{@code smooth} and {@code high-quality} filter between pixels and use smaller copies of the picture when it is
 *       drawn smaller, so its edges stay smooth at any size.</li>
 *   <li>{@code pixelated} and {@code crisp-edges} keep each pixel sharp: right for pixel art at a whole multiple of its
 *       size.</li>
 *   <li>{@code auto}, the initial value, is {@code pixelated} here: CrystalGUI's pictures are mostly Minecraft-style
 *       pixel art. A browser's {@code auto} is smooth.</li>
 *   <li>It changes how {@code image()} pictures are sampled; a sprite sheet ({@code sprite()}, {@code asset()}) keeps
 *       the sampling its sheet declares.</li>
 * </ul>
 */
public enum ImageRendering {
    AUTO,
    SMOOTH,
    HIGH_QUALITY,
    CRISP_EDGES,
    PIXELATED;

    /** Whether a picture is filtered and mipmapped, rather than drawn texel for texel. */
    public boolean smooth() {
        return this == SMOOTH || this == HIGH_QUALITY;
    }
}
