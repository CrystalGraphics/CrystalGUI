package com.crystalgui.widget.media;

import com.crystalgui.core.command.ActionIcons;
import com.crystalgui.core.command.Command;
import com.crystalgui.core.command.CommandContext;
import com.crystalgui.core.command.Commands;
import com.crystalgui.core.command.MenuEntry;
import com.crystalgui.core.command.MenuId;
import com.crystalgui.ui.input.keymap.Keymap;
import com.crystalgui.ui.service.UiClipboard;

import java.util.List;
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
    public static final String FULL_SCREEN = "media.fullScreen";
    public static final String EXIT_FULL_SCREEN = "media.exitFullScreen";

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
