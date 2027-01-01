package com.crystalgui.widget.media;

import com.crystalgraphics.api.canvas.CgCanvas;
import com.crystalgraphics.media.CgMediaAnalyser;
import com.crystalgraphics.media.CgMediaPlayer;
import com.crystalgui.render.CgUiPaintContext;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.Name;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;

import javax.annotation.Nullable;

/**
 * Bars that move with what a {@link UIAudio} or {@link UIVideo} is playing: low pitches to the left, high to the right.
 *
 * <pre>{@code
 * UIAudio song = new UIAudio("mymod:music/theme.ogg");
 * page.append(song, new UISpectrum(song));
 * }</pre>
 *
 * <pre>{@code
 * spectrum { height: 48px; color: var(--accent); }
 * }</pre>
 *
 * <ul>
 *   <li>It shows what is heard, so a muted player still moves it and a paused one lets it fall.</li>
 *   <li>It repaints only while something in it moves.</li>
 * </ul>
 */
public class UISpectrum extends UIElement {

    public static final Name NAME = Name.of("spectrum");

    /** A bar and the gap after it, in the element's units. */
    private static final float COLUMN = 4f, BAR = 3f;
    private static final int SAMPLES = 2048;
    /* The pitches the bars cover, on a logarithmic scale */
    private static final double LOWEST = 40, HIGHEST = 16_000, TOP = 24_000;

    private final UIMedia media;
    @Nullable
    private CgMediaAnalyser analyser;
    @Nullable
    private CgMediaPlayer analysed;
    private final float[] bins = new float[SAMPLES / 2];
    private boolean moving;

    public UISpectrum(UIMedia media) {
        super(NAME);
        this.media = media;
        onConnected(() -> {
            UIDocument document = document();
            if (document != null) document.scheduler().every(this, seconds -> {
                read();
            });
        });
    }

    private void read() {
        CgMediaPlayer player = media.playerIfOpen();
        if (player == null) return;
        if (player != analysed) {
            analysed = player;
            analyser = new CgMediaAnalyser(player, SAMPLES);
        }
        analyser.spectrum(bins);
        float most = 0;
        for (float bin : bins) most = Math.max(most, bin);
        // Once more after the last bar has fallen, so it is drawn fallen
        if (most > 0 || moving) repaint();
        moving = most > 0;
    }

    @Override
    public void paintContent(CgUiPaintContext ctx, Box box) {
        float width = box.width(), height = box.height();
        if (width <= 0f || height <= 0f) return;
        CgCanvas out = ctx.canvas();
        int colour = computedStyle().get(StylePropertyRegistry.COLOR);
        int columns = Math.max(1, (int) (width / COLUMN));
        for (int i = 0; i < columns; i++) {
            int from = bin((double) i / columns), to = Math.max(from + 1, bin((double) (i + 1) / columns));
            float strongest = 0;
            for (int at = from; at < to && at < bins.length; at++) strongest = Math.max(strongest, bins[at]);
            float tall = Math.max(1f, strongest * height);
            out.fill(i * COLUMN, height - tall, BAR, tall, colour);
        }
    }

    private int bin(double along) {
        return (int) (LOWEST * Math.pow(HIGHEST / LOWEST, along) / TOP * bins.length);
    }
}
