package com.crystalgui.widget.media;

import com.crystalgraphics.job.CgJobLoop;
import com.crystalgraphics.media.CgMediaPlayer;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.service.ForeignDrag;
import com.crystalgui.ui.service.TransferData;
import com.crystalgui.ui.service.TransferFiles;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.Assert.*;

public class DroppedSubtitlesTest {

    @Rule
    public final TemporaryFolder folder = new TemporaryFolder();

    private final UIDocument document = new UIDocument().markFrameThread();

    /** Ten seconds of silence, 8 kHz mono. */
    private static byte[] wav() {
        int samples = 80_000;
        ByteBuffer out = ByteBuffer.allocate(44 + samples * 2).order(ByteOrder.LITTLE_ENDIAN);
        out.put("RIFF".getBytes(StandardCharsets.US_ASCII)).putInt(36 + samples * 2);
        out.put("WAVEfmt ".getBytes(StandardCharsets.US_ASCII)).putInt(16);
        out.putShort((short) 1).putShort((short) 1).putInt(8000).putInt(16000).putShort((short) 2).putShort((short) 16);
        out.put("data".getBytes(StandardCharsets.US_ASCII)).putInt(samples * 2);
        return out.array();
    }

    private Path file(String name, String text) throws IOException {
        Path file = folder.getRoot().toPath().resolve(name);
        return Files.write(file, text.getBytes(StandardCharsets.UTF_8));
    }

    private boolean drop(Path dropped) {
        ForeignDrag in = document.input().foreignDrag();
        in.move(TransferData.of(TransferFiles.copied(dropped)), 50, 50);
        boolean taken = in.drop(50, 50);
        in.leave();
        return taken;
    }

    @Test
    public void aSubtitleFileDroppedOnAVideoIsShown() throws Exception {
        UIVideo video = new UIVideo();
        video.source("silence.wav", wav());
        video.layout(l -> l.width(300).height(200));
        document.append(video);
        document.frame(0.02f, 400, 300);

        assertFalse("other files are left for what is around it", drop(file("notes.txt", "hello")));
        assertTrue(drop(file("Episode 2.srt", "1\n00:00:00,000 --> 00:00:09,000\nHello\n")));
        CgMediaPlayer player = video.player();
        shows(player, 0);
        assertEquals("Episode 2", player.textTracks().get(0).label());

        // A second file takes over from the one showing
        assertTrue(drop(file("Signs.srt", "1\n00:00:00,000 --> 00:00:09,000\nSign\n")));
        shows(player, 1);
        document.remove(video);
    }

    /** Waits for {@code track} to show. A player's events come on the loop of the thread that opened it. */
    private void shows(CgMediaPlayer player, int track) throws InterruptedException {
        for (int i = 0; i < 500 && player.textTrack() != track; i++) {
            document.frame(0.02f, 400, 300);
            CgJobLoop.current().drain();
            Thread.sleep(10);
        }
        assertEquals(track, player.textTrack());
    }
}
