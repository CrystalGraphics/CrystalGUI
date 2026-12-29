package com.crystalgui.workbench.preview;

import com.crystalgraphics.job.CgJobKey;
import com.crystalgraphics.job.CgJobLane;
import com.crystalgui.core.async.JobScheduler;
import com.crystalgui.ui.service.TransferData;
import com.crystalgui.ui.service.TransferFiles;
import com.crystalgui.ui.service.TransferPicture;
import com.crystalgui.workbench.ClipboardFiles;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Locale;
import com.crystalgraphics.media.image.frames.CgImagePlayback;
import com.crystalgraphics.media.image.frames.CgImageTimeline;
import com.crystalgui.ui.service.UiClipboard;
import com.crystalgui.core.command.ActionIcons;
import com.crystalgui.core.command.Command;
import com.crystalgui.core.command.CommandContext;
import com.crystalgui.core.command.Commands;
import com.crystalgui.core.command.MenuEntry;
import com.crystalgui.core.command.MenuId;
import com.crystalgui.ui.input.keymap.Keymap;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;

/** What a {@link PictureCanvas} can be told to do, from its toolbar, its menu, a key or the palette. */
public final class PictureCommands {

    public static final MenuId MENU = MenuId.of("workbench/picture/context");

    public static final String FIT = "picture.fit";
    public static final String ACTUAL_SIZE = "picture.actualSize";
    public static final String ZOOM_IN = "picture.zoomIn";
    public static final String ZOOM_OUT = "picture.zoomOut";
    public static final String TRANSPARENCY = "picture.transparency";
    public static final String GRID = "picture.grid";
    public static final String PLAY = "picture.play";
    public static final String RESTART = "picture.restart";
    public static final String PREVIOUS_FRAME = "picture.previousFrame";
    public static final String NEXT_FRAME = "picture.nextFrame";
    public static final String LOOP = "picture.loop";
    static final MenuId SPEED_MENU = MenuId.of("workbench/picture/speed");
    private static final double[] SPEEDS = {0.2, 0.5, 1.0, 2.0};
    public static final String COPY_SIZE = "picture.copySize";
    public static final String COPY_IMAGE = "picture.copyImage";

    private PictureCommands() {
    }

    static void register() {
        Commands.process().contribute(PictureCommands.class, PictureCommands::declare);
    }

    static void bindKeys(Keymap keymap) {
        keymap.bind("F", FIT);
        keymap.bind("1", ACTUAL_SIZE);
        keymap.bind("=", ZOOM_IN);
        keymap.bind("-", ZOOM_OUT);
        keymap.bind("G", GRID);
        keymap.bind("T", TRANSPARENCY);
        keymap.bind("SPACE", PLAY);
        keymap.bind("HOME", RESTART);
        keymap.bind(",", PREVIOUS_FRAME);
        keymap.bind(".", NEXT_FRAME);
        keymap.bind("L", LOOP);
    }

    private static void declare(Commands registry) {
        registry.register(on(ACTUAL_SIZE, "Actual Size", PictureCanvas::actualSize).icon(ActionIcons.ACTUAL_SIZE).menu(MENU, "1_view", 20));
        registry.register(on(ZOOM_IN, "Zoom In", PictureCanvas::zoomIn).repeats().icon(ActionIcons.ZOOM_IN).menu(MENU, "1_view", 0));
        registry.register(on(ZOOM_OUT, "Zoom Out", PictureCanvas::zoomOut).repeats().icon(ActionIcons.ZOOM_OUT).menu(MENU, "1_view", 10));
        registry.register(on(FIT, "Fit Zoom to Window", PictureCanvas::fit).icon(ActionIcons.FIT)
                .toggledWhen(when(PictureCanvas::isFitted)).menu(MENU, "1_view", 30));
        registry.register(on(TRANSPARENCY, "Transparency Squares", canvas -> canvas.setTransparencyShown(!canvas.isTransparencyShown()))
                .icon(ActionIcons.TRANSPARENCY).toggledWhen(when(PictureCanvas::isTransparencyShown)).menu(MENU, "2_show", 0));
        registry.register(on(GRID, "Pixel Grid", canvas -> canvas.setGridShown(!canvas.isGridShown()))
                .icon(ActionIcons.PIXEL_GRID).toggledWhen(when(PictureCanvas::isGridShown)).menu(MENU, "2_show", 10));
        registry.register(on(COPY_IMAGE, "Copy Image", PictureCommands::copyImage)
                .enabledWhen(when(canvas -> canvas.copyName() != null)).icon(ActionIcons.COPY).menu(MENU, "4_copy", 0));
        registry.register(on(COPY_SIZE, "Copy Size", canvas -> {
            String size = sizeOf(canvas);
            UiClipboard.process().setText(size);
        }).icon(ActionIcons.COPY).menu(MENU, "4_copy", 10));

        registry.register(on(PLAY, "Play", canvas -> {
            CgImagePlayback playback = canvas.image().playback();
            if (ended(canvas)) playback.restart();
            else if (playback.paused()) playback.play();
            else playback.pause();
        }).icon(ActionIcons.PLAY).whenToggled(ActionIcons.PAUSE, "Pause").enabledWhen(when(PictureCommands::moves))
                .toggledWhen(when(canvas -> plays(canvas))));
        registry.register(on(RESTART, "Play from the Start", canvas -> canvas.image().playback().restart())
                .icon(ActionIcons.FROM_START).enabledWhen(when(PictureCommands::moves)));
        registry.register(on(PREVIOUS_FRAME, "Previous Frame", canvas -> step(canvas, -1)).repeats()
                .icon(ActionIcons.PREVIOUS_FRAME).enabledWhen(when(PictureCommands::moves)));
        registry.register(on(NEXT_FRAME, "Next Frame", canvas -> step(canvas, 1)).repeats()
                .icon(ActionIcons.NEXT_FRAME).enabledWhen(when(PictureCommands::moves)));

        registry.register(on(LOOP, "Loop", canvas -> canvas.image().loop(!canvas.image().loops()))
                .icon(ActionIcons.LOOP).enabledWhen(when(PictureCommands::moves))
                .toggledWhen(when(canvas -> moves(canvas) && canvas.image().loops())));
        for (int i = 0; i < SPEEDS.length; i++) {
            double each = SPEEDS[i];
            registry.register(on("picture.speed." + each, speedName(each), canvas -> canvas.image().playback().speed(each))
                    .enabledWhen(when(PictureCommands::moves))
                    .toggledWhen(when(canvas -> moves(canvas) && canvas.image().playback().speed() == each)).menu(SPEED_MENU, "1_speed", i * 10));
        }

        // Only where they mean something: a still has nothing to play, and a PNG's tab has no text to show
        registry.contributeMenu(MENU, (menu, context) -> {
            List<MenuEntry> rows = new ArrayList<>();
            PictureCanvas canvas = context.data().get(PictureCanvas.PICTURE);
            if (canvas != null && moves(canvas)) {
                rows.add(row(registry, PLAY, "3_play", 0, context));
                rows.add(row(registry, RESTART, "3_play", 10, context));
                rows.add(row(registry, PREVIOUS_FRAME, "3_play", 20, context));
                rows.add(row(registry, NEXT_FRAME, "3_play", 30, context));
                rows.add(row(registry, LOOP, "3_play", 40, context));
                rows.add(new MenuEntry.Submenu(SPEED_MENU, "Speed", "3_play", 50));
            }
            PreviewSplit split = context.data().get(PreviewSplit.SPLIT);
            if (split != null) {
                if (split.layout() == PreviewLayout.BOTH) rows.add(new MenuEntry.Submenu(PreviewSplit.SPLIT_MENU, "Split Layout", "5_layout", 100));
                for (PreviewLayout each : PreviewLayout.values()) {
                    rows.add(row(registry, PreviewSplit.commandOf(each), "5_layout", each.ordinal(), context));
                }
            }
            return rows;
        });
    }

    /** The picture as a PNG and as its file, so a chat takes it moving and a painting program takes its pixels. */
    static void copyImage(PictureCanvas canvas) {
        String name = canvas.copyName();
        byte[] file = canvas.copyBytes();
        if (name == null || file == null) return;
        boolean drawing = name.toLowerCase(Locale.ROOT).endsWith(".svg");
        JobScheduler.shared().job(CgJobKey.of(PictureCommands.class, "copy"), CgJobLane.INTERACTIVE, context -> {
            List<Path> written = ClipboardFiles.write(List.of(new ClipboardFiles.Item(name, file)), context);
            Object form = drawing ? new String(file, StandardCharsets.UTF_8) : TransferPicture.ofFile(file).prepare();
            return TransferData.of(form, new TransferFiles(written, false));
        }).onDone(data -> UiClipboard.process().put(data)).submit();
    }

    /** {@code 64 × 48}, as a person reads it. */
    static String sizeOf(PictureCanvas canvas) {
        return Math.round(canvas.pictureWidth()) + " × " + Math.round(canvas.pictureHeight());
    }

    /** {@code notches} of the wheel on from {@code speed}: a tenth each, over the tenths. */
    static double speedStep(double speed, float notches) {
        double tenths = speed * 10.0;
        double next = notches > 0f ? Math.floor(tenths + 1e-6) + 1 : Math.ceil(tenths - 1e-6) - 1;
        return Math.max(1.0, Math.min(40.0, next)) / 10.0;
    }

    /** {@code 0.2×}, {@code 1×}. */
    static String speedName(double speed) {
        return (speed == Math.rint(speed) ? String.valueOf((long) speed) : String.valueOf(speed)) + "×";
    }

    static boolean moves(PictureCanvas canvas) {
        CgImageTimeline times = canvas.image() == null ? null : canvas.image().timeline();
        return times != null && times.count() > 1;
    }

    /** Whether it is one that plays a number of times, and has. */
    static boolean ended(PictureCanvas canvas) {
        return moves(canvas) && canvas.image().timeline().endedAt(canvas.image().playback().positionMs());
    }

    static boolean plays(PictureCanvas canvas) {
        return moves(canvas) && !canvas.image().playback().paused() && !ended(canvas);
    }

    /** The frame it is at, from 0. */
    static int frameOf(PictureCanvas canvas) {
        return canvas.image().timeline().frameAt(canvas.image().playback().positionMs());
    }

    private static void step(PictureCanvas canvas, int by) {
        CgImageTimeline times = canvas.image().timeline();
        int next = Math.floorMod(frameOf(canvas) + by, times.count());
        canvas.image().playback().pause();
        canvas.image().playback().seek(times.startMs(next));
    }

    private static MenuEntry row(Commands registry, String id, String group, int order, CommandContext context) {
        Command command = registry.get(id);
        return new MenuEntry.Item(command, group, order, command.isEnabled(context), command.isCheckable(), command.isToggled(context));
    }

    private static Command on(String id, String label, Consumer<PictureCanvas> action) {
        return Command.of(id, label).enabledWhen(when(canvas -> true)).run(context -> {
            PictureCanvas canvas = context.data().get(PictureCanvas.PICTURE);
            if (canvas != null) action.accept(canvas);
        });
    }

    private static Predicate<CommandContext> when(Predicate<PictureCanvas> test) {
        return context -> {
            PictureCanvas canvas = context.data().get(PictureCanvas.PICTURE);
            return canvas != null && test.test(canvas);
        };
    }
}
