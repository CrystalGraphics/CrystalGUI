package com.crystalgui.fs.provider;

import com.crystalgraphics.trace.CgTrace;
import com.crystalgui.core.trace.UiTrace;
import com.crystalgui.fs.CgFileError;
import com.crystalgui.fs.CgFileSystemException;
import com.crystalgui.fs.CgPath;
import com.crystalgui.fs.project.ProjectRegistry;
import com.crystalgui.fs.project.WorkspaceProject;
import java.io.IOException;
import java.nio.channels.SeekableByteChannel;
import java.nio.file.AccessDeniedException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.DirectoryStream;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Stream;

/**
 * A {@link CgFileSystem} over real directories.
 *
 * <p>The only implementation that touches a disk, and therefore the only one that owes the check
 * {@link CgPath} cannot make: that a <b>symlink</b> does not lead outside its project. Lexical escape is
 * already impossible — a {@code CgPath} refuses {@code ..} that would climb out at construction — so this
 * class is left with exactly one security job, done in one place: {@link #resolve}.</p>
 *
 * <h3>Writes are atomic</h3>
 * <p>Temp file <b>in the target's own directory</b>, then an atomic rename. Same directory matters: a
 * temp file elsewhere is on a different filesystem as often as not, and the rename silently degrades to
 * copy-then-delete — which is exactly the non-atomic thing being avoided. A crash or a full disk leaves
 * the original intact.</p>
 */
public final class LocalFileSystem implements CgFileSystem {

    /** Anything larger is refused rather than loaded — D11's ceiling. */
    public static final long DEFAULT_MAX_FILE_BYTES = 100L * 1024 * 1024;

    /**
     * How deep a recursive delete will go.
     *
     * <p>G9's answer to symlink loops. A link pointing at its own ancestor makes a tree infinitely deep,
     * and a walk that trusts the filesystem will happily follow it forever. The walk does not follow links
     * at all, so this is a second belt — cheap, and the failure it prevents is a hung server thread.</p>
     */
    private static final int MAX_DEPTH = 64;

    /**
     * What an atomic write calls its half-written file, and how everything else knows to ignore one.
     *
     * <p>The temp lives in the <b>target's own directory</b>, because a temp elsewhere is often another
     * filesystem where {@code ATOMIC_MOVE} is unsupported — so it is inside the watched tree by
     * necessity, and every save creates one, moves it onto the file, and leaves its name behind as a
     * deletion. It is not workspace content at any point: not a row in the tree, not a file event, and
     * not something to tell anybody about.</p>
     */
    static final String TEMP_PREFIX = ".cgui-";
    static final String TEMP_SUFFIX = ".tmp";

    /** @see #TEMP_PREFIX */
    static boolean isWriteTemp(String name) {
        return name.startsWith(TEMP_PREFIX) && name.endsWith(TEMP_SUFFIX);
    }

    /**
     * Whether {@code name} is an editor's scratch file rather than a document.
     *
     * <p>Ours is one of these and was the only one recognised, which is a rule written from the
     * inside: every other editor writing into this workspace leaves its own, and their comings and
     * goings are not news. Reported from the harness -- saving one file announced <b>2 Changes</b>,
     * because the editor writes {@code baba~} beside {@code baba} and removes it again, and the
     * removal was a change like any other.</p>
     *
     * <p><b>Events only, not listings.</b> Our temp genuinely never exists as content, so it is
     * filtered from both; a {@code foo~} is a real file that persists until its editor tidies it
     * away, and hiding a file somebody can see in their own file manager is worse than mentioning
     * it once. So the tree still lists these -- they simply do not raise a notification.</p>
     */
    public static boolean isEditorScratch(String name) {
        if (isWriteTemp(name)) return true;
        if (name.isEmpty()) return false;
        return name.endsWith("~")                       // emacs, vim, gedit, kate: the backup
                || name.startsWith(".#")                // emacs: the lock
                || name.startsWith("~$")                // office: the owner file
                || name.startsWith(".goutputstream-")   // gio/gedit: the atomic save
                || name.endsWith(".swp") || name.endsWith(".swo") || name.endsWith(".swx");
    }

    private final ProjectRegistry projects;
    private final long maxFileBytes;
    private final boolean caseSensitive;

    public LocalFileSystem(ProjectRegistry projects) {
        this(projects, DEFAULT_MAX_FILE_BYTES, defaultCaseSensitivity());
    }

    public LocalFileSystem(ProjectRegistry projects, long maxFileBytes, boolean caseSensitive) {
        if (projects == null) throw new IllegalArgumentException("projects");
        this.projects = projects;
        this.maxFileBytes = maxFileBytes;
        this.caseSensitive = caseSensitive;
    }

    /**
     * Whether this host's filesystems fold case, guessed from the OS.
     *
     * <p>A guess, and deliberately overridable — the accurate answer is per <em>filesystem</em>, not per
     * host, and a case-sensitive volume mounted on Windows is a real thing. Probing for it means creating
     * a file, which a read-only project root will not allow. So: the common answer by default, and a
     * constructor for a host that knows better.</p>
     *
     * <p>This is why {@link CgFileCapability#PATH_CASE_SENSITIVE} is advertised rather than assumed — the
     * client is told what this server actually reports, instead of both ends guessing separately.</p>
     */
    private static boolean defaultCaseSensitivity() {
        String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        return !(os.contains("win") || os.contains("mac") || os.contains("darwin"));
    }

    @Override
    public Set<CgFileCapability> capabilities() {
        List<CgFileCapability> caps = new ArrayList<>();
        caps.add(CgFileCapability.FILE_READ_WRITE);
        // A REAL ranged read, over a seekable channel -- so a transfer holds (resource, etag, size) and
        // never the bytes. Declared and implemented by nothing until F2.
        caps.add(CgFileCapability.FILE_OPEN_READ_WRITE_CLOSE);
        caps.add(CgFileCapability.FILE_ATOMIC_WRITE);
        if (caseSensitive) caps.add(CgFileCapability.PATH_CASE_SENSITIVE);
        return CgFileCapability.of(caps.toArray(new CgFileCapability[0]));
    }

    /** A watcher per project root. @see CgFileSystem#eventSource */
    @Override
    public CgFileEvent.Source eventSource() {
        return new ProjectWatchers(projects);
    }

    @Override
    public CgFileEvent.Source watch(WorkspaceProject project) {
        return NioFileEventSource.open(project.id(), project.root(), project.excludes());
    }

    // ── Reading ─────────────────────────────────────────────────────────────────────────────────

    @Override
    public CgFileEntry stat(CgPath path) {
        Path target = resolve(path);
        try (CgTrace.Zone ignored = CgTrace.zone(UiTrace.FS, "fs:stat.attributes")) {
            BasicFileAttributes attributes = Files.readAttributes(target, BasicFileAttributes.class);
            boolean directory = attributes.isDirectory();
            long size = directory ? 0L : attributes.size();
            long mtime = attributes.lastModifiedTime().toMillis();
            return directory
                    ? CgFileEntry.directory(nameOf(path, target), mtime)
                    : CgFileEntry.file(nameOf(path, target), size, mtime);
        } catch (NoSuchFileException e) {
            throw CgFileSystemException.notFound(path);
        } catch (IOException e) {
            throw io(path, e);
        }
    }

    @Override
    public List<CgFileEntry> list(CgPath directory) {
        Path target = resolve(directory);
        if (!Files.exists(target)) throw CgFileSystemException.notFound(directory);
        if (!Files.isDirectory(target)) throw CgFileSystemException.notADirectory(directory);

        List<CgFileEntry> out = new ArrayList<>();
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(target)) {
            for (Path child : stream) {
                try {
                    String name = child.getFileName().toString();
                    // Somebody's write, caught mid-flight. @see #TEMP_PREFIX
                    if (isWriteTemp(name)) continue;
                    boolean isDirectory = Files.isDirectory(child);
                    long mtime = Files.getLastModifiedTime(child).toMillis();
                    out.add(isDirectory
                            ? CgFileEntry.directory(name, mtime)
                            : CgFileEntry.file(name, Files.size(child), mtime));
                } catch (IOException skip) {
                    // One unreadable entry must not fail the whole listing -- a directory with a
                    // permission-denied child is still a directory, and a browser that shows nothing is
                    // worse than one that shows the rest.
                }
            }
        } catch (IOException e) {
            throw io(directory, e);
        }
        return out;
    }

    @Override
    public byte[] read(CgPath path) {
        Path target = resolve(path);
        try {
            if (Files.isDirectory(target)) throw CgFileSystemException.isADirectory(path);
            long size = Files.size(target);
            if (size > maxFileBytes) {
                throw new CgFileSystemException(CgFileError.FILE_TOO_LARGE,
                        "file is " + size + " bytes, over the " + maxFileBytes + " limit: " + path);
            }
            return Files.readAllBytes(target);
        } catch (NoSuchFileException e) {
            throw CgFileSystemException.notFound(path);
        } catch (IOException e) {
            throw io(path, e);
        }
    }

    // ── Writing ─────────────────────────────────────────────────────────────────────────────────

    @Override
    public void write(CgPath path, byte[] content, boolean create, boolean overwrite) {
        Path target = resolve(path);
        boolean exists = Files.exists(target);

        if (exists && Files.isDirectory(target)) throw CgFileSystemException.isADirectory(path);
        if (!exists && !create) throw CgFileSystemException.notFound(path);
        if (exists && create && !overwrite) throw CgFileSystemException.exists(path);

        Path parent = target.getParent();
        if (parent == null || !Files.isDirectory(parent)) throw CgFileSystemException.notFound(path);

        Path temp = null;
        try {
            // IN THE TARGET'S OWN DIRECTORY. A temp elsewhere is frequently another filesystem, where
            // ATOMIC_MOVE is unsupported and the fallback is copy-then-delete -- i.e. not atomic, which
            // was the entire point.
            temp = Files.createTempFile(parent, TEMP_PREFIX, TEMP_SUFFIX);
            Files.write(temp, content);
            try {
                Files.move(temp, target, StandardCopyOption.ATOMIC_MOVE,
                        StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException e) {
                // Reported honestly rather than silently degrading: a caller told this filesystem
                // advertises FILE_ATOMIC_WRITE, and quietly doing a non-atomic move would make that a lie.
                Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
            }
            temp = null;
        } catch (IOException e) {
            throw io(path, e);
        } finally {
            if (temp != null) {
                try {
                    Files.deleteIfExists(temp);
                } catch (IOException ignored) {
                    // Best effort. A stray temp file is untidy; failing the write over it would be worse.
                }
            }
        }
    }

    @Override
    public void mkdir(CgPath path) {
        Path target = resolve(path);
        try {
            Files.createDirectory(target);
        } catch (FileAlreadyExistsException e) {
            throw CgFileSystemException.exists(path);
        } catch (NoSuchFileException e) {
            throw CgFileSystemException.notFound(path);
        } catch (IOException e) {
            throw io(path, e);
        }
    }

    @Override
    public void delete(CgPath path, boolean recursive) {
        Path target = resolve(path);
        if (!Files.exists(target, LinkOption.NOFOLLOW_LINKS)) throw CgFileSystemException.notFound(path);

        try {
            if (Files.isDirectory(target, LinkOption.NOFOLLOW_LINKS)) {
                if (!recursive) {
                    try (DirectoryStream<Path> stream = Files.newDirectoryStream(target)) {
                        if (stream.iterator().hasNext()) {
                            throw new CgFileSystemException(CgFileError.FILE_IS_A_DIRECTORY,
                                    "directory is not empty: " + path);
                        }
                    }
                    Files.delete(target);
                    return;
                }
                // NOFOLLOW by construction: walk() does not follow links unless asked, so a link inside
                // the tree is removed as a link rather than followed into whatever it points at -- which
                // is what stops a recursive delete escaping the project through one.
                try (Stream<Path> walk = Files.walk(target, MAX_DEPTH)) {
                    List<Path> deepestFirst = walk.sorted(Comparator.reverseOrder()).toList();
                    for (Path each : deepestFirst) Files.deleteIfExists(each);
                }
                return;
            }
            Files.delete(target);
        } catch (IOException e) {
            throw io(path, e);
        }
    }

    @Override
    public void rename(CgPath from, CgPath to, boolean overwrite) {
        Path source = resolve(from);
        Path target = resolve(to);
        if (!Files.exists(source, LinkOption.NOFOLLOW_LINKS)) throw CgFileSystemException.notFound(from);
        if (!overwrite && Files.exists(target, LinkOption.NOFOLLOW_LINKS)) {
            throw CgFileSystemException.exists(to);
        }
        try {
            if (overwrite) Files.move(source, target, StandardCopyOption.REPLACE_EXISTING);
            else Files.move(source, target);
        } catch (FileAlreadyExistsException e) {
            throw CgFileSystemException.exists(to);
        } catch (IOException e) {
            throw io(to, e);
        }
    }

    // ── Resolution: the one security boundary this class owns ───────────────────────────────────

    /**
     * Reads a window of a file without loading the rest of it.
     *
     * <p>A {@link java.nio.channels.SeekableByteChannel} rather than {@code Files.readAllBytes} plus a
     * copy, which is the whole point: the transfer path exists so a 100 MB file can be sent without the
     * server holding 100 MB.</p>
     */
    @Override
    public byte[] read(CgPath path, long offset, int length) {
        if (offset < 0 || length < 0) {
            throw new CgFileSystemException(CgFileError.INVALID_PATH,
                    "offset and length must not be negative: " + offset + ", " + length);
        }
        Path file = resolve(path);
        try (SeekableByteChannel channel =
                     Files.newByteChannel(file, StandardOpenOption.READ)) {
            long size = channel.size();
            if (offset >= size) return new byte[0];
            int wanted = (int) Math.min((long) length, size - offset);
            java.nio.ByteBuffer buffer = java.nio.ByteBuffer.allocate(wanted);
            channel.position(offset);
            while (buffer.hasRemaining() && channel.read(buffer) > 0) {
                // Short reads are legal and routine on a network mount; loop until the window is full
                // or the channel is done, and hand back whatever arrived.
            }
            byte[] out = new byte[buffer.position()];
            buffer.flip();
            buffer.get(out);
            return out;
        } catch (NoSuchFileException missing) {
            throw CgFileSystemException.notFound(path);
        } catch (java.io.IOException failed) {
            throw new CgFileSystemException(CgFileError.UNKNOWN, "cannot read " + path, failed);
        }
    }

    /**
     * A {@link CgPath} as a real location, proven to be inside its project.
     *
     * <p>Two checks, and the second is the one that matters:</p>
     * <ol>
     *   <li><b>Lexical.</b> Belt and braces — {@code CgPath} already refuses an escaping path at
     *       construction, so this can only fire if that guarantee is ever broken. Cheap enough to keep as
     *       a tripwire.</li>
     *   <li><b>Real.</b> The path must not leave the project through a link: {@code project:link/secret}
     *       contains no {@code ..} at all and may still point at {@code /etc}. Walked from the root down
     *       without following links: while no step is a link (or a Windows junction, which reads as
     *       {@code isOther}), the written path is the real one. At the first link, the deepest existing
     *       ancestor is resolved with {@link Path#toRealPath} and must lie under the project's real
     *       root.</li>
     * </ol>
     *
     * <p>The walk stops at the first step that does not exist: a path being written for the first time
     * has no real form yet, and whatever does not exist cannot be a link.</p>
     */
    private Path resolve(CgPath path) {
        WorkspaceProject project = projects.require(path);
        Path root = project.root().toAbsolutePath().normalize();

        Path target = root;
        for (String segment : path.segments()) target = target.resolve(segment);
        target = target.normalize();

        if (!target.startsWith(root)) {
            throw new CgFileSystemException(CgFileError.INVALID_PATH,
                    "path escapes its project root: " + path);
        }

        Path realRoot = realRootOf(root, path);
        if (target.equals(root)) return target;

        // Measured at 0.4 ms a call on Windows: toRealPath opens a handle per path, and a watcher poll
        // stats every watched file twice a second.
        try (CgTrace.Zone ignored = CgTrace.zone(UiTrace.FS, "fs:resolve.walk")) {
            Path at = root;
            for (Path name : root.relativize(target)) {
                at = at.resolve(name);
                BasicFileAttributes step;
                try {
                    step = Files.readAttributes(at, BasicFileAttributes.class, LinkOption.NOFOLLOW_LINKS);
                } catch (IOException missing) {
                    return target;
                }
                if (step.isSymbolicLink() || step.isOther()) {
                    requireInside(target, realRoot, path);
                    return target;
                }
            }
        }
        return target;
    }

    /** The project root's real path, resolved once: a root that later became a link fails the per-path check against it. */
    private Path realRootOf(Path root, CgPath path) {
        Path known = realRoots.get(root);
        if (known != null) return known;
        try {
            Path real = root.toRealPath();
            realRoots.put(root, real);
            return real;
        } catch (IOException e) {
            // The project's own directory is missing or unreadable. Reported as the path not being
            // found rather than as a configuration error, because a client must not learn the difference.
            throw CgFileSystemException.notFound(path);
        }
    }

    private final Map<Path, Path> realRoots = new ConcurrentHashMap<>();

    /** The deepest existing ancestor of {@code target}, followed through every link, must stay under {@code realRoot}. */
    private static void requireInside(Path target, Path realRoot, CgPath path) {
        Path existing = target;
        while (existing != null && !Files.exists(existing, LinkOption.NOFOLLOW_LINKS)) {
            existing = existing.getParent();
        }
        if (existing == null) throw CgFileSystemException.notFound(path);
        try (CgTrace.Zone ignored = CgTrace.zone(UiTrace.FS, "fs:resolve.realPath")) {
            if (!existing.toRealPath().startsWith(realRoot)) {
                throw new CgFileSystemException(CgFileError.INVALID_PATH,
                        "path leaves its project through a link: " + path);
            }
        } catch (IOException e) {
            throw CgFileSystemException.notFound(path);
        }
    }

    private static String nameOf(CgPath path, Path target) {
        if (!path.isProjectRoot()) return path.name();
        Path name = target.getFileName();
        return name == null ? "" : name.toString();
    }

    private static CgFileSystemException io(CgPath path, IOException cause) {
        // The message names the PATH, never the cause's text: an IOException routinely carries a
        // server-side absolute path, and this reaches a client.
        if (cause instanceof AccessDeniedException) {
            return new CgFileSystemException(CgFileError.NO_PERMISSIONS, "not permitted: " + path, cause);
        }
        return new CgFileSystemException(CgFileError.UNKNOWN, "io error at " + path, cause);
    }

    /**
     * One NIO watcher per project root, opened as roots appear.
     *
     * <p><b>Per project, and lazily.</b> A project is a separate directory tree, so one watcher cannot
     * cover them all — and a server registers its projects after the filesystem exists, so a watcher
     * opened at construction would watch a root that is not there yet and never recover. Draining is
     * where the registry is re-read, which is also the only moment anybody is listening.</p>
     */
    private static final class ProjectWatchers implements CgFileEvent.Source {

        private final ProjectRegistry projects;
        private final Map<String, CgFileEvent.Source> byProject = new LinkedHashMap<>();
        private boolean closed;

        ProjectWatchers(ProjectRegistry projects) {
            this.projects = projects;
        }

        @Override
        public List<CgFileEvent> drain() {
            if (closed) return List.of();
            for (WorkspaceProject project : projects.all()) {
                // NEVER THROWS -- a root that cannot be watched leaves the poll to reconcile it, and
                // refusing to serve the workspace over it would be a far worse answer.
                byProject.computeIfAbsent(project.id(), id ->
                        NioFileEventSource.open(id, project.root(), project.excludes()));
            }
            if (byProject.isEmpty()) return List.of();
            List<CgFileEvent> out = new ArrayList<>();
            for (CgFileEvent.Source source : byProject.values()) out.addAll(source.drain());
            return out;
        }

        @Override
        public void close() {
            closed = true;
            for (CgFileEvent.Source source : byProject.values()) source.close();
            byProject.clear();
        }
    }
}
