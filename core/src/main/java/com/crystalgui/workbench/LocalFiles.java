package com.crystalgui.workbench;

import java.nio.file.InvalidPathException;
import com.crystalgraphics.job.CgJobKey;
import com.crystalgraphics.job.CgJobLane;
import com.crystalgraphics.job.reply.CgPendingReply;
import com.crystalgraphics.job.reply.CgReply;
import com.crystalgui.core.async.JobScheduler;
import com.crystalgui.fs.Resource;
import com.crystalgui.fs.client.ContentProvider;
import com.crystalgui.fs.client.FileOperations;
import com.crystalgui.fs.protocol.FsError;

import java.io.IOException;
import java.math.BigInteger;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.attribute.BasicFileAttributes;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.regex.Pattern;

import org.jetbrains.annotations.Nullable;

/**
 * Files on the player's own computer that belong to no project, such as one dropped from a file manager: a tab opens on
 * the file where it is, and saving writes it there.
 *
 * <pre>{@code
 * workbench.open(LocalFiles.resource(Paths.get("C:/shots/notes.md")));
 * }</pre>
 *
 * <p>Nothing of such a file is sent to the server.</p>
 */
public final class LocalFiles implements ContentProvider {

    public static final String SCHEME = "local";

    public static final LocalFiles INSTANCE = new LocalFiles();

    /** The most that is read into memory. A film or a sound is streamed, whatever its size. */
    static final long MOST_BYTES = 64L << 20;

    private static final Pattern DRIVE = Pattern.compile("/[A-Za-z]:.*");

    private LocalFiles() {
    }

    /** The resource for {@code file}: one per file, however the path was spelled. */
    public static Resource resource(Path file) {
        String path = real(file).toString().replace('\\', '/');
        // A leading slash keeps "C:/..." from reading as a project's path
        return Resource.of(SCHEME, path.startsWith("/") ? path : "/" + path);
    }

    /** Links followed and the file system's own capitals; a file that is not there is taken as written. */
    static Path real(Path file) {
        try {
            return file.toRealPath();
        } catch (IOException gone) {
            return file.toAbsolutePath().normalize();
        }
    }

    /**
     * The file a relative {@code address} means from an outside file's folder, for a preview's pictures and links.
     * Null for a project's file, which may never reach this computer's disk, for anything that is not a relative
     * path, and for a file that is not there.
     */
    @Nullable
    public static Path beside(Resource from, String address) {
        if (!SCHEME.equals(from.scheme())) return null;
        String name = address.replaceFirst("[?#].*$", "").replace("%20", " ");
        if (name.isEmpty() || name.indexOf(':') >= 0 || name.startsWith("/") || name.startsWith("\\")) return null;
        try {
            Path found = file(from).resolveSibling(name).normalize();
            return Files.isRegularFile(found) ? found : null;
        } catch (InvalidPathException unwritable) {
            return null;
        }
    }

    /** The file a {@link #SCHEME} resource names, spelled as this computer does. */
    public static Path file(Resource resource) {
        String path = resource.path();
        return Paths.get(DRIVE.matcher(path).matches() ? path.substring(1) : path);
    }

    @Override
    public CgReply<byte[]> read(Resource resource) {
        return load(resource).map(FileOperations.Content::bytes);
    }

    @Override
    public CgReply<FileOperations.Content> load(Resource resource) {
        return onJob(resource, "local-read", () -> {
            Path file = file(resource);
            if (Files.size(file) > MOST_BYTES) throw new IOException("over " + (MOST_BYTES >> 20) + " MB");
            byte[] bytes = Files.readAllBytes(file);
            return new FileOperations.Content(bytes, versionOf(bytes));
        });
    }

    @Override
    public String stamp(Resource resource) {
        try {
            return stamp(Files.readAttributes(file(resource), BasicFileAttributes.class));
        } catch (IOException gone) {
            return "";
        }
    }

    static String stamp(BasicFileAttributes attributes) {
        return attributes.size() + "@" + attributes.lastModifiedTime().toMillis();
    }

    @Override
    public String displayName(Resource resource) {
        return resource.name();
    }

    @Override
    public boolean isReadOnly(Resource resource) {
        Path file = file(resource);
        return Files.exists(file) && !Files.isWritable(file);
    }

    @Override
    public CgReply<String> write(Resource resource, byte[] content) {
        return write(resource, content, null);
    }

    @Override
    public CgReply<String> write(Resource resource, byte[] content, @Nullable String expected) {
        CgPendingReply<String> reply = new CgPendingReply<>(null);
        onJob(resource, "local-write", () -> {
            Path file = file(resource);
            // A file that has gone is written back: there is nothing to overwrite
            if (expected != null && !expected.isEmpty() && Files.exists(file)) {
                String now = versionOf(Files.readAllBytes(file));
                if (!now.equals(expected)) return new Written(now, false);
            }
            // In place, so the file keeps its permissions and links
            Files.write(file, content);
            return new Written(versionOf(content), true);
        }).onError(reply::fail).then(written -> {
            if (written.done()) reply.resolve(written.version());
            else reply.fail(FsError.conflict(resource.name() + " changed on disk", written.version()));
        });
        return reply;
    }

    @Override
    public Path diskPath(Resource resource) {
        return file(resource);
    }

    @Override
    public Watcher watch(Resource resource) {
        return new LocalFileWatcher(resource, file(resource));
    }

    private record Written(String version, boolean done) {
    }

    private interface Work<T> {
        T run() throws IOException;
    }

    private static <T> CgReply<T> onJob(Resource resource, String kind, Work<T> work) {
        CgPendingReply<T> reply = new CgPendingReply<>(null);
        JobScheduler.shared()
                .job(CgJobKey.of(new Object(), kind), CgJobLane.LATENCY, context -> work.run())
                .onDone(reply::resolve)
                .submit()
                .onError(error -> reply.fail(FsError.of(FsError.FAILED, resource.name() + ": " + error)));
        return reply;
    }

    static String versionOf(byte[] content) {
        try {
            return new BigInteger(1, MessageDigest.getInstance("SHA-256").digest(content)).toString(16);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
