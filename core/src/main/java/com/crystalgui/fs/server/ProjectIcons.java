package com.crystalgui.fs.server;

import com.crystalgraphics.media.image.codec.CgImageTypes;
import com.crystalgraphics.media.image.codec.CgDecodeRequest;
import com.crystalgraphics.media.image.codec.CgImageCodecs;
import com.crystalgraphics.media.image.codec.CgImageException;
import com.crystalgraphics.media.image.codec.CgImageInfo;
import com.crystalgui.core.CrystalGuiCore;
import com.crystalgui.fs.provider.CgFileEntry;
import com.crystalgui.fs.CgPath;
import com.crystalgui.fs.ContentHash;
import com.crystalgui.fs.protocol.FsMessages.IconFile;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

/**
 * Each project's own icon: {@code .crystal/icon} and, for dark themes, {@code .crystal/icon_dark}, as SVG, PNG,
 * or any picture the engine reads ({@link CgImageTypes}).
 *
 * <pre>{@code
 * IconFile light = icons.of(service, "orrery", false);   // NONE: it wears its initials
 * }</pre>
 *
 * <p>One that breaks a rule is left out, and the log says which: at most {@link #MAX_BYTES}, a picture from
 * {@link #MIN_SIDE} to {@link #MAX_SIDE} on a side, and no more than {@link #MAX_UNPACKED} with every frame unpacked.</p>
 */
final class ProjectIcons {

    static final String FOLDER = ".crystal";

    static final int MAX_BYTES = 10 << 20;
    static final int MIN_SIDE = 16;
    static final int MAX_SIDE = 512;
    static final long MAX_UNPACKED = 256L << 20;

    private static final Pattern NAME = Pattern.compile("icon(_dark)?\\.(" + String.join("|", CgImageTypes.extensions()) + ")");

    private record Seen(long size, long mtime, IconFile file) {
    }

    private final Map<String, Seen> seen = new ConcurrentHashMap<>();

    IconFile of(WorkspaceService files, String project, boolean dark) {
        List<CgFileEntry> entries;
        try {
            entries = files.manifest(WorkspaceActor.LOCAL, CgPath.of(project, FOLDER));
        } catch (RuntimeException absent) {
            return IconFile.NONE;
        }
        for (CgFileEntry entry : entries) {
            var name = NAME.matcher(entry.name().toLowerCase(Locale.ROOT));
            if (entry.isDirectory() || !name.matches() || (name.group(1) != null) != dark) continue;
            String path = FOLDER + "/" + entry.name();
            String key = project + ":" + path;
            Seen known = seen.get(key);
            if (known == null || known.size() != entry.size() || known.mtime() != entry.mtime()) {
                known = new Seen(entry.size(), entry.mtime(), read(files, CgPath.of(project, path), entry));
                seen.put(key, known);
            }
            return known.file();
        }
        return IconFile.NONE;
    }

    private static IconFile read(WorkspaceService files, CgPath at, CgFileEntry entry) {
        if (entry.size() > MAX_BYTES) return refuse(at, "is over " + (MAX_BYTES >> 20) + " MB");
        byte[] content;
        try {
            content = files.read(WorkspaceActor.LOCAL, at).content();
        } catch (RuntimeException unreadable) {
            return refuse(at, "cannot be read: " + unreadable.getMessage());
        }
        if (!entry.name().toLowerCase(Locale.ROOT).endsWith(".svg")) {
            CgImageInfo picture;
            try {
                picture = CgImageCodecs.info(content, CgDecodeRequest.of(entry.name()));
            } catch (CgImageException broken) {
                return refuse(at, "is not a picture: " + broken.getMessage());
            }
            int least = Math.min(picture.width(), picture.height());
            int most = Math.max(picture.width(), picture.height());
            String size = picture.width() + "x" + picture.height();
            if (least < MIN_SIDE) return refuse(at, "is " + size + ", under " + MIN_SIDE + " on a side");
            if (most > MAX_SIDE) return refuse(at, "is " + size + ", over " + MAX_SIDE + " on a side");
            long unpacked = 4L * picture.width() * picture.height() * picture.frames();
            if (unpacked > MAX_UNPACKED) {
                return refuse(at, "is " + picture.frames() + " frames of " + size + ", over "
                        + (MAX_UNPACKED >> 20) + " MB unpacked");
            }
        }
        return new IconFile(entry.name(), ContentHash.of(content));
    }

    private static IconFile refuse(CgPath at, String why) {
        CrystalGuiCore.LOGGER.warn("[cgui-fs] the icon {} {}, so the project wears its initials", at, why);
        return IconFile.NONE;
    }
}
