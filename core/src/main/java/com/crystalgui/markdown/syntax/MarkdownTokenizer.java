package com.crystalgui.markdown.syntax;

import com.crystalgraphics.job.CgJobKey;
import com.crystalgraphics.job.CgJobLane;
import com.crystalgui.core.async.JobScheduler;
import com.crystalgui.text.Change;
import com.crystalgui.text.ChangeSet;
import com.crystalgui.text.Rope;
import com.crystalgui.markdown.edit.MarkdownTyping;
import com.crystalgui.text.cursor.TypingRules;
import com.crystalgui.text.fold.FoldingRangeProvider;
import com.crystalgui.text.fold.FoldingRegions;
import com.crystalgui.text.syntax.CodeAreas;
import com.crystalgui.text.syntax.SyntaxToken;
import com.crystalgui.text.syntax.SyntaxTokenizer;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Markdown's colours in a text editor, with the areas behind its code and quotes and what of it folds.
 *
 * <p>The text is read on a worker after each change. Until that lands, the last answer moves with what is typed.</p>
 */
public final class MarkdownTokenizer implements SyntaxTokenizer, CodeAreas, FoldingRangeProvider {

    private record Reading(MarkdownSyntax made, @Nullable int[] changed) {
    }

    @Nullable
    private final JobScheduler scheduler;
    @Nullable
    private InvalidationListener listener;
    @Nullable
    private MarkdownSyntax read;
    /** The text that {@link #read} is of, or is being made of. */
    @Nullable
    private Rope of, asked;

    /** @param scheduler where it reads; null reads on the calling thread, for a text that is no document */
    public MarkdownTokenizer(@Nullable JobScheduler scheduler) {
        this.scheduler = scheduler;
    }

    @Override
    public List<SyntaxToken> tokenize(Rope document, int from, int to) {
        bringUpToDate(document);
        if (read == null) return List.of();
        List<SyntaxToken> in = new ArrayList<>();
        for (SyntaxToken each : read.tokens()) if (each.end() > from && each.start() < to) in.add(each);
        return in;
    }

    @Override
    public List<Area> areasIn(int from, int to) {
        if (read == null) return List.of();
        List<Area> in = new ArrayList<>();
        for (Area each : read.areas()) if (each.to() >= from && each.from() <= to) in.add(each);
        return in;
    }

    /** Null until the text as it is has been read. */
    @Override
    public FoldingRegions compute(Rope document, int tabSize) {
        bringUpToDate(document);
        return read == null || of != document ? null : FoldingRegions.of(new ArrayList<>(read.folds()), document.lineCount());
    }

    private void bringUpToDate(Rope document) {
        if (of == document || asked == document) return;
        MarkdownSyntax last = read;
        if (scheduler == null) {
            read = MarkdownSyntax.read(document.toString(), last);
            of = document;
            return;
        }
        asked = document;
        scheduler.job(CgJobKey.of(this, "read"), CgJobLane.LATENCY, context -> {
            MarkdownSyntax made = MarkdownSyntax.read(document.toString(), last);
            return new Reading(made, made.differsFrom(last));
        }).onDone(done -> {
            if (asked != document) return;
            asked = null;
            if (done == null) return;
            read = done.made();
            of = document;
            if (listener == null) return;
            // The same colours can still fold elsewhere, which the editor asks about when it is told of any change
            int[] changed = done.changed() == null ? new int[] {0, 0} : done.changed();
            listener.tokensChanged(changed[0], changed[1]);
        }).submit();
    }

    @Override
    public void edited(Rope after, ChangeSet change) {
        if (read != null) {
            // Last first: each is written against the text before any of them
            List<Change> changes = change.changes();
            for (int i = changes.size() - 1; i >= 0; i--) read = read.moved(changes.get(i));
        }
        of = null;
        bringUpToDate(after);
    }

    @Override
    public void setInvalidationListener(InvalidationListener listener) {
        this.listener = listener;
    }

    @Override
    public <T> T as(Class<T> ability) {
        return ability == TypingRules.class ? ability.cast(MarkdownTyping.RULES) : SyntaxTokenizer.super.as(ability);
    }

    @Override
    public void close() {
        if (scheduler != null) scheduler.cancelAll(this);
    }
}
