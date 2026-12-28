package com.crystalgui.fs.client;

import com.crystalgui.core.signal.Signal;
import com.crystalgui.fs.project.ProjectInfo;
import com.crystalgui.fs.protocol.FsMessages;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Every project of every source, kept current.
 *
 * <pre>{@code
 * ProjectCatalog catalog = new ProjectCatalog();
 * catalog.onDidChange.connect(() -> redraw(catalog.projects()));
 * catalog.add(workspace);                       // lists it, and follows later changes
 * Project notes = catalog.find("server", "notes");
 * }</pre>
 *
 * <p>The list is empty until the source answers. Use it on the thread its sources answer on.</p>
 */
public final class ProjectCatalog {

    /** A source was listed, or a project appeared, went or was renamed. */
    public final Signal.Action onDidChange = new Signal.Action();

    private final Map<ProjectSource, Map<String, Project>> sources = new LinkedHashMap<>();

    public void add(ProjectSource source) {
        if (sources.containsKey(source)) return;
        sources.put(source, new LinkedHashMap<>());
        source.onDidChangeProjects().connect(() -> refresh(source));
        refresh(source);
    }

    /** By source, in the order each lists them. */
    public List<Project> projects() {
        List<Project> all = new ArrayList<>();
        sources.values().forEach(each -> all.addAll(each.values()));
        return all;
    }

    @Nullable
    public Project find(String source, String id) {
        for (Map.Entry<ProjectSource, Map<String, Project>> each : sources.entrySet()) {
            if (each.getKey().sourceId().equals(source)) return each.getValue().get(id);
        }
        return null;
    }

    private void refresh(ProjectSource source) {
        source.projects().then(entries -> {
            Map<String, Project> before = sources.get(source);
            Map<String, Project> now = new LinkedHashMap<>();
            for (FsMessages.ProjectEntry entry : entries) {
                ProjectInfo info = new ProjectInfo(entry.id(), entry.displayName(), entry.sourceRoots(),
                        entry.excludes(), entry.color());
                Project project = before.get(entry.id());
                if (project == null) project = new Project(source, info);
                else project.heard(info);
                now.put(entry.id(), project);
            }
            sources.put(source, now);
            onDidChange.emit();
        });
    }
}
