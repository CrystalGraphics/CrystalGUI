package com.crystalgui.workbench.projects;

import com.crystalgraphics.storage.config.CgConfigStorage;

import java.util.ArrayList;
import java.util.List;

/**
 * Which projects this player opened, most recent first. Kept in one workspace's store, so two worlds keep two lists.
 *
 * <pre>{@code
 * RecentProjects recent = new RecentProjects(runtime.workspaceStore(workspace.server().workspaceId()));
 * recent.opened("quest-board");
 * recent.ids();                    // ["quest-board", ...]
 * }</pre>
 */
public final class RecentProjects {

    private static final String RECORD = "recent-projects.txt";
    private static final int KEPT = 50;

    private final CgConfigStorage store;

    public RecentProjects(CgConfigStorage store) {
        this.store = store;
    }

    public List<String> ids() {
        List<String> ids = new ArrayList<>();
        String record = store.read(RECORD);
        if (record == null) return ids;
        for (String line : record.split("\n")) {
            if (!line.trim().isEmpty()) ids.add(line.trim());
        }
        return ids;
    }

    /** Puts {@code id} at the front. */
    public void opened(String id) {
        List<String> ids = ids();
        ids.remove(id);
        ids.add(0, id);
        store.write(RECORD, String.join("\n", ids.subList(0, Math.min(KEPT, ids.size()))));
    }
}
