package com.crystalgui.style.property.visual;

/**
 * CSS {@code background-attachment}: what a background moves with.
 *
 * <pre>{@code
 * .list  { overflow: auto; background: url(mymod:parchment.png) local; }   // the parchment scrolls with the rows
 * }</pre>
 *
 * <p>{@code fixed} is read and drawn as {@code scroll}: there is no page viewport for a background to hold still
 * against.</p>
 */
public enum BackgroundAttachment {
    /** Stays put while the element's contents scroll. */
    SCROLL,
    FIXED,
    /** Scrolls with the contents, and is sized over all of them. */
    LOCAL
}
