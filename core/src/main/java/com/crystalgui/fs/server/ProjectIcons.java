package com.crystalgui.fs.server;

import com.crystalgraphics.media.image.codec.CgImageTypes;
import com.crystalgui.core.CrystalGuiCore;
import com.crystalgui.core.image.ImageRules;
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
 * <p>One that breaks {@link ImageRules#ICON} is left out, and the log says which.</p>
 */
final class ProjectIcons {

    static final String FOLDER = ".crystal";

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
        // Before it is read: a file too large never is
        String tooLarge = ImageRules.ICON.sizeRefusal(entry.size());
        if (tooLarge != null) return refuse(at, tooLarge);
        byte[] content;
        try {
            content = files.read(WorkspaceActor.LOCAL, at).content();
        } catch (RuntimeException unreadable) {
            return refuse(at, "cannot be read: " + unreadable.getMessage());
        }
        String why = ImageRules.ICON.refusal(entry.name(), content);
        if (why != null) return refuse(at, why);
        return new IconFile(entry.name(), ContentHash.of(content));
    }

    private static IconFile refuse(CgPath at, String why) {
        CrystalGuiCore.LOGGER.warn("[cgui-fs] the icon {} {}, so the project wears its initials", at, why);
        return IconFile.NONE;
    }
}
