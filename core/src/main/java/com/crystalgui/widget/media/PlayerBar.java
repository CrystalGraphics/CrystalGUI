package com.crystalgui.widget.media;

import com.crystalgraphics.api.texture.CgTexture;
import com.crystalgraphics.media.CgMediaPlayer;
import com.crystalgraphics.media.CgMediaThumbnails;
import com.crystalgui.core.command.ActionIcons;
import com.crystalgui.render.CgUiPaintContext;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.composite.ActionButton;
import com.crystalgui.widget.control.Slider;
import com.crystalgui.widget.overlay.ContextMenu;
import javax.annotation.Nullable;

/** A {@link UIMedia}'s bar: play, the time, the timeline with what has come of the file, the volume and looping. */
final class PlayerBar extends MediaBar {

    private final UIMedia media;
    private final UIElement buffered = new UIElement();
    private final Slider volume = new Slider();
    private final Frame frame = new Frame();
    private final ActionButton mute, loop, speed, tracks;
    /** While this moves a handle itself. */
    private boolean following;
    private boolean dragging, resume;
    private String shownSpeaker = ActionIcons.VOLUME;

    PlayerBar(UIMedia media) {
        this.media = media;
        ActionButton play = button(MediaCommands.PLAY).icon(ActionIcons.PLAY).whenToggled(ActionIcons.PAUSE, "Pause");
        mute = button(MediaCommands.MUTE).icon(ActionIcons.VOLUME).whenToggled(ActionIcons.MUTED, "Unmute");
        loop = button(MediaCommands.LOOP).icon(ActionIcons.LOOP);

        speed = ActionButton.menu("Speed", () -> ContextMenu.of(MediaCommands.SPEED_MENU).styled("media-bar-menu")).context(media);
        speed.addClass("media-bar-speed");
        // The mark would sit on its text
        speed.setDropdownMark(false);

        tracks = ActionButton.menu("Subtitles and Audio", () -> ContextMenu.of(MediaCommands.TRACKS_MENU).styled("media-bar-menu")).context(media);
        tracks.addClass("media-bar-tracks");
        tracks.setDropdownMark(false);
        tracks.icon(ActionIcons.CAPTIONS);
        tracks.setDisplayed(false);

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

        append(buttons(playButton(play)), time(), track(), group("media-bar-sound", mute, volume), tracks, speed, loop);
    }

    private ActionButton button(String command) {
        return ActionButton.command(command).context(media);
    }

    void tick(CgMediaPlayer player, float seconds) {
        double length = player.duration(), now = player.currentTime();
        boolean known = !Double.isNaN(length) && length > 0;
        following = true;
        float max = known ? (float) length : 1f;
        if (timeline().getMax() != max) timeline().setRange(0f, max);
        if (!dragging) timeline().setValue(known ? (float) Math.min(now, length) : 0f);
        float level = media.isMuted() ? 0f : media.volume();
        if (volume.getValue() != level) volume.setValue(level);
        following = false;
        String speaker = speaker(level);
        if (!speaker.equals(shownSpeaker)) mute.icon(shownSpeaker = speaker);
        time((long) (now * 1000), known ? (long) (length * 1000) : length < 0 ? LIVE : -1);
        playing(media.playing() || dragging && resume);
        loop.setState("selected", media.loops());
        tracks.setDisplayed(!player.textTracks().isEmpty() || player.audioTracks().size() > 1);
        tracks.setState("selected", player.textTrack() >= 0);
        String fast = speedName(media.speed());
        if (!fast.equals(speed.getText())) speed.setText(fast);
        float part = known ? (float) Math.max(0, Math.min(1, player.buffered() / length)) : 0f;
        buffered.layout(l -> l.widthPercent(part * 100f));
        float pointed = peek(dragging, known);
        if (!Float.isNaN(pointed)) {
            frame.show(player, pointed);
            peekSays(pointed, clock((long) (pointed * 1000), (long) (length * 1000)));
        }
        // Held up while there is nothing else to look at, or it is being used
        if (!media.playing() || dragging || volume.isHovered()) stir();
        fade(seconds, speed.isMenuOpen());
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
            if (picture != null) ctx.canvas().image(picture, 0, 0, box.width(), box.height());
        }
    }
}
