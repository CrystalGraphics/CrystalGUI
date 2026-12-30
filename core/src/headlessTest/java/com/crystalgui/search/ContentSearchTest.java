package com.crystalgui.search;

import com.crystalgraphics.job.reply.CgReply;
import com.crystalgui.core.async.JobScheduler;
import com.crystalgui.core.search.SearchQuery;
import com.crystalgui.fs.protocol.FsMessages.TreeEntry;
import com.crystalgui.text.Rope;
import com.crystalgui.workbench.search.ContentSearch;
import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class ContentSearchTest {

    private final Map<String, String> disk = new LinkedHashMap<>();
    private final Map<String, String> buffers = new LinkedHashMap<>();
    private final Map<String, ContentSearch.FileMatches> found = new TreeMap<>();
    private final JobScheduler jobs = new JobScheduler(Runnable::run, System::nanoTime);
    private ContentSearch.Summary summary;

    private final ContentSearch.Source source = new ContentSearch.Source() {
        @Override
        public CgReply<List<TreeEntry>> files() {
            List<TreeEntry> out = new ArrayList<>();
            disk.forEach((path, text) -> out.add(new TreeEntry(path, false, text.length(), 0, "", "")));
            return CgReply.of(out);
        }

        @Override
        public Rope open(String path) {
            String text = buffers.get(path);
            return text == null ? null : Rope.of(text);
        }

        @Override
        public CgReply<byte[]> read(String path) {
            return CgReply.of(disk.get(path).getBytes(StandardCharsets.UTF_8));
        }
    };

    private ContentSearch.Run search(String query, SearchQuery.Options options, String mask) {
        found.clear();
        summary = null;
        ContentSearch.Run run = new ContentSearch(source, jobs).start(SearchQuery.of(query, options), mask,
                file -> found.put(file.path(), file), done -> summary = done);
        while (jobs.drain()) {
            // until nothing is in flight
        }
        return run;
    }

    @Test
    public void findsInFilesAndUnsavedBuffers() {
        disk.put("a.txt", "one\n    two Needle\n");
        disk.put("src/b.java", "nothing");
        buffers.put("src/b.java", "needle");
        disk.put("c.bin", "needle\0\0");

        search("needle", SearchQuery.Options.DEFAULT, "");

        assertEquals("[a.txt, src/b.java]", found.keySet().toString());
        ContentSearch.Match match = found.get("a.txt").matches().get(0);
        assertEquals(1, match.line());
        assertEquals("two Needle", match.preview());
        assertEquals(4, match.at());
        assertEquals(new ContentSearch.Summary(2, 2, 1, false), summary);
    }

    @Test
    public void theMaskNarrowsByNameAndByPath() {
        disk.put("a.java", "x");
        disk.put("build/b.java", "x");
        disk.put("c.txt", "x");

        search("x", SearchQuery.Options.DEFAULT, "*.java, !build/*");

        assertEquals("[a.java]", found.keySet().toString());
    }

    @Test
    public void stopsAtTheLimit() {
        disk.put("many.txt", "x".repeat(ContentSearch.MAX_MATCHES + 5));

        search("x", SearchQuery.Options.DEFAULT, "");

        assertEquals(ContentSearch.MAX_MATCHES, summary.matches());
        assertTrue(summary.limited());
    }

    @Test
    public void aCancelledRunSaysNothingMore() {
        disk.put("a.txt", "x");
        ContentSearch.Run run = new ContentSearch(source, jobs).start(SearchQuery.of("x"), "",
                file -> found.put(file.path(), file), done -> summary = done);
        run.cancel();
        while (jobs.drain()) {
            // the job's answer is dropped
        }
        assertTrue(found.isEmpty());
        assertNull(summary);
    }

    @Test
    public void aCaseInsensitiveRegexKeepsItsClasses() {
        disk.put("a.txt", "AB CD");

        search("\\S+", new SearchQuery.Options(false, false, true), "");

        assertEquals(2, summary.matches());
    }
}
