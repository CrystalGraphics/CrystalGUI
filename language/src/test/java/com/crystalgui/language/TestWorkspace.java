package com.crystalgui.language;

import com.crystalgui.text.lang.ProjectSources;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * An unsaved workspace: qualified name to text, edited in place, writing no file.
 *
 * <h3>Nothing here is ever saved, and that is the point rather than a convenience</h3>
 *
 * <p>Project files are read through {@link ProjectSources}, which answers from an open editor's buffer
 * before it answers from disk — so what a test runs is what an author would be able to see. A fixture
 * backed by real files would pass against an implementation that had quietly gone back to reading disk.</p>
 *
 * <h3>The extension is not decoration</h3>
 *
 * <p>It says which of the two names a file has: a class, or a script module, which {@link #modules()} answers for.
 * The Java engine also reads it off {@link #pathOf}, so a fixture without paths cannot test that guard.</p>
 *
 * <p>Shared because all three copies of it had become identical, down to the root-mapping rule above.
 * Three transcriptions of one convention is three chances for it to drift from {@code SourceRoots}.</p>
 */
public final class TestWorkspace implements ProjectSources {

    private final Map<String, String> files = new LinkedHashMap<>();
    private final Map<String, String> extensions = new LinkedHashMap<>();
    private final String defaultExtension;

    /** @param defaultExtension what a two-argument {@link #edit} means — the language under test */
    public TestWorkspace(String defaultExtension) {
        this.defaultExtension = defaultExtension;
    }

    public TestWorkspace edit(String qualifiedName, String source) {
        return edit(qualifiedName, source, defaultExtension);
    }

    public TestWorkspace edit(String qualifiedName, String source, String extension) {
        files.put(qualifiedName, source);
        extensions.put(qualifiedName, extension);
        return this;
    }

    @Override
    public String sourceOf(String qualifiedName) {
        return files.get(qualifiedName);
    }

    /** Where the file would live — the only thing that says which LANGUAGE wrote it. */
    @Override
    public String pathOf(String qualifiedName) {
        String extension = extensions.get(qualifiedName);
        if (extension == null) return null;
        String root = ".js".equals(extension) ? "src/main/js" : "src/main/java";
        return "proj:" + root + "/" + qualifiedName.replace('.', '/') + extension;
    }

    /**
     * The inverse of {@link #pathOf} — what a file at this path must declare.
     *
     * <p>Computed by asking {@code pathOf} rather than by parsing the path back, so the two cannot
     * disagree about the layout convention. A workspace holds tens of files in a test; a real index
     * answers this from its crawl.</p>
     */
    @Override
    public String nameOf(String workspacePath) {
        if (workspacePath == null) return null;
        for (String name : files.keySet()) {
            if (workspacePath.equals(pathOf(name))) return name;
        }
        return null;
    }

    /** The {@code .js} files alone, as the real index keeps them. */
    @Override
    public ProjectSources modules() {
        return new ProjectSources() {
            @Override
            public String sourceOf(String qualifiedName) {
                return isModule(qualifiedName) ? TestWorkspace.this.sourceOf(qualifiedName) : null;
            }

            @Override
            public String pathOf(String qualifiedName) {
                return isModule(qualifiedName) ? TestWorkspace.this.pathOf(qualifiedName) : null;
            }

            @Override
            public boolean declaresPackage(String packageName) {
                return TestWorkspace.this.declaresPackage(packageName);
            }
        };
    }

    private boolean isModule(String qualifiedName) {
        return ".js".equals(extensions.get(qualifiedName));
    }

    @Override
    public boolean declaresPackage(String packageName) {
        if (packageName == null || packageName.isEmpty()) return false;
        String prefix = packageName + ".";
        for (String name : files.keySet()) {
            if (name.startsWith(prefix)) return true;
        }
        return false;
    }

    @Override
    public List<String> declaredTypes() {
        return List.copyOf(files.keySet());
    }
}
