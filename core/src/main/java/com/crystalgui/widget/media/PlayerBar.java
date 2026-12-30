package com.crystalgui.widget.media;

import com.crystalgraphics.media.CgMediaPlayer;
import com.crystalgui.core.command.ActionIcons;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.composite.ActionButton;
import com.crystalgui.widget.control.Slider;
import com.crystalgui.widget.overlay.ContextMenu;

/** A {@link UIMedia}'s bar: play, the time, the timeline with what has come of the file, the volume and looping. */
final class PlayerBar extends MediaBar {

    private final UIMedia media;
    private final UIElement buffered = new UIElement();
    private final Slider volume = new Slider();
    private final ActionButton mute, loop, speed, tracks;
    /** While this moves a handle itself. */
    private boolean following;
    private boolean dragging, resume;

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
        tracks.setText("CC");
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
        time((long) (now * 1000), known ? (long) (length * 1000) : -1);
        playing(media.playing() || dragging && resume);
        loop.setState("selected", media.loops());
        tracks.setDisplayed(!player.textTracks().isEmpty() || player.audioTracks().size() > 1);
        tracks.setState("selected", player.textTrack() >= 0);
        String fast = speedName(media.speed());
        if (!fast.equals(speed.getText())) speed.setText(fast);
        float part = known ? (float) Math.max(0, Math.min(1, player.buffered() / length)) : 0f;
        buffered.layout(l -> l.widthPercent(part * 100f));
        float pointed = peek(dragging, known);
        if (!Float.isNaN(pointed)) peekSays(pointed, clock((long) (pointed * 1000), (long) (length * 1000)));
        // Held up while there is nothing else to look at, or it is being used
        if (!media.playing() || dragging || volume.isHovered()) stir();
        fade(seconds, speed.isMenuOpen());
    }
}
