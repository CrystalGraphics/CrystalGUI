package com.crystalgui.workbench.preview;

import com.crystalgraphics.image.CgImage;
import com.crystalgraphics.image.CgImageTimeline;
import com.crystalgui.core.command.ActionIcons;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.composite.ActionButton;
import com.crystalgui.widget.control.Slider;
import com.crystalgui.widget.text.UIText;

import java.util.Locale;

/**
 * The controls of a picture that moves, over the bottom of its canvas: from the start, a frame back, play or pause, a frame
 * on, and a timeline to drag along between the time it is at and how long it lasts.
 *
 * <p>While it plays and the pointer is still, they fade out of the picture's way.</p>
 */
final class PicturePlayer extends UIElement {

    static final String CLASS = "picture-player";
    /** Faded away. */
    static final String RESTING_STATE = "resting";

    private static final float REST_SECONDS = 2f;

    private final PictureCanvas canvas;
    private final Slider timeline = new Slider();
    private final UIText at = new UIText(""), length = new UIText("");
    private float still;
    /** While the timeline is dragged: the picture holds, and plays on after if it did before. */
    private boolean dragging, resume;
    /** While this moves the handle itself. */
    private boolean following;

    PicturePlayer(PictureCanvas canvas) {
        this.canvas = canvas;
        addClass(CLASS);
        UIElement buttons = new UIElement();
        buttons.addClass("picture-player-buttons");
        ActionButton play = button(PictureCommands.PLAY, ActionIcons.PLAY).whenToggled(ActionIcons.PAUSE, "Pause");
        play.addClass("picture-player-play");
        buttons.append(button(PictureCommands.RESTART, ActionIcons.FROM_START), button(PictureCommands.PREVIOUS_FRAME, ActionIcons.PREVIOUS_FRAME),
                play, button(PictureCommands.NEXT_FRAME, ActionIcons.NEXT_FRAME));
        at.addClass("picture-player-time");
        length.addClass("picture-player-time");
        timeline.addClass("picture-player-timeline");
        timeline.onDragging.connect(this::dragged);
        timeline.onValueChanged.connect(ms -> {
            if (!following && canvas.image() != null) canvas.image().playback().seek((long) (float) ms);
        });
        append(buttons, at, timeline, length);
        setDisplayed(false);
    }

    private ActionButton button(String command, String icon) {
        return ActionButton.command(command).icon(icon).context(canvas);
    }

    /** The pointer moved over the preview. */
    void stir() {
        still = 0f;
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
        if (!moves) return;
        CgImageTimeline times = canvas.image().timeline();
        long total = Math.max(1, times.totalMs()), position = canvas.image().playback().positionMs();
        long now = PictureCommands.ended(canvas) ? total - 1 : position % total;
        following = true;
        if (timeline.getMax() != total - 1) timeline.setRange(0f, total - 1);
        if (!dragging) timeline.setValue(now);
        following = false;
        say(at, now, total);
        say(length, total, total);

        still = isHovered() || dragging || !PictureCommands.plays(canvas) ? 0f : still + seconds;
        setState(RESTING_STATE, still > REST_SECONDS);
    }

    /** Hundredths for a short one, where they are most of what changes. */
    private static void say(UIText label, long ms, long total) {
        String text = total < 10_000 ? String.format(Locale.ROOT, "%d.%02ds", ms / 1000, ms % 1000 / 10)
                : String.format(Locale.ROOT, "%d:%02d", ms / 60_000, ms / 1000 % 60);
        if (!text.equals(label.getText())) label.setText(text);
    }
}
