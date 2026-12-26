package com.crystalgui.gauntlet.studio;

import com.crystalgraphics.serialization.format.CgJsonOps;
import com.crystalgui.application.Application;
import com.crystalgui.gauntlet.studio.StudioElements.Place;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;

import javax.annotation.Nullable;

/**
 * One shot of a batch: what it asks for, the application it opened and what has been taken of it. {@link StudioPlayer}
 * sets cards up side by side, then captures them on one clock.
 */
final class StudioCard {

    final JsonObject shot;
    final String id;
    /** The application's id the shot asks for, a stage lane's own for a stage; empty for the desktop itself. */
    String wants = "";
    @Nullable
    StudioStage stage;
    @Nullable
    Application application;
    StudioElements elements = new StudioElements(null);
    /** Its own setup, run beside the other cards'. */
    final StudioSteps steps = new StudioSteps();

    final JsonObject result = new JsonObject();
    /** Why it can't be taken, or empty. */
    String failed = "";
    boolean done;

    /** Its own pointer, in screen pixels; at {@code (1, 1)} it is away. */
    float pointerX = 1, pointerY = 1;
    /** What its pointer is over, or null for nothing. */
    @Nullable
    String pointed;

    /** Frames of its clip, 0 for a still. */
    final int frames;
    final double fps;
    final JsonArray pointers = new JsonArray();
    int framesTaken;

    /** A {@code numbers} shot's: the last dump, to compare the next with, or a clip's frames so far. */
    @Nullable
    String lastNumbers;
    final StringBuilder numbers = new StringBuilder();

    /** The last read of its picture, to compare the next with. */
    @Nullable
    int[] last;

    StudioCard(JsonObject shot) {
        this.shot = shot;
        this.id = text(shot, "id");
        if (shot.has("clip")) {
            JsonObject clip = shot.getAsJsonObject("clip");
            fps = number(clip, "fps", 30);
            frames = (int) Math.round(number(clip, "seconds", 1) * fps);
        } else {
            fps = 0;
            frames = 0;
        }
    }

    boolean clip() {
        return frames > 0;
    }

    boolean gameScreen() {
        return shot.has("presents") && text(shot, "presents").equals("screen");
    }

    /**
     * Whether it needs the one real pointer or the keyboard: it types, presses keys, or points at its window's frame or
     * the desktop. Anything else it points at is in its application, which takes a pointer of its own.
     */
    boolean needsHostInput() {
        if (shot.has("do") && needsHostInput(shot.getAsJsonArray("do"), false)) return true;
        if (!clip()) return false;
        JsonObject clip = shot.getAsJsonObject("clip");
        return clip.has("start") && needsHostInput(clip.getAsJsonArray("start"), false)
                || clip.has("later") && needsHostInput(clip.getAsJsonArray("later"), true);
    }

    private static boolean needsHostInput(JsonArray actions, boolean timed) {
        for (int i = 0; i < actions.size(); i++) {
            JsonArray timedAction = actions.get(i).getAsJsonArray();
            JsonArray action = timed ? timedAction.get(1).getAsJsonArray() : timedAction;
            String verb = action.get(0).getAsString();
            if (verb.equals("type") || verb.startsWith("key")) return true;
            if (action.size() < 2 || !action.get(1).isJsonPrimitive()) continue;
            String on = action.get(1).getAsString();
            if (on.equals(StudioElements.WINDOW) || on.startsWith(StudioElements.DESKTOP)) return true;
        }
        return false;
    }

    /** Where its picture is on the screen: x, y, width and height. */
    int[] crop(int screenWidth, int screenHeight, float scale) {
        if (shot.has("crop") && shot.get("crop").isJsonArray()) {
            JsonArray at = shot.getAsJsonArray("crop");
            int left = Math.round(at.get(0).getAsFloat() * scale), top = Math.round(at.get(1).getAsFloat() * scale);
            int across = Math.round(at.get(2).getAsFloat() * scale), down = Math.round(at.get(3).getAsFloat() * scale);
            if (left < 0 || top < 0 || left + across > screenWidth || top + down > screenHeight) {
                throw new StudioFault("the crop " + at + " doesn't fit on the screen");
            }
            return new int[] {left, top, across, down};
        }
        String of = shot.has("crop") ? text(shot, "crop") : StudioElements.WINDOW;
        if (of.equals("screen")) return new int[] {0, 0, screenWidth, screenHeight};
        Place place = elements.find(of);
        float around = (float) number(shot, "around", 0) * scale;
        int left = Math.round(place.x() - around), top = Math.round(place.y() - around);
        int right = Math.round(place.x() + place.width() + around);
        int bottom = Math.round(place.y() + place.height() + around);
        if (left < 0 || top < 0 || right > screenWidth || bottom > screenHeight) {
            throw new StudioFault("'" + of + "' with " + around + " pixels around it doesn't fit on the " + screenWidth
                    + "x" + screenHeight + " screen");
        }
        return new int[] {left, top, right - left, bottom - top};
    }

    /** The result as the job reports it. */
    JsonObject report() {
        if (!failed.isEmpty()) {
            JsonObject out = new JsonObject();
            out.add("ok", new JsonPrimitive(false));
            out.add("error", new JsonPrimitive(failed));
            return out;
        }
        if (clip()) {
            result.add("frames", new JsonPrimitive(frames));
            result.add("fps", new JsonPrimitive(fps));
            result.add("pointers", pointers);
        }
        result.add("ok", new JsonPrimitive(true));
        return result;
    }

    static String text(JsonObject in, String key) {
        if (!in.has(key)) throw new StudioFault("'" + key + "' is missing from " + CgJsonOps.toText(in));
        return in.get(key).getAsString();
    }

    static double number(JsonObject in, String key, double otherwise) {
        return in.has(key) ? in.get(key).getAsDouble() : otherwise;
    }

    static boolean flag(JsonObject in, String key) {
        return in.has(key) && in.get(key).getAsBoolean();
    }
}
