package com.crystalgui.render.texture.asset;

import com.crystalgraphics.gpu.resource.CgTexture2D;
import com.crystalgraphics.gpu.resource.CgTextureDesc;
import com.crystalgraphics.job.CgJobKey;
import com.crystalgraphics.job.CgJobLane;
import com.crystalgraphics.platform.CgFileIcons;
import com.crystalgraphics.platform.rhi.format.CgFormat;
import com.crystalgraphics.svg.SvgPicture;
import com.crystalgraphics.util.io.CgTextureIO;

import com.crystalgui.core.CrystalGuiCore;
import com.crystalgui.core.async.JobScheduler;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

import javax.annotation.Nullable;

/**
 * The operating system's file icons, as icon names: drawn by everything that draws an icon by name.
 *
 * <pre>{@code
 * String psd = SystemIcons.ofExtension("psd");              // "system:ext/psd", or null where nothing answers
 * element.generalStyle(g -> g.overlay(CgUiImage.findIcon(psd)));
 * }</pre>
 *
 * <p>A program or shortcut has a picture of its own, read from a file on this computer:</p>
 *
 * <pre>{@code
 * String game = SystemIcons.ofFile(path.toString());        // "system:file/3"
 * }</pre>
 *
 * <ul>
 *   <li>A name never holds a path, since a stylesheet or a server's UI can write one. {@code system:file/} names
 *       mean something only where {@link #ofFile} made them.</li>
 *   <li>{@link #look} is the render thread's. The system is asked on a job, so a first draw has no picture yet.</li>
 *   <li>{@code FileIconTheme} answers these names for types it has no icon for.</li>
 * </ul>
 */
public final class SystemIcons {

    private static final String EXTENSION_PREFIX = "system:ext/";
    private static final String FILE_PREFIX = "system:file/";
    private static final Pattern EXTENSION = Pattern.compile("[a-z0-9_+\\-]{1,32}");

    /** The sizes asked for above {@link #EXACT_UP_TO}. */
    private static final int[] SIZES = {128, 256};
    /** Up to here a picture is made at the very pixels it covers; drawing scales a larger one. */
    private static final int EXACT_UP_TO = 64;

    /** What a name looks like at one size. */
    public static final class Look {
        private static final Look LOADING = new Look(null, null, true);
        private static final Look NONE = new Look(null, null, false);

        /** Its pixels; null for an SVG theme's, and with {@link #svg} null where there is no picture yet or at all. */
        @Nullable
        public final CgTexture2D texture;
        @Nullable
        public final SvgPicture svg;
        public final boolean loading;

        /** This picture shown for a size still on its way: see {@link #standIn}. */
        @Nullable
        private Look standIn;

        // Marked loading, or what draws it keeps the drawing and never takes the sharp one
        private Look standIn() {
            if (standIn == null) standIn = new Look(texture, svg, true);
            return standIn;
        }

        /** The texture's pixels, to make a smaller one from. */
        @Nullable
        private byte[] rgba;

        private Look(@Nullable CgTexture2D texture, @Nullable SvgPicture svg, boolean loading) {
            this.texture = texture;
            this.svg = svg;
            this.loading = loading;
        }
    }

    private static final List<String> FILES = new ArrayList<>();
    private static final Map<String, Integer> FILE_TOKENS = new HashMap<>();

    private static final Map<String, Look> LOOKS = new ConcurrentHashMap<>();
    /** A name's last picture, shown while another size of it is loading, and said to be loading still. */
    private static final Map<String, Look> LAST = new ConcurrentHashMap<>();
    /** Equal pictures share one texture: most types a computer doesn't know look alike. */
    private static final Map<ByteBuffer, Look> PICTURES = new HashMap<>();
    /** The system's page for a type it knows nothing of, by size. Ours reads better, so it counts as none. */
    private static final Map<Integer, byte[]> BLANK = new ConcurrentHashMap<>();

    private SystemIcons() {
    }

    public static boolean is(@Nullable String name) {
        return name != null && (name.startsWith(EXTENSION_PREFIX) || name.startsWith(FILE_PREFIX));
    }

    /** The name for files of {@code extension}, or null where nothing answers or it isn't a plain extension. */
    @Nullable
    public static String ofExtension(String extension) {
        if (!CgFileIcons.isAvailable() || !EXTENSION.matcher(extension).matches()) return null;
        return EXTENSION_PREFIX + extension;
    }

    /** The name for one file's own picture, or null where nothing answers. Only for a path on this computer. */
    @Nullable
    public static synchronized String ofFile(String path) {
        if (!CgFileIcons.isAvailable()) return null;
        Integer token = FILE_TOKENS.get(path);
        if (token == null) {
            token = FILES.size();
            FILES.add(path);
            FILE_TOKENS.put(path, token);
        }
        return FILE_PREFIX + token;
    }

    /** The picture to draw for {@code name} across {@code pixels} device pixels. */
    public static Look look(String name, int pixels) {
        Look kept = kept(name, pixels);
        if (kept.loading) {
            Look last = LAST.get(name);
            return last == null ? kept : last.standIn();
        }
        if (kept.texture == null) return kept;
        LAST.put(name, kept);
        if (pixels > EXACT_UP_TO || pixels >= kept.texture.getWidth()) return kept;
        // Shrunk here by area: sampling a larger picture while drawing skips pixels and breaks thin lines
        Look small = LOOKS.computeIfAbsent(pixels + "px|" + name, key -> shrunk(kept, pixels));
        LAST.put(name, small);
        return small;
    }

    private static Look shrunk(Look from, int pixels) {
        int width = from.texture.getWidth(), height = from.texture.getHeight();
        ByteBuffer in = ByteBuffer.allocateDirect(from.rgba.length);
        in.put(from.rgba).flip();
        int tall = Math.max(1, Math.round((float) height * pixels / width));
        byte[] out = new byte[pixels * tall * 4];
        CgTextureIO.resize(in, width, height, ByteBuffer.wrap(out), pixels, tall, false);
        return upload(new CgFileIcons.Picture(pixels, tall, out));
    }

    /** The system's own picture for {@code pixels}: that size where it has one, else what it answers instead. */
    private static Look kept(String name, int pixels) {
        int size = pixels <= EXACT_UP_TO ? pixels : pixels <= SIZES[0] ? SIZES[0] : SIZES[1];
        String key = size + "|" + name;
        Look known = LOOKS.get(key);
        if (known != null) return known;
        LOOKS.put(key, Look.LOADING);
        load(key, name, size);
        return Look.LOADING;
    }

    private static void load(String key, String name, int size) {
        JobScheduler.shared().job(CgJobKey.of(key, "system-icon"), CgJobLane.LATENCY, context -> {
                    CgFileIcons.Picture picture = ask(name, size);
                    return picture == null ? null : picture.svg != null ? parse(picture.svg, name) : picture;
                })
                .onDone(found -> LOOKS.put(key, found == null ? Look.NONE : found instanceof SvgPicture svg
                        ? new Look(null, svg, false) : upload((CgFileIcons.Picture) found)))
                .submit()
                .onError(error -> {
                    LOOKS.put(key, Look.NONE);
                    CrystalGuiCore.LOGGER.warn("[cgui] no system icon for {}: {}", name, error);
                });
    }

    /** A job's. */
    @Nullable
    private static CgFileIcons.Picture ask(String name, int size) {
        CgFileIcons.Picture picture;
        if (name.startsWith(FILE_PREFIX)) {
            String path = file(name);
            picture = path == null ? null : CgFileIcons.forFile(path, size);
        } else {
            picture = CgFileIcons.forExtension(name.substring(EXTENSION_PREFIX.length()), size);
        }
        if (picture == null || picture.svg != null) return picture;
        byte[] blank = BLANK.computeIfAbsent(size, each -> {
            CgFileIcons.Picture unknown = CgFileIcons.forExtension("", each);
            return unknown == null || unknown.rgba == null ? new byte[0] : unknown.rgba;
        });
        return Arrays.equals(blank, picture.rgba) ? null : picture;
    }

    /** A theme installed from anywhere, so it is read as a stranger's; a job's. */
    private static SvgPicture parse(byte[] svg, String name) throws Exception {
        return SvgPicture.untrusted(new String(svg, StandardCharsets.UTF_8), name, null);
    }

    @Nullable
    private static synchronized String file(String name) {
        try {
            int token = Integer.parseInt(name.substring(FILE_PREFIX.length()));
            return token >= 0 && token < FILES.size() ? FILES.get(token) : null;
        } catch (NumberFormatException written) {
            return null;
        }
    }

    private static Look upload(CgFileIcons.Picture picture) {
        return PICTURES.computeIfAbsent(ByteBuffer.wrap(picture.rgba), pixels -> {
            CgTexture2D texture = CgTexture2D.create("crystalgui.system-icon." + PICTURES.size(),
                    CgTextureDesc.of(picture.width, picture.height, CgFormat.RGBA8_UNORM));
            ByteBuffer data = ByteBuffer.allocateDirect(picture.rgba.length);
            data.put(picture.rgba).flip();
            texture.write(0, 0, 0, picture.width, picture.height, CgFormat.RGBA8_UNORM, data);
            Look look = new Look(texture, null, false);
            look.rgba = picture.rgba;
            return look;
        });
    }
}
