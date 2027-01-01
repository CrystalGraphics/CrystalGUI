package com.crystalgui.workbench.projects;

import com.crystalgraphics.storage.config.CgConfigStorage;
import com.crystalgui.core.CrystalGuiCore;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * Which projects one client opened in one workspace: the most recent first, and the ones to open again next time.
 *
 * <pre>{@code
 * RecentProjects recent = new RecentProjects(runtime.workspaceStore(identity));
 * recent.opened("quest-board");
 * recent.ids();          // every one opened, most recent first
 * recent.showing(List.of("quest-board"));  // the windows there are now: anything else is dropped
 * recent.focused("quest-board");           // in front, so reopened last
 * recent.toReopen();     // those with a window when the client last had one, the focused one last
 * recent.closed("quest-board");
 * }</pre>
 *
 * <p>A run that opens projects for its own ends (a probe, a test drive) leaves the player's record alone with
 * {@code -Dcrystalgui.projects.remember=false}.</p>
 */
public final class RecentProjects {

    private static final String RECORD = "recent-projects.txt";
    private static final String OPEN = "open-projects.txt";
    private static final String OFF = "reopen-off.txt";
    private static final String VIEW = "projects-view.txt";
    private static final int KEPT = 50;

    // Each window has a thread of its own, and several closed at once would write over each other
    private static final Object WRITING = new Object();

    private final CgConfigStorage store;

    public RecentProjects(CgConfigStorage store) {
        this.store = store;
    }

    public List<String> ids() {
        return read(RECORD);
    }

    /** Records that {@code id} has a window now. */
    public void opened(String id) {
        synchronized (WRITING) {
            recent(id);
            List<String> open = read(OPEN);
            if (!open.contains(id)) {
                open.add(id);
                reopening("opened " + id, open);
            }
        }
    }

    /**
     * {@code id}'s window came to the front: {@link #toReopen} answers it last, so it ends up in front again. Only for
     * one {@link #opened} and not since closed: this can arrive late, from a window on its way out.
     */
    public void focused(String id) {
        synchronized (WRITING) {
            recent(id);
            List<String> open = read(OPEN);
            if (!open.isEmpty() && open.get(open.size() - 1).equals(id) || !open.remove(id)) return;
            open.add(id);
            reopening("focused " + id, open);
        }
    }

    /**
     * {@code ids} are the projects with a window now: one left in the record by an earlier run is dropped, so the
     * last window closed is what comes back and not every one before it.
     */
    public void showing(Collection<String> ids) {
        synchronized (WRITING) {
            List<String> open = read(OPEN);
            if (open.retainAll(ids)) reopening("windows are " + ids, open);
        }
    }

    private void recent(String id) {
        List<String> ids = read(RECORD);
        ids.remove(id);
        ids.add(0, id);
        write(RECORD, ids.subList(0, Math.min(KEPT, ids.size())));
    }

    /** {@code id}'s window was closed for good: it isn't opened again. */
    public void closed(String id) {
        synchronized (WRITING) {
            List<String> open = read(OPEN);
            if (open.remove(id)) reopening("closed " + id, open);
        }
    }

    /** In the order to open them, the last focused one last. Empty when reopening is turned off. */
    public List<String> toReopen() {
        return "true".equals(store.read(OFF)) ? new ArrayList<>() : read(OPEN);
    }

    /** Whether {@link #toReopen} answers anything: the <em>Reopen projects on startup</em> setting, as last seen. */
    public void reopening(boolean on) {
        store.write(OFF, String.valueOf(!on));
    }

    /** How the projects window last showed them, or empty before one was chosen. */
    public String view() {
        List<String> saved = read(VIEW);
        return saved.isEmpty() ? "" : saved.get(0);
    }

    public void view(String view) {
        write(VIEW, List.of(view));
    }

    // The one line that says why a project came back, or didn't
    private void reopening(String why, List<String> open) {
        CrystalGuiCore.LOGGER.info("[projects] {}: to reopen {}", why, open);
        write(OPEN, open);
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
        if ("false".equals(System.getProperty("crystalgui.projects.remember"))) return;
        store.write(record, String.join("\n", ids));
    }
}
