package com.crystalgui.widget.media;

import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.input.FocusPolicy;
import com.crystalgui.widget.composite.ActionButton;
import com.crystalgui.widget.control.Slider;
import com.crystalgui.widget.text.UIText;

import java.util.Locale;

/**
 * The bar something that plays is controlled by: its buttons, the time, a timeline, and whatever a subclass adds at the
 * end. It fades out of the way while the pointer is still.
 *
 * <pre>{@code
 * final class TapeBar extends MediaBar {
 *     private final ActionButton play = ActionButton.command("tape.play").icon(ActionIcons.PLAY)
 *             .whenToggled(ActionIcons.PAUSE, "Pause");
 *
 *     TapeBar() {
 *         append(buttons(playButton(play)), time(), track(), loopButton);
 *         timeline().setRange(0f, tape.length());
 *     }
 *
 *     void tick(float seconds) {                       // each frame
 *         time(tape.position(), tape.length());
 *         playing(tape.plays());
 *         fade(seconds, tape.isBusy());
 *     }
 * }
 * }</pre>
 *
 * <p>The owner says where the pointer is with {@link #pointerAt} and {@link #rest}.</p>
 */
public class MediaBar extends UIElement {

    public static final String CLASS = "media-bar";
    /** Faded away. */
    public static final String RESTING_STATE = "resting";
    /** The play button's, while a press pauses. */
    public static final String PLAYING_STATE = "playing";

    private static final float REST_SECONDS = 2f;

    private final UIElement track = new UIElement();
    private final Slider timeline = new Slider();
    private final UIText at = new UIText(""), length = new UIText("");
    private ActionButton play;
    private float pointerX = Float.NaN, pointerY = Float.NaN;
    private float still;
    private final UIElement peek = new UIElement();
    private final UIText peeked = new UIText("");
    /** The value under the pointer, on the timeline. */
    private float pointed;

    protected MediaBar() {
        addClass(CLASS);
        length.addClass("media-bar-of");
        timeline.addClass("media-bar-timeline");
        timeline.setFocusPolicy(FocusPolicy.NONE);
        track.addClass("media-bar-track");
        track.append(timeline);
        peek.addClass("media-bar-peek");
        peek.setHitTest(false);
        peek.append(peeked);
        track.append(peek);
        timeline.onMouseMove.attachListener((element, event) ->
                pointed = timeline.valueAt(event.getPosition().x(), event.getPosition().y()), true, false);
    }

    /** The box over the timeline saying what is pointed at. Anything more it shows goes before its words. */
    protected final UIElement peekBox() {
        return peek;
    }

    /**
     * Shows that box while the timeline is pointed at or dragged; each frame, then {@link #peekSays}.
     *
     * <pre>{@code
     * float value = peek(dragging, known);
     * if (!Float.isNaN(value)) peekSays(value, clock((long) (value * 1000), total));
     * }</pre>
     *
     * @return the value pointed at, or NaN where the box is away
     */
    protected final float peek(boolean dragging, boolean available) {
        boolean shown = available && (dragging || timeline.isHovered());
        peek.setState("shown", shown);
        return !shown ? Float.NaN : dragging ? timeline.getValue() : pointed;
    }

    /** What the box says, placing it over {@code value} and inside the timeline. */
    protected final void peekSays(float value, String text) {
        say(peeked, text);
        Box line = timeline.box();
        if (line == null) return;
        float width = peek.box() == null ? 0f : peek.box().width();
        float along = (value - timeline.getMin()) / Math.max(1e-6f, timeline.getMax() - timeline.getMin());
        float left = Math.max(0f, Math.min(line.width() - width, line.padding().left + along * line.contentBoxWidth() - width / 2f));
        peek.layout(l -> l.left(left));
    }

    public final Slider timeline() {
        return timeline;
    }

    /** What holds the timeline: what is drawn over it goes in here. */
    public final UIElement track() {
        return track;
    }

    /** {@code button} as the one drawn large, its shape turning between play and pause. */
    protected final ActionButton playButton(ActionButton button) {
        play = button;
        button.addClass("media-bar-play");
        button.append(new UIElement().addClass("media-bar-mark").setHitTest(false));
        return button;
    }

    protected static UIElement buttons(UIElement... children) {
        return group("media-bar-buttons", children);
    }

    /** Where it is, and of how long. */
    protected final UIElement time() {
        return group("media-bar-time", at, length);
    }

    protected static UIElement group(String name, UIElement... children) {
        UIElement group = new UIElement();
        group.addClass(name);
        group.append(children);
        return group;
    }

    /** A total for a stream that has no end, as it is broadcast. */
    protected static final long LIVE = -2;

    /** Both in milliseconds; a negative total is one not known, or {@link #LIVE}. */
    protected final void time(long now, long total) {
        say(at, clock(now, total));
        say(length, total == LIVE ? "· Live" : total < 0 ? "" : "/ " + clock(total, total));
    }

    protected final void playing(boolean on) {
        if (play != null) play.setState(PLAYING_STATE, on);
    }

    /** The pointer is here, over what the bar controls: said every frame, moved or not. */
    public void pointerAt(float x, float y) {
        if (x == pointerX && y == pointerY) return;
        pointerX = x;
        pointerY = y;
        stir();
    }

    /** The pointer left. */
    public void rest() {
        still = REST_SECONDS;
    }

    /** Brings it back: something was done. */
    public void stir() {
        still = 0f;
    }

    public final boolean isResting() {
        return still > REST_SECONDS;
    }

    /** Each frame: fades once {@code busy}, a hover or a drag has been over for a while. */
    protected final void fade(float seconds, boolean busy) {
        still = busy || isHovered() ? 0f : still + seconds;
        setState(RESTING_STATE, isResting());
    }

    protected static boolean say(UIText label, String text) {
        if (text.equals(label.getText())) return false;
        label.setText(text);
        return true;
    }

    /** {@code 0.5×}, {@code 1×}. */
    public static String speedName(double speed) {
        return (speed == Math.rint(speed) ? String.valueOf((long) speed) : String.valueOf(speed)) + "×";
    }

    /** Hundredths for a short one, where they are most of what changes; hours once there are any. */
    public static String clock(long ms, long total) {
        if (total >= 0 && total < 10_000) return String.format(Locale.ROOT, "%d.%02ds", ms / 1000, ms % 1000 / 10);
        if (Math.max(ms, total) >= 3_600_000) {
            return String.format(Locale.ROOT, "%d:%02d:%02d", ms / 3_600_000, ms / 60_000 % 60, ms / 1000 % 60);
        }
        return String.format(Locale.ROOT, "%d:%02d", ms / 60_000, ms / 1000 % 60);
    }
}
