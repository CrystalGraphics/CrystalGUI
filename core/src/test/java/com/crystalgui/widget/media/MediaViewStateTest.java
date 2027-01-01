package com.crystalgui.widget.media;

import com.crystalgraphics.media.CgMediaPlayer;
import com.crystalgraphics.job.CgJobLoop;
import com.crystalgraphics.serialization.CgPlainOps;
import com.crystalgraphics.serialization.CgStateMap;
import com.crystalgui.ui.dom.UIDocument;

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

import static org.junit.Assert.*;

public class MediaViewStateTest {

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

    private UIAudio player() {
        UIAudio audio = new UIAudio();
        audio.source("silence.wav", wav());
        document.append(audio);
        return audio;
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

    private static CgStateMap<Object> saved(UIAudio audio) {
        CgStateMap<Object> out = new CgStateMap<>(CgPlainOps.INSTANCE);
        audio.writeViewState(out);
        return out;
    }

    @Test
    public void anEndedDocumentStopsItsPlayers() throws InterruptedException {
        UIVideo video = new UIVideo();
        video.source("silence.wav", wav());
        document.append(video);
        video.play();
        until("playing", () -> video.playerIfOpen() != null && video.playerIfOpen().currentTime() > 0);
        // As a crashed application's: the tree stays, and may even be framed again
        document.end();
        for (int i = 0; i < 5; i++) {
            CgJobLoop.current().drain();
            document.frame(0.02f, 400, 300);
        }
        assertFalse("still playing", video.playing());
    }

    private UIVideo playing() throws InterruptedException {
        UIVideo video = new UIVideo();
        video.source("silence.wav", wav());
        document.append(video);
        video.play();
        until("playing", () -> video.playerIfOpen() != null && video.playerIfOpen().currentTime() > 0);
        return video;
    }

    /** Frames a second long, as if time passed with nobody looking. */
    private void seconds(int count) throws InterruptedException {
        for (int i = 0; i < count; i++) {
            CgJobLoop.current().drain();
            document.frame(1f, 400, 300);
            Thread.sleep(5);
        }
    }

    /** A tab's speaker mutes what is under it and leaves each player's own button alone. */
    @Test
    public void hushedItPlaysOnSilently() throws InterruptedException {
        UIVideo video = playing();
        UIMedia.hush(document, true);
        seconds(2);
        assertTrue(video.playing() && video.playerIfOpen().muted());
        assertTrue("still a tab that plays", UIMedia.audibleIn(document));
        assertFalse(video.isMuted());
        UIMedia.hush(document, false);
        seconds(2);
        assertFalse(video.playerIfOpen().muted());
    }

    /** Sound is not started on a page nobody has touched; silent autoplay is. */
    @Test
    public void autoplayWithSoundWaitsForAPress() throws InterruptedException {
        UIVideo loud = new UIVideo();
        loud.source("silence.wav", wav());
        loud.autoplay(true);
        document.append(loud);
        until("loaded", () -> loud.playerIfOpen() != null && loud.playerIfOpen().duration() > 0);
        assertTrue(loud.playerIfOpen().paused());

        UIVideo quiet = new UIVideo();
        quiet.source("silence.wav", wav());
        quiet.silenced(true).autoplay(true);
        document.append(quiet);
        until("muted autoplay", quiet::playing);

        document.userActivate();
        UIVideo next = new UIVideo();
        next.source("silence.wav", wav());
        next.autoplay(true);
        document.append(next);
        until("after a press", next::playing);
    }

    @Test
    public void aVideoHeardOutOfSightPlaysOn() throws InterruptedException {
        UIVideo video = playing();
        video.setDisplayed(false);
        seconds(40);
        assertTrue("still heard", video.playing());
        assertFalse(video.playerIfOpen().suspended());
    }

    @Test
    public void aSilentOneOutOfSightWaitsAndKeepsItsPlayer() throws InterruptedException {
        UIVideo video = playing();
        CgMediaPlayer player = video.playerIfOpen();
        video.silenced(true);
        video.setDisplayed(false);
        seconds(2);
        assertTrue("paused", player.paused());
        seconds(20);
        assertTrue("its decoders given back", player.suspended());
        assertSame("the same player", player, video.playerIfOpen());

        video.setDisplayed(true);
        until("playing again", () -> !player.paused() && !player.suspended() && !player.seeking());
    }

    @Test
    public void aVideoTakenOutOpensNoOtherPlayer() throws InterruptedException {
        UIVideo video = new UIVideo();
        video.source("silence.wav", wav());
        assertNull("a source alone opens nothing", video.playerIfOpen());
        document.append(video);
        video.play();
        until("playing", () -> video.playerIfOpen() != null && video.playerIfOpen().currentTime() > 0);
        document.remove(video);
        assertNull("let go, and none in its place", video.playerIfOpen());
    }

    @Test
    public void theNextOpeningWaitsPausedWhereThisOneWas() throws IOException, InterruptedException {
        File subtitles = folder.newFile("english.srt");
        Files.write(subtitles.toPath(), "1\n00:00:00,000 --> 00:00:09,000\nHello\n".getBytes(StandardCharsets.UTF_8));

        UIAudio first = player();
        first.addTrack(subtitles.getAbsolutePath(), "", "english", true);
        first.speed(1.5).loop(true);
        until("its tracks are read", () -> first.player().textTrack() == 0 && first.player().duration() > 0);
        first.seek(4);
        until("moved", () -> first.player().currentTime() > 3.9);
        CgStateMap<Object> state = saved(first);
        document.remove(first);

        UIAudio second = player();
        second.readViewState(state);
        until("the same place and subtitles", () -> second.player().currentTime() > 3.9 && second.player().textTrack() == 0
                && second.player().duration() > 0);
        assertFalse(second.playing());
        assertEquals(1.5, second.speed(), 0.0);
        assertTrue(second.loops());

        second.seek(9.8);
        until("at the end", () -> second.player().currentTime() > 9.7);
        CgStateMap<Object> end = saved(second);
        assertFalse("watched to the end, it starts over: " + end.getDouble("media.time", 0) + " at " + second.player().currentTime() + " of "
                + second.player().duration() + " box " + (second.box() != null), end.has("media.time"));
    }
}
