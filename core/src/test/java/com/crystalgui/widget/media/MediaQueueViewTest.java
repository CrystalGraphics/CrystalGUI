package com.crystalgui.widget.media;

import com.crystalgraphics.job.CgJobLoop;
import com.crystalgraphics.media.CgMedia;
import com.crystalgraphics.media.CgMediaPlayer;
import com.crystalgraphics.media.CgMediaQueue;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.NodeQueries;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.function.BooleanSupplier;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/** A queue in an audio element, a remembered place, subtitle files beside a film and how they are shown. */
public class MediaQueueViewTest {

    @Rule
    public final TemporaryFolder folder = new TemporaryFolder();

    private final UIDocument document = new UIDocument().markFrameThread();

    private static byte[] wav(int seconds) {
        int samples = seconds * 8_000;
        ByteBuffer out = ByteBuffer.allocate(44 + samples * 2).order(ByteOrder.LITTLE_ENDIAN);
        out.put("RIFF".getBytes(StandardCharsets.US_ASCII)).putInt(36 + samples * 2);
        out.put("WAVEfmt ".getBytes(StandardCharsets.US_ASCII)).putInt(16);
        out.putShort((short) 1).putShort((short) 1).putInt(8000).putInt(16000).putShort((short) 2).putShort((short) 16);
        out.put("data".getBytes(StandardCharsets.US_ASCII)).putInt(samples * 2);
        return out.array();
    }

    private void until(String what, BooleanSupplier done) throws InterruptedException {
        for (int i = 0; i < 500; i++) {
            CgJobLoop.current().drain();
            document.frame(0.02f, 400, 300);
            if (done.getAsBoolean()) return;
            Thread.sleep(10);
        }
        fail(what);
    }

    @Test
    public void anAudioElementPlaysItsQueueThrough() throws InterruptedException {
        CgMediaQueue queue = new CgMediaQueue(name -> CgMedia.open(name, wav(1))).add("one").add("two");
        UIAudio audio = new UIAudio();
        audio.queue(queue);
        document.append(audio);
        audio.play();
        until("the first", () -> audio.playerIfOpen() != null && audio.playerIfOpen().currentTime() > 0.2);
        CgMediaPlayer first = audio.playerIfOpen();
        until("the second took its place", () -> queue.index() == 1 && audio.playerIfOpen() != first);
        assertTrue(audio.playerIfOpen() == queue.player());
        until("and played out", () -> audio.playerIfOpen().ended());
        queue.previous();
        assertEquals(0, queue.index());
        assertTrue(audio.playerIfOpen() == queue.player());
    }

    @Test
    public void aFileLeftPartWayIsPickedUpThere() throws InterruptedException {
        byte[] film = wav(60);
        UIAudio left = new UIAudio();
        left.rememberPosition(true).source("talk.wav", film);
        document.append(left);
        left.seek(30);
        until("loaded", () -> left.playerIfOpen().duration() > 0 && !left.playerIfOpen().seeking());
        document.remove(left);
        UIAudio again = new UIAudio();
        again.rememberPosition(true).source("talk.wav", film);
        document.append(again);
        until("opened", () -> again.playerIfOpen() != null && again.playerIfOpen().duration() > 0);
        assertEquals(30, again.playerIfOpen().currentTime(), 0.5);
    }

    @Test
    public void subtitleFilesBesideAFilmAreOffered() throws IOException, InterruptedException {
        File film = folder.newFile("film.wav");
        Files.write(film.toPath(), wav(5));
        String cue = "1\n00:00:00,000 --> 00:00:04,000\nHello\n";
        Files.write(new File(folder.getRoot(), "film.srt").toPath(), cue.getBytes(StandardCharsets.UTF_8));
        Files.write(new File(folder.getRoot(), "film.fr.srt").toPath(), cue.getBytes(StandardCharsets.UTF_8));
        Files.write(new File(folder.getRoot(), "filmed.srt").toPath(), cue.getBytes(StandardCharsets.UTF_8));
        CgMediaPlayer player = CgMedia.open(film.getAbsolutePath());
        until("listed", () -> player.textTracks().size() == 2);
        assertEquals("fr", player.textTracks().get(0).language());
        player.textTrack(0).play();
        until("read and timed", () -> !player.activeCues().isEmpty());
        player.subtitleDelay(3);
        assertTrue("not yet, three seconds late", player.activeCues().isEmpty());
        player.release();
    }

    @Test
    public void theViewersSizeReachesTheCaptions() throws IOException, InterruptedException {
        document.styleEngine().addStylesheet(StyleSheet.DEFAULT);
        UIVideo video = new UIVideo();
        video.source("silence.wav", wav(5));
        File hello = folder.newFile("hello.srt");
        Files.write(hello.toPath(), "1\n00:00:00,000 --> 00:00:04,000\nHello\n".getBytes(StandardCharsets.UTF_8));
        video.addTrack(hello.getAbsolutePath(), "en", "English", true);
        document.append(video);
        video.play();
        until("a caption", () -> NodeQueries.querySelector(video, ".media-cue", false) != null);
        float usual = size(video);
        try {
            MediaChoice.subtitles(0, "200", "yellow", "");
            until("twice the size", () -> size(video) > usual * 1.9f);
        } finally {
            MediaChoice.subtitles(0, "", "", "");
        }
    }

    private static float size(UIVideo video) {
        UIElement cue = NodeQueries.querySelector(video, ".media-cue", false);
        return cue == null ? 0 : cue.computedStyle().get(StylePropertyRegistry.FONT_SIZE);
    }
}
