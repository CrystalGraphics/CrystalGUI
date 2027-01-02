package com.crystalgui.widget.media;

import com.crystalgraphics.job.CgJobKey;
import com.crystalgraphics.job.CgJobLane;
import com.crystalgraphics.media.CgMediaPicture;
import com.crystalgraphics.media.CgMediaPlayer;
import com.crystalgraphics.media.CgMediaQuality;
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
import com.crystalgui.desktop.Desktop;
import com.crystalgui.ui.input.keymap.Keymap;
import com.crystalgui.ui.service.TransferData;
import com.crystalgui.ui.service.TransferPicture;
import com.crystalgui.ui.service.UiClipboard;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import javax.annotation.Nullable;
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

    /** The one before in a queue, and the one after. */
    public static final String PREVIOUS = "media.previous";
    public static final String PICTURE_IN_PICTURE = "media.pictureInPicture";
    /** Offered inside a {@link TheaterHost}. */
    public static final String THEATER = "media.theater";
    public static final String NEXT = "media.next";
    public static final String PREVIOUS_FRAME = "media.previousFrame";
    public static final String NEXT_FRAME = "media.nextFrame";
    public static final String SUBTITLES = "media.subtitles";
    public static final String ADD_SUBTITLES = "media.addSubtitles";
    /** Opens or closes the player's settings panel. */
    public static final String SETTINGS = "media.settings";
    public static final String STATS = "media.stats";

    static final MenuId SKIP_MENU = MenuId.of("widget/media/skip");
    static final MenuId SPEED_MENU = MenuId.of("widget/media/speed");
    static final MenuId QUALITY_MENU = MenuId.of("widget/media/quality");
    static final MenuId AUDIO_MENU = MenuId.of("widget/media/audio");
    static final MenuId LANGUAGE_MENU = MenuId.of("widget/media/subtitleLanguage");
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
        keymap.bind("T", THEATER);
        keymap.bind("Shift+P", PREVIOUS);
        keymap.bind("Shift+N", NEXT);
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
        registry.register(on(BACK, "Back 5 Seconds", media -> media.skip(-5)).repeats()
                .icon(ActionIcons.SKIP_BACK).menu(SKIP_MENU, "1_five", 0));
        registry.register(on(FORWARD, "Forward 5 Seconds", media -> media.skip(5)).repeats()
                .icon(ActionIcons.SKIP_FORWARD).menu(SKIP_MENU, "1_five", 10));
        registry.register(on(FAR_BACK, "Back 10 Seconds", media -> media.skip(-10)).repeats()
                .icon(ActionIcons.SKIP_BACK_TEN).menu(SKIP_MENU, "2_ten", 0));
        registry.register(on(FAR_FORWARD, "Forward 10 Seconds", media -> media.skip(10)).repeats()
                .icon(ActionIcons.SKIP_FORWARD_TEN).menu(SKIP_MENU, "2_ten", 10));
        registry.register(on(PREVIOUS, "Previous", media -> media.queue().previous())
                .enabledWhen(when(media -> media.queue() != null)).menu(MENU, "1_play", 2));
        registry.register(on(NEXT, "Next", media -> media.queue().next())
                .enabledWhen(when(media -> media.queue() != null && media.queue().hasNext())).menu(MENU, "1_play", 4));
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
                .menu(MENU, "2_sound", 7));
        registry.register(on(SETTINGS, "Settings", UIMedia::toggleSettings).icon(ActionIcons.SETTINGS));
        registry.register(on(LOOP, "Loop", media -> media.loop(!media.loops())).icon(ActionIcons.LOOP)
                .toggledWhen(when(UIMedia::loops)).menu(MENU, "1_play", 40));
        registry.register(on(MUTE, "Mute", media -> media.mute(!media.silent())).icon(ActionIcons.VOLUME)
                .whenToggled(ActionIcons.MUTED, "Unmute").toggledWhen(when(UIMedia::silent)).menu(MENU, "2_sound", 0));
        registry.register(on(LOUDER, "Volume Up", media -> media.volume(media.volume() + 0.05f)).repeats());
        registry.register(on(QUIETER, "Volume Down", media -> media.volume(media.volume() - 0.05f)).repeats());
        registry.register(on(FULL_SCREEN, "Full Screen", media -> {
            UIVideo video = (UIVideo) media;
            video.fullScreen(!video.isFullScreen());
        }).icon(ActionIcons.FULL_SCREEN).whenToggled(ActionIcons.EXIT_FULL_SCREEN, "Exit Full Screen")
                .enabledWhen(when(media -> media instanceof UIVideo))
                .toggledWhen(when(media -> media instanceof UIVideo video && video.isFullScreen())).menu(MENU, "2_sound", 10));
        registry.register(on(THEATER, "Theater Mode", media -> { }).run(context -> {
            TheaterHost host = context.data().get(TheaterHost.KEY);
            if (host != null) host.theater(!host.isTheater());
        }).icon("crystalgui:ui/media/theater.svg").whenToggled("crystalgui:ui/media/theater-exit.svg", "Leave Theater Mode")
                .enabledWhen(context -> context.data().get(TheaterHost.KEY) != null)
                .toggledWhen(context -> {
                    TheaterHost host = context.data().get(TheaterHost.KEY);
                    return host != null && host.isTheater();
                }).menu(MENU, "2_sound", 11));
        registry.register(on(PICTURE_IN_PICTURE, "Picture in Picture", media -> {
            UIVideo video = (UIVideo) media;
            video.pictureInPicture(!video.isInPictureInPicture());
        }).enabledWhen(when(media -> media instanceof UIVideo && Desktop.ifPresent(media.document()) != null))
                .toggledWhen(when(media -> media instanceof UIVideo video && video.isInPictureInPicture()))
                .menu(MENU, "2_sound", 12));
        // Enabled only there, so Escape is anyone else's otherwise
        registry.register(on(EXIT_FULL_SCREEN, "Leave Full Screen", media -> ((UIVideo) media).fullScreen(false))
                .enabledWhen(when(media -> media instanceof UIVideo video && video.isFullScreen())));
        for (int i = 0; i < SPEEDS.length; i++) {
            double each = SPEEDS[i];
            registry.register(on("media.speed." + each, MediaBar.speedName(each), media -> media.speed(each))
                    .toggledWhen(when(media -> media.speed() == each)).menu(SPEED_MENU, "1_speed", i * 10));
        }
        registry.contributeMenu(MENU, (menu, context) -> context.data().get(UIMedia.MEDIA) == null ? List.of()
                : List.of(new MenuEntry.Submenu(SKIP_MENU, "Skip", "1_play", 20),
                        new MenuEntry.Submenu(SPEED_MENU, "Speed", "1_play", 50)));
        // Made as the menu opens: what a stream offers is its own
        registry.contributeMenu(MENU, (menu, context) -> offered(context.data().get(UIMedia.MEDIA)).isEmpty() ? List.of()
                : List.of(new MenuEntry.Submenu(QUALITY_MENU, "Quality", "1_play", 52)));
        registry.contributeMenu(QUALITY_MENU, (menu, context) -> qualityItems(context.data().get(UIMedia.MEDIA)));
        registry.contributeMenu(MENU, (menu, context) -> {
            UIMedia media = context.data().get(UIMedia.MEDIA);
            CgMediaPlayer player = media == null ? null : media.playerIfOpen();
            List<MenuEntry> entries = new ArrayList<>();
            if (player == null) return entries;
            if (player.audioTracks().size() > 1) entries.add(new MenuEntry.Submenu(AUDIO_MENU, "Audio Track", "2_sound", 3));
            if (!player.textTracks().isEmpty()) {
                entries.add(new MenuEntry.Submenu(LANGUAGE_MENU, "Subtitle Language", "2_sound", 6));
            }
            return entries;
        });
        registry.contributeMenu(AUDIO_MENU, (menu, context) -> {
            UIMedia media = context.data().get(UIMedia.MEDIA);
            CgMediaPlayer player = media == null ? null : media.playerIfOpen();
            List<MenuEntry> items = new ArrayList<>();
            for (int i = 0; player != null && i < player.audioTracks().size(); i++) {
                int at = i;
                items.add(choice("media.audio." + i, name(player.audioTracks().get(i), "Audio", i),
                        () -> media.audioTrack(at), player.audioTrack() == i, i));
            }
            return items;
        });
        registry.contributeMenu(LANGUAGE_MENU, (menu, context) -> {
            UIMedia media = context.data().get(UIMedia.MEDIA);
            CgMediaPlayer player = media == null ? null : media.playerIfOpen();
            List<MenuEntry> items = new ArrayList<>();
            if (player == null) return items;
            items.add(choice("media.subtitle.off", "Off", () -> media.showSubtitles(-1), player.textTrack() < 0, 0));
            for (int i = 0; i < player.textTracks().size(); i++) {
                int at = i;
                items.add(choice("media.subtitle." + i, name(player.textTracks().get(i), "Subtitles", i),
                        () -> media.showSubtitles(at), player.textTrack() == i, i + 1));
            }
            return items;
        });
        registry.register(on(STATS, "Stats for Nerds", media -> ((UIVideo) media).stats(!((UIVideo) media).showsStats()))
                .enabledWhen(when(media -> media instanceof UIVideo))
                .icon("crystalgui:actions/info")
                .menu(MENU, "4_info", 0));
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

    /**
     * The qualities a menu offers, as indexes into {@code player.qualities()}: the best stream of each height, the
     * tallest first. Empty where there is nothing to choose.
     */
    static List<Integer> offered(@Nullable UIMedia media) {
        CgMediaPlayer player = media == null ? null : media.playerIfOpen();
        if (player == null) return List.of();
        List<CgMediaQuality> all = player.qualities();
        Map<Integer, Integer> heights = new TreeMap<>(Comparator.reverseOrder());
        // Listed the lowest bandwidth first, so the last of a height is the best of it
        for (int i = 0; i < all.size(); i++) {
            if (lines(all.get(i)) > 0) heights.put(lines(all.get(i)), i);
        }
        return heights.size() < 2 ? List.of() : new ArrayList<>(heights.values());
    }

    /** Keeps {@code index}, -1 for Auto, and remembers its height for the players opened from now on. */
    static void choose(CgMediaPlayer player, int index) {
        player.quality(index);
        MediaChoice.quality(index < 0 || index >= player.qualities().size() ? 0 : lines(player.qualities().get(index)));
    }

    /** The number a quality goes by, its shorter side: an upright 1080 by 1920 is 1080 too. */
    static int lines(CgMediaQuality quality) {
        return quality.width() > 0 ? Math.min(quality.width(), quality.height()) : quality.height();
    }

    /** {@code 720p} for {@code index} of {@code player}'s qualities, empty where there is none such. */
    static String qualityName(CgMediaPlayer player, int index) {
        List<CgMediaQuality> all = player.qualities();
        return index < 0 || index >= all.size() ? "" : lines(all.get(index)) + "p";
    }

    private static List<MenuEntry> qualityItems(@Nullable UIMedia media) {
        List<Integer> offered = offered(media);
        if (offered.isEmpty()) return List.of();
        CgMediaPlayer player = media.playerIfOpen();
        int chosen = player.quality();
        int height = chosen < 0 ? -1 : lines(player.qualities().get(chosen));
        List<MenuEntry> items = new ArrayList<>();
        for (int i = 0; i < offered.size(); i++) {
            int index = offered.get(i);
            items.add(qualityItem(player, index, qualityName(player, index),
                    lines(player.qualities().get(index)) == height, i));
        }
        items.add(qualityItem(player, -1, "Auto", chosen < 0, offered.size()));
        return items;
    }

    private static MenuEntry qualityItem(CgMediaPlayer player, int index, String name, boolean on, int at) {
        return choice("media.quality." + name, name, () -> choose(player, index), on, at);
    }

    /* A row that lives as long as its menu, so its command is in no registry */
    private static MenuEntry choice(String id, String name, Runnable take, boolean on, int at) {
        Command command = Command.of(id, name).enabledWhen(context -> true).run(context -> take.run());
        return new MenuEntry.Item(command, "1_choice", at * 10, true, true, on);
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

    /** A track's own name, else its language, else its kind and number. */
    static String name(CgMediaTrack track, String kind, int index) {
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
