package com.crystalgui.workbench.preview;

import com.crystalgraphics.media.image.CgImage;
import com.crystalgraphics.media.image.frames.CgImageTimeline;
import com.crystalgui.core.command.ActionIcons;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.input.FocusPolicy;
import com.crystalgui.widget.composite.ActionButton;
import com.crystalgui.widget.control.Slider;
import com.crystalgui.widget.control.TextField;
import com.crystalgui.widget.overlay.ContextMenu;
import com.crystalgui.widget.text.UIText;

import java.util.Locale;
import java.util.function.Supplier;

import javax.annotation.Nullable;

/**
 * The controls of a picture that moves, over the bottom of its canvas: play or pause between a frame back and a frame on, the
 * time, a timeline, the frame, which can be typed over, the speed, and whether it loops.
 *
 * <p>Pointing at the timeline shows the frame there, small, over it. While the pointer is still or elsewhere, the controls
 * fade out of the picture's way, playing or paused; a move, a step, or play or pause brings them back.</p>
 */
final class PicturePlayer extends UIElement {

    static final String CLASS = "picture-player";
    /** Faded away. */
    static final String RESTING_STATE = "resting";
    /** The play button's, while a press pauses. */
    static final String PLAYING_STATE = "playing";

    private static final float REST_SECONDS = 2f;
    /** The small copy is kept this long after the pointer leaves, for its next pass along the timeline. */
    private static final float PEEK_SECONDS = 2f;
    /** The small frame's largest sides. */
    private static final float PEEK_WIDTH = 176f, PEEK_HEIGHT = 132f;
    /** A mark for each frame, while there is this much room between them. */
    private static final float MARK_ROOM = 7f;

    private final PictureCanvas canvas;
    private final UIElement track = new UIElement(), marks = new UIElement(), peek = new UIElement();
    private final Slider timeline = new Slider();
    private final UIText at = new UIText(""), length = new UIText(""), frames = new UIText(""), peeked = new UIText("");
    private final TextField frame = new TextField();
    private final ActionButton play, loop, speed;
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
    /** The value under the pointer, on the timeline. */
    private float pointer;
    private float pointerX = Float.NaN, pointerY = Float.NaN;
    private float unpointed;
    private float still;
    /** The frame it was held at, or -1 while it plays: a change of it was asked for. */
    private int heldAt = -1;
    /** While the timeline is dragged: the picture holds, and plays on after if it did before. */
    private boolean dragging, resume;
    /** While this moves the handle itself. */
    private boolean following;
    private boolean typing;

    PicturePlayer(PictureCanvas canvas) {
        this.canvas = canvas;
        addClass(CLASS);
        // Drawn by the sheet, which turns one shape into the other: these name what it does
        play = button(PictureCommands.PLAY, ActionIcons.PLAY).whenToggled(ActionIcons.PAUSE, "Pause");
        play.addClass("picture-player-play");
        play.append(new UIElement().addClass("picture-player-mark").setHitTest(false));
        UIElement buttons = group("picture-player-buttons", button(PictureCommands.PREVIOUS_FRAME, ActionIcons.PREVIOUS_FRAME),
                play, button(PictureCommands.NEXT_FRAME, ActionIcons.NEXT_FRAME));

        length.addClass("picture-player-of");
        UIElement time = group("picture-player-time", at, length);

        timeline.addClass("picture-player-timeline");
        // The picture has the keys: a frame back and a frame on, where a slider's arrows go a hundredth
        timeline.setFocusPolicy(FocusPolicy.NONE);
        timeline.onDragging.connect(this::dragged);
        timeline.onValueChanged.connect(this::go);
        timeline.onMouseMove.attachListener((element, event) ->
                pointer = timeline.valueAt(event.getPosition().x(), event.getPosition().y()), true, false);
        marks.addClass("picture-player-marks");
        marks.setHitTest(false);
        peek.addClass("picture-player-peek");
        peek.setHitTest(false);
        peek.append(peekPicture, peeked);
        track.addClass("picture-player-track");
        track.append(timeline, marks, peek);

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
        frames.addClass("picture-player-of");

        speed = ActionButton.menu("Speed", () -> ContextMenu.of(PictureCommands.SPEED_MENU).styled("picture-player-menu")).context(canvas);
        speed.addClass("picture-player-speed");
        // The mark would sit on its text
        speed.setDropdownMark(false);
        speed.onMouseScroll.connect(event -> {
            if (canvas.image() == null) return;
            canvas.image().playback().speed(PictureCommands.speedStep(canvas.image().playback().speed(), event.getScroll()));
            event.preventDefault();
        });
        loop = button(PictureCommands.LOOP, ActionIcons.LOOP);
        append(buttons, time, track, group("picture-player-frames", frame, frames), speed, loop);
        setDisplayed(false);
    }

    private static UIElement group(String name, UIElement... children) {
        UIElement group = new UIElement();
        group.addClass(name);
        group.append(children);
        return group;
    }

    private ActionButton button(String command, String icon) {
        return ActionButton.command(command).icon(icon).context(canvas);
    }

    /** What opens the picture again, for the small frame over the timeline, or null for a drawing. */
    void peeksWith(@Nullable Supplier<CgImage> copy) {
        this.copy = copy;
        closePeek();
    }

    /** The pointer is here, over the preview: said every frame, moved or not. */
    void pointerAt(float x, float y) {
        if (x == pointerX && y == pointerY) return;
        pointerX = x;
        pointerY = y;
        still = 0f;
    }

    /** The pointer left the preview. */
    void rest() {
        still = REST_SECONDS;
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
        still = 0f;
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
            closePeek();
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
        say(at, clock(now, total));
        say(length, "/ " + clock(total, total));
        play.setState(PLAYING_STATE, PictureCommands.plays(canvas) || dragging && resume);
        loop.setState(PreviewSplit.SELECTED_STATE, image.loops());
        String fast = PictureCommands.speedName(image.playback().speed());
        if (!fast.equals(speed.getText())) speed.setText(fast);
        number(times);
        mark(times);
        peek(times, seconds);

        boolean busy = isHovered() || dragging || typing || speed.isMenuOpen();
        int held = PictureCommands.plays(canvas) ? -1 : PictureCommands.frameOf(canvas);
        still = busy || held != heldAt ? 0f : still + seconds;
        heldAt = held;
        setState(RESTING_STATE, still > REST_SECONDS);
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
        float width = track.box() == null ? 0f : track.box().width();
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
        boolean pointed = copy != null && (timeline.isHovered() || dragging);
        peek.setState("shown", pointed);
        unpointed = pointed ? 0f : unpointed + seconds;
        if (unpointed > PEEK_SECONDS) closePeek();
        Box line = timeline.box();
        if (!pointed || line == null) return;
        if (peekedFrom != canvas.image()) openPeek();
        float ms = dragging ? timeline.getValue() : pointer;
        int shown = times.frameAt((long) ms);
        if (shown != peekFrame) {
            peekFrame = shown;
            peekPicture.image().playback().seek(times.startMs(shown));
            peekPicture.repaint();
            peeked.setText("Frame " + (shown + 1));
        }
        float width = peek.box() == null ? 0f : peek.box().width(), along = ms / Math.max(1f, timeline.getMax());
        float left = Math.max(0f, Math.min(line.width() - width, line.padding().left + along * line.contentBoxWidth() - width / 2f));
        peek.layout(l -> l.left(left));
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

    private static boolean say(UIText label, String text) {
        if (text.equals(label.getText())) return false;
        label.setText(text);
        return true;
    }

    /** Hundredths for a short one, where they are most of what changes. */
    private static String clock(long ms, long total) {
        return total < 10_000 ? String.format(Locale.ROOT, "%d.%02ds", ms / 1000, ms % 1000 / 10)
                : String.format(Locale.ROOT, "%d:%02d", ms / 60_000, ms / 1000 % 60);
    }
}
