package com.crystalgui.text.collab;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.crystalgui.text.Change;
import com.crystalgui.text.ChangeSet;
import com.crystalgui.text.Rope;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Queue;
import java.util.Random;
import org.junit.Test;

/** Writers with their messages delayed by any amount end on the same text, and the disk merges in. */
public class CollabTest {

    private static final class Writer {
        final CollabClient collab;
        Rope shown;
        final Queue<Runnable> toServer = new ArrayDeque<>();
        final Queue<Runnable> fromServer = new ArrayDeque<>();

        Writer(String id, SharedText server) {
            collab = new CollabClient(id, server.content(), server.version());
            shown = server.content();
        }

        void send(SharedText server, List<Writer> all) {
            ChangeSet out = collab.send();
            if (out == null) return;
            long at = collab.version();
            toServer.add(() -> {
                if (server.push(at, out, collab.id())) {
                    tell(all, at, new Update(collab.id(), out));
                } else {
                    fromServer.add(collab::refused);
                }
            });
        }

        void receive(long from, List<Update> updates) {
            shown = collab.receive(from, updates).apply(shown);
        }
    }

    private static void tell(List<Writer> all, long from, Update update) {
        for (Writer writer : all) writer.fromServer.add(() -> writer.receive(from, List.of(update)));
    }

    @Test
    public void threeWritersWithLatencyConvergeOnOneText() {
        for (int seed = 0; seed < 300; seed++) {
            Random random = new Random(seed);
            SharedText server = new SharedText(Rope.of("one two three"));
            List<Writer> all = new ArrayList<>();
            for (String id : new String[] {"a", "b", "c"}) all.add(new Writer(id, server));

            for (int step = 0; step < 400; step++) {
                Writer writer = all.get(random.nextInt(all.size()));
                switch (random.nextInt(4)) {
                    case 0 -> {
                        int from = random.nextInt(writer.shown.length() + 1);
                        int to = Math.min(writer.shown.length(), from + random.nextInt(3));
                        ChangeSet edit = ChangeSet.replace(writer.shown.length(), from, to,
                                random.nextBoolean() ? "" : writer.collab.id() + step);
                        writer.shown = edit.apply(writer.shown);
                        writer.collab.edited(edit);
                    }
                    case 1 -> writer.send(server, all);
                    case 2 -> run(writer.toServer);
                    default -> run(writer.fromServer);
                }
            }
            for (boolean busy = true; busy; ) {
                busy = false;
                for (Writer writer : all) {
                    writer.send(server, all);
                    busy |= run(writer.toServer) | run(writer.fromServer);
                }
            }
            for (Writer writer : all) {
                assertTrue("seed " + seed, writer.collab.isSettled());
                assertEquals("seed " + seed, server.content().toString(), writer.shown.toString());
                assertEquals("seed " + seed, server.content().toString(), writer.collab.confirmed().toString());
            }
        }
    }

    private static boolean run(Queue<Runnable> queue) {
        Runnable next = queue.poll();
        if (next != null) next.run();
        return next != null;
    }

    @Test
    public void aChangeOnDiskMergesAroundUnsavedWork() {
        SharedText text = new SharedText(Rope.of("first\nsecond\nthird\n"));
        assertTrue(text.push(0, ChangeSet.replace(19, 0, 5, "mine"), "a"));

        Update outside = text.diskChanged(Rope.of("first\nsecond\ntheirs\n"));

        assertEquals("mine\nsecond\ntheirs\n", text.content().toString());
        assertEquals(SharedText.DISK, outside.writer());
        assertTrue(text.isDirty());
        text.saved();
        assertFalse(text.isDirty());
    }

    @Test
    public void aWriterBehindIsGivenWhatItMissed() {
        SharedText text = new SharedText(Rope.of("ab"));
        CollabClient late = new CollabClient("late", text.content(), text.version());
        ChangeSet mine = ChangeSet.of(2, Change.insert(2, "!"));
        late.edited(mine);
        late.send();
        assertTrue(text.push(0, ChangeSet.of(2, Change.insert(0, ">")), "a"));

        late.refused();
        ChangeSet foreign = late.receive(0, text.since(0));

        assertEquals(">ab!", foreign.apply(mine.apply(Rope.of("ab"))).toString());
        assertTrue(text.push(late.version(), late.send(), "late"));
        assertEquals(">ab!", text.content().toString());
    }
}
