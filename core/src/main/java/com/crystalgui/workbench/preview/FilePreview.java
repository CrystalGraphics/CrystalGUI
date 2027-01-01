package com.crystalgui.workbench.preview;

import com.crystalgui.document.Document;
import com.crystalgui.document.DocumentEditor;
import com.crystalgui.document.DocumentKind;
import com.crystalgui.fs.Resource;
import com.crystalgui.workbench.WorkbenchContext;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * What some files look like, shown beside their text as it is written.
 *
 * <pre>{@code
 * workbench.previews().contribute(workbench.owner(), FilePreview.of("mymod:recipe", "Recipe")
 *         .files(DocumentKind.FilePatterns.extension("recipe"))
 *         .view(document -> new RecipeCard(document)));
 *
 * final class RecipeCard implements DocumentEditor {
 *     RecipeCard(Document document) {
 *         TextDocumentModel text = (TextDocumentModel) document.model();
 *         card.whileConnected(() -> text.onChanged().connect(() -> show(text.buffer())));     // each edit, saved or not
 *     }
 *     public UIElement view() { return card; }
 * }
 * }</pre>
 *
 * <ul>
 *   <li>A text file opens as its text, its preview, or both; three buttons on the tab strip change which.</li>
 *   <li>A file that is not text, such as a PNG, opens as the preview alone.</li>
 *   <li>Each pane has a preview of its own, over the one document they share.</li>
 *   <li>Keep the last good picture while the text doesn't parse: it rarely does between two keystrokes.</li>
 *   <li>What {@link DocumentEditor#writeViewState} writes comes back when the file is opened again.</li>
 * </ul>
 */
public final class FilePreview {

    private final String id;
    private final String name;
    private final List<DocumentKind.Matcher> matchers = new ArrayList<>();
    private BiFunction<WorkbenchContext, Document, DocumentEditor> view;
    private Predicate<Resource> where = resource -> true;
    private boolean streams;

    private FilePreview(String id, String name) {
        this.id = Objects.requireNonNull(id, "id");
        this.name = Objects.requireNonNull(name, "name");
    }

    public static FilePreview of(String id, String name) {
        return new FilePreview(id, name);
    }

    /** Which files have it, by name. */
    public FilePreview files(DocumentKind.Matcher... rules) {
        Collections.addAll(matchers, rules);
        return this;
    }

    /** Of the files {@link #files} names, only those {@code rule} takes: by folder, say. */
    public FilePreview where(Predicate<Resource> rule) {
        where = Objects.requireNonNull(rule, "rule");
        return this;
    }

    /** Makes the preview of an open file, once for each pane that shows it. */
    public FilePreview view(Function<Document, DocumentEditor> factory) {
        Objects.requireNonNull(factory, "factory");
        return view((workbench, document) -> factory.apply(document));
    }

    /** As {@link #view(Function)}, for one that opens or reads other files of the project. */
    public FilePreview view(BiFunction<WorkbenchContext, Document, DocumentEditor> factory) {
        this.view = Objects.requireNonNull(factory, "factory");
        return this;
    }

    /**
     * Its view reads the file for itself: one on this computer is not read into memory, and the document holds a
     * {@link com.crystalgui.document.FileDocumentModel}. A project's file still arrives as bytes.
     */
    public FilePreview streams() {
        streams = true;
        return this;
    }

    public boolean isStreaming() {
        return streams;
    }

    public String id() {
        return id;
    }

    public String name() {
        return name;
    }

    public boolean matches(Resource resource) {
        String file = resource.name();
        for (DocumentKind.Matcher each : matchers) if (each.matches(file)) return where.test(resource);
        return false;
    }

    DocumentEditor create(WorkbenchContext workbench, Document document) {
        return view.apply(workbench, document);
    }

    boolean complete() {
        return view != null && !matchers.isEmpty();
    }
}
