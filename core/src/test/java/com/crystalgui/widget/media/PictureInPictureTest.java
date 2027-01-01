package com.crystalgui.widget.media;

import com.crystalgraphics.job.CgJobLoop;
import com.crystalgui.desktop.Desktop;
import com.crystalgui.desktop.window.WindowFrame;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.NodeQueries;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import org.junit.Before;
import org.junit.Test;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.function.BooleanSupplier;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/** A video's picture out in a window of its own, as a browser's picture-in-picture behaves. */
public class PictureInPictureTest {

    private final UIDocument document = new UIDocument().markFrameThread();
    private final Desktop desktop = new Desktop();

    @Before
    public void desktop() {
        document.styleEngine().addStylesheet(StyleSheet.DEFAULT);
        document.append(desktop);
    }

    private static byte[] wav() {
        int samples = 80_000;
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
            document.frame(0.02f, 800, 600);
            if (done.getAsBoolean()) return;
            Thread.sleep(10);
        }
        fail(what);
    }

    private UIVideo playing() throws InterruptedException {
        UIVideo video = new UIVideo();
        video.source("silence.wav", wav());
        document.append(video);
        video.play();
        until("playing", () -> video.playerIfOpen() != null && video.playerIfOpen().currentTime() > 0);
        return video;
    }

    private UIElement pip() {
        return NodeQueries.querySelector(desktop, ".media-pip", false);
    }

    @Test
    public void itPlaysOnInAPinnedWindowAndComesBack() throws InterruptedException {
        UIVideo video = playing();
        video.pictureInPicture(true);
        until("the window", () -> pip() != null && pip().box() != null);
        assertTrue(WindowFrame.of(pip()).isPinned());
        // Its own place may go out of sight without it pausing
        video.setDisplayed(false);
        double at = video.playerIfOpen().currentTime();
        until("still playing", () -> video.playerIfOpen().currentTime() > at + 0.2);

        video.setDisplayed(true);
        video.pictureInPicture(false);
        until("closed", () -> pip() == null);
        assertTrue("brought back, it plays on", video.playing());
    }

    @Test
    public void closingItsWindowPauses() throws InterruptedException {
        UIVideo video = playing();
        video.pictureInPicture(true);
        until("the window", () -> pip() != null);
        WindowFrame.of(pip()).requestClose();
        until("paused", () -> !video.isInPictureInPicture() && !video.playing());
    }

    @Test
    public void oneAtATimeAndItGoesWithItsVideo() throws InterruptedException {
        UIVideo first = playing(), second = playing();
        first.pictureInPicture(true);
        until("the window", () -> pip() != null);
        second.pictureInPicture(true);
        until("moved", () -> !first.isInPictureInPicture() && second.isInPictureInPicture());
        assertTrue(first.playing());
        document.remove(second);
        until("gone", () -> pip() == null);
        assertFalse(second.isInPictureInPicture());
    }
}
