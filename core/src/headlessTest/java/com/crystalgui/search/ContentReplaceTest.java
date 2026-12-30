package com.crystalgui.search;

import com.crystalgraphics.job.reply.CgReply;
import com.crystalgui.core.search.SearchQuery;
import com.crystalgui.document.Document;
import com.crystalgui.document.DocumentKind;
import com.crystalgui.document.DocumentKinds;
import com.crystalgui.document.DocumentReference;
import com.crystalgui.document.Documents;
import com.crystalgui.document.TextDocumentModel;
import com.crystalgui.core.async.Owner;
import com.crystalgui.fs.CgPath;
import com.crystalgui.fs.Resource;
import com.crystalgui.text.Rope;
import com.crystalgui.text.search.TextSearch;
import com.crystalgui.workbench.search.ContentReplace;
import com.crystalgui.workbench.search.ContentSearch;
import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;

public class ContentReplaceTest {

    private final Documents documents = new Documents();
    private final List<String> saved = new ArrayList<>();
    private ContentReplace.Report report;

    private final ContentReplace replace = new ContentReplace(new ContentReplace.Target() {
        @Override
        public CgReply<DocumentReference> open(String path) {
            return CgReply.of(document(path, "one two one\n"));
        }

        @Override
        public CgReply<Void> save(Document document) {
            saved.add(document.resource().name());
            return CgReply.of(null);
        }
    });

    private DocumentReference document(String path, String text) {
        Resource resource = Resource.of(CgPath.of("p", path));
        DocumentKinds kinds = new DocumentKinds();
        kinds.contribute(Owner.PROCESS, DocumentKind.of("test:file", "File").fallback()
                .model(TextDocumentModel::of));
        DocumentKind kind = kinds.forResource(resource);
        return documents.open(resource, at -> new Document(at, kind,
                kind.createModel(at, text.getBytes(StandardCharsets.UTF_8))));
    }

    private static TextDocumentModel model(DocumentReference reference) {
        return (TextDocumentModel) reference.document().model();
    }

    private static List<ContentSearch.Match> at(int... offsets) {
        List<ContentSearch.Match> out = new ArrayList<>();
        for (int offset : offsets) out.add(new ContentSearch.Match(offset, 3, 0, "", 0));
        return out;
    }

    @Test
    public void replacesOnlyWhatWasAskedAndUndoesAsOne() {
        DocumentReference open = document("a.txt", "one two one\n");

        replace.replace(SearchQuery.of("one"), Map.of("a.txt", at(0, 8), "b.txt", at(8)), "1", false, done -> report = done);

        assertEquals("1 two 1\n", model(open).buffer().document().toString());
        assertEquals(new ContentReplace.Report(2, 3, 0, 0), report);
        assertEquals("[a.txt, b.txt]", saved.stream().sorted().toList().toString());
        model(open).buffer().undo();
        assertEquals("one two one\n", model(open).buffer().document().toString());
    }

    @Test
    public void aFileWithUnsavedWorkIsLeftUnsavedAndAMovedMatchAlone() {
        DocumentReference open = document("a.txt", "one two one\n");
        model(open).buffer().insert(0, "xx ");

        replace.replace(SearchQuery.of("one"), Map.of("a.txt", at(0, 11)), "1", false, done -> report = done);

        assertEquals("xx one two 1\n", model(open).buffer().document().toString());
        assertEquals(new ContentReplace.Report(1, 1, 1, 0), report);
        assertEquals("[]", saved.toString());
    }

    @Test
    public void aRegexReplacementNamesItsGroups() {
        SearchQuery query = SearchQuery.of("(\\w+)=(\\w+)", new SearchQuery.Options(false, false, true));
        String text = "a=b";
        assertEquals("b=a", TextSearch.expand(text, TextSearch.findAll(Rope.of(text), query).get(0), query, "$2=$1"));
        assertEquals("$9", TextSearch.expand(text, TextSearch.findAll(Rope.of(text), query).get(0), query, "$9"));
    }
}
