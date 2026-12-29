package com.crystalgui.workbench;

import com.crystalgraphics.job.CgJobKey;
import com.crystalgraphics.job.CgJobLane;
import com.crystalgraphics.job.reply.CgPendingReply;
import com.crystalgraphics.job.reply.CgReply;
import com.crystalgui.core.async.JobScheduler;
import com.crystalgui.fs.Resource;
import com.crystalgui.fs.client.ContentProvider;
import com.crystalgui.fs.protocol.FsError;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.regex.Pattern;

/**
 * Files on the player's own computer that belong to no project, such as one dropped from a file manager: a tab opens on
 * the file where it is, and saving writes it there.
 *
 * <pre>{@code
 * workbench.opener().openResource(LocalFiles.resource(Paths.get("C:/shots/notes.md")), null);
 * }</pre>
 *
 * <p>Nothing of such a file is sent to the server.</p>
 */
public final class LocalFiles implements ContentProvider {

    public static final String SCHEME = "local";

    public static final LocalFiles INSTANCE = new LocalFiles();

    private static final long MOST_BYTES = 64L << 20;

    private static final Pattern DRIVE = Pattern.compile("/[A-Za-z]:.*");

    private LocalFiles() {
    }

    /** The resource for {@code file}. */
    public static Resource resource(Path file) {
        String path = file.toAbsolutePath().normalize().toString().replace('\\', '/');
        // A leading slash keeps "C:/..." from reading as a project's path
        return Resource.of(SCHEME, path.startsWith("/") ? path : "/" + path);
    }

    /** The file a {@link #SCHEME} resource names, spelled as this computer does. */
    public static Path file(Resource resource) {
        String path = resource.path();
        return Paths.get(DRIVE.matcher(path).matches() ? path.substring(1) : path);
    }

    @Override
    public CgReply<byte[]> read(Resource resource) {
        CgPendingReply<byte[]> reply = new CgPendingReply<>(null);
        JobScheduler.shared()
                .job(CgJobKey.of(new Object(), "local-read"), CgJobLane.LATENCY, context -> {
                    Path file = file(resource);
                    if (Files.size(file) > MOST_BYTES) throw new IOException("over " + (MOST_BYTES >> 20) + " MB");
                    return Files.readAllBytes(file);
                })
                .onDone(reply::resolve)
                .submit()
                .onError(error -> reply.fail(FsError.of(FsError.FAILED, resource.name() + ": " + error)));
        return reply;
    }

    @Override
    public String displayName(Resource resource) {
        return resource.name();
    }

    @Override
    public boolean isReadOnly(Resource resource) {
        return !Files.isWritable(file(resource));
    }

    @Override
    public CgReply<String> write(Resource resource, byte[] content) {
        CgPendingReply<String> reply = new CgPendingReply<>(null);
        JobScheduler.shared()
                .job(CgJobKey.of(new Object(), "local-write"), CgJobLane.LATENCY, context -> {
                    Files.write(file(resource), content);
                    return "";
                })
                .onDone(reply::resolve)
                .submit()
                .onError(error -> reply.fail(FsError.of(FsError.FAILED, resource.name() + ": " + error)));
        return reply;
    }
}
