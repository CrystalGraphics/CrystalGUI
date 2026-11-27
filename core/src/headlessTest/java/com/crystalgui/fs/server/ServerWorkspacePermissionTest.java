package com.crystalgui.fs.server;

import java.util.UUID;
import java.util.function.Consumer;

import org.junit.After;
import org.junit.Test;

import com.crystalgraphics.net.CgPeer;
import com.crystalgraphics.platform.CgPlatform;
import com.crystalgraphics.platform.world.CgPlayers;
import com.crystalgui.fs.CgPath;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** The server's workspace: everyone reads, operators and the single-player owner write. */
public class ServerWorkspacePermissionTest {

    /** Bulma is an operator, Goku owns the world, Krillin is neither. */
    private static final CgPlayers.Host PLAYERS = new CgPlayers.Host() {
        @Override public boolean isOperator(String name) { return name.equals("Bulma"); }
        @Override public boolean isOwner(String name) { return name.equals("Goku"); }
        @Override public UUID playerId(Object entity) { return null; }
        @Override public <V> V player(UUID id) { return null; }
        @Override public <V> V player(int entityId) { return null; }
        @Override public <V> V localPlayer() { return null; }
        @Override public void trackingChunk(Object level, int chunkX, int chunkZ, Consumer<UUID> out) { }
        @Override public void trackingEntity(Object entity, Consumer<UUID> out) { }
    };

    @After
    public void tearDown() {
        CgPlatform.provide(CgPlayers.HOST, null);
    }

    private static boolean allows(String name, WorkspaceOperation operation) {
        CgPeer peer = new CgPeer(UUID.nameUUIDFromBytes(name.getBytes()), name, () -> null);
        WorkspaceActor actor = ServerWorkspaceHost.INSTANCE.actorFor(peer);
        return ServerWorkspaceHost.INSTANCE.permission().allows(actor, null, CgPath.of("workspace", "notes.md"), operation);
    }

    @Test
    public void everyoneReadsAndOperatorsAndTheOwnerWrite() {
        CgPlatform.provide(CgPlayers.HOST, PLAYERS);
        assertTrue(allows("Krillin", WorkspaceOperation.READ));
        assertFalse("neither an operator nor the owner", allows("Krillin", WorkspaceOperation.WRITE));
        assertTrue("an operator", allows("Bulma", WorkspaceOperation.WRITE));
        assertTrue("the owner, cheats on or off", allows("Goku", WorkspaceOperation.WRITE));
    }

    @Test
    public void anActorThatIsNoPlayerOnlyReads() {
        CgPlatform.provide(CgPlayers.HOST, PLAYERS);
        assertTrue(ServerWorkspaceHost.INSTANCE.permission().allows(WorkspaceActor.LOCAL, null,
                CgPath.of("workspace", "notes.md"), WorkspaceOperation.READ));
        assertFalse(ServerWorkspaceHost.INSTANCE.permission().allows(WorkspaceActor.LOCAL, null,
                CgPath.of("workspace", "notes.md"), WorkspaceOperation.WRITE));
    }
}
