package com.crystalgui.workbench.search;

import com.crystalgraphics.job.CgJobKey;
import com.crystalgraphics.job.CgJobLane;
import com.crystalgraphics.job.reply.CgReply;
import com.crystalgui.core.async.JobScheduler;
import com.crystalgui.core.search.SearchQuery;
import com.crystalgui.document.DocumentKind;
import com.crystalgui.fs.protocol.FsMessages.TreeEntry;
import com.crystalgui.text.Rope;
import com.crystalgui.text.TextEncoding;
import com.crystalgui.text.TextRange;
import com.crystalgui.text.search.TextSearch;

import javax.annotation.Nullable;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.function.Consumer;

/**
 * Searches the text of every file of a project, an open one from its unsaved buffer.
 *
 * <pre>{@code
 * ContentSearch search = new ContentSearch(source);
 * ContentSearch.Run run = search.start(SearchQuery.of("TODO"), "*.java, !build/*",
 *         file -> tree.add(file.path(), file.matches()),
 *         summary -> status.setText(summary.matches() + " in " + summary.files() + " files"));
 * run.cancel();   // the next keystroke
 * }</pre>
 *
 * <ul>
 *   <li>Start and cancel on the frame thread; both callbacks arrive there, files in no particular order.</li>
 *   <li>A file over {@link #MAX_BYTES}, one that is not text and one that cannot be read are counted as skipped.</li>
 *   <li>The query is trimmed, as everywhere a {@link SearchQuery} is used.</li>
 * </ul>
 */
public final class ContentSearch {

    /** Where the files are. Every method is called on the frame thread. */
    public interface Source {
        /** Every file and folder of the project, once they are known. */
        CgReply<List<TreeEntry>> files();

        /** The text of an open document, or null when {@code path} is not open as text. */
        @Nullable
        Rope open(String path);

        CgReply<byte[]> read(String path);
    }

    /**
     * One match. {@code offset} and {@code length} are in the file's text; {@code preview} is its line, cut to
     * what a row can show, with the match at {@code at}.
     */
    public record Match(int offset, int length, int line, String preview, int at) {
    }

    public record FileMatches(String path, List<Match> matches) {
    }

    /** {@code limited} when the search stopped at {@link #MAX_MATCHES}. */
    public record Summary(int files, int matches, int skipped, boolean limited) {
    }

    public static final int MAX_MATCHES = 10_000;
    public static final long MAX_BYTES = 2L << 20;
    private static final int IN_FLIGHT = 4;
    private static final int PREVIEW = 200, BEFORE = 16;

    private final Source source;
    private final JobScheduler jobs;

    public ContentSearch(Source source) {
        this(source, JobScheduler.shared());
    }

    public ContentSearch(Source source, JobScheduler jobs) {
        this.source = source;
        this.jobs = jobs;
    }

    /**
     * @param mask comma-separated globs, {@code !} excluding; one with a {@code /} is matched against the path, another
     *             against the file's name. Blank for every file.
     */
    public Run start(SearchQuery query, String mask, Consumer<FileMatches> found, Consumer<Summary> done) {
        Run run = new Run(query, found, done);
        if (query.text().isEmpty() || query.isInvalidPattern()) {
            run.pump();
            return run;
        }
        Mask wanted = Mask.of(mask);
        source.files().then(files -> {
            for (TreeEntry each : files) {
                if (!each.directory() && wanted.accepts(each.path())) run.pending.add(each);
            }
            run.pump();
        }).onError(failure -> run.pump());
        return run;
    }

    /** The matches in {@code text}, at most {@code limit}. */
    static List<Match> matches(Rope text, SearchQuery query, int limit) {
        List<TextRange> ranges = TextSearch.findAll(text, query);
        List<Match> out = new ArrayList<>(Math.min(ranges.size(), limit));
        for (TextRange range : ranges) {
            if (out.size() == limit) break;
            int line = text.offsetToPoint(range.start()).row();
            int lineStart = text.lineStartOffset(line);
            String content = text.line(line);
            int column = range.start() - lineStart;
            int from = column > BEFORE ? column - BEFORE : 0;
            // Leading indentation says nothing in a result row
            while (from < column && Character.isWhitespace(content.charAt(from))) from++;
            String preview = content.substring(from, Math.min(content.length(), from + PREVIEW));
            int at = column - from;
            if (column > BEFORE) {
                preview = "…" + preview;
                at++;
            }
            out.add(new Match(range.start(), range.end() - range.start(), line, preview, at));
        }
        return out;
    }

    /** One search in progress. */
    public final class Run {

        private final SearchQuery query;
        private final Consumer<FileMatches> found;
        private final Consumer<Summary> done;
        private final Deque<TreeEntry> pending = new ArrayDeque<>();
        private int inFlight, files, total, skipped;
        private boolean pumping, finished, cancelled, limited;

        private Run(SearchQuery query, Consumer<FileMatches> found, Consumer<Summary> done) {
            this.query = query;
            this.found = found;
            this.done = done;
        }

        /** Stops it: no further callback runs. */
        public void cancel() {
            cancelled = true;
            pending.clear();
        }

        public boolean isDone() {
            return finished || cancelled;
        }

        // A reply that settles at once lands here again from inside the loop, which then carries on by itself
        private void pump() {
            if (pumping || cancelled || finished) return;
            pumping = true;
            while (inFlight < IN_FLIGHT && !pending.isEmpty()) begin(pending.poll());
            pumping = false;
            if (inFlight == 0 && pending.isEmpty()) {
                finished = true;
                done.accept(new Summary(files, total, skipped, limited));
            }
        }

        private void begin(TreeEntry entry) {
            String path = entry.path();
            Rope open = source.open(path);
            if (open != null) {
                inFlight++;
                match(path, () -> open);
                return;
            }
            if (entry.size() > MAX_BYTES) {
                skipped++;
                return;
            }
            inFlight++;
            source.read(path).then(bytes -> {
                if (cancelled) return;
                match(path, () -> TextEncoding.looksBinary(bytes) ? null : Rope.of(TextEncoding.sniff(bytes).decode(bytes)));
            }).onError(failure -> {
                skipped++;
                inFlight--;
                pump();
            });
        }

        private void match(String path, Text text) {
            jobs.job(CgJobKey.of(this, path), CgJobLane.LATENCY, ctx -> {
                try {
                    Rope read = text.read();
                    return read == null ? null : matches(read, query, MAX_MATCHES);
                } catch (RuntimeException unreadable) {
                    return null;
                }
            }).onDone(matches -> {
                if (cancelled || finished) return;
                inFlight--;
                if (matches == null) skipped++;
                else if (!matches.isEmpty()) take(path, matches);
                pump();
            }).submit();
        }

        private void take(String path, List<Match> matches) {
            int room = MAX_MATCHES - total;
            if (matches.size() >= room) {
                limited = true;
                pending.clear();
            }
            if (room <= 0) return;
            if (matches.size() > room) matches = matches.subList(0, room);
            files++;
            total += matches.size();
            found.accept(new FileMatches(path, matches));
        }
    }

    private interface Text {
        @Nullable
        Rope read();
    }

    private record Mask(List<Glob> include, List<Glob> exclude) {

        private record Glob(boolean path, DocumentKind.Matcher matcher) {
            boolean matches(String file) {
                return matcher.matches(path ? file : file.substring(file.lastIndexOf('/') + 1));
            }
        }

        static Mask of(String mask) {
            List<Glob> include = new ArrayList<>(), exclude = new ArrayList<>();
            for (String part : mask.split(",")) {
                String each = part.trim();
                boolean not = each.startsWith("!");
                if (not) each = each.substring(1).trim();
                if (each.isEmpty()) continue;
                (not ? exclude : include).add(new Glob(each.indexOf('/') >= 0, DocumentKind.FilePatterns.glob(each)));
            }
            return new Mask(include, exclude);
        }

        boolean accepts(String file) {
            for (Glob each : exclude) {
                if (each.matches(file)) return false;
            }
            for (Glob each : include) {
                if (each.matches(file)) return true;
            }
            return include.isEmpty();
        }
    }
}
