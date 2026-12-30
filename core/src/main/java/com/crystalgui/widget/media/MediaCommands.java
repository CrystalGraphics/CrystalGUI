package com.crystalgui.widget.media;

import com.crystalgraphics.job.CgJobKey;
import com.crystalgraphics.job.CgJobLane;
import com.crystalgraphics.media.CgMediaPicture;
import com.crystalgraphics.media.CgMediaPlayer;
import com.crystalgraphics.media.CgMediaTrack;
import com.crystalgraphics.platform.CgFileDialog;
import com.crystalgui.core.async.JobScheduler;
import com.crystalgui.core.command.ActionIcons;
import com.crystalgui.core.command.Command;
import com.crystalgui.core.command.CommandContext;
import com.crystalgui.core.command.Commands;
import com.crystalgui.core.command.MenuEntry;
import com.crystalgui.core.command.MenuId;
import com.crystalgui.core.notify.Notifications;
import com.crystalgui.ui.input.keymap.Keymap;
import com.crystalgui.ui.service.TransferData;
import com.crystalgui.ui.service.TransferPicture;
import com.crystalgui.ui.service.UiClipboard;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Predicate;

/** What a {@link UIMedia} can be told to do, from its bar, its menu, a key or the palette. */
public final class MediaCommands {

    public static final MenuId MENU = MenuId.of("widget/media/context");

    public static final String PLAY = "media.play";
    public static final String RESTART = "media.restart";
    public static final String BACK = "media.back";
    public static final String FORWARD = "media.forward";
    public static final String FAR_BACK = "media.farBack";
    public static final String FAR_FORWARD = "media.farForward";
    public static final String MUTE = "media.mute";
    public static final String LOUDER = "media.volumeUp";
    public static final String QUIETER = "media.volumeDown";
    public static final String LOOP = "media.loop";
    public static final String COPY_TIME = "media.copyTime";
    public static final String COPY_FRAME = "media.copyFrame";
    /** Writes the frame shown as a PNG into the Pictures folder, as VLC's snapshot does. */
    public static final String SAVE_FRAME = "media.saveFrame";
    public static final String FULL_SCREEN = "media.fullScreen";
    public static final String EXIT_FULL_SCREEN = "media.exitFullScreen";

    public static final String PREVIOUS_FRAME = "media.previousFrame";
    public static final String NEXT_FRAME = "media.nextFrame";
    public static final String SUBTITLES = "media.subtitles";
    public static final String ADD_SUBTITLES = "media.addSubtitles";

    static final MenuId TRACKS_MENU = MenuId.of("widget/media/tracks");
    static final MenuId SPEED_MENU = MenuId.of("widget/media/speed");
    private static final double[] SPEEDS = {0.25, 0.5, 0.75, 1, 1.25, 1.5, 2, 3, 4};

    private MediaCommands() {
    }

    static void register() {
        Commands.process().contribute(MediaCommands.class, MediaCommands::declare);
    }

    static void bindKeys(Keymap keymap) {
        keymap.bind("SPACE", PLAY);
        keymap.bind("K", PLAY);
        keymap.bind("HOME", RESTART);
        keymap.bind("LEFT", BACK);
        keymap.bind("RIGHT", FORWARD);
        keymap.bind("J", FAR_BACK);
        keymap.bind("L", FAR_FORWARD);
        keymap.bind("M", MUTE);
        keymap.bind("UP", LOUDER);
        keymap.bind("DOWN", QUIETER);
        keymap.bind("F", FULL_SCREEN);
        keymap.bind("COMMA", PREVIOUS_FRAME);
        keymap.bind("PERIOD", NEXT_FRAME);
        keymap.bind("C", SUBTITLES);
        keymap.bind("ESCAPE", EXIT_FULL_SCREEN);
    }

    private static void declare(Commands registry) {
        registry.register(on(PLAY, "Play", UIMedia::toggle).icon(ActionIcons.PLAY).whenToggled(ActionIcons.PAUSE, "Pause")
                .toggledWhen(when(UIMedia::playing)).menu(MENU, "1_play", 0));
        registry.register(on(RESTART, "Play from the Start", media -> {
            media.seek(0);
            media.play();
        }).icon(ActionIcons.FROM_START).menu(MENU, "1_play", 10));
        registry.register(on(BACK, "Back 5 Seconds", media -> media.skip(-5)).repeats().menu(MENU, "1_play", 20));
        registry.register(on(FORWARD, "Forward 5 Seconds", media -> media.skip(5)).repeats().menu(MENU, "1_play", 30));
        registry.register(on(FAR_BACK, "Back 10 Seconds", media -> media.skip(-10)).repeats());
        registry.register(on(FAR_FORWARD, "Forward 10 Seconds", media -> media.skip(10)).repeats());
        registry.register(on(PREVIOUS_FRAME, "Previous Frame", media -> step(media, -1)).repeats()
                .enabledWhen(when(media -> media instanceof UIVideo)).menu(MENU, "1_play", 32));
        registry.register(on(NEXT_FRAME, "Next Frame", media -> step(media, 1)).repeats()
                .enabledWhen(when(media -> media instanceof UIVideo)).menu(MENU, "1_play", 34));
        registry.register(on(SUBTITLES, "Subtitles", UIMedia::toggleSubtitles)
                .enabledWhen(when(media -> !textTracks(media).isEmpty()))
                .toggledWhen(when(media -> media.playerIfOpen() != null && media.playerIfOpen().textTrack() >= 0))
                .menu(MENU, "2_sound", 5));
        registry.register(on(ADD_SUBTITLES, "Add Subtitles…", media -> ((UIVideo) media).chooseSubtitles())
                .enabledWhen(when(media -> media instanceof UIVideo && CgFileDialog.isAvailable()))
                .menu(MENU, "2_sound", 7).menu(TRACKS_MENU, "3_add", 0));
        registry.contributeMenu(TRACKS_MENU, (menu, context) -> {
            UIMedia media = context.data().get(UIMedia.MEDIA);
            return media == null ? List.of() : tracks(media);
        });
        registry.register(on(LOOP, "Loop", media -> media.loop(!media.loops())).icon(ActionIcons.LOOP)
                .toggledWhen(when(UIMedia::loops)).menu(MENU, "1_play", 40));
        registry.register(on(MUTE, "Mute", media -> media.mute(!media.isMuted())).icon(ActionIcons.VOLUME)
                .whenToggled(ActionIcons.MUTED, "Unmute").toggledWhen(when(UIMedia::isMuted)).menu(MENU, "2_sound", 0));
        registry.register(on(LOUDER, "Volume Up", media -> media.volume(media.volume() + 0.05f)).repeats());
        registry.register(on(QUIETER, "Volume Down", media -> media.volume(media.volume() - 0.05f)).repeats());
        registry.register(on(FULL_SCREEN, "Full Screen", media -> {
            UIVideo video = (UIVideo) media;
            video.fullScreen(!video.isFullScreen());
        }).icon(ActionIcons.FULL_SCREEN).whenToggled(ActionIcons.EXIT_FULL_SCREEN, "Exit Full Screen")
                .enabledWhen(when(media -> media instanceof UIVideo))
                .toggledWhen(when(media -> media instanceof UIVideo video && video.isFullScreen())).menu(MENU, "2_sound", 10));
        // Enabled only there, so Escape is anyone else's otherwise
        registry.register(on(EXIT_FULL_SCREEN, "Leave Full Screen", media -> ((UIVideo) media).fullScreen(false))
                .enabledWhen(when(media -> media instanceof UIVideo video && video.isFullScreen())));
        for (int i = 0; i < SPEEDS.length; i++) {
            double each = SPEEDS[i];
            registry.register(on("media.speed." + each, MediaBar.speedName(each), media -> media.speed(each))
                    .toggledWhen(when(media -> media.speed() == each)).menu(SPEED_MENU, "1_speed", i * 10));
        }
        registry.contributeMenu(MENU, (menu, context) -> context.data().get(UIMedia.MEDIA) == null ? List.of()
                : List.of(new MenuEntry.Submenu(SPEED_MENU, "Speed", "1_play", 50)));
        registry.register(on(COPY_TIME, "Copy Time", media -> {
            if (media.player() == null) return;
            long ms = (long) (media.player().currentTime() * 1000);
            UiClipboard.process().setText(MediaBar.clock(ms, -1));
        }).icon(ActionIcons.COPY).menu(MENU, "3_copy", 0));
        registry.register(on(COPY_FRAME, "Copy Frame", media -> snapshot(media, MediaCommands::copy))
                .enabledWhen(when(media -> media instanceof UIVideo)).menu(MENU, "3_copy", 10));
        registry.register(on(SAVE_FRAME, "Save Frame", media -> snapshot(media, picture -> save(media, picture)))
                .enabledWhen(when(media -> media instanceof UIVideo)).menu(MENU, "3_copy", 20));
    }

    private static void snapshot(UIMedia media, Consumer<CgMediaPicture> then) {
        CgMediaPlayer player = media.playerIfOpen();
        if (player == null) return;
        player.snapshot().then(then).onError(failure -> Notifications.error("There is no frame to take yet"));
    }

    private static void copy(CgMediaPicture picture) {
        JobScheduler.shared()
                .job(CgJobKey.of(MediaCommands.class, "copy"), CgJobLane.INTERACTIVE, context ->
                        TransferPicture.ofPixels(picture.rgba(), picture.width(), picture.height()).prepare())
                .onDone(ready -> UiClipboard.process().put(TransferData.of(ready)))
                .submit();
    }

    private static void save(UIMedia media, CgMediaPicture picture) {
        CgMediaPlayer player = media.playerIfOpen();
        double at = player == null ? 0 : player.currentTime();
        String film = media.baseName().isEmpty() ? "frame" : media.baseName();
        JobScheduler.shared()
                .job(CgJobKey.of(MediaCommands.class, "save"), CgJobLane.INTERACTIVE, context -> {
                    Path folder = Paths.get(System.getProperty("user.home"), "Pictures");
                    Files.createDirectories(folder);
                    String name = film.replaceAll("[\\\\/:*?\"<>|\\p{Cntrl}]", "_") + " " + (long) (at * 1000) + "ms";
                    Path file = folder.resolve(name + ".png");
                    for (int i = 2; Files.exists(file); i++) file = folder.resolve(name + " (" + i + ").png");
                    return Files.write(file, picture.png(), StandardOpenOption.CREATE_NEW);
                })
                .onDone(file -> Notifications.info("Saved " + file))
                .submit();
    }

    private static void step(UIMedia media, int frames) {
        if (media.player() != null) media.player().step(frames);
    }

    private static List<CgMediaTrack> textTracks(UIMedia media) {
        CgMediaPlayer player = media.playerIfOpen();
        return player == null ? List.of() : player.textTracks();
    }

    /** The subtitle and audio tracks to choose among; made as the menu opens, as the file says what there is. */
    private static List<MenuEntry> tracks(UIMedia media) {
        CgMediaPlayer player = media.playerIfOpen();
        List<MenuEntry> out = new ArrayList<>();
        if (player == null) return out;
        List<CgMediaTrack> text = player.textTracks(), audio = player.audioTracks();
        if (!text.isEmpty()) {
            out.add(choice("media.textTrack.off", "Subtitles Off", "1_text", 0, player.textTrack() < 0,
                    () -> media.showSubtitles(-1)));
            for (int i = 0; i < text.size(); i++) {
                int at = i;
                out.add(choice("media.textTrack." + i, name(text.get(i), "Subtitles", i), "1_text", i + 1,
                        player.textTrack() == i, () -> media.showSubtitles(at)));
            }
        }
        if (audio.size() > 1) {
            for (int i = 0; i < audio.size(); i++) {
                int at = i;
                out.add(choice("media.audioTrack." + i, name(audio.get(i), "Audio", i), "2_audio", i,
                        player.audioTrack() == i, () -> media.audioTrack(at)));
            }
        }
        return out;
    }

    private static MenuEntry choice(String id, String label, String group, int order, boolean chosen, Runnable choose) {
        return new MenuEntry.Item(Command.of(id, label).run(context -> choose.run()), group, order, true, true, chosen);
    }

    private static String name(CgMediaTrack track, String kind, int index) {
        if (!track.label().isEmpty()) return track.label();
        String language = track.language().isEmpty() || track.language().equals("und") ? ""
                : Locale.forLanguageTag(track.language()).getDisplayLanguage();
        return language.isEmpty() ? kind + " " + (index + 1) : language;
    }

    private static Command on(String id, String label, Consumer<UIMedia> action) {
        return Command.of(id, label).enabledWhen(when(media -> true)).run(context -> {
            UIMedia media = context.data().get(UIMedia.MEDIA);
            if (media != null) action.accept(media);
        });
    }

    private static Predicate<CommandContext> when(Predicate<UIMedia> test) {
        return context -> {
            UIMedia media = context.data().get(UIMedia.MEDIA);
            return media != null && test.test(media);
        };
    }
}
