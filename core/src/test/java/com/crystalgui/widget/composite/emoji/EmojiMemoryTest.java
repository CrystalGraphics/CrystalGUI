package com.crystalgui.widget.composite.emoji;

import com.crystalgraphics.api.font.CgEmojiShortcodes;
import com.crystalgraphics.storage.config.CgLocalConfigStorage;
import com.crystalgui.core.settings.UserSettingsStore;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.util.List;

import static org.junit.Assert.*;

/** What the picker keeps: Discord's frecency, and all of it in {@code emoji.json}. */
public class EmojiMemoryTest {

    private static final long DAY = 86_400_000L, NOW = 1_000L * DAY;

    @Rule
    public final TemporaryFolder folder = new TemporaryFolder();

    @Before
    @After
    public void forget() {
        UserSettingsStore.detachForTesting();
        EmojiMemory.forgetForTesting();
    }

    private static List<String> top(int count) {
        return EmojiMemory.frequentlyUsed(NOW).subList(0, count);
    }

    @Test
    public void frecencyIsUsesTimesHowLatelyTheyWere() {
        // 5 uses 40 days old weigh 5 x 30 = 150; 2 of today, 200; 1 of today, 100, as each starter does
        for (int i = 0; i < 5; i++) EmojiMemory.used("old", NOW - 40 * DAY);
        EmojiMemory.used("twice", NOW);
        EmojiMemory.used("twice", NOW);
        assertEquals(List.of("twice", "old"), top(2));
        // Every use counts, past the ten whose times are kept
        for (int i = 0; i < 30; i++) EmojiMemory.used("habit", NOW - 100 * DAY);
        for (int i = 0; i < 10; i++) EmojiMemory.used("habit", NOW - 20 * DAY);
        assertEquals("40 uses x 50", "habit", top(1).get(0));
    }

    @Test
    public void aTieIsTheOneUsedFirst() {
        EmojiMemory.used("new", NOW);
        List<String> listed = EmojiMemory.frequentlyUsed(NOW);
        assertEquals("the ten starters, then it", 11, listed.size());
        assertEquals("new", listed.get(10));
    }

    @Test
    public void aSearchWeighsRecentUsesTonesWithTheirEmoji() {
        String thumb = CgEmojiShortcodes.emoji("wave"), brown = CgEmojiShortcodes.emoji("wave_tone3");
        EmojiMemory.used("once", NOW);
        EmojiMemory.used(thumb, NOW - 20 * DAY);   // 50
        EmojiMemory.used(brown, NOW);              // 100
        EmojiMemory.used(brown, NOW);
        assertEquals(2.5, EmojiMemory.searchWeights(NOW).get(thumb), 1e-9);
        assertFalse("one use of today weighs 1, as no use does", EmojiMemory.searchWeights(NOW).containsKey("once"));
    }

    @Test
    public void aStorageKeepsItAll() {
        UserSettingsStore.attach(new CgLocalConfigStorage(folder.getRoot().toPath()));
        EmojiMemory.setSkinTone(4);
        EmojiMemory.setFavourite("<pack:kek>", true);
        EmojiMemory.setFavourite("b", true);
        EmojiMemory.used("often", NOW);
        EmojiMemory.used("often", NOW);

        EmojiMemory.forgetForTesting();   // as the next run reads it
        assertEquals(4, EmojiMemory.skinTone());
        assertEquals(List.of("<pack:kek>", "b"), EmojiMemory.favourites());
        assertEquals("often", top(1).get(0));
        assertEquals(11, EmojiMemory.frequentlyUsed(NOW).size());
    }

    @Test
    public void favouritesStopAtDiscordsLimit() {
        for (int i = 0; i < EmojiMemory.FAVOURITES_MAX; i++) assertTrue(EmojiMemory.setFavourite("e" + i, true));
        assertFalse(EmojiMemory.setFavourite("over", true));
        assertTrue("one already held is no new one", EmojiMemory.setFavourite("e0", true));
    }
}
