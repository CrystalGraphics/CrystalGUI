package com.crystalgui.gauntlet;

import com.crystalgraphics.net.protocol.CgProtocolConnection;
import com.crystalgraphics.net.CgNetwork;
import com.crystalgui.core.CrystalGuiCore;
import com.crystalgui.fs.CgPath;
import com.crystalgui.fs.Resource;
import com.crystalgui.fs.client.WorkspaceClient;
import com.crystalgui.fs.protocol.FsMessages;
import com.crystalgui.screen.CgUiScreen;

import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * The project the gauntlet works in, made by the first check that needs it.
 *
 * <pre>{@code
 * GauntletProject.ensure(workspace, () -> follow(GauntletProject.ID));
 * }</pre>
 */
public final class GauntletProject {

    public static final String ID = "gauntlet";
    public static final String README = "README.md";

    private GauntletProject() {}

    /** Runs {@code then} once the server has the project, with its {@link #README}. */
    public static void ensure(WorkspaceClient workspace, Runnable then) {
        workspace.projects().then(listed -> {
            for (FsMessages.ProjectEntry entry : listed) {
                if (entry.id().equals(ID)) {
                    then.run();
                    return;
                }
            }
            workspace.createProject("Gauntlet", false, false)
                    .then(made -> workspace.files()
                            .create(Resource.of(CgPath.of(ID, README)),
                                    "# Gauntlet\n".getBytes(StandardCharsets.UTF_8))
                            .then(etag -> then.run())
                            .onError(GauntletProject::refused))
                    .onError(GauntletProject::refused);
        });
    }

    /** The editor forward, over this project: the desktop now, the editor once the project is there. Client thread. */
    public static void openEditor() {
        CgProtocolConnection<Object> connection = CgNetwork.client();
        if (connection == null) {
            CgUiScreen.openApplication();
            return;
        }
        CgUiScreen.open();
        ensure(WorkspaceClient.of(connection),
                () -> CgUiScreen.openApplication(List.of(Resource.of(CgPath.ofProject(ID)))));
    }

    private static void refused(Object why) {
        CrystalGuiCore.LOGGER.error("[gauntlet] could not make the {} project: {}", ID, why);
    }
}
