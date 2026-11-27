package com.crystalgui.fs.server;

import com.crystalgui.core.storage.CrystalGuiStorage;
import java.nio.file.Path;

import javax.annotation.Nullable;

import com.crystalgraphics.net.CgPeer;
import com.crystalgraphics.net.CgPermission;
import com.crystalgraphics.platform.service.CgServers;

/**
 * {@link WorkspaceHost.Host} over the running server: where its workspace is, who is asking and what they may do,
 * all from CrystalGraphics' {@link CgServers} and {@link CgPeer}, so no platform host answers for it.
 *
 * <pre>{@code
 * WorkspaceHost workspace = new WorkspaceHost(WorkspaceHost.DEFAULT_PROJECT_ID, "Workspace", ServerWorkspaceHost.INSTANCE);
 * }</pre>
 *
 * <ul>
 *   <li>The root is {@code <server directory>/crystalgui/workspace}: the world's own directory in single-player, the
 *       server's on a dedicated one. The integrated server is a server, so single-player is the remote case with a
 *       short wire.</li>
 *   <li>Scripts run live in single-player, where the player owns the machine, and only when authorised on a
 *       dedicated server.</li>
 * </ul>
 */
public final class ServerWorkspaceHost implements WorkspaceHost.Host {

    /** The one answer. */
    public static final ServerWorkspaceHost INSTANCE = new ServerWorkspaceHost();

    /** The one project a server serves; the leaf keeps the directory's old name. */
    private static final String PROJECT_DIR = "workspace";

    /**
     * Changing the server's workspace: operators and the single-player world's owner (whose world may have cheats off),
     * unless a permission mod says otherwise. Everyone connected reads it, as a datapack.
     */
    public static final CgPermission WRITE = CgPermission.define("crystalgui:workspace.write")
            .defaultsTo(CgPermission.OPERATORS).describedAs("Change files in the server's workspace").build();

    private static final WorkspacePermission PERMISSION = (actor, project, path, operation) ->
            operation == WorkspaceOperation.READ || actor instanceof PeerActor peer && WRITE.has(peer.peer());

    private ServerWorkspaceHost() {
    }

    /** Null until a world loads, which is why the workspace asks per connection rather than once. */
    @Override
    @Nullable
    public Path root() {
        Path base = CgServers.directory();
        return base == null ? null : CrystalGuiStorage.projectsIn(base).resolve(PROJECT_DIR);
    }

    @Override
    public WorkspacePermission permission() {
        return PERMISSION;
    }

    @Override
    public WorkspaceService.ScriptingPolicy scripting() {
        return CgServers.running() && !CgServers.dedicated()
                ? WorkspaceService.ScriptingPolicy.LIVE
                : WorkspaceService.ScriptingPolicy.AUTHORIZED_ONLY;
    }

    /** The connected player, named in the audit and the presence list by their name. */
    @Override
    public WorkspaceActor actorFor(Object peer) {
        if (peer instanceof CgPeer player) return new PeerActor(player);
        String name = String.valueOf(peer);
        return () -> name;
    }

    /** A connected player as the workspace's actor: what {@link #WRITE} is asked of. */
    record PeerActor(CgPeer peer) implements WorkspaceActor {
        @Override
        public String id() {
            return peer.name();
        }
    }
}
