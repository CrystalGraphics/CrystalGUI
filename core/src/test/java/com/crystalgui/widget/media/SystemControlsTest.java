package com.crystalgui.widget.media;

import com.crystalgraphics.platform.CgMediaControls;
import com.crystalgraphics.platform.CgPlatform;
import com.crystalgui.ui.dom.UIDocument;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.Deque;

import java.util.function.BooleanSupplier;
import static org.junit.Assert.*;

public class SystemControlsTest {

    private final UIDocument document = new UIDocument().markFrameThread();
    private final Deque<CgMediaControls.Press> presses = new ArrayDeque<>();
    private CgMediaControls.Showing shown;
    private CgMediaControls.Wake awake = CgMediaControls.Wake.NOT;

    @Before
    public void controls() {
        SystemControls.forgetNeeds();
        CgPlatform.provide(CgMediaControls.HOST, new CgMediaControls.Host() {
            @Override public void show(CgMediaControls.Showing showing) { shown = showing; }
            @Override public void artwork(byte[] image) { }
            @Override public void clear() { shown = null; }
            @Override public CgMediaControls.Press poll() { return presses.poll(); }
            @Override public void keepAwake(CgMediaControls.Wake wake) { awake = wake; }
        });
    }

    @After
    public void none() {
        document.end();
        CgPlatform.provide(CgMediaControls.HOST, CgMediaControls.Host.NONE);
    }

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

    private UIAudio player(String name) {
        UIAudio audio = new UIAudio();
        audio.source(name, wav());
        document.append(audio);
        return audio;
    }

    private void until(String what, BooleanSupplier done) throws InterruptedException {
        for (int i = 0; i < 500; i++) {
            document.frame(0.02f, 400, 300);
            if (done.getAsBoolean()) return;
            Thread.sleep(10);
        }
        fail(what + "; showing " + shown);
    }

    @Test
    public void theOneLastStartedIsWhatTheyControl() throws InterruptedException {
        UIAudio first = player("first.wav"), second = player("second.wav");
        first.play();
        until("first shown", () -> shown != null && shown.title().equals("first.wav") && shown.playing());

        second.play();
        until("second takes over", () -> shown.title().equals("second.wav"));

        presses.add(new CgMediaControls.Press(CgMediaControls.PAUSE, 0));
        until("paused by the key", () -> !second.playing() && !shown.playing());
        assertTrue("only the owner is paused", first.playing());

        presses.add(new CgMediaControls.Press(CgMediaControls.SEEK, 6));
        until("moved by the card", () -> shown.position() > 5.5);

        presses.add(new CgMediaControls.Press(CgMediaControls.PLAY, 0));
        until("playing again", () -> second.playing() && shown.playing());

        document.remove(second);
        until("handed to the one still playing", () -> shown != null && shown.title().equals("first.wav"));
        document.remove(first);
        assertNull(shown);
    }

    /** Sound keeps the machine up, not its screen; paused or gone, nothing is held. */
    @Test
    public void theMachineIsKeptUpWhileSomethingPlays() throws InterruptedException {
        UIAudio audio = player("long.wav");
        audio.play();
        until("up for the sound", () -> awake == CgMediaControls.Wake.SYSTEM);
        audio.pause();
        until("let go when paused", () -> awake == CgMediaControls.Wake.NOT);
        audio.play();
        until("up again", () -> awake == CgMediaControls.Wake.SYSTEM);
        document.remove(audio);
        assertEquals(CgMediaControls.Wake.NOT, awake);
    }

    /** A minimised window's element is not framed: the keys still reach what it plays. */
    @Test
    public void theKeysReachAPlayerNothingFrames() throws InterruptedException {
        UIAudio audio = player("away.wav");
        audio.play();
        until("shown", () -> shown != null && shown.playing());

        presses.add(new CgMediaControls.Press(CgMediaControls.PAUSE, 0));
        UIMedia.answerSystemControls();
        assertFalse(audio.playing());
        assertFalse("and the card says so", shown.playing());
    }

    /** A crashed application's document is left standing, so nothing disconnects its players. */
    @Test
    public void anEndedDocumentLeavesTheControls() throws InterruptedException {
        player("crashed.wav").play();
        until("shown", () -> shown != null && shown.playing());

        document.end();
        assertNull(shown);
        for (int i = 0; i < 5; i++) document.frame(0.02f, 400, 300);
        assertNull("claimed again", shown);
    }
}
