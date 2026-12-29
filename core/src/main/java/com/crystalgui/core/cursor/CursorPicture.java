package com.crystalgui.core.cursor;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import javax.annotation.Nullable;

import com.crystalgraphics.media.image.CgImage;
import com.crystalgraphics.media.image.frames.CgImageFrames;
import com.crystalgraphics.media.image.CgImages;
import com.crystalgraphics.platform.service.CgCursorService;
import com.crystalgui.core.CrystalGuiCore;

import java.nio.ByteBuffer;

/**
 * A picture file as a mouse cursor, its hotspot in the file's pixels from its top-left corner, or {@link #FROM_FILE}.
 *
 * <pre>{@code
 * CursorPicture hand = new CursorPicture("mymod:textures/gui/hand.png", 6, 2);
 * CursorPicture arrow = new CursorPicture("mymod:textures/gui/arrow.cur",   // the hotspot the .cur carries
 *         CursorPicture.FROM_FILE, CursorPicture.FROM_FILE);
 * CgCursorService.Image image = hand.image();          // null while the file loads, or if it cannot be one
 * CursorService.setCursor(Cursor.POINTER, image);      // the keyword's picture where image is null
 * }</pre>
 *
 * <ul>
 *   <li>At most {@value #MOST} pixels a side, as in a browser; a larger file is warned of once and skipped.</li>
 *   <li>An animated GIF, APNG or WebP plays on the file's own clock ({@code CgImage.playback()}), as it does drawn.
 *       Ask {@link #image()} every frame; it hands back the same object until the frame changes. One too long to
 *       keep decoded (past 256 frames) shows the keyword instead.</li>
 *   <li>A hotspot outside the picture is moved to its nearest pixel.</li>
 *   <li>{@link #FROM_FILE} is the top-left corner for every format but {@code .cur}.</li>
 * </ul>
 */
public record CursorPicture(String path, int hotspotX, int hotspotY) {

    public static final int MOST = 128;

    /** A hotspot the file says, as CSS means by leaving it out. */
    public static final int FROM_FILE = -1;

    private static final Map<String, CgImage> FILES = new ConcurrentHashMap<>();
    private static final Map<String, CgCursorService.Image> BUILT = new ConcurrentHashMap<>();
    private static final Set<String> TOO_LARGE = ConcurrentHashMap.newKeySet();

    /** Whether it can never be shown: unreadable, or too large. */
    public boolean failed() {
        CgImage file = file();
        if (file.error() != null) return true;
        if (file.width() <= MOST && file.height() <= MOST) return false;
        if (TOO_LARGE.add(path)) {
            CrystalGuiCore.LOGGER.warn("[cursor] {} is {}x{}: a cursor is at most {}x{}", path, file.width(),
                    file.height(), MOST, MOST);
        }
        return true;
    }

    /** The cursor to show, or null while the file loads and for one that {@link #failed}. */
    @Nullable
    public CgCursorService.Image image() {
        CgImage file = file();
        if (failed() || !file.ready()) return null;
        CgImageFrames frames = file.frames();
        if (frames == null) return null;
        int frame = frames.count() > 1 ? Math.min(frames.count() - 1, Math.max(0, file.currentFrame())) : 0;
        // The name is what an adapter caches the native cursor by: a file reloaded is another, and so is a frame
        int x = hotspotX == FROM_FILE ? Math.max(0, file.hotspotX()) : hotspotX;
        int y = hotspotY == FROM_FILE ? Math.max(0, file.hotspotY()) : hotspotY;
        String name = "url:" + path + "#" + file.version() + "@" + x + "," + y + "!" + frame;
        CgCursorService.Image made = BUILT.get(name);
        if (made != null) return made;
        made = of(name, frames.pixels(frame), frames.width(), frames.height(), x, y);
        BUILT.put(name, made);
        return made;
    }

    private CgImage file() {
        // A small still is read at once, so a hover shows it without a frame of the keyword's
        return FILES.computeIfAbsent(path, CgImages::of).loadNow((long) MOST * MOST);
    }

    /** RGBA8 rows, top first, as the platform's ARGB. */
    static CgCursorService.Image of(String name, ByteBuffer rgba, int width, int height, int hotspotX, int hotspotY) {
        int[] argb = new int[width * height];
        for (int i = 0; i < argb.length; i++) {
            int at = rgba.position() + i * 4;
            argb[i] = (rgba.get(at + 3) & 0xFF) << 24 | (rgba.get(at) & 0xFF) << 16
                    | (rgba.get(at + 1) & 0xFF) << 8 | (rgba.get(at + 2) & 0xFF);
        }
        return CgCursorService.Image.of(name, argb, width, height, Math.max(0, Math.min(width - 1, hotspotX)),
                Math.max(0, Math.min(height - 1, hotspotY)));
    }
}
