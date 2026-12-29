package com.crystalgui.fs.project;

import com.crystalgui.core.CrystalGuiCore;
import com.crystalgui.fs.CgFileError;
import com.crystalgui.fs.CgFileSystemException;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AccessDeniedException;
import java.nio.file.DirectoryStream;
import java.nio.file.FileVisitResult;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * The projects in one directory: every folder in it is a project, and its id is the folder's name.
 *
 * <pre>{@code
 * ProjectFolders folders = new ProjectFolders(storage.resolve("projects"), excludes);
 * registry.register(folders);
 *
 * WorkspaceProject made = folders.create("Quest Board", true, false);   // projects/quest-board/
 * folders.create("Quest Board 2", false, false, 3, "quest-board", true);  // a copy, in the fourth colour
 * }</pre>
 *
 * <p>{@code project.json} holds what a folder name can't, the name to show and the icon's colour; a folder
 * without one shows its own name.</p>
 *
 * <ul>
 *   <li>Folders starting with a dot are not projects.</li>
 *   <li>A project added or removed on disk is seen on the next listing; an edited {@code project.json} is not.</li>
 * </ul>
 */
public final class ProjectFolders implements ProjectProvider {

    /** How long {@link #delete} waits for a folder to be let go. */
    private static final long DELETE_WAIT_MILLIS = 2000;

    public static final String MANIFEST = "project.json";

    /** How many icon colours there are; {@link ProjectInfo#color()} is below this. */
    public static final int COLORS = 8;

    // A preset is its index, so a colour of one's own is marked by an alpha no preset or -1 has
    private static final int CUSTOM_COLOR = 0x01000000;

    /**
     * An icon colour of one's own, to use wherever a preset's index goes.
     *
     * <pre>{@code
     * CreateProjectRequest teal = new CreateProjectRequest("Orrery", true, false)
     *         .color(ProjectFolders.customColor(0x0F766E));
     * }</pre>
     */
    public static int customColor(int rgb) {
        return CUSTOM_COLOR | rgb & 0xFFFFFF;
    }

    /** Whether {@code color} was made by {@link #customColor}; its low 24 bits are then the RGB. */
    public static boolean isCustomColor(int color) {
        return color >>> 24 == 1;
    }

    private static int asColor(int color) {
        return isCustomColor(color) ? color : Math.floorMod(color, COLORS);
    }

    private static final String JAVA_STARTER = "public class Main {\n"
            + "    public static void main(String[] args) {\n"
            + "        System.out.println(\"Hello from Java\");\n"
            + "    }\n"
            + "}\n";

    private static final String JS_STARTER = "console.log(\"Hello from JavaScript\");\n";

    private static final int MAX_ID = 64;

    private final Path base;
    private final List<String> excludes;
    private volatile long created;

    public ProjectFolders(Path base, List<String> excludes) {
        this.base = base;
        this.excludes = excludes;
    }

    /**
     * The folder name a project called {@code name} gets: lower case, spaces to hyphens, and only letters,
     * digits, {@code . _ -}. Empty when nothing usable is left.
     */
    public static String idFor(String name) {
        StringBuilder out = new StringBuilder();
        for (char c : name.trim().toLowerCase(Locale.ROOT).toCharArray()) {
            if (c >= 'a' && c <= 'z' || c >= '0' && c <= '9' || c == '_' || c == '.') out.append(c);
            else if (out.length() > 0 && out.charAt(out.length() - 1) != '-') out.append('-');
        }
        while (out.length() > 0 && (out.charAt(0) == '.' || out.charAt(0) == '-')) out.deleteCharAt(0);
        if (out.length() > MAX_ID) out.setLength(MAX_ID);
        while (out.length() > 0 && (out.charAt(out.length() - 1) == '.' || out.charAt(out.length() - 1) == '-')) {
            out.setLength(out.length() - 1);
        }
        return out.toString();
    }

    @Override
    public List<WorkspaceProject> projects() {
        List<WorkspaceProject> found = new ArrayList<>();
        for (Path folder : folders()) found.add(read(folder));
        return found;
    }

    @Override
    public long revision() {
        try {
            return created + (Files.isDirectory(base) ? Files.getLastModifiedTime(base).toMillis() : 0L);
        } catch (IOException gone) {
            return created;
        }
    }

    /**
     * Makes a project: its folder, {@code project.json} and {@code src/main/resources}, with a runnable
     * {@code src/main/java/Main.java} and {@code src/main/js/Main.js} as asked.
     *
     * @throws CgFileSystemException {@code INVALID_PATH} for a name with nothing usable in it,
     *         {@code FILE_EXISTS} when the folder is there already
     */
    public synchronized WorkspaceProject create(String name, boolean java, boolean js) {
        return create(name, java, js, -1, "", true);
    }

    /**
     * As {@link #create(String, boolean, boolean)}, with a colour and, optionally, another project's files to start
     * from. Links are not followed, and the copy has its own {@code project.json}.
     *
     * @param color    the icon's colour, below {@link #COLORS}, or -1 for the next one
     * @param copyFrom the id of the project to copy, or empty
     * @param copyIcon whether the copy keeps the icon of the one it came from
     * @throws CgFileSystemException also {@code FILE_NOT_FOUND} when {@code copyFrom} names no project
     */
    public synchronized WorkspaceProject create(String name, boolean java, boolean js, int color, String copyFrom,
                                                boolean copyIcon) {
        String id = idFor(name);
        if (id.isEmpty()) throw new CgFileSystemException(CgFileError.INVALID_PATH, "not a project name: " + name);
        Path folder = base.resolve(id);
        if (Files.exists(folder)) {
            throw new CgFileSystemException(CgFileError.FILE_EXISTS, "a project called " + id + " already exists");
        }
        Path source = copyFrom.isEmpty() ? null : require(copyFrom);
        JsonObject manifest = new JsonObject();
        manifest.addProperty("name", name.trim());
        manifest.addProperty("color", color == -1 ? folders().size() % COLORS : asColor(color));
        try {
            if (source != null) copy(source, folder, copyIcon);
            Files.createDirectories(folder.resolve(SourceRoots.RESOURCES));
            if (java) starter(folder.resolve(SourceRoots.JAVA), "Main.java", JAVA_STARTER);
            if (js) starter(folder.resolve(SourceRoots.JS), "Main.js", JS_STARTER);
            Files.write(folder.resolve(MANIFEST), manifest.toString().getBytes(StandardCharsets.UTF_8));
        } catch (IOException failed) {
            throw new CgFileSystemException(CgFileError.UNKNOWN, "could not create " + id + ": " + failed.getMessage());
        }
        created++;
        return read(folder);
    }

    private static void copy(Path source, Path target, boolean icon) throws IOException {
        Files.walkFileTree(source, new SimpleFileVisitor<Path>() {
            @Override
            public FileVisitResult preVisitDirectory(Path directory, BasicFileAttributes attributes) throws IOException {
                Files.createDirectories(target.resolve(source.relativize(directory).toString()));
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attributes) throws IOException {
                Path relative = source.relativize(file);
                // A link could point anywhere on the server's disk
                if (!attributes.isRegularFile() || relative.toString().equals(MANIFEST)) return FileVisitResult.CONTINUE;
                if (!icon && relative.getNameCount() == 2 && relative.getName(0).toString().equals(".crystal")
                        && relative.getName(1).toString().startsWith("icon")) return FileVisitResult.CONTINUE;
                Files.copy(file, target.resolve(relative.toString()));
                return FileVisitResult.CONTINUE;
            }
        });
    }

    private static void starter(Path directory, String file, String source) throws IOException {
        Files.createDirectories(directory);
        Files.write(directory.resolve(file), source.getBytes(StandardCharsets.UTF_8));
    }

    /** Whether {@code id} is one of the folders here. */
    public boolean holds(String id) {
        return !id.isEmpty() && id.equals(idFor(id)) && Files.isDirectory(base.resolve(id));
    }

    /** Gives the project another name. Its id and folder stay, so no path into it changes. */
    public synchronized WorkspaceProject rename(String id, String name) {
        if (name.trim().isEmpty()) throw new CgFileSystemException(CgFileError.INVALID_PATH, "a project needs a name");
        Path folder = require(id);
        JsonObject manifest = new JsonObject();
        manifest.addProperty("name", name.trim());
        manifest.addProperty("color", read(folder).info().color());
        try {
            Files.write(folder.resolve(MANIFEST), manifest.toString().getBytes(StandardCharsets.UTF_8));
        } catch (IOException failed) {
            throw new CgFileSystemException(CgFileError.UNKNOWN, "could not rename " + id + ": " + failed.getMessage());
        }
        created++;
        return read(folder);
    }

    /**
     * Moves the folder to {@code .deleted}, which lists no projects. Windows refuses while anything holds a folder
     * inside it, so a refused move is tried again for up to {@link #DELETE_WAIT_MILLIS}.
     */
    public void delete(String id) {
        Path folder = require(id);
        Path aside = base.resolve(".deleted");
        try {
            Files.createDirectories(aside);
            move(folder, aside.resolve(id + "-" + System.currentTimeMillis()));
        } catch (IOException failed) {
            CrystalGuiCore.LOGGER.warn("[cgui-fs] could not delete {}: {}", folder, failed.toString());
            String why = failed instanceof AccessDeniedException ? "something still has its files open"
                    : failed.getMessage();
            throw new CgFileSystemException(CgFileError.UNKNOWN, "could not delete " + id + ": " + why);
        }
        synchronized (this) {
            created++;
        }
    }

    // Outside the lock: whoever is letting go of the folder may be waiting to list the projects
    private static void move(Path from, Path to) throws IOException {
        long until = System.nanoTime() + DELETE_WAIT_MILLIS * 1_000_000L;
        while (true) {
            try {
                Files.move(from, to);
                return;
            } catch (AccessDeniedException held) {
                if (System.nanoTime() - until > 0) throw held;
                try {
                    Thread.sleep(20);
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    throw held;
                }
            }
        }
    }

    private Path require(String id) {
        if (!holds(id)) throw new CgFileSystemException(CgFileError.FILE_NOT_FOUND, "no such project: " + id);
        return base.resolve(id);
    }

    private List<Path> folders() {
        List<Path> out = new ArrayList<>();
        if (!Files.isDirectory(base)) return out;
        try (DirectoryStream<Path> children = Files.newDirectoryStream(base, Files::isDirectory)) {
            for (Path child : children) {
                if (!child.getFileName().toString().startsWith(".")) out.add(child);
            }
        } catch (IOException failed) {
            CrystalGuiCore.LOGGER.warn("[cgui-fs] could not list the projects in {}", base, failed);
        }
        out.sort(Comparator.comparing(path -> path.getFileName().toString()));
        return out;
    }

    private WorkspaceProject read(Path folder) {
        String id = folder.getFileName().toString();
        String name = id;
        int color = ProjectInfo.colorFor(id);
        Path manifest = folder.resolve(MANIFEST);
        if (Files.isRegularFile(manifest)) {
            try {
                JsonObject json = new JsonParser()
                        .parse(new String(Files.readAllBytes(manifest), StandardCharsets.UTF_8)).getAsJsonObject();
                if (json.has("name")) name = json.get("name").getAsString();
                if (json.has("color")) color = asColor(json.get("color").getAsInt());
            } catch (IOException | RuntimeException unreadable) {
                CrystalGuiCore.LOGGER.warn("[cgui-fs] ignoring {}: {}", manifest, unreadable.getMessage());
            }
        }
        ProjectInfo info = new ProjectInfo(id, name, SourceRoots.CONVENTION, excludes, color);
        return new WorkspaceProject(info, folder, excludes);
    }
}
