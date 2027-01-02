package com.crystalgui.application;

/**
 * Which host an application shows in: a window on the desktop, the whole game window, or pinned over the game.
 *
 * <pre>{@code
 * ApplicationKind.define("mymod:trader").presents(Presentation.SCREEN)...   // opens as a game screen by default
 * }</pre>
 */
public enum Presentation {
    /** A frame on the desktop. */
    WINDOW,
    /** The whole game window, with no desktop. */
    SCREEN,
    /** Pinned over the game, taking no input. */
    HUD,
    /** On a panel standing in the world: {@code open().inWorld(placement)}. */
    WORLD
}
