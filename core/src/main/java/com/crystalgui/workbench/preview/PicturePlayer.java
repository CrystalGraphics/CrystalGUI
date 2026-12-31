package com.crystalgui.workbench.preview;

import com.crystalgraphics.media.image.CgImage;
import com.crystalgraphics.media.image.frames.CgImageTimeline;
import com.crystalgui.core.command.ActionIcons;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.input.FocusPolicy;
import com.crystalgui.widget.composite.ActionButton;
import com.crystalgui.widget.control.Slider;
import com.crystalgui.widget.media.MediaBar;
import com.crystalgui.widget.control.TextField;
import com.crystalgui.widget.text.UIText;

import java.util.function.Supplier;

import javax.annotation.Nullable;

/**
 * The controls of a picture that moves, over the bottom of its canvas: play or pause between a frame back and a frame on, the
 * time, a timeline, the frame, which can be typed over, and a video's settings, for looping and speed.
 *
 * <p>Pointing at the timeline shows the frame there, small, over it. While the pointer is still or elsewhere, the controls
 * fade out of the picture's way, playing or paused; a move, a step, or play or pause brings them back.</p>
 */
final class PicturePlayer extends MediaBar {

    /** The small copy is kept this long after the pointer leaves, for its next pass along the timeline. */
    private static final float PEEK_SECONDS = 2f;
    /** The small frame's largest sides. */
    private static final float PEEK_WIDTH = 176f, PEEK_HEIGHT = 132f;
    /** A mark for each frame, while there is this much room between them. */
    private static final float MARK_ROOM = 7f;

    private final PictureCanvas canvas;
    private final UIElement marks = new UIElement();
    private final Slider timeline = timeline();
    private final UIText frames = new UIText("");
    private final TextField frame = new TextField();
    private final ActionButton play;
    private final PictureElement peekPicture = new PictureElement(null);
    /** Another handle on the picture's file, with its own clock: the frame pointed at isn't the one playing. */
    @Nullable
    private Supplier<CgImage> copy;
    /** What the small one was opened for. */
    @Nullable
    private CgImage peekedFrom;
    @Nullable
    private CgImageTimeline marked;
    private float markedWidth;
    private int peekFrame = -1;
    private float unpointed;
    /** The frame it was held at, or -1 while it plays: a change of it was asked for. */
    private int heldAt = -1;
    /** While the timeline is dragged: the picture holds, and plays on after if it did before. */
    private boolean dragging, resume;
    /** While this moves the handle itself. */
    private boolean following;
    private boolean typing;

    PicturePlayer(PictureCanvas canvas) {
        this.canvas = canvas;
        addClass("picture-player");
        play = button(PictureCommands.PLAY, ActionIcons.PLAY).whenToggled(ActionIcons.PAUSE, "Pause");
        // In a video's order: play, then the steps back and on
        UIElement buttons = buttons(playButton(play),
                button(PictureCommands.PREVIOUS_FRAME, ActionIcons.PREVIOUS_FRAME).holdToRepeat(),
                button(PictureCommands.NEXT_FRAME, ActionIcons.NEXT_FRAME).holdToRepeat());
        UIElement time = time();

        // The picture has the keys: a frame back and a frame on, where a slider's arrows go a hundredth
        timeline.onDragging.connect(this::dragged);
        timeline.onValueChanged.connect(this::go);
        marks.addClass("picture-player-marks");
        marks.setHitTest(false);
        peekBox().insertAt(0, peekPicture);
        track().insertAt(1, marks);

        frame.addClass("picture-player-frame");
        frame.setMode(TextField.Mode.INTEGER);
        frame.onSubmit.connect(typed -> {
            CgImageTimeline times = canvas.image() == null ? null : canvas.image().timeline();
            if (times == null) return;
            int chosen = (int) Math.max(1, Math.min(times.count(), frame.getNumber(1)));
            canvas.image().playback().seek(times.startMs(chosen - 1));
            UIDocument window = document();
            if (window != null) window.focus().requestPointerFocus(canvas);
        });
        frames.addClass("media-bar-of");

        ActionButton gear = button(PictureCommands.SETTINGS, ActionIcons.SETTINGS);
        append(track(), buttons, time, space(), group("picture-player-frames", frame, frames), ends(gear));
        settings(gear, new Playback() {
            @Override
            public boolean loops() {
                return canvas.image() != null && canvas.image().loops();
            }

            @Override
            public void loop(boolean on) {
                if (canvas.image() != null) canvas.image().loop(on);
            }

            @Override
            public double speed() {
                return canvas.image() == null ? 1 : canvas.image().playback().speed();
            }

            @Override
            public void speed(double speed) {
                if (canvas.image() != null) canvas.image().playback().speed(speed);
            }
        });
        canvas.settings = this::toggleSettings;
        setDisplayed(false);
    }

    private ActionButton button(String command, String icon) {
        return named(ActionButton.command(command).icon(icon).context(canvas));
    }

    /** What opens the picture again, for the small frame over the timeline, or null for a drawing. */
    void peeksWith(@Nullable Supplier<CgImage> copy) {
        this.copy = copy;
        closePeek();
    }

    /** To the frame at {@code ms}, whole: a press between two of them is on the one before it. */
    private void go(float ms) {
        if (following || canvas.image() == null || canvas.image().timeline() == null) return;
        CgImageTimeline times = canvas.image().timeline();
        int start = times.startMs(times.frameAt((long) ms));
        canvas.image().playback().seek(start);
        following = true;
        timeline.setValue(start);
        following = false;
    }

    private void dragged(boolean on) {
        CgImage image = canvas.image();
        dragging = on;
        stir();
        if (image == null) return;
        if (on) {
            resume = PictureCommands.plays(canvas);
            image.playback().pause();
        } else if (resume) {
            image.playback().play();
        }
    }

    /** Each frame. */
    void tick(float seconds) {
        boolean moves = PictureCommands.moves(canvas);
        if (isDisplayed() != moves) setDisplayed(moves);
        if (!moves) {
            setState(RESTING_STATE, false);
            stir();
            closePeek();
            closeSettings();
            return;
        }
        CgImage image = canvas.image();
        CgImageTimeline times = image.timeline();
        long total = Math.max(1, times.totalMs()), position = image.playback().positionMs();
        long now = PictureCommands.ended(canvas) ? total - 1 : position % total;
        int last = times.startMs(times.count() - 1);
        following = true;
        if (timeline.getMax() != last) timeline.setRange(0f, last);
        if (!dragging) timeline.setValue(Math.min(now, last));
        following = false;
        time(now, total);
        playing(PictureCommands.plays(canvas) || dragging && resume);
        number(times);
        mark(times);
        peek(times, seconds);

        int held = PictureCommands.plays(canvas) ? -1 : PictureCommands.frameOf(canvas);
        if (held != heldAt) stir();
        heldAt = held;
        fade(seconds, dragging || typing);
    }

    /** The frame it is at, until somebody types there: it holds still for them. */
    private void number(CgImageTimeline times) {
        boolean focused = frame.isFocused();
        if (focused && !typing) {
            canvas.image().playback().pause();
            frame.selectAll();
        }
        typing = focused;
        String count = String.valueOf(times.count()), now = String.valueOf(PictureCommands.frameOf(canvas) + 1);
        if (!typing && !now.equals(frame.getText())) frame.setText(now);
        if (say(frames, "/ " + count)) {
            frame.setRange(1, times.count());
            frame.setMaxLength(count.length());
            frame.getStyle().setInlineVariable("--digits", count.length() + "ch");
        }
    }

    /** Where each frame starts, on a film short enough to tell them apart. */
    private void mark(CgImageTimeline times) {
        float width = track().box() == null ? 0f : track().box().width();
        if (times == marked && width == markedWidth) return;
        marked = times;
        markedWidth = width;
        marks.removeAll();
        if (width / times.count() < MARK_ROOM) return;
        float last = Math.max(1, times.startMs(times.count() - 1));
        for (int i = 1; i < times.count() - 1; i++) {
            UIElement mark = new UIElement();
            float along = times.startMs(i) / last * 100f;
            mark.layout(l -> l.leftPercent(along));
            marks.append(mark);
        }
    }

    private void peek(CgImageTimeline times, float seconds) {
        float ms = peek(dragging, copy != null && !isSettingsOpen());
        unpointed = Float.isNaN(ms) ? unpointed + seconds : 0f;
        if (unpointed > PEEK_SECONDS) closePeek();
        if (Float.isNaN(ms)) return;
        if (peekedFrom != canvas.image()) openPeek();
        int shown = times.frameAt((long) ms);
        if (shown != peekFrame) {
            peekFrame = shown;
            peekPicture.image().playback().seek(times.startMs(shown));
            peekPicture.repaint();
        }
        peekSays(ms, "Frame " + (shown + 1));
    }

    private void openPeek() {
        closePeek();
        CgImage small = copy.get();
        small.playback().pause();
        peekedFrom = canvas.image();
        peekPicture.show(null, small);
        float w = canvas.pictureWidth(), h = canvas.pictureHeight(), scale = Math.min(PEEK_WIDTH / w, PEEK_HEIGHT / h);
        peekPicture.layout(l -> l.width(w * scale).height(h * scale));
    }

    /** Lets go of the small copy. */
    void closePeek() {
        if (peekedFrom == null) return;
        peekedFrom = null;
        peekFrame = -1;
        peekPicture.show(null, null);
    }
}
