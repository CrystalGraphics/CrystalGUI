package com.crystalgui.gauntlet.studio;

import com.crystalgraphics.mc.CgAssetReloader;
import com.crystalgraphics.platform.input.CgInputStage;
import com.crystalgraphics.platform.input.CgKeyCodes;
import com.crystalgraphics.platform.input.CgSystemInput;
import com.crystalgraphics.platform.io.CgAtomicFile;
import com.crystalgraphics.platform.service.CgScreens;
import com.crystalgraphics.render.precache.CgPipelinePrecache;
import com.crystalgraphics.serialization.format.CgJsonOps;
import com.crystalgraphics.variable.CgVar;
import com.crystalgui.core.CrystalGuiCore;
import com.crystalgui.application.AppContext;
import com.crystalgui.application.Application;
import com.crystalgui.application.ApplicationFrame;
import com.crystalgui.application.ApplicationKind;
import com.crystalgui.application.ApplicationRuntime;
import com.crystalgui.application.Presentation;
import com.crystalgui.core.settings.Preferences;
import com.crystalgui.desktop.Desktop;
import com.crystalgui.desktop.app.AppDocument;
import com.crystalgui.desktop.app.DesktopApplicationHost;
import com.crystalgui.desktop.window.WindowFrame;
import com.crystalgui.gauntlet.studio.StudioElements.Place;
import com.crystalgui.screen.CgUiScreen;
import com.crystalgui.screen.UiScale;
import com.crystalgui.style.sheet.StyleSheetRegistry;
import com.crystalgui.style.theme.ThemeRegistry;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;

import javax.annotation.Nullable;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.BooleanSupplier;

/**
 * The docs' picture studio's player: reads jobs from {@code <folder>/inbox}, sets each shot up on the desktop and writes
 * its pictures and {@code result.json} under {@code <folder>/out/<job>/}. It knows no game: a {@link StudioHost} gives it
 * the screen, its pixels and the world, so Minecraft ({@code StudioTest}) and the GL harness play the same shots.
 * {@code tools/studio/studio.py} writes the jobs, so run that, not this.
 *
 * <pre>{@code
 * StudioPlayer player = new StudioPlayer(host);
 * player.init();            // false: the host was told why
 * player.tick(seconds);     // once a frame, from when the desktop is up
 * }</pre>
 *
 * <p>A job is {@code <folder>/inbox/<name>.json}, put there whole by a rename. One shot:</p>
 *
 * <pre>{@code
 * {"id": "step-16-hover",
 *  "app": "wolfquest:quest",                          // or "stage": a UI document; neither, for the desktop
 *  "sheets": {"wolfquest:quest": "#accept:hover {"},  // each whole, reloaded as a save reloads it
 *  "scale": 1,                                        // the desktop's; crystalgui.ui.screenScale unless it says
 *  "theme": "crystalgui:crystal-light",                // the application's; its kind's unless it says
 *  "window": [80, 60, 480, 360],                      // left, top, width, height, unscaled
 *  "do": [["point", "#accept"]],                      // point away click press release type key keydown keyup scroll wait until command
 *  "measure": ["#accept"],
 *  "crop": "window", "around": 32}                    // an element's name, "window" or "screen", and what's around it
 * }</pre>
 *
 * <ul>
 *   <li>Time is the studio's ({@link StudioClock}): moved on until transitions end, then held while a picture is read.</li>
 *   <li>A picture is kept once two in a row match, the second {@link #SOAK} seconds on: nothing loads or moves.</li>
 *   <li>Anything a shot asks that isn't so fails that shot alone, with its reason in {@code result.json}.</li>
 *   <li>Run with the documents in lockstep ({@code crystalgui.ui.async=false}, {@code crystalgui.ui.sequence=true}):
 *       a host frame is then a frame of each document. {@code studio.py} does.</li>
 * </ul>
 */
public final class StudioPlayer {

    private static final CgVar.Text FOLDER = CgVar.text("crystalgui.studio.folder", "", CgVar.DEV | CgVar.RESTART,
            "The picture studio's folder: its inbox, what it took, and the stylesheets it loads.");
    private static final CgVar.Int IDLE_MINUTES = CgVar.integer("crystalgui.studio.idleMinutes", 20, 1, 1440,
            CgVar.DEV | CgVar.RESTART, "Minutes the picture studio waits for a job before it quits.");

    /** Seconds moved on before a picture: longer than any transition in the docs. A shot's {@code settle} replaces it. */
    private static final double SETTLE = 3;
    /** Before a sheet's id in a shot, a theme file's instead: {@code theme/mymod:midnight}. */
    private static final String THEME = "theme/";
    /** Seconds moved on between the two pictures that have to match. */
    private static final double SOAK = 0.5;
    /** Frames after a change before anything reads it: the commit, its present, then one more. */
    private static final int FRAMES = 3;
    /** Seconds of the wall a step has before its shot fails. */
    private static final double STEP_SECONDS = 20;
    /**
     * Host frames a clip waits after stepping the clock: a picture of the game's (an entity with a stroke) is drawn from
     * the frame before, so a read taken at once is the step before.
     */
    private static final int STEP_LAG = 2;
    /** Seconds a clip's frame after the first has: one takes well under a second, so one that doesn't is stuck. */
    private static final double CLIP_FRAME_SECONDS = 6;
    /** Seconds the world has to come to rest: chunks built, and the light on them. */
    private static final double SCENE_SECONDS = 90;
    /** Where the pointer waits: the screen's own corner, which no window covers. */
    private static final int AWAY = 1;

    private static final List<String> PRESSES = Arrays.asList("press", "release", "click", "type", "key", "keydown", "keyup");
    private static final Map<String, Integer> KEYS = Map.ofEntries(Map.entry("enter", CgKeyCodes.KEY_RETURN),
            Map.entry("escape", CgKeyCodes.KEY_ESCAPE), Map.entry("tab", CgKeyCodes.KEY_TAB),
            Map.entry("space", CgKeyCodes.KEY_SPACE), Map.entry("backspace", CgKeyCodes.KEY_BACK),
            Map.entry("delete", CgKeyCodes.KEY_DELETE), Map.entry("up", CgKeyCodes.KEY_UP),
            Map.entry("down", CgKeyCodes.KEY_DOWN), Map.entry("left", CgKeyCodes.KEY_LEFT),
            Map.entry("right", CgKeyCodes.KEY_RIGHT), Map.entry("home", CgKeyCodes.KEY_HOME),
            Map.entry("end", CgKeyCodes.KEY_END));

    /** One thing to do, asked each frame until it is done. */
    private record Step(String name, double seconds, BooleanSupplier done) {
    }

    /** A picture read back: rows top first, {@code 0xRRGGBB}. */
    private record Picture(int x, int y, int width, int height, int[] pixels) {
    }

    private Path folder;
    private StudioClock clock;
    /** What is left of the shot playing, front first; a step may put more at the front. */
    private final Deque<Step> steps = new ArrayDeque<>();
    private double stepSeconds;
    private int wait;

    private final Deque<JsonObject> shots = new ArrayDeque<>();
    private String job = "";
    private JsonObject results;
    private String sceneUp = "";
    @Nullable
    private JsonObject scene;
    private double commandsRun;
    /** The studio is typing: anything else typed is the user's. */
    private boolean typing;
    /** What a step is waiting for, where it can say: the reason it gives when it runs out of time. */
    private String waitingFor = "";

    @Nullable
    private JsonObject shot;
    private JsonObject result;
    /** The application on screen, and the document of the stage when it is the studio's own. */
    private String app = "", stageUp = "";
    private StudioElements elements = new StudioElements("");
    /** What the shot's pointer is over, or null for nothing. */
    @Nullable
    private String pointed;
    private float pointerX, pointerY;
    private boolean buttonDown;
    private final List<Integer> keysDown = new ArrayList<>();
    /** A shot pressed something, so its application may hold focus, text or a selection the next one shouldn't have. */
    private boolean used;
    /** The shot's application is a game screen, with no window and no desktop. */
    private boolean gameScreen;

    /** The read asked for last; a step reads it back once it has arrived. */
    @Nullable
    private volatile Picture read;
    private volatile String readFailed = "";
    private boolean reading;

    /** What the shot being played spent: host frames, nanoseconds in the PNG encode and waiting on pixel reads, and reads. */
    private long shotStart, pngNanos, readNanos, readStart;
    private int shotFrames, shotReads;
    /** Reads, in a clip held to two that match, that the next read changed: what the one read of a quick clip would miss. */
    private int unsettled;

    private double idle;
    private int poll;
    private boolean quit;

    private final StudioHost host;

    public StudioPlayer(StudioHost host) {
        this.host = host;
    }

    /** Whether the studio is typing: anything else typed is the user's. */
    public boolean typing() {
        return typing;
    }

    /** Reads the folder. False when it can't play, after telling the host why. */
    public boolean init() {
        if (FOLDER.get().isEmpty()) {
            host.fail("studio.folder", "set crystalgui.studio.folder: studio.py does");
            return false;
        }
        folder = Paths.get(FOLDER.get()).toAbsolutePath();
        Desktop.setAnimationsEnabled(false);
        return true;
    }

    /** Whether it has a folder to play from. */
    public boolean ready() {
        return folder != null;
    }

    public void end() {
        host.end();
    }

    /** What it is doing now: the step it waits on and what for, or that it waits for a job. For a host's log. */
    public String status() {
        Step step = steps.peek();
        String of = shot != null ? name(shot) : job;
        return step == null ? "no step (" + (of.isEmpty() ? "no job" : of) + ")"
                : "'" + step.name() + "' for " + (int) stepSeconds + " s of " + (int) step.seconds() + " in " + of
                + (waitingFor.isEmpty() ? "" : ": " + waitingFor);
    }

    /** Whether it is only looking for its next job: a host can sleep between frames, since nothing is playing. */
    public boolean waiting() {
        return clock != null && steps.isEmpty() && shot == null && results == null && !quit;
    }

    /** One host frame, once the desktop can be shown. */
    public void tick(float seconds) {
        if (folder == null) return;
        if (clock == null) {
            host.begin();
            clock = new StudioClock();
            ApplicationRuntime runtime = ApplicationRuntime.client();
            runtime.host().execute(() -> runtime.applications().install(StudioStage.KIND));
            ready0();
        }
        clock.frame(seconds);
        shotFrames++;
        if (wait > 0) {
            wait--;
            return;
        }
        try {
            play(seconds);
        } catch (StudioFault fault) {
            failed(fault.getMessage());
        } catch (RuntimeException | LinkageError broken) {
            CrystalGuiCore.LOGGER.error("[studio] {} threw", shot == null ? job : name(shot), broken);
            failed(broken.toString());
        }
    }

    private void play(float seconds) {
        Step step = steps.peek();
        if (step != null) {
            stepSeconds += seconds;
            if (step.done().getAsBoolean()) {
                steps.remove(step);
                stepSeconds = 0;
                waitingFor = "";
            } else if (stepSeconds > step.seconds()) {
                throw new StudioFault("'" + step.name() + "' took longer than " + (int) step.seconds() + " seconds"
                        + (waitingFor.isEmpty() ? "" : ": " + waitingFor));
            }
            return;
        }
        if (shot != null) finishShot();
        shot = shots.poll();
        if (shot != null) {
            startShot(shot);
        } else if (results != null) {
            finishJob();
        } else if (quit) {
            host.finish();
        } else {
            lookForJob(seconds);
        }
    }

    // ── Jobs ─────────────────────────────────────────────────────────────────────────────────────

    /** Says the studio can be sent jobs: what {@code studio.py} waits for. */
    private void ready0() {
        write(folder.resolve("ready"), "ready\n");
        CrystalGuiCore.LOGGER.info("[studio] ready: {}", folder);
        host.info("studio.scale", String.valueOf(UiScale.desktop()));
    }

    private void lookForJob(float seconds) {
        idle += seconds;
        if (idle > IDLE_MINUTES.get() * 60.0) {
            host.info("studio.idle", "no job for " + IDLE_MINUTES.get() + " minutes");
            quit = true;
            return;
        }
        if (++poll % 15 != 0) return;
        Path next = nextJob();
        if (next == null) return;
        idle = 0;
        JsonObject read;
        try {
            read = CgJsonOps.fromText(new String(Files.readAllBytes(next), StandardCharsets.UTF_8)).getAsJsonObject();
            Files.delete(next);
        } catch (IOException | RuntimeException bad) {
            host.fail("studio.job", next + ": " + bad);
            return;
        }
        String file = next.getFileName().toString();
        job = file.substring(0, file.length() - ".json".length());
        if (read.has("quit")) {
            quit = true;
            return;
        }
        results = new JsonObject();
        if (read.has("reload")) reload(read.getAsJsonArray("reload"));
        for (JsonElement each : read.getAsJsonArray("shots")) shots.add(each.getAsJsonObject());
        host.busy(job + ": " + shots.size() + " shots");
        scene = read.getAsJsonObject("scene");
        if (!sceneKey(scene).equals(sceneUp)) setScene(scene);
    }

    /**
     * Files of the studio's {@code assets/} that changed since the game opened ({@code "assets/mymod/materials/x.yaml"}):
     * read again before the job's shots, which wait until what they reach is built.
     */
    private void reload(JsonArray paths) {
        for (JsonElement each : paths) CgAssetReloader.changed(each.getAsString());
        CrystalGuiCore.LOGGER.info("[studio] reloading {} changed assets", paths.size());
        then("read the changed assets", () -> true);
        steps.add(new Step("the changed assets are built", STEP_SECONDS, () -> CgPipelinePrecache.remaining() == 0));
    }

    @Nullable
    private Path nextJob() {
        List<Path> waiting = new ArrayList<>();
        try (DirectoryStream<Path> inbox = Files.newDirectoryStream(folder.resolve("inbox"), "*.json")) {
            for (Path each : inbox) waiting.add(each);
        } catch (IOException none) {
            return null;
        }
        waiting.sort(null);
        return waiting.isEmpty() ? null : waiting.get(0);
    }

    private void finishJob() {
        write(out("result.json"), CgJsonOps.toText(results));
        CrystalGuiCore.LOGGER.info("[studio] job {} done", job);
        host.busy("waiting");
        results = null;
        clock.run();
    }

    // ── The world ────────────────────────────────────────────────────────────────────────────────

    /** The scene's commands run with the desktop down, then the world photographed once it is as asked and at rest. */
    /** What a scene is: its name, whether it needs a world, and its commands, so any of them changing sets it up again. */
    private static String sceneKey(JsonObject scene) {
        return text(scene, "name") + "|" + flag(scene, "world") + "|" + (scene.has("commands") ? scene.get("commands") : "");
    }

    private void setScene(JsonObject wanted) {
        sceneUp = "";
        if (!flag(wanted, "world")) {
            // No world to set or to wait for, and what is behind the desktop (a menu's panorama) may move: the desktop is the scene
            then("open the desktop", () -> {
                host.enterDesktop();
                clock.run();
                return true;
            });
            then("the desktop is up", () -> CgUiScreen.isOpen() && CgUiScreen.hasPainted() && wrong(wanted) == null);
            then("the scene is up", () -> {
                sceneUp = sceneKey(wanted);
                return true;
            });
            return;
        }
        if (!host.world()) {
            // From the main menu: the desktop comes down, the game loads its world, and the scene's commands run in it
            then("leave the menu", () -> {
                host.leaveDesktop();
                host.enterWorld();
                return true;
            });
            steps.add(new Step("the world is entered", SCENE_SECONDS, () -> host.world()));
        }
        then("close the desktop", () -> {
            host.leaveDesktop();
            command(wanted);
            host.clearToasts();
            clock.run();
            return true;
        });
        Picture[] last = new Picture[1];
        double[] same = {0, System.nanoTime() * 1e-9};
        boolean[] covered = new boolean[1];
        steps.add(new Step("the world comes to rest", SCENE_SECONDS, () -> {
            if (CgScreens.anyOpen()) {
                // With no screen in front, a key still reaches the game: Alt opens the desktop, Escape the menu
                waitingFor = "a screen keeps opening";
                CgScreens.closeFront();
                covered[0] = true;
            }
            if (!reading && !asAsked(wanted)) {
                last[0] = null;
                return false;
            }
            Picture now = screen();
            if (now == null) return false;
            if (covered[0]) {
                // It may have been read with that screen still up
                covered[0] = false;
                last[0] = null;
                return false;
            }
            double at = System.nanoTime() * 1e-9;
            boolean still = last[0] != null && Arrays.equals(last[0].pixels(), now.pixels());
            if (!still && last[0] != null) waitingFor = changes(last[0], now);
            same[0] = still ? same[0] + at - same[1] : 0;
            same[1] = at;
            last[0] = now;
            if (same[0] < number(wanted, "rest", 1)) return false;
            sceneUp = sceneKey(wanted);
            png(out("scene-" + text(wanted, "name") + ".png"), now);
            return true;
        }));
        then("open the desktop", () -> {
            host.enterDesktop();
            return true;
        });
        then("the desktop is up", () -> CgUiScreen.isOpen() && CgUiScreen.hasPainted());
        // The mouse turns the player until the desktop takes it, so the view is looked at again now it can't
        then("the world is as asked", () -> asAsked(wanted));
    }

    /** How two pictures of the screen differ: how many pixels, where, and by how much at most. */
    private static String changes(Picture from, Picture to) {
        int count = 0, most = 0, left = Integer.MAX_VALUE, top = Integer.MAX_VALUE, right = -1, bottom = -1;
        for (int i = 0; i < to.pixels().length; i++) {
            int a = from.pixels()[i], b = to.pixels()[i];
            if (a == b) continue;
            count++;
            for (int shift = 0; shift <= 16; shift += 8) {
                most = Math.max(most, Math.abs((a >> shift & 0xFF) - (b >> shift & 0xFF)));
            }
            int x = i % to.width(), y = i / to.width();
            left = Math.min(left, x);
            right = Math.max(right, x);
            top = Math.min(top, y);
            bottom = Math.max(bottom, y);
        }
        return count + " pixels changed, by up to " + most + " of 255, from " + left + "," + top + " to " + right + "," + bottom;
    }

    private void command(JsonObject wanted) {
        commandsRun = System.nanoTime() * 1e-9;
        for (JsonElement command : wanted.getAsJsonArray("commands")) {
            if (!host.command(command.getAsString())) {
                throw new StudioFault("the game took no command");
            }
        }
    }

    /** Whether the world is as the scene asks; its commands run again, once a second, until it is. */
    private boolean asAsked(JsonObject wanted) {
        String wrong = wrong(wanted);
        if (wrong == null) return true;
        waitingFor = wrong;
        if (System.nanoTime() * 1e-9 - commandsRun > 1) {
            CrystalGuiCore.LOGGER.info("[studio] {}: running the scene's commands again", wrong);
            command(wanted);
        }
        return false;
    }

    /** What about the world isn't as the scene asks, read from the game; null when it all is. */
    @Nullable
    private String wrong(JsonObject wanted) {
        JsonArray size = wanted.getAsJsonArray("screen");
        int width = host.width(), height = host.height();
        if (width != size.get(0).getAsInt() || height != size.get(1).getAsInt()) {
            return "the game is " + width + "x" + height + ", not " + size + ": was its window resized?";
        }
        return flag(wanted, "world") ? host.wrong(wanted) : null;
    }

    // ── A shot ───────────────────────────────────────────────────────────────────────────────────

    private void startShot(JsonObject next) {
        result = new JsonObject();
        if (sceneUp.isEmpty()) throw new StudioFault("the scene never came to rest");
        boolean stage = next.has("stage");
        // Neither: a picture of the desktop
        String wants = stage ? StudioStage.ID : next.has("app") ? text(next, "app") : "";
        String document = stage ? CgJsonOps.toText(next.get("stage")) : "";
        pointed = null;
        // A game screen can't become a window, or the other way round, without opening again
        boolean wasScreen = gameScreen;
        gameScreen = next.has("presents") && text(next, "presents").equals("screen");
        boolean reopen = used || gameScreen || wasScreen;
        used = false;
        clock.run();
        // Restyles what it was over, with the last shot's sheets
        then("open the desktop", () -> {
            if (!CgUiScreen.isOpen()) CgUiScreen.open();
            return true;
        });
        then("the desktop is open", () -> CgUiScreen.isOpen() && CgUiScreen.hasPainted());
        then("leave the last shot", this::letGo);
        // A shot's own commands may have changed it
        then("the world is as asked", () -> asAsked(scene));

        if (reopen || !wants.equals(app) || !document.equals(stageUp) || flag(next, "fresh")) {
            then("close what is open", () -> {
                CgUiScreen.run(() -> {
                    for (Application each : StudioElements.applications().running()) {
                        CgUiScreen.desktop().applicationHost().close(each);
                    }
                });
                return true;
            });
            // Its window too: one left behind shows through the next one's glass
            then("what was open has closed", () -> {
                boolean[] closed = {false};
                CgUiScreen.run(() -> closed[0] = StudioElements.applications().running().isEmpty()
                        && CgUiScreen.desktop().windowManager().visibleWindows().isEmpty());
                return closed[0];
            });
            then("get ready for " + wants, () -> {
                app = wants;
                stageUp = document;
                elements = new StudioElements(wants);
                if (stage) StudioStage.document(document);
                return true;
            });
        }
        float scale = (float) number(next, "scale", UiScale.screen());
        then("set the scale", () -> {
            if (Math.abs(UiScale.desktop() - scale) >= 0.01f) {
                Preferences.update(p -> p.withDesktopScale(scale / UiScale.screen()));
            }
            return true;
        });
        then("the scale is " + scale, () -> Math.abs(UiScale.desktop() - scale) < 0.01f);
        // Only now: until its own sheets load, a warning is about the last shot's
        then("begin", () -> {
            CrystalGuiCore.LOGGER.info("[studio] begin {}", name(next));
            shotStart = System.nanoTime();
            shotFrames = 0;
            shotReads = 0;
            unsettled = 0;
            readNanos = 0;
            pngNanos = 0;
            return true;
        });
        if (next.has("sheets")) {
            for (Map.Entry<String, JsonElement> sheet : next.getAsJsonObject("sheets").entrySet()) {
                load(sheet.getKey(), sheet.getValue().getAsString());
            }
        }
        if (gameScreen) openScreen(wants);
        else if (!wants.isEmpty()) open(wants, next);
        if (next.has("do")) {
            for (JsonElement action : next.getAsJsonArray("do")) act(action.getAsJsonArray());
        }
        if (next.has("clip")) clip(next);
        else still(next);
    }

    private void openScreen(String wants) {
        then("open " + wants + " as a game screen", () -> {
            ApplicationKind kind = StudioElements.applications().byId(wants);
            if (kind == null) throw new StudioFault("no application is called " + wants);
            kind.open().as(Presentation.SCREEN).show();
            return true;
        });
        then(wants + " is drawn", () -> screenShows() && StudioElements.document(wants) instanceof AppDocument own
                && own.hasClient() && own.presentedFrames() > FRAMES);
    }

    /** Whether the shot's application is the game screen in front. */
    private boolean screenShows() {
        Application running = StudioElements.running(app);
        ApplicationFrame frame = running == null ? null : DesktopApplicationHost.frameOf(running);
        return frame != null && frame.presentation() == Presentation.SCREEN && !CgUiScreen.isOpen() && CgScreens.anyOpen();
    }

    private void open(String wants, JsonObject next) {
        then("open " + wants, () -> {
            if (StudioElements.running(wants) != null) return true;
            ApplicationKind kind = StudioElements.applications().byId(wants);
            if (kind == null) throw new StudioFault("no application is called " + wants);
            kind.open().as(Presentation.WINDOW).show();
            return true;
        });
        then(wants + " is drawn", () -> {
            boolean[] shown = {false};
            CgUiScreen.run(() -> shown[0] = StudioElements.portal(wants) != null);
            return shown[0] && StudioElements.document(wants) instanceof AppDocument document2
                    && document2.hasClient() && document2.presentedFrames() > FRAMES
                    && (!next.has("stage") || StudioStage.current());
        });
        theme(wants, next.has("theme") ? text(next, "theme") : null);
        if (next.has("window")) place(next.getAsJsonArray("window"));
        // A document starts with its pointer at its own corner, hovering what is there, until one passes over it
        then("pass over the window", () -> {
            Place window = elements.find(StudioElements.WINDOW);
            return point(window.centreX(), window.centreY());
        });
        then("leave the window", () -> point(AWAY, AWAY));
    }

    /** The application in {@code theme}, or in its kind's when null, so a shot never inherits the last shot's. */
    private void theme(String wants, @Nullable String theme) {
        long[] from = new long[1];
        String[] want = new String[1];
        then("set the theme", () -> {
            Application running = StudioElements.running(wants);
            AppContext context = StudioElements.applications().contextOf(running);
            want[0] = theme != null ? theme : StudioElements.applications().kindOf(running).theme();
            if (!Objects.equals(context.theme(), want[0])) context.setTheme(want[0]);
            from[0] = StudioElements.document(wants) instanceof AppDocument document ? document.presentedFrames() : 0;
            return true;
        });
        then("the theme is drawn", () -> StudioElements.document(wants) instanceof AppDocument document
                && (want[0] == null || document.ask(() -> want[0].equals(document.document().theme().id())))
                && document.presentedFrames() > from[0] + FRAMES);
    }

    /** {@code css} as {@code id}'s sheet: written to the override folder, then changed as a watched save changes it. */
    private void load(String id, String css) {
        if (id.startsWith(THEME)) {
            themeFile(id.substring(THEME.length()), css);
            return;
        }
        int colon = id.indexOf(':');
        String path = "assets/" + id.substring(0, colon) + "/ui/styles/" + id.substring(colon + 1) + ".css";
        then("save " + id, () -> {
            write(folder.resolve(path), css);
            StyleSheetRegistry.of(id);   // read before it opens, so the first frame has it
            CgAssetReloader.changed(path);
            return true;
        });
        then("reload " + id, () -> css.equals(StyleSheetRegistry.of(id).source()));
    }

    /** {@code css} as the theme file {@code id} names, such as a step's version of it, changed as a watched save does. */
    private void themeFile(String id, String css) {
        int colon = id.indexOf(':');
        String path = "assets/" + id.substring(0, colon) + "/ui/themes/" + id.substring(colon + 1) + ".css";
        then("save the theme " + id, () -> {
            write(folder.resolve(path), css);
            CgAssetReloader.changed(path);
            return true;
        });
        // The file's own @id, which is the id the page gives it too
        then("reload the theme " + id, () -> ThemeRegistry.get(id) != null && css.equals(ThemeRegistry.get(id).source()));
    }

    /** The window exactly at a place and size, given in the desktop's own units. */
    private void place(JsonArray at) {
        float left = at.get(0).getAsFloat(), top = at.get(1).getAsFloat();
        float width = at.get(2).getAsFloat(), height = at.get(3).getAsFloat();
        then("place the window", () -> {
            CgUiScreen.run(() -> {
                WindowFrame frame = StudioElements.window(app);
                if (frame == null) throw new StudioFault(app + " has no window");
                frame.resizeTo(width, height);
                frame.moveTo(left, top);
                CgUiScreen.desktop().windowManager().activate(frame);
            });
            return true;
        });
        then("the window is in place", () -> {
            Place now = elements.find(StudioElements.WINDOW);
            float scale = UiScale.desktop();
            return near(now.x(), left * scale) && near(now.y(), top * scale) && near(now.width(), width * scale)
                    && near(now.height(), height * scale);
        });
    }

    private static boolean near(float a, float b) {
        return Math.abs(a - b) < 0.5f;
    }

    private void act(JsonArray action) {
        String verb = action.get(0).getAsString();
        String on = action.size() > 1 ? action.get(1).getAsString() : "";
        if (PRESSES.contains(verb)) used = true;
        switch (verb) {
            case "point" -> then("point at " + on, () -> pointAt(on, action));
            case "away" -> then("point away", () -> {
                pointed = null;
                return point(AWAY, AWAY);
            });
            case "press" -> {
                then("point at " + on, () -> pointAt(on, action));
                then("press " + on, () -> button(true));
            }
            case "release" -> then("release", () -> button(false));
            case "click" -> {
                then("point at " + on, () -> pointAt(on, action));
                then("press " + on, () -> button(true));
                then("release " + on, () -> button(false));
            }
            case "scroll" -> {
                float turns = action.get(2).getAsFloat();
                then("point at " + on, () -> pointAt(on));
                // Past the SCREEN stage, where a held pointer's wheel stops too
                then("scroll " + on, () -> {
                    CgUiScreen.viewport().consumeMouseEvent(new CgSystemInput.Mouse.Event(Math.round(pointerX),
                            Math.round(pointerY), 0, 0, -1, false, turns, System.currentTimeMillis()));
                    return true;
                });
            }
            case "type" -> then("type " + on, () -> {
                typing = true;
                try {
                    for (char c : on.toCharArray()) {
                        CgInputStage.SCREEN.character(new CgSystemInput.Keyboard.Event(c, 0, true, false,
                                System.currentTimeMillis()));
                    }
                } finally {
                    typing = false;
                }
                return true;
            });
            case "key" -> {
                int key = keyCalled(on);
                then("press " + on, () -> key(key, true));
                then("release " + on, () -> key(key, false));
            }
            case "keydown" -> {
                int key = keyCalled(on);
                then("hold " + on, () -> key(key, true));
            }
            case "keyup" -> {
                int key = keyCalled(on);
                then("let go of " + on, () -> key(key, false));
            }
            case "wait" -> {
                then("wait " + on, () -> {
                    clock.forward(Double.parseDouble(on));
                    return true;
                });
                then("waited " + on, clock::still);
                then("run on", () -> {
                    clock.run();
                    return true;
                });
            }
            case "command" -> then("run " + on, () -> {
                if (!host.command(on)) {
                    throw new StudioFault("the game took no command");
                }
                return true;
            });
            case "until" -> then("until " + on, () -> elements.look(on) != null);
            // As the page's Java does, such as feedPanel.setTheme(...): ["theme", ".panel", "mymod:winter-den"]
            case "theme" -> then("put " + on + " in a theme", () -> elements.setTheme(on, action.get(2).getAsString()));
            default -> throw new StudioFault("no action is called " + verb);
        }
    }

    private static int keyCalled(String name) {
        Integer key = KEYS.get(name);
        if (key == null) throw new StudioFault("no key is called " + name);
        return key;
    }

    private boolean pointAt(String name) {
        Place at = elements.find(name);
        pointed = name;
        return point(at.centreX(), at.centreY());
    }

    /** At {@code name}'s centre, or {@code ["point", name, 20, 300]}: that far from its top-left, unscaled. */
    private boolean pointAt(String name, JsonArray action) {
        float[] at = spot(name, action);
        pointed = name;
        return point(at[0], at[1]);
    }

    /** An element's centre, or the spot inside it that an action names. */
    private float[] spot(String name, JsonArray action) {
        Place at = elements.find(name);
        if (action.size() < 4) return new float[]{at.centreX(), at.centreY()};
        float scale = UiScale.desktop();
        float x = action.get(2).getAsFloat() * scale, y = action.get(3).getAsFloat() * scale;
        if (x < 0f || y < 0f || x >= at.width() || y >= at.height()) {
            throw new StudioFault(action + " isn't inside '" + name + "'");
        }
        return new float[]{at.x() + x, at.y() + y};
    }

    /**
     * Where the pointer is in a picture, and the cursor CrystalGUI shows there, or null if it's away. The computer draws
     * the cursor, so it's never in the picture itself.
     */
    private JsonElement pointer(Picture taken) {
        if (gameScreen || pointerX == AWAY && pointerY == AWAY) return JsonNull.INSTANCE;
        JsonObject at = new JsonObject();
        at.add("x", new JsonPrimitive(pointerX - taken.x()));
        at.add("y", new JsonPrimitive(pointerY - taken.y()));
        at.add("cursor", new JsonPrimitive(CgUiScreen.document().input().currentCursor().cssName));
        return at;
    }

    /** Away first, so letting go presses nothing. */
    private boolean letGo() {
        point(AWAY, AWAY);
        if (buttonDown) button(false);
        for (int key : new ArrayList<>(keysDown)) key(key, false);
        return true;
    }

    private boolean point(float x, float y) {
        pointerX = x;
        pointerY = y;
        if (CgUiScreen.isInstalled() && CgUiScreen.isOpen()) CgUiScreen.hostPointer(CgUiScreen.document(), x, y, -1, false);
        return true;
    }

    private boolean button(boolean down) {
        buttonDown = down;
        CgUiScreen.hostPointer(CgUiScreen.document(), pointerX, pointerY, 0, down);
        return true;
    }

    private boolean key(int key, boolean down) {
        keysDown.remove((Integer) key);
        if (down) keysDown.add(key);
        CgUiScreen.hostKey(key, down);
        return true;
    }

    /** The shot's one picture, once nothing is loading or moving. */
    private void still(JsonObject next) {
        settle(next);
        boolean moving = flag(next, "moving");
        Picture[] first = new Picture[1];
        int[] crop = new int[4];
        steps.add(new Step("two pictures match", STEP_SECONDS, () -> {
            Picture now = picture(next, crop);
            if (now == null) return false;
            // Every time, not only for a match: rain, for one, is why there isn't a match
            check(next);
            // Two pictures match while a transition waits out its delay, too
            boolean waiting = !moving && elements.transitioning();
            waitingFor = waiting ? "a transition is still running, or waiting to start" : "";
            if (!waiting && first[0] != null && Arrays.equals(first[0].pixels(), now.pixels())) {
                png(out(name(next) + ".png"), now);
                measure(next, now);
                return true;
            }
            first[0] = now;
            if (!moving) clock.forward(SOAK);
            wait = FRAMES + 2;
            return false;
        }));
    }

    /** A picture a frame, each {@code 1 / fps} seconds after the last: {@code start} begins what moves. */
    private void clip(JsonObject next) {
        JsonObject clip = next.getAsJsonObject("clip");
        double fps = number(clip, "fps", 30);
        int frames = (int) Math.round(number(clip, "seconds", 1) * fps);
        List<Later> later = new ArrayList<>();
        if (clip.has("later")) {
            for (JsonElement each : clip.getAsJsonArray("later")) later.add(Later.of(each.getAsJsonArray(), fps, frames));
        }
        JsonArray pointers = new JsonArray();
        // Every frame held to two matching reads, as the first is: for comparing with the quick way (STUDIO_EVERY_FRAME=1)
        boolean everyFrame = flag(next, "every_frame");
        // A picture that moves by itself (a walking entity) has no still frame to wait for: each is the one read
        boolean moves = flag(next, "moving") && !everyFrame;
        settle(next);
        if (clip.has("start")) {
            for (JsonElement action : clip.getAsJsonArray("start")) act(action.getAsJsonArray());
        }
        for (int i = 0; i < frames; i++) {
            int frame = i;
            // The first frame is what started, before it has moved. The step is read the next frame it is still: the frame
            // that follows it draws the new time, so nothing waits beyond that
            if (frame > 0) steps.add(new Step("step the clock", STEP_SECONDS, () -> {
                clock.step(1.0 / fps);
                wait = STEP_LAG;
                return true;
            }));
            // As with the first frame, an action's frame is what it started, before it has moved
            for (Later each : later) {
                if (each.glides()) glide(each, frame);
                else if (each.frame == frame) act(each.action);
            }
            Picture[] first = new Picture[1];
            int[] crop = new int[4];
            steps.add(new Step("frame " + frame + " holds still", frame == 0 ? STEP_SECONDS : CLIP_FRAME_SECONDS, () -> {
                if (!clock.still()) return false;
                Picture now = picture(next, crop);
                if (now == null) return false;
                // The first frame is held to two reads that match, so nothing is still loading. After it only the clock
                // moves, one step at a time, and one read is the frame
                if (first[0] != null && !Arrays.equals(first[0].pixels(), now.pixels())) unsettled++;
                if (moves || frame > 0 && !everyFrame || first[0] != null && Arrays.equals(first[0].pixels(), now.pixels())) {
                    png(out(String.format("%s-%04d.png", name(next), frame)), now);
                    pointers.add(pointer(now));
                    if (frame == 0) {
                        check(next);
                        measure(next, now);
                    }
                    return true;
                }
                first[0] = now;
                wait = 1;
                return false;
            }));
        }
        result.add("frames", new JsonPrimitive(frames));
        result.add("fps", new JsonPrimitive(fps));
        result.add("pointers", pointers);
    }

    /** Something a clip does partway through. A glide lasts for some frames; anything else happens in one. */
    private static final class Later {
        final int frame, lasts;
        final JsonArray action;
        /** Where a glide set off from. */
        float fromX, fromY;

        private Later(int frame, int lasts, JsonArray action) {
            this.frame = frame;
            this.lasts = lasts;
            this.action = action;
        }

        /** {@code [seconds, action]}. A glide is {@code ["glide", element, seconds]}, with a spot before its seconds or not. */
        static Later of(JsonArray timed, double fps, int frames) {
            double at = timed.get(0).getAsDouble();
            JsonArray action = timed.get(1).getAsJsonArray();
            boolean glides = action.get(0).getAsString().equals("glide");
            if (glides && action.size() != 3 && action.size() != 5) {
                throw new StudioFault(action + " needs an element, an exact spot if you want one, and how many seconds it takes");
            }
            int frame = (int) Math.round(at * fps);
            int lasts = glides ? (int) Math.max(1, Math.round(action.get(action.size() - 1).getAsDouble() * fps)) : 0;
            if (frame <= 0 || frame + lasts >= frames) {
                throw new StudioFault(action + " is " + at + " seconds into a clip, which isn't between its start and end");
            }
            return new Later(frame, lasts, action);
        }

        boolean glides() {
            return lasts > 0;
        }
    }

    /** One frame of a glide. The pointer really moves, so an element reacts when the pointer reaches it. */
    private void glide(Later glide, int frame) {
        if (frame < glide.frame || frame > glide.frame + glide.lasts) return;
        String on = glide.action.get(1).getAsString();
        then("glide to " + on, () -> {
            if (frame == glide.frame) {
                glide.fromX = pointerX;
                glide.fromY = pointerY;
            }
            float[] to = spot(on, glide.action);
            float part = (frame - glide.frame) / (float) glide.lasts;
            part = part * part * (3f - 2f * part);
            return point(glide.fromX + (to[0] - glide.fromX) * part, glide.fromY + (to[1] - glide.fromY) * part);
        });
    }

    private void settle(JsonObject next) {
        then("hold the carets still", () -> {
            elements.steadyCarets();
            return true;
        });
        then("move time on", () -> {
            clock.forward(number(next, "settle", SETTLE));
            return true;
        });
        then("time has moved on", clock::still);
    }

    /** The world is as the scene asks, the pointer is where the shot put it, and the window hasn't moved. */
    private void check(JsonObject next) {
        String wrong = wrong(scene);
        if (wrong != null) throw new StudioFault(wrong);
        if (gameScreen && !screenShows()) throw new StudioFault("the app's game screen isn't in front");
        if (!gameScreen && !CgUiScreen.isOpen()) throw new StudioFault("the desktop isn't open");
        if (next.has("stage") && !StudioStage.current()) throw new StudioFault("the stage shows an older document");
        if (pointed != null) {
            if (!elements.find(pointed).hovered()) throw new StudioFault("the pointer isn't over '" + pointed + "'");
        } else if (!gameScreen && elements.anythingHovered()) {
            throw new StudioFault("the pointer is over the window, but the shot doesn't point at anything");
        }
        if (next.has("window")) {
            Place now = elements.find(StudioElements.WINDOW);
            float scale = UiScale.desktop();
            JsonArray at = next.getAsJsonArray("window");
            if (!near(now.x(), at.get(0).getAsFloat() * scale) || !near(now.y(), at.get(1).getAsFloat() * scale)) {
                throw new StudioFault("the window moved to " + now.x() + ", " + now.y());
            }
        }
    }

    private void measure(JsonObject next, Picture taken) {
        JsonObject places = new JsonObject();
        if (next.has("measure")) {
            for (JsonElement each : next.getAsJsonArray("measure")) {
                places.add(each.getAsString(), elements.find(each.getAsString()).json(taken.x(), taken.y()));
            }
        }
        if (!app.isEmpty() && !gameScreen) {
            places.add(StudioElements.WINDOW, elements.find(StudioElements.WINDOW).json(taken.x(), taken.y()));
        }
        result.add("places", places);
        result.add("x", new JsonPrimitive(taken.x()));
        result.add("y", new JsonPrimitive(taken.y()));
        result.add("width", new JsonPrimitive(taken.width()));
        result.add("height", new JsonPrimitive(taken.height()));
        result.add("scale", new JsonPrimitive(UiScale.desktop()));
        result.add("pointer", pointer(taken));
    }

    private void finishShot() {
        result.add("ok", new JsonPrimitive(true));
        results.add(name(shot), result);
        CrystalGuiCore.LOGGER.info("[studio] end {}", name(shot));
        timed();
        shot = null;
    }

    private void timed() {
        long wall = System.nanoTime() - shotStart;
        CrystalGuiCore.LOGGER.info("[studio] time {}: {} ms wall, {} frames, {} reads {} ms, png {} ms, {} reads not final",
                name(shot), wall / 1_000_000, shotFrames, shotReads, readNanos / 1_000_000, pngNanos / 1_000_000, unsettled);
    }

    private void failed(String why) {
        steps.clear();
        stepSeconds = 0;
        waitingFor = "";
        reading = false;
        if (shot == null) {
            // The scene: none of the job's shots can be taken
            CrystalGuiCore.LOGGER.error("[studio] {} failed: {}", job, why);
            if (results == null) {
                host.fail("studio", why);
                return;
            }
            for (JsonObject each : shots) results.add(name(each), failure(why));
            shots.clear();
            return;
        }
        results.add(name(shot), failure(why));
        // The picture is made of all its shots, so the others are not worth the time the first one just lost
        String picture = pictureOf(name(shot));
        for (Iterator<JsonObject> each = shots.iterator(); each.hasNext(); ) {
            JsonObject other = each.next();
            if (!pictureOf(name(other)).equals(picture)) continue;
            results.add(name(other), failure("not taken: " + name(shot) + " failed first: " + why));
            each.remove();
        }
        CrystalGuiCore.LOGGER.error("[studio] {} failed: {}", name(shot), why);
        host.screenshot(out("failed-" + name(shot) + ".png"));
        CrystalGuiCore.LOGGER.info("[studio] end {}", name(shot));
        // Whatever it left open or pressed is not the next shot's
        letGo();
        used = true;
        app = "";
        shot = null;
    }

    /** A shot's picture: its id without the panel's number, {@code page--picture} from {@code page--picture--2}. */
    private static String pictureOf(String shotId) {
        String[] parts = shotId.split("--");
        return parts.length >= 3 ? parts[0] + "--" + parts[1] : shotId;
    }

    private static JsonObject failure(String why) {
        JsonObject out = new JsonObject();
        out.add("ok", new JsonPrimitive(false));
        out.add("error", new JsonPrimitive(why));
        return out;
    }

    /** {@code work} at the end of the shot, then {@link #FRAMES} frames for what it changed to show. */
    private void then(String name, BooleanSupplier work) {
        steps.add(new Step(name, STEP_SECONDS, () -> {
            if (!work.getAsBoolean()) return false;
            wait = FRAMES;
            return true;
        }));
    }

    // ── Pixels ───────────────────────────────────────────────────────────────────────────────────

    /** The shot's part of the screen, a few frames after it is first asked for; null until then. */
    @Nullable
    private Picture picture(JsonObject next, int[] crop) {
        if (!reading) {
            if (!clock.still()) return null;
            System.arraycopy(crop(next), 0, crop, 0, 4);
        }
        return read(crop[0], crop[1], crop[2], crop[3]);
    }

    @Nullable
    private Picture screen() {
        return read(0, 0, host.width(), host.height());
    }

    @Nullable
    private Picture read(int x, int y, int width, int height) {
        if (!reading) {
            if (width <= 0 || height <= 0) return null;   // nothing has drawn yet
            reading = true;
            readStart = System.nanoTime();
            shotReads++;
            read = null;
            readFailed = "";
            host.pixels(x, y, width, height, new StudioHost.Pixels() {
                @Override
                public void accept(int[] pixels) {
                    read = new Picture(x, y, width, height, pixels);
                }

                @Override
                public void failed(String reason) {
                    readFailed = reason;
                }
            });
            return null;
        }
        if (!readFailed.isEmpty()) throw new StudioFault("the screen couldn't be read: " + readFailed);
        Picture arrived = read;
        if (arrived != null) {
            reading = false;
            readNanos += System.nanoTime() - readStart;
        }
        return arrived;
    }

    /** What the shot shows: x, y, width and height on the screen. */
    private int[] crop(JsonObject next) {
        if (next.has("crop") && next.get("crop").isJsonArray()) {
            JsonArray at = next.getAsJsonArray("crop");
            float scale = UiScale.desktop();
            int left = Math.round(at.get(0).getAsFloat() * scale), top = Math.round(at.get(1).getAsFloat() * scale);
            int across = Math.round(at.get(2).getAsFloat() * scale), down = Math.round(at.get(3).getAsFloat() * scale);
            if (left < 0 || top < 0 || left + across > host.width()
                    || top + down > host.height()) {
                throw new StudioFault("the crop " + at + " doesn't fit on the screen");
            }
            return new int[] {left, top, across, down};
        }
        String of = next.has("crop") ? text(next, "crop") : StudioElements.WINDOW;
        int width = host.width(), height = host.height();
        if (of.equals("screen")) return new int[] {0, 0, width, height};
        Place place = elements.find(of);
        float around = (float) number(next, "around", 0) * UiScale.desktop();
        int left = Math.round(place.x() - around), top = Math.round(place.y() - around);
        int right = Math.round(place.x() + place.width() + around);
        int bottom = Math.round(place.y() + place.height() + around);
        if (left < 0 || top < 0 || right > width || bottom > height) {
            throw new StudioFault("'" + of + "' with " + around + " pixels around it doesn't fit on the " + width + "x"
                    + height + " screen");
        }
        return new int[] {left, top, right - left, bottom - top};
    }

    private void png(Path file, Picture picture) {
        long began = System.nanoTime();
        try {
            CgAtomicFile.write(file, host.png(picture.pixels(), picture.width(), picture.height()));
        } catch (IOException failed) {
            throw new StudioFault("couldn't write " + file + ": " + failed);
        } finally {
            pngNanos += System.nanoTime() - began;
        }
    }

    // ── Files and JSON ───────────────────────────────────────────────────────────────────────────

    private Path out(String name) {
        return folder.resolve("out").resolve(job).resolve(name);
    }

    private static void write(Path file, String text) {
        try {
            Files.createDirectories(file.getParent());
            CgAtomicFile.write(file, text.getBytes(StandardCharsets.UTF_8));
        } catch (IOException failed) {
            throw new StudioFault("couldn't write " + file + ": " + failed);
        }
    }

    private static String name(JsonObject shot) {
        return text(shot, "id");
    }

    private static String text(JsonObject in, String key) {
        if (!in.has(key)) throw new StudioFault("'" + key + "' is missing from " + CgJsonOps.toText(in));
        return in.get(key).getAsString();
    }

    private static double number(JsonObject in, String key, double otherwise) {
        return in.has(key) ? in.get(key).getAsDouble() : otherwise;
    }

    private static boolean flag(JsonObject in, String key) {
        return in.has(key) && in.get(key).getAsBoolean();
    }
}
