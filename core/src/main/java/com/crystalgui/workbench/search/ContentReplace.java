package com.crystalgui.workbench.search;

import com.crystalgraphics.job.reply.CgReply;
import com.crystalgui.core.search.SearchQuery;
import com.crystalgui.document.Document;
import com.crystalgui.document.DocumentReference;
import com.crystalgui.document.TextDocumentModel;
import com.crystalgui.text.Change;
import com.crystalgui.text.ChangeSet;
import com.crystalgui.text.TextBuffer;
import com.crystalgui.text.TextRange;
import com.crystalgui.text.search.TextSearch;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Replaces matches a {@link ContentSearch} found, through each file's document: one undo step a file. A file with no
 * unsaved changes is saved; one that had some is left unsaved.
 *
 * <pre>{@code
 * ContentReplace replace = new ContentReplace(target);
 * replace.replace(SearchQuery.of("colour"), wanted, "color", false,
 *         done -> status.setText(done.matches() + " replaced in " + done.files() + " files"));
 * }</pre>
 *
 * <ul>
 *   <li>Every call is on the frame thread.</li>
 *   <li>A match no longer where it was found is left alone and counted as {@code moved}.</li>
 *   <li>The documents of the last replace stay held, so a file opened afterwards can still undo it.</li>
 * </ul>
 */
public final class ContentReplace {

    /** The project's documents. */
    public interface Target {
        /** The document of {@code path}, held until the reference is released. */
        CgReply<DocumentReference> open(String path);

        CgReply<Void> save(Document document);
    }

    /** {@code moved} matches were not where they had been found; {@code failed} files were not written. */
    public record Report(int files, int matches, int moved, int failed) {
    }

    private final Target target;
    private final List<DocumentReference> held = new ArrayList<>();

    public ContentReplace(Target target) {
        this.target = target;
    }

    /**
     * @param wanted the matches to replace, by path; a file's others are left
     * @param done   called once, when every file has been dealt with
     */
    public void replace(SearchQuery query, Map<String, List<ContentSearch.Match>> wanted, String replacement,
                        boolean preserveCase, Consumer<Report> done) {
        List<DocumentReference> before = new ArrayList<>(held);
        held.clear();
        Batch batch = new Batch(query, replacement, preserveCase, wanted.size(), before, done);
        if (wanted.isEmpty()) batch.finish();
        for (Map.Entry<String, List<ContentSearch.Match>> file : new LinkedHashMap<>(wanted).entrySet()) {
            target.open(file.getKey())
                    .onError(failure -> batch.failed())
                    .then(reference -> batch.apply(reference, file.getValue()));
        }
    }

    /** Lets go of the documents the last replace held. */
    public void release() {
        held.forEach(DocumentReference::dispose);
        held.clear();
    }

    private final class Batch {

        private final SearchQuery query;
        private final String replacement;
        private final boolean preserveCase;
        private final List<DocumentReference> before;
        private final Consumer<Report> done;
        private int left, files, matches, moved, failed;

        private Batch(SearchQuery query, String replacement, boolean preserveCase, int left,
                      List<DocumentReference> before, Consumer<Report> done) {
            this.query = query;
            this.replacement = replacement;
            this.preserveCase = preserveCase;
            this.left = left;
            this.before = before;
            this.done = done;
        }

        private void apply(DocumentReference reference, List<ContentSearch.Match> wanted) {
            Document document = reference.document();
            if (!(document.model() instanceof TextDocumentModel model)) {
                reference.dispose();
                failed();
                return;
            }
            held.add(reference);
            boolean clean = !document.isDirty();
            TextBuffer buffer = model.buffer();
            Set<TextRange> where = new HashSet<>();
            for (ContentSearch.Match match : wanted) {
                where.add(TextRange.of(match.offset(), match.offset() + match.length()));
            }
            String text = buffer.document().toString();
            List<Change> changes = new ArrayList<>(where.size());
            int end = 0;
            for (TextRange range : TextSearch.findAll(buffer.document(), query)) {
                if (!where.remove(range) || range.start() < end) continue;
                String with = TextSearch.expand(text, range, query, replacement);
                if (preserveCase) with = TextSearch.preserveCase(text.substring(range.start(), range.end()), with);
                changes.add(new Change(range.start(), range.end(), with));
                end = range.end();
            }
            moved += where.size();
            if (changes.isEmpty()) {
                step();
                return;
            }
            buffer.breakUndoCoalescing();
            buffer.edit(ChangeSet.of(buffer.length(), changes));
            buffer.breakUndoCoalescing();
            files++;
            matches += changes.size();
            if (!clean) {
                step();
                return;
            }
            target.save(document)
                    .onError(failure -> failed())
                    .then(saved -> step());
        }

        private void failed() {
            failed++;
            step();
        }

        private void step() {
            if (--left == 0) finish();
        }

        private void finish() {
            // After the new ones are held, so a file in both is not closed and read again
            before.forEach(DocumentReference::dispose);
            done.accept(new Report(files, matches, moved, failed));
        }
    }
}
