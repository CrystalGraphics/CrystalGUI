package com.crystalgui.widget.media;

import com.crystalgraphics.api.canvas.CgCanvas;
import com.crystalgraphics.api.vector.CgCornerRadii;
import com.crystalgraphics.api.texture.CgTexture;
import com.crystalgraphics.media.CgMediaPlayer;
import com.crystalgraphics.media.CgMediaThumbnails;
import com.crystalgui.core.command.ActionIcons;
import com.crystalgui.render.CgUiPaintContext;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.box.BoxPainter;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.service.AnchoredPlacement;
import com.crystalgui.widget.composite.ActionButton;
import com.crystalgui.widget.control.Slider;
import javax.annotation.Nullable;

/** A {@link UIMedia}'s bar: the timeline with what has come of the file, then play, the skips, the volume and the time. */
final class PlayerBar extends MediaBar {

    private final UIMedia media;
    private final UIElement buffered = new UIElement();
    private final Slider volume = new Slider();
    private final Frame frame = new Frame();
    private final ActionButton mute, gear;
    private final MediaSettings settings;
    /** What the settings open over. */
    private final UIElement corner = new UIElement();
    /** While this moves a handle itself. */
    private boolean following;
    private boolean dragging, resume;
    private String shownSpeaker = ActionIcons.VOLUME;

    PlayerBar(UIMedia media) {
        this.media = media;
        ActionButton play = button(MediaCommands.PLAY).icon(ActionIcons.PLAY).whenToggled(ActionIcons.PAUSE, "Pause");
        mute = button(MediaCommands.MUTE).icon(ActionIcons.VOLUME).whenToggled(ActionIcons.MUTED, "Unmute");
        settings = new MediaSettings(media);
        gear = button(MediaCommands.SETTINGS).icon(ActionIcons.SETTINGS);
        gear.addClass("media-bar-settings");

        buffered.addClass("media-bar-buffered");
        buffered.setHitTest(false);
        track().append(buffered);
        timeline().onDragging.connect(on -> {
            dragging = on;
            stir();
            if (on) {
                resume = media.playing();
                if (resume) media.pause();
            } else if (resume) {
                media.play();
            }
        });
        timeline().onValueChanged.connect(seconds -> {
            if (!following) media.seek(seconds);
        });

        volume.addClass("media-bar-volume");
        volume.setRange(0f, 1f);
        volume.onValueChanged.connect(level -> {
            if (!following) media.volume(level);
        });

        frame.addClass("media-bar-frame");
        frame.setDisplayed(false);
        peekBox().insertAt(0, frame);

        ActionButton back = button(MediaCommands.BACK).icon(ActionIcons.SKIP_BACK);
        ActionButton forward = button(MediaCommands.FORWARD).icon(ActionIcons.SKIP_FORWARD);
        append(track(), buttons(playButton(play), back, forward), group("media-bar-sound", mute, volume), time(), space(),
                gear);
        corner.addClass("media-bar-menu-anchor");
        corner.setHitTest(false);
        append(corner);
        settings.setPreferredSide(AnchoredPlacement.Side.TOP, 0f);
        settings.setCrossAlign(AnchoredPlacement.CrossAlign.END);
    }

    void toggleSettings() {
        settings.toggle(corner, gear);
        stir();
    }

    private ActionButton button(String command) {
        return named(ActionButton.command(command).context(media));
    }

    void tick(CgMediaPlayer player, float seconds) {
        double length = player.duration(), now = player.currentTime();
        boolean known = !Double.isNaN(length) && length > 0;
        following = true;
        float max = known ? (float) length : 1f;
        if (timeline().getMax() != max) timeline().setRange(0f, max);
        if (!dragging) timeline().setValue(known ? glide((float) Math.min(now, length), seconds) : 0f);
        float level = media.isMuted() ? 0f : media.volume();
        if (volume.getValue() != level) volume.setValue(level);
        following = false;
        String speaker = speaker(level);
        if (!speaker.equals(shownSpeaker)) mute.icon(shownSpeaker = speaker);
        time((long) (now * 1000), known ? (long) (length * 1000) : length < 0 ? LIVE : -1);
        playing(media.playing() || dragging && resume);
        float part = known ? (float) Math.max(0, Math.min(1, player.buffered() / length)) : 0f;
        buffered.layout(l -> l.widthPercent(part * 100f));
        float pointed = peek(dragging, known && !settings.isPopoverOpen());
        if (!Float.isNaN(pointed)) {
            frame.show(player, pointed);
            peekSays(pointed, clock((long) (pointed * 1000), (long) (length * 1000)));
        }
        // Held up while there is nothing else to look at, or it is being used
        if (!media.playing() || dragging || volume.isHovered()) stir();
        settings.tick();
        if (settings.isPopoverOpen()) hush();
        fade(seconds, settings.isPopoverOpen());
    }

    /** More waves the louder, in thirds; crossed out with no sound at all. */
    private static String speaker(float level) {
        if (level <= 0f) return ActionIcons.MUTED;
        if (level <= 1f / 3f) return ActionIcons.VOLUME_LOW;
        return level <= 2f / 3f ? ActionIcons.VOLUME_MEDIUM : ActionIcons.VOLUME;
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
            setDisplayed(video);
            if (!video) return;
            at = seconds;
            CgMediaThumbnails thumbnails = player.thumbnails();
            // The sheet gives the width; the film gives the shape
            Box box = box();
            if (box != null) {
                float height = box.width() * player.videoHeight() / player.videoWidth();
                layout(l -> l.height(height));
            }
            CgTexture picture = thumbnails.at(seconds);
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
