package com.crystalgui.style.property.visual;

/**
 * CSS {@code background-attachment}: what a background moves with.
 *
 * <pre>{@code
 * .list  { overflow: auto; background: url(mymod:parchment.png) local; }   // the parchment scrolls with the rows
 * }</pre>
 *
 * <p>A {@code fixed} background is placed against the document, which is the page's viewport, and shows only where the
 * element is: its {@code background-position} and {@code background-size} are the viewport's. Under a transform it is
 * drawn as {@code scroll}.</p>
 *
 * <pre>{@code
 * .hero { background: url(mymod:sky.png) fixed; }   // the sky holds still as the page scrolls past it
 * }</pre>
 *
 * <p>Such an element is drawn again each frame it is painted. A scroll presented with no frame of the document's
 * moves the background with it until the next one.</p>
 */
public enum BackgroundAttachment {
    /** Stays put while the element's contents scroll. */
    SCROLL,
    FIXED,
    /** Scrolls with the contents, and is sized over all of them. */
    LOCAL
}
