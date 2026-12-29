package com.crystalgui.text.lang;

import com.crystalgui.fs.CgPath;
import com.crystalgui.fs.Resource;
import javax.annotation.Nullable;

import com.crystalgui.core.async.Contributions;
import com.crystalgui.core.async.Owner;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Where {@link ProjectSources} providers register, each for one project, and where an engine asks.
 *
 * <pre>{@code
 * ProjectSourcesRegistry.contribute("notes", index);                   // whoever holds the project's files
 * ProjectSources sources = ProjectSourcesRegistry.of(resource);        // whoever analyses one of them
 * sources.sourceOf("quests.Board");                                    // answered by "notes" alone
 * }</pre>
 *
 * <p>A name resolves only within its project. A file in no project sees {@link ProjectSources#NONE}.</p>
 *
 * <p>Two providers may answer for one project, as two windows on it do; the first answer wins.</p>
 */
public final class ProjectSourcesRegistry {

    private record Provided(String project, ProjectSources sources) {
    }

    private static final Contributions<Provided> PROVIDERS =
            Contributions.of("project-sources", provided -> provided, Contributions.Conflict.REJECT);

    private ProjectSourcesRegistry() {
    }

    /** Adds a provider of one project's sources. Idempotent. */
    public static void contribute(String project, ProjectSources provider) {
        if (project == null || provider == null) return;
        PROVIDERS.add(Owner.PROCESS, new Provided(project, provider));
    }

    public static void remove(ProjectSources provider) {
        for (Provided provided : PROVIDERS.all()) {
            if (provided.sources() == provider) PROVIDERS.remove(provided);
        }
    }

    public static boolean hasProvider() {
        return !PROVIDERS.all().isEmpty();
    }

    /** How many providers are registered, which is what a leak assertion asks. */
    public static int size() {
        return PROVIDERS.all().size();
    }

    /** The sources of the project {@code resource} is a file of. */
    public static ProjectSources of(@Nullable Resource resource) {
        CgPath path = resource == null || !resource.isProject() ? null : resource.asPath();
        return path == null ? ProjectSources.NONE : of(path.project());
    }

    /**
     * A live view of one project's providers, safe to hold across edits and to hand across the engine
     * bridge: a provider registered later is seen.
     */
    public static ProjectSources of(@Nullable String project) {
        return project == null || project.isEmpty() ? ProjectSources.NONE : new View(project, false);
    }

    /** Every type every project declares, for a search that lists rather than resolves. */
    public static List<String> allDeclaredTypes() {
        Set<String> merged = new LinkedHashSet<>();
        for (Provided provided : PROVIDERS.all()) merged.addAll(of(provided.project()).declaredTypes());
        return new ArrayList<>(merged);
    }

    private static List<ProjectSources> providers(String project, boolean modules) {
        List<ProjectSources> found = new ArrayList<>(1);
        for (Provided provided : PROVIDERS.all()) {
            if (!provided.project().equals(project)) continue;
            found.add(modules ? provided.sources().modules() : provided.sources());
        }
        return found;
    }

    private record View(String project, boolean onlyModules) implements ProjectSources {
        @Override
        public ProjectSources modules() {
            return onlyModules ? this : new View(project, true);
        }

        @Override
        @Nullable
        public String sourceOf(String qualifiedName) {
            if (qualifiedName == null || qualifiedName.isEmpty()) return null;
            for (ProjectSources provider : providers(project, onlyModules)) {
                try {
                    String source = provider.sourceOf(qualifiedName);
                    if (source != null) return source;
                } catch (RuntimeException failed) {
                    // A broken provider costs its own answers and nothing else. This runs inside a
                    // compile; an exception here would surface as the file failing to resolve, which
                    // reads as the user's code being wrong.
                }
            }
            return null;
        }

        @Override
        @Nullable
        public String pathOf(String qualifiedName) {
            if (qualifiedName == null || qualifiedName.isEmpty()) return null;
            // FIRST ANSWER WINS, exactly as sourceOf does -- the two must agree about which project owns
            // a name, or a hover would quote one file and Ctrl+B would open another.
            for (ProjectSources provider : providers(project, onlyModules)) {
                try {
                    String path = provider.pathOf(qualifiedName);
                    if (path != null) return path;
                } catch (RuntimeException failed) {
                    // as below
                }
            }
            return null;
        }

        @Override
        @Nullable
        public String awaitSourceOf(String qualifiedName) {
            if (qualifiedName == null || qualifiedName.isEmpty()) return null;
            for (ProjectSources provider : providers(project, onlyModules)) {
                try {
                    String source = provider.awaitSourceOf(qualifiedName);
                    if (source != null) return source;
                } catch (RuntimeException failed) {
                    // as below
                }
            }
            return null;
        }

        @Override
        @Nullable
        public String nameOf(String workspacePath) {
            if (workspacePath == null || workspacePath.isEmpty()) return null;
            for (ProjectSources provider : providers(project, onlyModules)) {
                try {
                    String name = provider.nameOf(workspacePath);
                    if (name != null) return name;
                } catch (RuntimeException failed) {
                    // as below
                }
            }
            return null;
        }

        @Override
        public boolean declaresPackage(String packageName) {
            if (packageName == null) return false;
            for (ProjectSources provider : providers(project, onlyModules)) {
                try {
                    if (provider.declaresPackage(packageName)) return true;
                } catch (RuntimeException failed) {
                    // as above
                }
            }
            return false;
        }

        @Override
        public List<String> declaredTypes() {
            // MERGED and deduplicated, unlike sourceOf: "what exists" wants everything, and two projects
            // declaring different types is not the ambiguity one NAME resolving twice is.
            Set<String> merged = new LinkedHashSet<>();
            for (ProjectSources provider : providers(project, onlyModules)) {
                try {
                    merged.addAll(provider.declaredTypes());
                } catch (RuntimeException failed) {
                    // as below
                }
            }
            return merged.isEmpty() ? List.of() : new ArrayList<>(merged);
        }
    }

    /** Drops every provider. Tests only — this is a static and it outlives a test class. */
    public static void resetForTesting() {
        PROVIDERS.clearForTesting();
    }
}
