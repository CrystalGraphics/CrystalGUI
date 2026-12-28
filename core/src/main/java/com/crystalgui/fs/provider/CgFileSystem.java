package com.crystalgui.fs.provider;

import com.crystalgui.fs.project.WorkspaceProject;
import com.crystalgui.fs.CgFileError;
import com.crystalgui.fs.CgFileSystemException;
import com.crystalgui.fs.CgPath;
import java.util.List;
import java.util.Set;

/**
 * A filesystem, as the server sees one.
 *
 * <p>Ported from VS Code's {@code IFileSystemProvider}
 * ({@code src/vs/platform/files/common/files.ts}, MIT), reduced to the operations this engine needs and
 * made synchronous.</p>
 *
 * <h3>Synchronous, unlike theirs — and the reason is not laziness</h3>
 * <p>Every method there returns a {@code Promise}, because JavaScript has no other option and because
 * their remote provider implements the <em>same</em> interface as their disk one. Here the two are
 * genuinely different things: an implementation of this touches a map or a directory and returns, while a
 * client talking to a server across a Minecraft connection is not a filesystem at all — it is a session,
 * with latency, failure and cancellation that a filesystem interface would have to pretend away.</p>
 *
 * <p>So this stays synchronous and server-side, and the client gets an API shaped like what it actually
 * is. The asynchrony settled in D4 lives at that boundary, not in here.</p>
 *
 * <h3>Paths are already safe</h3>
 * <p>Every {@link CgPath} handed to an implementation has been through construction, which means it
 * cannot lexically escape its project. What an implementation over a real disk still owes is the check
 * lexical analysis cannot do: that a <b>symlink</b> does not lead outside the root.</p>
 */
public interface CgFileSystem {

    /**
     * What this implementation can do. Never null; may be empty.
     *
     * <p>Callers ask rather than discovering by exception — see {@link CgFileCapability}.</p>
     */
    Set<CgFileCapability> capabilities();

    /**
     * A watcher for this filesystem, or {@link CgFileEvent.Source#NONE} when it cannot produce events.
     *
     * <p><b>The provider owns watching</b>, as in VS Code's {@code IFileSystemProvider.watch}: only the
     * implementation knows whether there is an OS underneath to ask. It was assembled by the host
     * instead, which meant a host that built a service by hand simply got none — and silently, since
     * the field defaults to {@code NONE} and the workspace merely runs a poll interval behind for ever.</p>
     *
     * <p>Called once, by {@code WorkspaceService}, which owns the returned source and closes it.</p>
     */
    default CgFileEvent.Source eventSource() {
        return CgFileEvent.Source.NONE;
    }

    /** Changes to one project, for as long as the source is open; {@link CgFileEvent.Source#NONE} if it can't tell. */
    default CgFileEvent.Source watch(WorkspaceProject project) {
        return CgFileEvent.Source.NONE;
    }

    default boolean has(CgFileCapability capability) {
        return capabilities().contains(capability);
    }

    /**
     * One entry's metadata.
     *
     * <p><b>May be called from a worker thread</b>, alongside any other call on the owning thread: a
     * watch hub reconciles off the server thread.</p>
     *
     * @throws CgFileSystemException {@link CgFileError#FILE_NOT_FOUND}
     */
    CgFileEntry stat(CgPath path);

    /**
     * The entries directly inside a directory, in no guaranteed order.
     *
     * @throws CgFileSystemException {@link CgFileError#FILE_NOT_FOUND} or
     *                               {@link CgFileError#FILE_NOT_A_DIRECTORY}
     */
    List<CgFileEntry> list(CgPath directory);

    /**
     * A whole file's bytes.
     *
     * @throws CgFileSystemException {@link CgFileError#FILE_NOT_FOUND},
     *                               {@link CgFileError#FILE_IS_A_DIRECTORY} or
     *                               {@link CgFileError#FILE_TOO_LARGE}
     */
    byte[] read(CgPath path);

    /**
     * <b>Part of a file</b> — the capability {@link CgFileCapability#FILE_OPEN_READ_WRITE_CLOSE} names,
     * which was declared and implemented by nothing.
     *
     * <p>What it is for: a chunked transfer that snapshotted the whole file into memory
     * and handed out slices of it, so four peers opening four 100 MB files cost 400 MB of server heap to
     * send bytes it had already read. Its own javadoc named this fix. With a ranged read a transfer is
     * {@code (resource, etag, size)} and holds nothing at all.</p>
     *
     * <p>The default is the honest fallback rather than a refusal: an implementation that can only read
     * whole files still answers correctly, and only pays the whole file per chunk. Advertising the
     * capability is what says the range is served natively.</p>
     *
     * @param offset where to start, in bytes. Past the end answers empty rather than throwing — a reader
     *               walking to EOF should stop, not fail
     * @param length how many bytes at most. The answer is shorter at the end of the file, which is how a
     *               caller knows it has reached it
     * @throws CgFileSystemException as {@link #read}, plus {@link CgFileError#INVALID_PATH} for a
     *                               negative offset or length
     */
    default byte[] read(CgPath path, long offset, int length) {
        if (offset < 0 || length < 0) {
            throw new CgFileSystemException(CgFileError.INVALID_PATH,
                    "offset and length must not be negative: " + offset + ", " + length);
        }
        byte[] whole = read(path);
        if (offset >= whole.length) return new byte[0];
        int from = (int) offset;
        int to = (int) Math.min((long) whole.length, offset + length);
        byte[] slice = new byte[to - from];
        System.arraycopy(whole, from, slice, 0, slice.length);
        return slice;
    }

    /**
     * Replaces or creates a file.
     *
     * <p>The two flags are VS Code's, and both are needed to express what an editor actually does:
     * <em>save</em> is {@code create=false, overwrite=true}; <em>new file</em> is
     * {@code create=true, overwrite=false}, which must fail rather than silently clobber something that
     * appeared since the user typed the name.</p>
     *
     * @throws CgFileSystemException {@link CgFileError#FILE_NOT_FOUND} when creating is not allowed and
     *                               the file is absent, {@link CgFileError#FILE_EXISTS} when overwriting
     *                               is not allowed and it is present, or
     *                               {@link CgFileError#NO_PERMISSIONS} on a {@linkplain
     *                               CgFileCapability#READONLY read-only} filesystem
     */
    void write(CgPath path, byte[] content, boolean create, boolean overwrite);

    /**
     * Creates a directory, and only the last component of it.
     *
     * @throws CgFileSystemException {@link CgFileError#FILE_EXISTS} or
     *                               {@link CgFileError#FILE_NOT_FOUND} when the parent is absent
     */
    void mkdir(CgPath path);

    /**
     * Removes a file, or a directory when {@code recursive}.
     *
     * @throws CgFileSystemException {@link CgFileError#FILE_NOT_FOUND}
     */
    void delete(CgPath path, boolean recursive);

    /**
     * Moves an entry.
     *
     * @throws CgFileSystemException {@link CgFileError#FILE_NOT_FOUND} or
     *                               {@link CgFileError#FILE_EXISTS}
     */
    void rename(CgPath from, CgPath to, boolean overwrite);

    /** Whether an entry exists, without the exception. */
    default boolean exists(CgPath path) {
        try {
            stat(path);
            return true;
        } catch (CgFileSystemException e) {
            return false;
        }
    }
}
