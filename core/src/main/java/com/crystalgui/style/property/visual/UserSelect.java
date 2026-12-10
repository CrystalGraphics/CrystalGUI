package com.crystalgui.style.property.visual;

/**
 * CSS {@code user-select}: what a player's pointer may select. Read where there is a selection to make, a text box;
 * labels have none.
 *
 * <pre>{@code
 * textfield.code { user-select: all; }     // one press takes the whole value, to copy it
 * textfield.pin  { user-select: none; }    // typed into, never dragged over
 * }</pre>
 */
public enum UserSelect {
    AUTO, TEXT, NONE, ALL, CONTAIN
}
