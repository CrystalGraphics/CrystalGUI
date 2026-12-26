package com.crystalgui.style.sheet;

import com.crystalgui.ui.dom.UIDocument;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Which stylesheets' names a lookup sees: {@code @font-face}, {@code @counter-style}, {@code @font-palette-values},
 * {@code @font-feature-values}, {@code @custom-media}, {@code @function} and {@code @location} belong to the document
 * their sheet is added to, as a browser keeps them to the page.
 *
 * <pre>{@code
 * a.styles().addStylesheet(StyleSheet.parse("@font-face { font-family: Runes; src: url(\"mymod:a.ttf\"); }", "mymod:a"));
 * // in document a, font-family: Runes is a.ttf; document b has no Runes
 *
 * StyleSheet.parse("@font-face { font-family: Ogham; src: url(\"mymod:o.ttf\"); }", "mymod:fonts");
 * // never added to a document, so every document has Ogham
 * }</pre>
 *
 * <ul>
 *   <li>The built-in styles are every document's, so the fonts they declare are too.</li>
 *   <li>A sheet once added to a document stays that way: removing it does not give its names to the others.</li>
 *   <li>Outside any document's frame, layout or paint, a lookup sees every sheet's.</li>
 * </ul>
 */
public final class PageDeclarations {

    // Threads: any
    private static final Set<Object> OF_PAGES = ConcurrentHashMap.newKeySet();

    private PageDeclarations() {
    }

    /** A sheet declaring under {@code key} was added to a document. */
    public static void added(Object key) {
        OF_PAGES.add(key);
    }

    /** Whether a lookup made now sees what the sheet {@code key} declared. */
    public static boolean sees(Object key) {
        if (!OF_PAGES.contains(key)) return true;
        UIDocument page = UIDocument.current();
        return page == null || page.styles().declaresFrom(key);
    }
}
