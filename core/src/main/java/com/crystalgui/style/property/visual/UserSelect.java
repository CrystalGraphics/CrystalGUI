package com.crystalgui.style.property.visual;

/**
 * CSS {@code user-select}: what a player's pointer may select. A label ({@code UIText}) is selectable only where it or
 * something around it says so; an {@code svg}'s text and a text box are unless it says {@code none}.
 *
 * <pre>{@code
 * .lore          { user-select: text; }   // dragged over across labels and svg text, and copied
 * textfield.code { user-select: all; }    // one press takes the whole value
 * textfield.pin  { user-select: none; }   // typed into, never dragged over
 * }</pre>
 *
 * <p>The selection is the document's, {@code document.selection()}.</p>
 */
public enum UserSelect {
    AUTO, TEXT, NONE, ALL, CONTAIN
}
