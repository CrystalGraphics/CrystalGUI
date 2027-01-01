package com.crystalgui.widget.media;

import com.crystalgraphics.api.canvas.CgCanvas;
import com.crystalgraphics.api.vector.CgCornerRadii;
import com.crystalgraphics.api.texture.CgTexture;
import com.crystalgraphics.media.CgMediaPlayer;
import com.crystalgui.core.command.ActionIcons;
import com.crystalgui.render.CgUiPaintContext;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.box.BoxPainter;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.composite.ActionButton;
import com.crystalgui.widget.control.Slider;
import com.crystalgui.widget.svg.SvgElement;
import javax.annotation.Nullable;

/** A {@link UIMedia}'s bar: the timeline with what has come of the file, then play, the volume and the time. */
final class PlayerBar extends MediaBar {

    private final UIMedia media;
    private final UIElement buffered = new UIElement();
    private final Slider volume = new Slider();
    private final Frame frame = new Frame();
    private final ActionButton mute;
    private final ActionButton captions;
    /** While this moves a handle itself. */
    private boolean following;
    private boolean dragging, resume;
    /* Where the handle is in a drag that has not been sought to yet; NaN for nowhere. The press's own seek is made */
    private double wanted = Double.NaN;
    private boolean pressed;

    PlayerBar(UIMedia media) {
        this.media = media;
        ActionButton play = button(MediaCommands.PLAY).icon(ActionIcons.PLAY).whenToggled(ActionIcons.PAUSE, "Pause");
        mute = button(MediaCommands.MUTE).icon(ActionIcons.VOLUME).whenToggled(ActionIcons.MUTED, "Unmute");
        // Drawn in pieces in place of its icon, so the waves and the cross can move
        mute.addClass("media-bar-mute");
        mute.append(new SvgElement("crystalgui:ui/media/speaker.svg").addClass("media-bar-speaker").setHitTest(false));
        ActionButton gear = button(MediaCommands.SETTINGS).icon(ActionIcons.SETTINGS);
        captions = button(MediaCommands.SUBTITLES).icon(ActionIcons.CAPTIONS);
        captions.addClass("media-bar-captions");
        captions.append(new SvgElement("crystalgui:ui/media/captions.svg").addClass("media-bar-cc").setHitTest(false));
        captions.setDisplayed(false);

        buffered.addClass("media-bar-buffered");
        buffered.setHitTest(false);
        track().append(buffered);
        timeline().onDragging.connect(on -> {
            dragging = on;
            stir();
            pressed = on;
            if (!on && !Double.isNaN(wanted)) {
                media.seek(wanted);
                wanted = Double.NaN;
            }
            if (on) {
                resume = media.playing();
                if (resume) media.pause();
            } else if (resume) {
                media.play();
            }
        });
        timeline().onValueChanged.connect(seconds -> {
            if (following) return;
            // A drag seeks as it can (tick): each seek cancels the last, so one a move would show nothing
            if (dragging && !pressed) {
                wanted = seconds;
                return;
            }
            pressed = false;
            wanted = Double.NaN;
            media.seek(seconds);
        });

        volume.addClass("media-bar-volume");
        volume.setRange(0f, 1f);
        volume.onValueChanged.connect(level -> {
            if (!following) media.volume(level);
        });
        volume.onDragging.connect(on -> {
            if (on) MediaChoice.keep(media.volume());
        });

        frame.addClass("media-bar-frame");
        frame.setDisplayed(false);
        peekBox().insertAt(0, frame);

        UIElement sound = group("media-bar-sound", mute, volume);
        // One pill, so the speaker names itself over the middle of it
        mute.tooltip().setCentredOn(sound);
        play.append(new SvgElement("crystalgui:ui/media/replay.svg").addClass("media-bar-replay").setHitTest(false));
        append(track(), buttons(playButton(play)), sound, time(), space(), ends(captions, gear));
        settings(gear, new Playback() {
            @Override
            public boolean loops() {
                return media.loops();
            }

            @Override
            public void loop(boolean on) {
                media.loop(on);
            }

            @Override
            public double speed() {
                return media.speed();
            }

            @Override
            public void speed(double speed) {
                media.speed(speed);
            }

            @Override
            public UIMedia media() {
                return media;
            }
        });
    }

    /** The subtitles' button is there on a video, dimmed with none to show, and on sound once there are some. */
    void subtitles(CgMediaPlayer player) {
        captions.setDisplayed(!player.textTracks().isEmpty() || media instanceof UIVideo);
        captions.setState("on", player.textTrack() >= 0);
    }

    private ActionButton button(String command) {
        return named(ActionButton.command(command).context(media));
    }

    void tick(CgMediaPlayer player, float seconds) {
        double length = player.duration(), now = player.currentTime();
        boolean known = !Double.isNaN(length) && length > 0;
        // The last seek's picture first, and nothing fetched until the handle is let go: the preview shows the rest
        if (dragging && !Double.isNaN(wanted) && !player.seeking() && player.seeksAtOnce(wanted)) {
            media.seek(wanted);
            wanted = Double.NaN;
        }
        following = true;
        float max = known ? (float) length : 1f;
        if (timeline().getMax() != max) timeline().setRange(0f, max);
        if (!dragging) timeline().setValue(known ? glide((float) Math.min(now, length), seconds) : 0f);
        float level = media.isMuted() ? 0f : media.volume();
        if (volume.getValue() != level) volume.setValue(level);
        following = false;
        mute.setState("silent", level <= 0f);
        mute.setState("quiet", level > 0f && level <= 0.5f);
        time((long) (now * 1000), known ? (long) (length * 1000) : length < 0 ? LIVE : -1);
        playing(media.playing() || dragging && resume);
        ended(player.ended() && !(dragging && resume));
        float part = known ? (float) Math.max(0, Math.min(1, player.buffered() / length)) : 0f;
        buffered.layout(l -> l.widthPercent(part * 100f));
        float pointed = peek(dragging, known && !isSettingsOpen());
        if (!Float.isNaN(pointed)) {
            frame.show(player, pointed);
            peekSays(pointed, clock((long) (pointed * 1000), (long) (length * 1000)));
        }
        // Held up for the replay button, and while it is being used
        if (player.ended() || dragging || volume.isHovered()) stir();
        if ("1".equals(volume.variable("--volume-upright")) && mute.isHovered() && mute.tooltip().isShown()) mute.tooltip().hide();
        fade(seconds, false);
    }

    /** The picture at the time pointed at, once the player has made it. */
    private final class Frame extends UIElement {

        private double at;
        @Nullable
        private CgTexture shown;
        @Nullable
        private CgCornerRadii corners;

        void show(CgMediaPlayer player, double seconds) {
            boolean video = player.hasVideo() && player.videoWidth() > 0;
            CgTexture picture = video ? player.thumbnails().at(seconds) : null;
            // No empty box before the first picture is made, or where there is never one
            setDisplayed(picture != null);
            if (picture == null) return;
            at = seconds;
            // The sheet gives the size; the film gives the shape
            setVariable("--frame-ratio", String.valueOf((float) player.videoWidth() / player.videoHeight()));
            if (picture != shown) {
                shown = picture;
                repaint();
            }
        }

        @Override
        public void paintContent(CgUiPaintContext ctx, Box box) {
            CgMediaPlayer player = media.playerIfOpen();
            // Asked again, so a released player's picture is never drawn
            CgTexture picture = player == null ? null : player.thumbnails().at(at);
            if (picture == null) return;
            CgCanvas canvas = ctx.canvas();
            corners = BoxPainter.contentCorners(box, computedStyle(), corners);
            if (corners != null) {
                canvas.save();
                canvas.clip(0, 0, box.width(), box.height(), corners);
            }
            canvas.image(picture, 0, 0, box.width(), box.height());
            if (corners != null) canvas.restore();
        }
    }
}
