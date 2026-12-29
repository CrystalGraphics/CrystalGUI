package com.crystalgui.workbench.projects;

import com.crystalgraphics.storage.config.CgConfigStorage;

import java.util.ArrayList;
import java.util.List;

/**
 * Which projects one client opened in one workspace: the most recent first, and the ones to open again next time.
 *
 * <pre>{@code
 * RecentProjects recent = new RecentProjects(runtime.workspaceStore(identity));
 * recent.opened("quest-board");
 * recent.ids();          // every one opened, most recent first
 * recent.toReopen();     // those with a window when the client last had one
 * recent.closed("quest-board");
 * }</pre>
 */
public final class RecentProjects {

    private static final String RECORD = "recent-projects.txt";
    private static final String OPEN = "open-projects.txt";
    private static final String OFF = "reopen-off.txt";
    private static final int KEPT = 50;

    private final CgConfigStorage store;

    public RecentProjects(CgConfigStorage store) {
        this.store = store;
    }

    public List<String> ids() {
        return read(RECORD);
    }

    /** Records that {@code id} has a window now. */
    public void opened(String id) {
        List<String> ids = read(RECORD);
        ids.remove(id);
        ids.add(0, id);
        write(RECORD, ids.subList(0, Math.min(KEPT, ids.size())));
        List<String> open = read(OPEN);
        if (!open.contains(id)) {
            open.add(id);
            write(OPEN, open);
        }
    }

    /** {@code id}'s window was closed for good: it isn't opened again. */
    public void closed(String id) {
        List<String> open = read(OPEN);
        if (open.remove(id)) write(OPEN, open);
    }

    /** In the order they were opened. Empty when reopening is turned off. */
    public List<String> toReopen() {
        return "true".equals(store.read(OFF)) ? new ArrayList<>() : read(OPEN);
    }

    /** Whether {@link #toReopen} answers anything: the <em>Reopen projects on startup</em> setting, as last seen. */
    public void reopening(boolean on) {
        store.write(OFF, String.valueOf(!on));
    }

    private List<String> read(String record) {
        List<String> ids = new ArrayList<>();
        String text = store.read(record);
        if (text == null) return ids;
        for (String line : text.split("\n")) {
            if (!line.trim().isEmpty()) ids.add(line.trim());
        }
        return ids;
    }

    private void write(String record, List<String> ids) {
        store.write(record, String.join("\n", ids));
    }
}
