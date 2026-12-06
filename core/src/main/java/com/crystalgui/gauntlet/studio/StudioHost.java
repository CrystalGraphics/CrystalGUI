package com.crystalgui.gauntlet.studio;

import com.google.gson.JsonObject;

import javax.annotation.Nullable;
import java.io.IOException;
import java.nio.file.Path;

/**
 * What a {@link StudioPlayer} needs of the program it plays in: the screen it photographs and, where there is one, the
 * world behind it. Minecraft ({@code StudioTest}) and the GL harness each give one.
 *
 * <pre>{@code
 * StudioPlayer player = new StudioPlayer(new MyHost());
 * if (player.init()) player.tick(seconds);   // then once a frame, from when the desktop can open
 * }</pre>
 *
 * <p>Every method runs on the render thread. {@link #pixels} may answer on a later frame.</p>
 */
public interface StudioHost {

    /** A read-back picture: rows top first, {@code 0xRRGGBB}. */
    interface Pixels {
        void accept(int[] pixels);

        void failed(String reason);
    }

    /** The screen's size in pixels. */
    int width();

    int height();

    /** Reads a part of the screen as the next frame ends; answers {@code sink} then or on a later frame. */
    void pixels(int x, int y, int width, int height, Pixels sink);

    /** {@code pixels} as the bytes of a PNG file. */
    byte[] png(int[] pixels, int width, int height) throws IOException;

    /** Writes the screen, as it is, to {@code file}: what a failed shot shows. */
    void screenshot(Path file);

    /** What about the world isn't as {@code scene} asks (its view, time and weather), or null. A host with no world: null. */
    @Nullable
    default String wrong(JsonObject scene) {
        return null;
    }

    /**
     * Whether the host has a world behind the desktop that a scene sets and waits for: its commands run, its view, time
     * and weather are read back, and the screen must come to rest. A host with none (the harness, Minecraft's title
     * screen): false, and the desktop alone is the scene.
     */
    default boolean world() {
        return false;
    }

    /** Runs a world command; false if the game took none. */
    default boolean command(String command) {
        return false;
    }

    /** Once, before the first shot's job is looked for. */
    default void begin() {
    }

    /** Takes the desktop's place off the screen, for a scene's commands. */
    default void leaveDesktop() {
    }

    /** Brings the desktop back after {@link #leaveDesktop}. */
    default void enterDesktop() {
    }

    default void clearToasts() {
    }

    /** The studio is done with this host. */
    default void end() {
    }

    /** The studio has no more jobs and is quitting. */
    void finish();

    /** The player can't go on: {@code key} says where, {@code why} what. */
    void fail(String key, String why);

    /** A line for the host's log or report. */
    default void info(String key, String value) {
    }

    /** What the player is doing, for a host that watches for a frozen run. */
    default void busy(String what) {
    }
}
