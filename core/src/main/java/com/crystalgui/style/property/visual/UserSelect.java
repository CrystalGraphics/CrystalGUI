package com.crystalgui.style.property.visual;

/**
 * CSS {@code user-select}: what a player's pointer may select. A page's words ({@code htmlview}) and an {@code svg}'s are
 * selectable; an app's labels are not ({@code :root} says {@code none}) until it or something around them says
 * {@code text}.
 *
 * <pre>{@code
 * .lore          { user-select: text; }   // dragged over across labels and svg text, and copied
 * textfield.code { user-select: all; }    // one press takes the whole value
 * textfield.pin  { user-select: none; }   // typed into, never dragged over
 * }</pre>
 *
 * <p>The selection is the document's, {@code document.selection()}; what a node comes to is {@code UserSelects}'.</p>
 */
public enum UserSelect {
    AUTO, TEXT, NONE, ALL, CONTAIN;
}
