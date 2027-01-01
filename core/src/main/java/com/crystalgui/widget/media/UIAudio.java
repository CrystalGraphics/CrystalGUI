package com.crystalgui.widget.media;

import com.crystalgraphics.media.CgWaveform;
import com.crystalgraphics.media.CgMediaPlayer;
import com.crystalgui.widget.display.UIImage;
import com.crystalgui.ui.contract.State;
import com.crystalgui.ui.contract.StateTypes;
import com.crystalgui.ui.contract.WidgetContract;
import com.crystalgui.ui.contract.WidgetContracts;
import com.crystalgui.ui.dom.Name;
import com.crystalgui.ui.input.FocusPolicy;
import com.crystalgui.widget.control.Slider;
import com.crystalgui.widget.text.UIText;

import java.util.Base64;
import java.util.Objects;
import java.util.function.IntFunction;

import javax.annotation.Nullable;

/**
 * Plays sound, drawing its waveform: {@code <audio controls>} with what an audio editor shows. Press or drag on the
 * waveform to go there.
 *
 * <pre>{@code
 * UIAudio song = new UIAudio("mymod:music/theme.ogg");
 * song.loop(true).autoplay(true);
 * page.append(song);
 * }</pre>
 *
 * <pre>{@code
 * UIAudio recording = new UIAudio();                 // a file you already hold
 * recording.source("take.wav", bytes);
 * }</pre>
 *
 * <ul>
 *   <li>{@code controls(false)} leaves the waveform alone, and the keys.</li>
 *   <li>It needs a height: the sheet gives {@code audio} one.</li>
 * </ul>
 */
public class UIAudio extends UIMedia {

    public static final Name NAME = Name.of("audio");

    public static final State<UIAudio, String> SRC = State.<UIAudio, String>of("src", StateTypes.STRING,
                    UIAudio::src, UIAudio::src, "").omittedWhen("")
            .describedAs("The sound: a resource id, a data: URL or a web address.");

    public static final WidgetContract<UIAudio> CONTRACT = WidgetContracts.register(
            WidgetContract.of(UIAudio.class, "audio").state(SRC).build());

    /** More than a wide screen has columns, so a resize never has to read the file again. */
    private static final int BUCKETS = 2400;

    private final UIText title = new UIText("");
    private final Waveform wave = new Waveform();
    /* The file's own cover, where it carries one */
    private final UIImage cover = new UIImage();
    private boolean covered;
    /** Lies over the waveform and takes its presses: the playhead is its handle. */
    private final Slider seeker = new Slider();
    /** Reads the peaks of the source, or null with none. */
    @Nullable
    private IntFunction<CgWaveform> peaks;
    @Nullable
    private CgWaveform reading;
    private boolean following, dragging, resume, drawn = true;

    public UIAudio() {
        super(NAME);
        title.addClass("media-title");
        seeker.addClass("media-seeker");
        seeker.setFocusPolicy(FocusPolicy.NONE);
        seeker.onDragging.connect(on -> {
            dragging = on;
            if (on) {
                resume = playing();
                if (resume) pause();
            } else if (resume) {
                play();
            }
        });
        seeker.onValueChanged.connect(seconds -> {
            if (!following) seek(seconds);
        });
        wave.append(seeker);
        cover.addClass("media-cover");
        cover.setDisplayed(false);
        append(cover, title, wave, errorLine(), bar());
    }

    public UIAudio(String src) {
        this();
        src(src);
    }

    /** Without it there is only the bar, and the file isn't read a second time for its shape. */
    public UIAudio waveform(boolean on) {
        drawn = on;
        wave.setDisplayed(on);
        title.setDisplayed(on);
        if (!on) cover.setDisplayed(false);
        covered = false;
        return this;
    }

    @Override
    public UIAudio src(String address) {
        Objects.requireNonNull(address, "address");
        peaks = address.isEmpty() ? null : buckets -> CgWaveform.read(address, buckets);
        super.src(address);
        return this;
    }

    @Override
    public UIAudio source(String name, byte[] bytes) {
        peaks = buckets -> CgWaveform.read(name, bytes, buckets);
        super.source(name, bytes);
        return this;
    }

    @Override
    void sourceChanged() {
        if (reading != null) reading.cancel();
        reading = null;
        wave.show(null);
        title.setText(title());
        covered = false;
        cover.setDisplayed(false);
    }

    @Override
    void opened(CgMediaPlayer player) {
        readPeaks(player);
    }

    /* The waveform is the whole file read through, so not before the player has been asked to play */
    private void readPeaks(CgMediaPlayer player) {
        if (reading != null || peaks == null || !drawn || player.deferred()) return;
        reading = peaks.apply(BUCKETS);
        reading.onChange(wave::repaint);
        wave.show(reading);
    }

    @Override
    void released() {
        if (reading == null || reading.done()) return;
        reading.cancel();
        reading = null;
    }

    @Override
    void frame(CgMediaPlayer player, float seconds) {
        readPeaks(player);
        String named = title();
        if (!named.equals(title.getText())) title.setText(named);
        double length = player.duration();
        boolean known = !Double.isNaN(length) && length > 0;
        if (known && !covered) {
            covered = true;
            byte[] art = player.artwork();
            // The corner is the waveform's: a player that is only its bar has none
            if (drawn && art != null && art.length > 4) {
                String type = art[1] == 'P' && art[2] == 'N' ? "image/png" : "image/jpeg";
                cover.src().set("data:" + type + ";base64," + Base64.getEncoder().encodeToString(art));
                cover.setDisplayed(true);
            }
        }
        following = true;
        float max = known ? (float) length : 1f;
        if (seeker.getMax() != max) seeker.setRange(0f, max);
        if (!dragging) seeker.setValue(known ? (float) Math.min(player.currentTime(), length) : 0f);
        following = false;
        wave.played(known ? (float) (seeker.getValue() / length) : 0f);
    }
}
