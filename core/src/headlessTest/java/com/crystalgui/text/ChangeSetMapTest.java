package com.crystalgui.text;

import static org.junit.Assert.assertEquals;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.junit.Test;

/** Two edits of one document, each mapped over the other, arrive at the same text. */
public class ChangeSetMapTest {

    static ChangeSet random(Random random, int length, String alphabet) {
        List<Change> changes = new ArrayList<>();
        int at = 0;
        while (at <= length && changes.size() < 4) {
            int from = at + random.nextInt(length - at + 1);
            int to = from + (random.nextBoolean() ? 0 : random.nextInt(length - from + 1));
            StringBuilder insert = new StringBuilder();
            for (int i = random.nextInt(4); i > 0; i--) {
                insert.append(alphabet.charAt(random.nextInt(alphabet.length())));
            }
            changes.add(new Change(from, to, insert.toString()));
            if (random.nextBoolean()) break;
            at = to + 1;
        }
        return ChangeSet.of(length, changes);
    }

    @Test
    public void theTwoOrdersConverge() {
        Random random = new Random(7);
        for (int run = 0; run < 20_000; run++) {
            Rope document = Rope.of("abcdefghij".substring(0, random.nextInt(11)));
            ChangeSet a = random(random, document.length(), "XYZ");
            ChangeSet b = random(random, document.length(), "123");
            ChangeSet aThenB = a.compose(b.map(a, false));
            ChangeSet bThenA = b.compose(a.map(b, true));
            assertEquals(document + " " + a + " " + b,
                    aThenB.apply(document).toString(), bThenA.apply(document).toString());
        }
    }

    @Test
    public void theOneMappedAsFirstInsertsFirst() {
        ChangeSet a = ChangeSet.replace(2, 1, 1, "X");
        ChangeSet b = ChangeSet.replace(2, 1, 1, "Y");
        assertEquals("aXYb", b.compose(a.map(b, true)).apply(Rope.of("ab")).toString());
    }
}
