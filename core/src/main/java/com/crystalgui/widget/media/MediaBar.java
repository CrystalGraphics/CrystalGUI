package com.crystalgui.widget.media;

import com.crystalgraphics.media.CgMediaChapter;
import com.crystalgui.core.signal.Connection;
import com.crystalgui.style.transition.TransitionSpec;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.input.FocusPolicy;
import com.crystalgui.ui.service.AnchoredPlacement;
import com.crystalgui.widget.composite.ActionButton;
import com.crystalgui.widget.control.Slider;
import com.crystalgui.widget.overlay.Tooltip;
import com.crystalgui.widget.text.UIText;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import javax.annotation.Nullable;

/**
 * The bar something that plays is controlled by: a timeline, and under it its buttons, the time and whatever a subclass
 * adds. It fades out of the way while the pointer is still.
 *
 * <pre>{@code
 * final class TapeBar extends MediaBar {
 *     private final ActionButton play = ActionButton.command("tape.play").icon(ActionIcons.PLAY)
 *             .whenToggled(ActionIcons.PAUSE, "Pause");
 *
 *     TapeBar() {
 *         append(track(), buttons(playButton(play)), time(), space(), ends(gear));
 *         settings(gear, tape);                        // Loop and Playback Speed, behind the gear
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
    /** On the play button once what it plays has ended. */
    public static final String ENDED_STATE = "ended";

    /** While the handle says how far a skip went. */
    public static final String SKIPPING_STATE = "skipping";

    private static final float REST_SECONDS = 2f;

    private final UIElement track = new UIElement();
    private final Slider timeline = new Slider();
    /* Lies along the timeline's line, which ends half a handle short of the track on each side */
    private final UIElement chapterLine = new UIElement();
    private final List<UIElement> marks = new ArrayList<>();
    private final UIText at = new UIText(""), length = new UIText("");
    private ActionButton play;
    private final List<Tooltip> tips = new ArrayList<>();
    private final UIElement jump = new UIElement();
    private final UIText jumped = new UIText("");
    private Connection jumpEnds = Connection.DISCONNECTED;
    /** The seconds the handle is saying, several skips the same way added up. */
    private double skipped;
    /** Where the handle is gliding from after a skip, and for how long it has: negative when it isn't. */
    private float glideFrom, gliding = -1f;
    private float pointerX = Float.NaN, pointerY = Float.NaN;
    private float still;
    private final UIElement peek = new UIElement();
    private final UIText peeked = new UIText("");
    /** The value under the pointer, on the timeline. */
    private float pointed;
    @Nullable
    private MediaSettings settings;
    /** The point the settings open from, and the button that opens them. */
    private final UIElement corner = new UIElement();
    @Nullable
    private ActionButton gear;

    /**
     * What a bar's settings change.
     *
     * <pre>{@code
     * settings(gear, new Playback() {
     *     public boolean loops() { return tape.loops(); }
     *     public void loop(boolean on) { tape.loop(on); }
     *     public double speed() { return tape.speed(); }
     *     public void speed(double speed) { tape.speed(speed); }
     * });
     * }</pre>
     */
    public interface Playback {
        boolean loops();

        void loop(boolean on);

        double speed();

        void speed(double speed);

        /** The sound or film whose subtitles and audio tracks the settings offer too, or null. */
        @Nullable
        default UIMedia media() {
            return null;
        }
    }

    protected MediaBar() {
        addClass(CLASS);
        length.addClass("media-bar-of");
        timeline.addClass("media-bar-timeline");
        timeline.setFocusPolicy(FocusPolicy.NONE);
        track.addClass("media-bar-track");
        chapterLine.addClass("media-bar-chapters").setHitTest(false);
        track.append(timeline);
        track.append(chapterLine);
        peek.addClass("media-bar-peek");
        peek.setHitTest(false);
        peek.append(peeked);
        track.append(peek);
        jump.addClass("media-bar-jump");
        jump.setHitTest(false);
        jump.append(jumped);
        track.append(jump);
        timeline.onMouseMove.attachListener((element, event) ->
                pointed = timeline.valueAt(event.getPosition().x(), event.getPosition().y()), true, false);
    }

    /**
     * Gives the bar its settings panel, which {@code gear} opens over the bar's far end: once, with {@code gear} appended
     * by the caller and its press reaching {@link #toggleSettings}.
     */
    protected final void settings(ActionButton gear, Playback playback) {
        this.gear = gear;
        gear.addClass("media-bar-settings");
        // The cog is its own element, so it turns without the lit pill round it
        gear.append(new UIElement().addClass("media-bar-cog").setHitTest(false));
        corner.addClass("media-bar-menu-anchor");
        corner.setHitTest(false);
        append(corner);
        settings = new MediaSettings(playback);
        settings.setPreferredSide(AnchoredPlacement.Side.TOP, 0f);
        settings.setCrossAlign(AnchoredPlacement.CrossAlign.END);
    }

    /** Opens the settings, or closes them. */
    public final void toggleSettings() {
        if (settings == null) return;
        settings.toggle(corner, gear);
        stir();
    }

    public final boolean isSettingsOpen() {
        return settings != null && settings.isPopoverOpen();
    }

    protected final void closeSettings() {
        if (isSettingsOpen()) settings.hide();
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
        place(peek, value, line);
    }

    /** Centres {@code element} over {@code value}, inside the timeline. */
    private void place(UIElement element, float value, Box line) {
        float width = element.box() == null ? 0f : element.box().width();
        float along = (value - timeline.getMin()) / Math.max(1e-6f, timeline.getMax() - timeline.getMin());
        float left = Math.max(0f, Math.min(line.width() - width, line.padding().left + along * line.contentBoxWidth() - width / 2f));
        element.layout(l -> l.left(left));
    }

    /**
     * Says on the handle that it jumped {@code seconds}, for {@code --skip-hold}: skips the same way while it is said add
     * up.
     */
    public void skipped(double seconds) {
        boolean adds = jumpEnds.isConnected() && Math.signum(seconds) == Math.signum(skipped);
        skipped = adds ? skipped + seconds : seconds;
        long whole = Math.round(Math.abs(skipped));
        say(jumped, (skipped < 0 ? "\u2212" : "+") + whole);
        // The timeline still shows where it was
        glideFrom = timeline.getValue();
        gliding = 0f;
        Box line = timeline.box();
        if (line != null) place(jump, glideFrom, line);
        setState(SKIPPING_STATE, true);
        jumpEnds.disconnect();
        UIDocument document = document();
        if (document != null) {
            jumpEnds = document.scheduler().after(this, seconds("--skip-hold"), () -> {
                jumpEnds = Connection.DISCONNECTED;
                setState(SKIPPING_STATE, false);
            });
        }
        stir();
    }

    /**
     * What the timeline shows this frame for a position of {@code value}: after a skip it eases there over
     * {@code --skip-glide}, {@code seconds} further on each call.
     */
    protected final float glide(float value, float seconds) {
        if (gliding < 0f) return value;
        gliding += seconds;
        float done = gliding / Math.max(1e-3f, seconds("--skip-glide"));
        if (done >= 1f) {
            gliding = -1f;
            return value;
        }
        float left = (1f - done) * (1f - done) * (1f - done);
        return value + (glideFrom - value) * left;
    }

    /** A time the stylesheet gives, or 0. */
    private float seconds(String name) {
        String value = variable(name);
        try {
            return value == null ? 0f : TransitionSpec.parseTime(value.trim(), value) / 1e9f;
        } catch (IllegalArgumentException notATime) {
            return 0f;
        }
    }

    /**
     * Marks where each chapter but the first begins on the timeline; an empty list, or a {@code length} that is not
     * known, takes the marks away.
     *
     * <pre>{@code
     * bar.chapters(player.chapters(), player.duration());
     * }</pre>
     */
    public final void chapters(List<CgMediaChapter> chapters, double length) {
        for (UIElement mark : marks) chapterLine.remove(mark);
        marks.clear();
        if (!(length > 0)) return;
        for (CgMediaChapter chapter : chapters) {
            if (chapter.start() <= 0 || chapter.start() >= length) continue;
            UIElement mark = new UIElement().addClass("media-bar-chapter").setHitTest(false);
            float at = (float) (chapter.start() / length * 100);
            mark.layout(l -> l.leftPercent(at));
            marks.add(mark);
            chapterLine.append(mark);
        }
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

    /** {@code button} naming itself over the timeline, so its tooltip covers neither that nor what is under the bar. */
    protected final ActionButton named(ActionButton button) {
        Tooltip tip = button.tooltip();
        tip.setSide(AnchoredPlacement.Side.TOP).setEdgeOf(track).setWithin(track);
        tip.addClass("media-bar-tooltip");
        tips.add(tip);
        return button;
    }

    /** Puts the buttons' tooltips away, while something the bar opened is where they would be. */
    protected final void hush() {
        for (Tooltip tip : tips) {
            if (tip.isShown() || tip.isShowPending()) tip.hide();
        }
    }

    private final UIElement ends = group("media-bar-ends");

    /**
     * The row's far end, drawn as one piece: {@code children} join what is already in it, in order. Append it once, after
     * {@link #space}.
     *
     * <pre>{@code
     * append(track(), buttons(play), time(), space(), ends(gear));
     * ends(named(fullScreen));      // later, from outside: after the gear
     * }</pre>
     */
    protected final UIElement ends(UIElement... children) {
        ends.append(children);
        return ends;
    }

    protected static UIElement buttons(UIElement... children) {
        return group("media-bar-buttons", children);
    }

    /** What pushes the rest of the row to its far end. */
    protected static UIElement space() {
        return group("media-bar-space");
    }

    /** Where it is, and of how long. */
    protected final UIElement time() {
        UIElement time = group("media-bar-time", at, length);
        // A press switches between what has played and what is left, as a web player's does
        time.onMouseDown.connect(event -> {
            if (event.getButtonId() != 0) return;
            MediaChoice.remaining(!MediaChoice.remaining());
            stir();
            event.stopPropagation();
        });
        return time;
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
        boolean left = total >= 0 && MediaChoice.remaining();
        say(at, left ? "\u2212" + clock(Math.max(0, total - now), total) : clock(now, total));
        say(length, total == LIVE ? "· Live" : total < 0 ? "" : "/ " + clock(total, total));
    }

    protected final void playing(boolean on) {
        if (play != null) play.setState(PLAYING_STATE, on);
    }

    /** Whether what it plays has reached its end, so that playing starts it over: the button says replay. */
    protected final void ended(boolean on) {
        if (play != null) play.setState(ENDED_STATE, on);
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

    /**
     * Each frame: fades once {@code busy}, a hover or a drag has been over for a while. Open settings hold it up, and are
     * kept true here.
     */
    protected final void fade(float seconds, boolean busy) {
        boolean open = isSettingsOpen();
        if (gear != null) gear.setState("open", open);
        if (open) {
            settings.tick();
            hush();
        }
        still = busy || open || isHovered() ? 0f : still + seconds;
        setState(RESTING_STATE, isResting());
        Box line = timeline.box();
        if (line != null && jumpEnds.isConnected()) place(jump, timeline.getValue(), line);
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
