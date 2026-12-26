package com.crystalgui.gauntlet.studio;

import com.crystalgraphics.platform.service.CgCursorService;
import com.crystalgui.core.cursor.Cursor;
import com.crystalgui.core.cursor.CursorArt;
import com.crystalgui.core.cursor.CursorBitmaps;
import java.util.Base64;
import com.crystalgraphics.mc.CgAssetReloader;
import com.crystalgraphics.platform.input.CgInputStage;
import com.crystalgraphics.platform.input.CgKeyCodes;
import com.crystalgraphics.platform.input.CgSystemInput;
import com.crystalgraphics.platform.io.CgAtomicFile;
import com.crystalgraphics.platform.service.CgScreens;
import com.crystalgraphics.render.CgFrameClock;
import com.crystalgraphics.render.precache.CgPipelinePrecache;
import com.crystalgraphics.serialization.format.CgJsonOps;
import com.crystalgraphics.variable.CgVar;
import com.crystalgui.core.CrystalGuiCore;
import com.crystalgui.application.AppContext;
import com.crystalgui.application.Application;
import com.crystalgui.application.ApplicationDocument;
import com.crystalgui.application.ApplicationFrame;
import com.crystalgui.application.ApplicationKind;
import com.crystalgui.application.ApplicationRuntime;
import com.crystalgui.application.Presentation;
import com.crystalgui.core.notify.NotificationService;
import com.crystalgui.core.settings.Preferences;
import com.crystalgui.desktop.Desktop;
import com.crystalgui.desktop.app.AppDocument;
import com.crystalgui.desktop.app.ClientPortal;
import com.crystalgui.desktop.app.DesktopApplicationHost;
import com.crystalgui.desktop.window.WindowFrame;
import com.crystalgui.gauntlet.studio.StudioElements.Place;
import com.crystalgui.screen.CgUiScreen;
import com.crystalgui.screen.UiScale;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.style.sheet.StyleSheetRegistry;
import com.crystalgui.style.theme.ThemeRegistry;
import com.crystalgui.ui.dom.UIElement;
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
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.BooleanSupplier;

import static com.crystalgui.gauntlet.studio.StudioCard.flag;
import static com.crystalgui.gauntlet.studio.StudioCard.number;
import static com.crystalgui.gauntlet.studio.StudioCard.text;

/**
 * The docs' picture studio's player: reads jobs from {@code <folder>/inbox}, sets each batch of shots up on the desktop
 * side by side and writes their pictures and {@code result.json} under {@code <folder>/out/<job>/}. It knows no game: a
 * {@link StudioHost} gives it the screen, its pixels and the world, so Minecraft ({@code StudioTest}) and the GL harness
 * play the same shots. {@code tools/studio/studio.py} writes the jobs, so run that, not this.
 *
 * <pre>{@code
 * StudioPlayer player = new StudioPlayer(host);
 * player.init();            // false: the host was told why
 * player.tick(seconds);     // once a frame, from when the desktop is up
 * }</pre>
 *
 * <p>A job is {@code <folder>/inbox/<name>.json}, put there whole by a rename: a scene and batches of shots. A batch's
 * shots are on screen together, on one clock, so their windows must not overlap and at most one may use the pointer or
 * keyboard. One shot:</p>
 *
 * <pre>{@code
 * {"id": "step-16-hover",
 *  "app": "wolfquest:quest",                          // or "stage": a UI document; neither, for the desktop
 *  "sheets": {"wolfquest:quest": "#accept:hover {"},  // each whole, in place of the app's own
 *  "scale": 1,                                        // the desktop's; crystalgui.ui.screenScale unless it says
 *  "theme": "crystalgui:crystal-light",                // the application's; its kind's unless it says
 *  "window": [80, 60, 480, 360],                      // left, top, width, height, unscaled
 *  "under": [160, 120, 960, 720, 0, 0],               // that part of the scene's picture, moved by the last two pixels
 *  "do": [["point", "#accept"]],                      // point away click press release type key keydown keyup scroll wait until command
 *  "measure": ["#accept"],
 *  "crop": "window", "around": 32,                    // an element's name, "window" or "screen", and what's around it
 *  "numbers": true}                                    // writes <id>.numbers (StudioNumbers) in place of pixels
 * }</pre>
 *
 * <ul>
 *   <li>Time is the studio's ({@link StudioClock}): moved on until transitions end, then held while pictures are read.</li>
 *   <li>A still is kept once two in a row match, the second {@link #SOAK} seconds on: nothing loads or moves.</li>
 *   <li>Pictures are raw pixels ({@link StudioFiles}); a card's {@code <id>.done}, its result, follows them.</li>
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

    private static final boolean TIMINGS = CgVar.bool("crystalgui.studio.timings", false, CgVar.DEV | CgVar.RESTART,
            "The picture studio logs what each step of a batch cost.").get();

    /** Seconds moved on before a picture: longer than any transition in the docs. A shot's {@code settle} replaces it. */
    private static final double SETTLE = 3;
    /** Before a sheet's id in a shot, a theme file's instead: {@code theme/mymod:midnight}. */
    private static final String THEME = "theme/";
    /**
     * Seconds of the wall a batch is up before a picture counts. Two matching reads can't tell what is finished from what
     * hasn't started: a shader still compiling draws nothing twice running.
     */
    private static final double UP = 0.15, UP_SLOW = 0.5;
    /** Seconds moved on between the two pictures that have to match. */
    private static final double SOAK = 0.5;
    /** Frames after a change the screen shows it: the commit, its present, then one more. */
    private static final int FRAMES = 3;
    /**
     * Host frames a clip waits after stepping the clock: a picture of the game's (an entity with a stroke) is drawn from
     * the frame before, so a read taken at once is the step before.
     */
    private static final int STEP_LAG = 2;
    /** Reads of a clip's frames in flight before the clock waits for them. */
    private static final int IN_FLIGHT = 48;
    /** Seconds a clip's frame after the first has: one takes well under a second, so one that doesn't is stuck. */
    private static final double CLIP_FRAME_SECONDS = 6;
    /** Seconds the world has to come to rest: chunks built, and the light on them. */
    private static final double SCENE_SECONDS = 90;
    /** Where the pointer waits: the screen's own corner, which no window covers. */
    private static final int AWAY = 1;

    private static final List<String> PRESSES = Arrays.asList("press", "release", "click", "type", "key", "keydown", "keyup", "drawing");
    private static final Map<String, Integer> KEYS = Map.ofEntries(Map.entry("enter", CgKeyCodes.KEY_RETURN),
            Map.entry("escape", CgKeyCodes.KEY_ESCAPE), Map.entry("tab", CgKeyCodes.KEY_TAB),
            Map.entry("space", CgKeyCodes.KEY_SPACE), Map.entry("backspace", CgKeyCodes.KEY_BACK),
            Map.entry("delete", CgKeyCodes.KEY_DELETE), Map.entry("up", CgKeyCodes.KEY_UP),
            Map.entry("down", CgKeyCodes.KEY_DOWN), Map.entry("left", CgKeyCodes.KEY_LEFT),
            Map.entry("right", CgKeyCodes.KEY_RIGHT), Map.entry("home", CgKeyCodes.KEY_HOME),
            Map.entry("end", CgKeyCodes.KEY_END));
    /** The keys that are called what's printed on them. Their codes follow each other along a row of the keyboard. */
    private static final String[] KEY_ROWS = {"1234567890", "qwertyuiop", "asdfghjkl", "zxcvbnm"};
    private static final int[] ROW_STARTS = {CgKeyCodes.KEY_1, CgKeyCodes.KEY_Q, CgKeyCodes.KEY_A, CgKeyCodes.KEY_Z};

    /** A picture read back: rows top first, {@code 0xRRGGBB}. */
    private record Picture(int x, int y, int width, int height, int[] pixels) {
    }

    /** One read of the screen, asked for and not yet back. */
    private static final class Read {
        final int x, y, width, height;
        final long asked = System.nanoTime();
        @Nullable
        volatile Picture arrived;
        volatile String failed = "";

        Read(int[] at) {
            x = at[0];
            y = at[1];
            width = at[2];
            height = at[3];
        }

        boolean answered() {
            if (!failed.isEmpty()) throw new StudioFault("the screen couldn't be read: " + failed);
            return arrived != null;
        }
    }

    private Path folder;
    private StudioClock clock;
    private final StudioFiles files = new StudioFiles();
    /** What is left of the scene or the batch playing. */
    private final StudioSteps batch = new StudioSteps();

    private final Deque<List<StudioCard>> batches = new ArrayDeque<>();
    private List<StudioCard> cards = new ArrayList<>();
    private String job = "";
    private JsonObject results;
    private String sceneUp = "";
    @Nullable
    private JsonObject scene;
    private double commandsRun;
    /** The studio is typing: anything else typed is the user's. */
    private boolean typing;
    /** Pictures one of whose shots failed: the rest of their shots are not worth taking. */
    private final Set<String> lost = new HashSet<>();

    /** The game has shown a batch once already. */
    private boolean warm;
    private float pointerX = AWAY, pointerY = AWAY;
    private boolean buttonDown;
    private final List<Integer> keysDown = new ArrayList<>();
    /** The batch's card that uses the real pointer or the keyboard, or null; every other points with its own. */
    @Nullable
    private StudioCard hostCard;
    /** The batch is a game screen, with no window and no desktop. */
    private boolean gameScreen;
    @Nullable
    private StyleSheet under;
    @Nullable
    private UIElement underLayer;
    @Nullable
    private Read screenRead;

    private long batchStart, setUpAt;
    private int batchFrames, batchReads;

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
        files.close();
        host.end();
    }

    /** What it is doing now: the step it waits on and what for, or that it waits for a job. For a host's log. */
    public String status() {
        String of = cards.isEmpty() ? job : cards.get(0).id + (cards.size() > 1 ? " and " + (cards.size() - 1) + " more" : "");
        return batch.isEmpty() ? "no step (" + (of.isEmpty() ? "no job" : of) + ")" : batch + " in " + of;
    }

    /** Whether it is only looking for its next job: a host can sleep between frames, since nothing is playing. */
    public boolean waiting() {
        return clock != null && batch.isEmpty() && cards.isEmpty() && results == null && !quit;
    }

    /** One host frame, once the desktop can be shown. */
    public void tick(float seconds) {
        if (folder == null) return;
        if (clock == null) {
            host.begin();
            clock = new StudioClock();
            ready0();
        }
        clock.frame(seconds);
        batchFrames++;
        try {
            play(seconds);
        } catch (StudioFault fault) {
            failed(fault.getMessage());
        } catch (RuntimeException | LinkageError broken) {
            CrystalGuiCore.LOGGER.error("[studio] {} threw", status(), broken);
            failed(broken.toString());
        }
    }

    private void play(float seconds) {
        if (!batch.run(seconds)) return;
        if (!cards.isEmpty()) finishBatch();
        List<StudioCard> next = batches.poll();
        if (next != null) {
            startBatch(next);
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
        lost.clear();
        if (read.has("reload")) reload(read.getAsJsonArray("reload"));
        int shots = 0;
        for (JsonElement each : read.getAsJsonArray("batches")) {
            List<StudioCard> of = new ArrayList<>();
            for (JsonElement shot : each.getAsJsonArray()) of.add(new StudioCard(shot.getAsJsonObject()));
            shots += of.size();
            batches.add(of);
        }
        if (!warm) warmUp();
        host.busy(job + ": " + shots + " shots in " + batches.size() + " batches");
        scene = read.getAsJsonObject("scene");
        if (!sceneKey(scene).equals(sceneUp)) setScene(scene);
    }

    /**
     * Takes the first batch that opens an application once to throw away: what a game draws the first time can put text
     * a pixel or two elsewhere than every later time. Its ids are its own, which nobody asked for. A batch that runs
     * commands is left for a later one, since they'd run twice.
     */
    private void warmUp() {
        List<List<StudioCard>> queued = new ArrayList<>(batches);
        for (int i = 0; i < queued.size(); i++) {
            List<StudioCard> first = queued.get(i);
            boolean opens = false, commands = false;
            for (StudioCard card : first) {
                opens |= card.shot.has("app") || card.shot.has("stage");
                commands |= CgJsonOps.toText(card.shot).contains("\"command\"");
            }
            if (!opens || commands) continue;
            List<StudioCard> throwaway = new ArrayList<>();
            for (StudioCard card : first) {
                JsonObject shot = CgJsonOps.fromText(CgJsonOps.toText(card.shot)).getAsJsonObject();
                shot.add("id", new JsonPrimitive("warm-up--" + card.id));
                shot.remove("clip");
                throwaway.add(new StudioCard(shot));
            }
            queued.add(i, throwaway);
            batches.clear();
            batches.addAll(queued);
            warm = true;
            return;
        }
    }

    /**
     * Files of the studio's {@code assets/} that changed since the game opened ({@code "assets/mymod/materials/x.yaml"}):
     * read again before the job's shots, which wait until what they reach is built.
     */
    private void reload(JsonArray paths) {
        for (JsonElement each : paths) CgAssetReloader.changed(each.getAsString());
        CrystalGuiCore.LOGGER.info("[studio] reloading {} changed assets", paths.size());
        batch.then("read the changed assets", () -> true);
        batch.until("the changed assets are built", () -> CgPipelinePrecache.remaining() == 0);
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
        files.text(out("result.json"), CgJsonOps.toText(results));
        CrystalGuiCore.LOGGER.info("[studio] job {} done", job);
        host.busy("waiting");
        results = null;
        clock.run();
    }

    // ── The world ────────────────────────────────────────────────────────────────────────────────

    /** What a scene is: its name, whether it needs a world, and its commands, so any of them changing sets it up again. */
    private static String sceneKey(JsonObject scene) {
        return text(scene, "name") + "|" + flag(scene, "world") + "|" + (scene.has("commands") ? scene.get("commands") : "");
    }

    private void setScene(JsonObject wanted) {
        sceneUp = "";
        if (!flag(wanted, "world")) {
            // No world to set or to wait for, and what is behind the desktop (a menu's panorama) may move: the desktop is the scene
            batch.then("open the desktop", () -> {
                host.enterDesktop();
                clock.run();
                return true;
            });
            batch.then("the desktop is up", () -> {
                String wrong = wrong(wanted);
                batch.waitingFor = wrong == null ? "" : wrong;
                return CgUiScreen.isOpen() && CgUiScreen.hasPainted() && wrong == null;
            });
            batch.then("the scene is up", () -> {
                sceneUp = sceneKey(wanted);
                return true;
            });
            return;
        }
        if (!host.world()) {
            // From the main menu: the desktop comes down, the game loads its world, and the scene's commands run in it
            batch.then("leave the menu", () -> {
                host.leaveDesktop();
                host.enterWorld();
                return true;
            });
            batch.add("the world is entered", SCENE_SECONDS, 1, host::world);
        }
        batch.then("close the desktop", () -> {
            host.leaveDesktop();
            command(wanted);
            host.clearToasts();
            clock.run();
            return true;
        });
        Picture[] last = new Picture[1];
        double[] same = {0, System.nanoTime() * 1e-9};
        boolean[] covered = new boolean[1];
        batch.add("the world comes to rest", SCENE_SECONDS, 1, () -> {
            if (CgScreens.anyOpen()) {
                // With no screen in front, a key still reaches the game: Alt opens the desktop, Escape the menu
                batch.waitingFor = "a screen keeps opening";
                CgScreens.closeFront();
                covered[0] = true;
            }
            if (screenRead == null && !asAsked(wanted)) {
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
            if (!still && last[0] != null) batch.waitingFor = changes(last[0], now);
            same[0] = still ? same[0] + at - same[1] : 0;
            same[1] = at;
            last[0] = now;
            if (same[0] < number(wanted, "rest", 1)) return false;
            sceneUp = sceneKey(wanted);
            png(out("scene-" + text(wanted, "name") + ".png"), now);
            return true;
        });
        batch.then("open the desktop", () -> {
            host.enterDesktop();
            return true;
        });
        batch.then("the desktop is up", () -> CgUiScreen.isOpen() && CgUiScreen.hasPainted());
        // The mouse turns the player until the desktop takes it, so the view is looked at again now it can't
        batch.then("the world is as asked", () -> asAsked(wanted));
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
        batch.waitingFor = wrong;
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

    // ── A batch ──────────────────────────────────────────────────────────────────────────────────

    private void startBatch(List<StudioCard> next) {
        next.removeIf(card -> {
            if (!lost.contains(pictureOf(card.id))) return false;
            card.failed = "not taken: another shot of its picture failed first";
            report(card);
            return true;
        });
        cards = next;
        if (cards.isEmpty()) return;
        hostCard = null;
        for (StudioCard card : cards) if (card.needsHostInput() || card.gameScreen()) hostCard = card;
        StudioCard first = cards.get(0);
        gameScreen = first.gameScreen();
        // An opening shot's clip starts as its app opens: nothing it does as it appears has happened yet
        if (flag(first.shot, "opening")) clock.hold();
        else clock.run();
        batch.then("open the desktop", () -> {
            if (!CgUiScreen.isOpen()) CgUiScreen.open();
            return true;
        });
        batch.until("the desktop is open", () -> CgUiScreen.isOpen() && CgUiScreen.hasPainted());
        // Restyles what it was over, with the last shot's sheets
        batch.then("leave the last shot", this::letGo);
        // A shot's own commands may have changed it
        batch.until("the world is as asked", () -> sceneUp.isEmpty() ? lostScene() : asAsked(scene));
        // Always afresh: nothing of the last shot's focus, scroll or text
        batch.then("close what is open", () -> {
            CgUiScreen.run(() -> {
                // The tip about switching windows shows once, over whichever picture is being taken
                NotificationService.current().suppress("desktop.switcherHint");
                for (Application each : StudioElements.applications().running()) {
                    CgUiScreen.desktop().applicationHost().close(each);
                }
                // An app that failed to launch leaves a window no running app owns: the wait below would never end
                for (WindowFrame left : new ArrayList<>(CgUiScreen.desktop().windowManager().visibleWindows())) {
                    left.requestClose();
                }
            });
            return true;
        });
        // Its window too: one left behind shows through the next one's glass
        batch.until("what was open has closed", () -> {
            boolean[] closed = {false};
            CgUiScreen.run(() -> closed[0] = StudioElements.applications().running().isEmpty()
                    && CgUiScreen.desktop().windowManager().visibleWindows().isEmpty());
            return closed[0];
        });
        float scale = (float) number(first.shot, "scale", UiScale.screen());
        batch.then("set the scale", () -> {
            if (Math.abs(UiScale.desktop() - scale) >= 0.01f) {
                Preferences.update(p -> p.withDesktopScale(scale / UiScale.screen()));
            }
            return true;
        });
        batch.until("the scale is " + scale, () -> Math.abs(UiScale.desktop() - scale) < 0.01f);
        batch.then("lay the scene's picture behind them", () -> {
            lay(scale);
            return true;
        });
        Map<String, String> shared = sharedSheets();
        // Only now: until their own sheets load, a warning is about the last batch's
        batch.then("begin", () -> {
            CrystalGuiCore.LOGGER.info("[studio] begin {}", ids());
            if (TIMINGS) batch.costs();
            batchStart = System.nanoTime();
            batchFrames = 0;
            batchReads = 0;
            return true;
        });
        shared.forEach((id, css) -> load(batch, id, css));
        batch.then("set the cards up", () -> {
            for (int i = 0; i < cards.size(); i++) {
                StudioCard card = cards.get(i);
                int lane = i;
                guard(card, () -> setUp(card, card.shot.has("stage") ? StudioStage.lane(lane) : null, shared.keySet()));
            }
            return true;
        });
        // Each card's steps, beside the others'
        double[] last = {System.nanoTime() * 1e-9};
        batch.add("the cards are set up", SCENE_SECONDS, 0, () -> {
            double now = System.nanoTime() * 1e-9, passed = now - last[0];
            last[0] = now;
            boolean ready = true;
            for (StudioCard card : cards) {
                if (!card.failed.isEmpty()) continue;
                try {
                    ready &= card.steps.run(passed);
                } catch (RuntimeException broken) {
                    fail(card, broken);
                }
            }
            return ready;
        });
        batch.then("pass over the windows", () -> {
            passOver();
            for (StudioCard card : cards) actions(card, "do");
            capture();
            return true;
        });
    }

    /**
     * The applications' sheets that every card of one wants as the same text. They are saved before anything opens, so
     * no card is first laid out with its mod's own sheet; the rest are put into each card's document once it has one.
     */
    private Map<String, String> sharedSheets() {
        List<JsonObject> wanted = new ArrayList<>();
        for (StudioCard card : cards) {
            if (card.shot.has("stage") || !card.shot.has("app")) continue;
            wanted.add(card.shot.has("sheets") ? card.shot.getAsJsonObject("sheets") : new JsonObject());
        }
        Map<String, String> shared = new java.util.LinkedHashMap<>();
        for (JsonObject sheets : wanted) {
            for (Map.Entry<String, JsonElement> sheet : sheets.entrySet()) {
                String id = sheet.getKey();
                if (!id.startsWith(THEME) && wanted.stream().allMatch(each -> sheet.getValue().equals(each.get(id)))) {
                    shared.put(id, sheet.getValue().getAsString());
                }
            }
        }
        return shared;
    }

    private boolean lostScene() {
        throw new StudioFault("the scene never came to rest");
    }

    private String ids() {
        StringBuilder out = new StringBuilder();
        for (StudioCard card : cards) out.append(out.length() == 0 ? "" : " ").append(card.id);
        return out.toString();
    }

    /** {@code work} for one card, whose failure is its own. */
    private void guard(StudioCard card, Runnable work) {
        if (!card.failed.isEmpty()) return;
        try {
            work.run();
        } catch (RuntimeException broken) {
            fail(card, broken);
        }
    }

    /** A batch step about one card: skipped once it has failed, and failing only it. */
    private void forCard(StudioCard card, String name, BooleanSupplier work) {
        // A card with its own pointer costs the others no frame: only what shares the real one waits its turn
        batch.add(name + " (" + card.id + ")", StudioSteps.SECONDS, own(card) ? 0 : 1, () -> {
            if (!card.failed.isEmpty()) return true;
            try {
                return work.getAsBoolean();
            } catch (RuntimeException broken) {
                fail(card, broken);
                return true;
            }
        });
    }

    private void fail(StudioCard card, Throwable why) {
        String reason = why instanceof StudioFault ? why.getMessage() : why.toString();
        if (!(why instanceof StudioFault)) CrystalGuiCore.LOGGER.error("[studio] {} threw", card.id, why);
        card.failed = reason;
        card.steps.clear();
        lost.add(pictureOf(card.id));
        CrystalGuiCore.LOGGER.error("[studio] {} failed: {}", card.id, reason);
        host.screenshot(out("failed-" + card.id + ".png"));
    }

    /** The card's own steps: its sheets, its application, its theme and its window's place. */
    private void setUp(StudioCard card, @Nullable StudioStage lane, Set<String> loaded) {
        JsonObject next = card.shot;
        card.stage = lane;
        card.wants = lane != null ? lane.kind.id() : next.has("app") ? text(next, "app") : "";
        if (lane != null) {
            String document = CgJsonOps.toText(next.get("stage"));
            card.steps.then("get the stage ready", () -> {
                lane.document(document);
                ApplicationRuntime runtime = ApplicationRuntime.client();
                runtime.host().execute(() -> {
                    if (StudioElements.applications().byId(lane.kind.id()) == null) {
                        runtime.applications().install(lane.kind);
                    }
                });
                return true;
            });
        }
        Map<String, String> sheets = new java.util.LinkedHashMap<>();
        if (next.has("sheets")) {
            for (Map.Entry<String, JsonElement> sheet : next.getAsJsonObject("sheets").entrySet()) {
                String id = lane == null ? sheet.getKey() : lane.sheet(sheet.getKey());
                String css = sheet.getValue().getAsString();
                if (id.startsWith(THEME)) themeFile(card.steps, id.substring(THEME.length()), css);
                // A stage lane's sheets are its own, so the file may hold them. An app's are shared with every other
                // card of it: those go into this card's document alone, once it has one
                else if (lane != null || card.wants.isEmpty()) load(card.steps, id, css);
                else if (!loaded.contains(id)) sheets.put(id, css);
            }
        }
        // A game screen has no window to restyle in before it shows, and it is a batch of its own: the files hold them
        if (card.gameScreen() || card.wants.isEmpty()) sheets.forEach((id, css) -> load(card.steps, id, css));
        if (card.gameScreen()) openScreen(card);
        else if (!card.wants.isEmpty()) open(card, sheets);
    }

    private void openScreen(StudioCard card) {
        card.steps.then("open " + card.wants + " as a game screen", () -> {
            ApplicationKind kind = StudioElements.applications().byId(card.wants);
            if (kind == null) throw new StudioFault("no application is called " + card.wants);
            kind.open().as(Presentation.SCREEN).show();
            return true;
        });
        card.steps.until(card.wants + " is drawn", () -> {
            Application running = StudioElements.running(card.wants);
            if (running == null) return false;
            card.application = running;
            card.elements = new StudioElements(running);
            return screenShows(card) && card.elements.document() instanceof AppDocument own
                    && own.hasClient() && own.presentedFrames() > FRAMES;
        });
    }

    /** Whether the card's application is the game screen in front. */
    private boolean screenShows(StudioCard card) {
        ApplicationFrame frame = card.application == null ? null : DesktopApplicationHost.frameOf(card.application);
        return frame != null && frame.presentation() == Presentation.SCREEN && !CgUiScreen.isOpen() && CgScreens.anyOpen();
    }

    private void open(StudioCard card, Map<String, String> sheets) {
        Application[] opened = new Application[1];
        card.steps.then("open " + card.wants, () -> {
            ApplicationKind kind = StudioElements.applications().byId(card.wants);
            // A stage lane's kind is installed by the step before, which may not have run yet
            if (kind == null && card.stage != null) return false;
            if (kind == null) throw new StudioFault("no application is called " + card.wants);
            ApplicationRuntime runtime = ApplicationRuntime.client();
            // Another of it, where another card of the batch has one open
            runtime.host().execute(() -> opened[0] = runtime.applications().openAnother(kind, runtime.workspace()));
            return true;
        });
        card.steps.until(card.wants + " is drawn", () -> {
            if (opened[0] == null) return false;
            card.application = opened[0];
            card.elements = new StudioElements(card.application);
            boolean[] shown = {false};
            CgUiScreen.run(() -> shown[0] = card.elements.portal() != null);
            return shown[0] && card.elements.document() instanceof AppDocument document
                    && document.hasClient() && document.presentedFrames() > FRAMES
                    && (card.stage == null || card.stage.current());
        });
        sheets.forEach((id, css) -> restyle(card, id, css));
        theme(card, card.shot.has("theme") ? text(card.shot, "theme") : null);
        if (card.shot.has("window")) place(card, card.shot.getAsJsonArray("window"));
    }

    /** {@code css} for the sheet {@code id} in this card's document alone; for the whole game if it isn't in it. */
    private void restyle(StudioCard card, String id, String css) {
        long[] from = new long[1];
        boolean[] everywhere = new boolean[1];
        card.steps.then("restyle " + id, () -> {
            ApplicationDocument document = card.elements.document();
            StyleSheet shared = StyleSheetRegistry.of(id);
            StyleSheet own = StyleSheet.parse(css);
            everywhere[0] = !document.ask(() -> document.document().styles().replaceStylesheet(shared, own));
            from[0] = document instanceof AppDocument d ? d.presentedFrames() : 0;
            if (everywhere[0]) load(card.steps, id, css);
            return true;
        });
        card.steps.until(id + " is drawn", () -> everywhere[0] || card.elements.document() instanceof AppDocument document
                && document.presentedFrames() > from[0] + 1);
    }

    /** The application in {@code theme}, or in its kind's when null, so a shot never inherits the last shot's. */
    private void theme(StudioCard card, @Nullable String theme) {
        long[] from = new long[1];
        String[] want = new String[1];
        card.steps.then("set the theme", () -> {
            AppContext context = StudioElements.applications().contextOf(card.application);
            want[0] = theme != null ? theme : StudioElements.applications().kindOf(card.application).theme();
            if (!Objects.equals(context.theme(), want[0])) context.setTheme(want[0]);
            from[0] = card.elements.document() instanceof AppDocument document ? document.presentedFrames() : 0;
            // A drag's speed on the studio's time, as what it moves
            card.elements.document().ask(() -> {
                card.elements.document().document().input().useClock(() -> (long) (CgFrameClock.seconds() * 1000));
                return true;
            });
            return true;
        });
        card.steps.until("the theme is drawn", () -> card.elements.document() instanceof AppDocument document
                && (want[0] == null || document.ask(() -> want[0].equals(document.document().theme().id())))
                && document.presentedFrames() > from[0] + 1);
    }

    /** {@code css} as {@code id}'s sheet: written to the override folder, then changed as a watched save changes it. */
    private void load(StudioSteps steps, String id, String css) {
        int colon = id.indexOf(':');
        String path = "assets/" + id.substring(0, colon) + "/ui/styles/" + id.substring(colon + 1) + ".css";
        steps.then("save " + id, () -> {
            write(folder.resolve(path), css);
            StyleSheetRegistry.of(id);   // read before it opens, so the first frame has it
            CgAssetReloader.changed(path);
            return true;
        });
        steps.until("reload " + id, () -> css.equals(StyleSheetRegistry.of(id).source()));
    }

    /** {@code css} as the theme file {@code id} names, such as a step's version of it, changed as a watched save does. */
    private void themeFile(StudioSteps steps, String id, String css) {
        int colon = id.indexOf(':');
        String path = "assets/" + id.substring(0, colon) + "/ui/themes/" + id.substring(colon + 1) + ".css";
        steps.then("save the theme " + id, () -> {
            write(folder.resolve(path), css);
            CgAssetReloader.changed(path);
            // A theme no mod lists, such as a reference page's own, is only found once it is registered
            if (ThemeRegistry.get(id) == null) ThemeRegistry.registerTheme(id);
            return true;
        });
        // The file's own @id, which is the id the page gives it too
        steps.until("reload the theme " + id, () -> ThemeRegistry.get(id) != null && css.equals(ThemeRegistry.get(id).source()));
    }

    /** The window exactly at a place and size, given in the desktop's own units. */
    private void place(StudioCard card, JsonArray at) {
        float left = at.get(0).getAsFloat(), top = at.get(1).getAsFloat();
        float width = at.get(2).getAsFloat(), height = at.get(3).getAsFloat();
        card.steps.then("place the window", () -> {
            CgUiScreen.run(() -> {
                WindowFrame frame = card.elements.window();
                if (frame == null) throw new StudioFault(card.wants + " has no window");
                frame.resizeTo(width, height);
                frame.moveTo(left, top);
                CgUiScreen.desktop().windowManager().activate(frame);
            });
            return true;
        });
        card.steps.until("the window is in place", () -> {
            Place now = card.elements.find(StudioElements.WINDOW);
            float scale = UiScale.desktop();
            return near(now.x(), left * scale) && near(now.y(), top * scale) && near(now.width(), width * scale)
                    && near(now.height(), height * scale);
        });
    }

    private static boolean near(float a, float b) {
        return Math.abs(a - b) < 0.5f;
    }

    /**
     * The scene's picture behind each card, placed so a card moved from where its shot put it has the same behind it.
     * Elements under every window, so glass and see-through parts take them like the world.
     */
    private void lay(float scale) {
        String picture = scene.has("picture") ? text(scene, "picture") : "";
        StringBuilder css = new StringBuilder();
        List<UIElement> parts = new ArrayList<>();
        CgUiScreen.run(() -> {
            Desktop desktop = CgUiScreen.desktop();
            if (under != null) CgUiScreen.document().styles().removeStylesheet(under);
            if (underLayer != null) desktop.hideScreen(underLayer);
            under = null;
            underLayer = null;
            if (picture.isEmpty() || gameScreen) return;
            UIElement layer = new UIElement().addClass("studio-under");
            css.append(".studio-under { position: absolute; left: 0; top: 0; width: 100%; height: 100%; "
                    + "pointer-events: none; }\n");
            for (int i = 0; i < cards.size(); i++) {
                JsonObject shot = cards.get(i).shot;
                if (!shot.has("under")) continue;
                JsonArray at = shot.getAsJsonArray("under");
                int x = at.get(0).getAsInt(), y = at.get(1).getAsInt(), w = at.get(2).getAsInt(), h = at.get(3).getAsInt();
                int dx = at.get(4).getAsInt(), dy = at.get(5).getAsInt();
                layer.append(new UIElement().addClass("studio-under-" + i));
                css.append(".studio-under-").append(i).append(" { position: absolute; left: ").append((x + dx) / scale)
                        .append("px; top: ").append((y + dy) / scale).append("px; width: ").append(w / scale)
                        .append("px; height: ").append(h / scale).append("px; background: image(\"").append(picture)
                        .append("\", \"").append(x).append(' ').append(y).append(' ').append(w).append(' ').append(h)
                        .append("\"); background-size: 100% 100%; image-rendering: pixelated; }\n");
            }
            under = StyleSheet.parse(css.toString());
            CgUiScreen.document().styles().addStylesheet(under);
            underLayer = layer;
            desktop.showScreen(layer);
        });
    }

    /**
     * A document starts with its pointer at its own corner, hovering what is there, until one passes over it: every
     * card's at once, in two frames however many there are.
     */
    private void passOver() {
        if (gameScreen) return;
        // Held for the frames a pointer's arrival takes to show: what a hover starts, such as a view painting, has begun
        batch.add("pass over the windows' middles", StudioSteps.SECONDS, FRAMES, () -> {
            for (StudioCard card : cards) {
                if (card.wants.isEmpty()) continue;
                guard(card, () -> {
                    Place window = card.elements.find(StudioElements.WINDOW);
                    send(card, window.centreX(), window.centreY(), -1, false, 0f);
                });
            }
            return true;
        });
        batch.add("leave them", StudioSteps.SECONDS, FRAMES, () -> {
            for (StudioCard card : cards) {
                if (!card.wants.isEmpty()) guard(card, () -> send(card, AWAY, AWAY, -1, false, 0f));
            }
            return true;
        });
    }

    private void actions(StudioCard card, String key) {
        if (!card.shot.has(key)) return;
        for (JsonElement action : card.shot.getAsJsonArray(key)) act(card, action.getAsJsonArray());
    }

    private void act(StudioCard card, JsonArray action) {
        String verb = action.get(0).getAsString();
        String on = action.size() > 1 ? action.get(1).getAsString() : "";
        String name = verb + " " + on;
        switch (verb) {
            case "point" -> forCard(card, name, () -> pointAt(card, on, action));
            case "away" -> forCard(card, name, () -> {
                card.pointed = null;
                return point(card, AWAY, AWAY);
            });
            case "press" -> {
                forCard(card, "point at " + on, () -> pointAt(card, on, action));
                forCard(card, name, () -> button(card, true));
            }
            case "release" -> forCard(card, name, () -> button(card, false));
            case "click" -> {
                forCard(card, "point at " + on, () -> pointAt(card, on, action));
                forCard(card, name, () -> button(card, true));
                forCard(card, "release " + on, () -> button(card, false));
            }
            case "scroll" -> {
                float turns = action.get(2).getAsFloat();
                forCard(card, "point at " + on, () -> pointAt(card, on));
                // Past the SCREEN stage, where a held pointer's wheel stops too
                forCard(card, name, () -> {
                    if (own(card)) {
                        send(card, card.pointerX, card.pointerY, -1, false, turns);
                    } else {
                        CgUiScreen.viewport().consumeMouseEvent(new CgSystemInput.Mouse.Event(Math.round(pointerX),
                                Math.round(pointerY), 0, 0, -1, false, turns, System.currentTimeMillis()));
                    }
                    return true;
                });
            }
            case "type" -> forCard(card, name, () -> {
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
                forCard(card, "press " + on, () -> key(key, true));
                forCard(card, "release " + on, () -> key(key, false));
            }
            case "keydown" -> {
                int key = keyCalled(on);
                forCard(card, name, () -> key(key, true));
            }
            case "keyup" -> {
                int key = keyCalled(on);
                forCard(card, name, () -> key(key, false));
            }
            // It moves the clock every card sees, so such a shot is a batch of its own
            case "wait" -> {
                forCard(card, name, () -> {
                    clock.forward(Double.parseDouble(on));
                    return true;
                });
                batch.until("waited " + on, clock::still);
                batch.then("run on", () -> {
                    clock.run();
                    return true;
                });
            }
            case "command" -> forCard(card, name, () -> {
                if (!host.command(on)) throw new StudioFault("the game took no command");
                return true;
            });
            case "until" -> batch.add(name, StudioSteps.SECONDS, 1,
                    () -> !card.failed.isEmpty() || card.elements.look(on) != null);
            // As the page's Java does, such as feedPanel.setTheme(...): ["theme", ".panel", "mymod:winter-den"]
            case "theme" -> forCard(card, name, () -> card.elements.setTheme(on, action.get(2).getAsString()));
            // As Java does: svg.setCurrentTime(0): ["svgtime", ".loader", 0]
            case "svgtime" -> forCard(card, name, () -> card.elements.setSvgTime(on, action.get(2).getAsFloat()));
            // As saving the drawing's file does: ["drawing", ".drawing", "<svg ...>...</svg>"]
            case "drawing" -> forCard(card, name, () -> card.elements.setDrawing(on, action.get(2).getAsString()));
            // As Java does: textField.setEmojiButton(true)
            case "emojibutton" -> forCard(card, name, () -> card.elements.showEmojiButton(on));
            // As Java does: document.startViewTransition(() -> card.addClass("big")), toggling the class.
            // ["transition", ".panel", "swap", "scope"] starts it on that element: panel.startViewTransition(...)
            case "transition" -> forCard(card, name, () -> card.elements.transition(on, action.get(2).getAsString(),
                    action.size() > 3 && action.get(3).getAsString().equals("scope")));
            default -> throw new StudioFault("no action is called " + verb);
        }
    }

    private static int keyCalled(String name) {
        Integer key = KEYS.get(name);
        for (int row = 0; key == null && name.length() == 1 && row < KEY_ROWS.length; row++) {
            int at = KEY_ROWS[row].indexOf(name);
            if (at >= 0) key = ROW_STARTS[row] + at;
        }
        if (key == null) throw new StudioFault("no key is called " + name);
        return key;
    }

    private boolean pointAt(StudioCard card, String name) {
        Place at = card.elements.find(name);
        card.pointed = name;
        return point(card, at.centreX(), at.centreY());
    }

    /** At {@code name}'s centre, or {@code ["point", name, 20, 300]}: that far from its top-left, unscaled. */
    private boolean pointAt(StudioCard card, String name, JsonArray action) {
        float[] at = spot(card, name, action);
        card.pointed = name;
        return point(card, at[0], at[1]);
    }

    /** An element's centre, or the spot inside it that an action names. */
    private float[] spot(StudioCard card, String name, JsonArray action) {
        Place at = card.elements.find(name);
        if (action.size() < 4) return new float[] {at.centreX(), at.centreY()};
        float scale = UiScale.desktop();
        float x = action.get(2).getAsFloat() * scale, y = action.get(3).getAsFloat() * scale;
        if (x < 0f || y < 0f || x >= at.width() || y >= at.height()) {
            throw new StudioFault(action + " isn't inside '" + name + "'");
        }
        return new float[] {at.x() + x, at.y() + y};
    }

    /**
     * Where the pointer is in a picture, and the cursor CrystalGUI shows there, or null if it's away or another card's.
     * The computer draws the cursor, so it's never in the picture itself.
     */
    private JsonElement pointer(StudioCard card, int left, int top) {
        boolean own = own(card);
        float x = own ? card.pointerX : card == hostCard ? pointerX : AWAY;
        float y = own ? card.pointerY : card == hostCard ? pointerY : AWAY;
        if (gameScreen || x == AWAY && y == AWAY) return JsonNull.INSTANCE;
        Cursor[] cursor = new Cursor[1];
        CgCursorService.Image[] chosen = new CgCursorService.Image[1];
        if (own) {
            CgUiScreen.run(() -> {
                cursor[0] = card.elements.portal().cursorAt(0f, 0f);
                chosen[0] = card.elements.portal().cursorImageAt(0f, 0f);
            });
        } else {
            cursor[0] = CgUiScreen.document().input().currentCursor();
            chosen[0] = CgUiScreen.document().input().currentCursorImage();
        }
        JsonObject at = new JsonObject();
        at.add("x", new JsonPrimitive(x - left));
        at.add("y", new JsonPrimitive(y - top));
        at.add("cursor", new JsonPrimitive(cursor[0].cssName));
        JsonObject art = art(cursor[0], chosen[0]);
        if (art != null) at.add("art", art);
        return at;
    }

    /**
     * The cursor's own pixels: a {@code url()} picture, or a keyword's shape. Null for the arrow and the pointing hand,
     * which the computer's own show and the studio draws a likeness of.
     */
    @Nullable
    private static JsonObject art(Cursor cursor, @Nullable CgCursorService.Image picture) {
        int[] argb;
        int width = CursorBitmaps.SIZE, height = CursorBitmaps.SIZE, hotX, hotY;
        if (picture != null) {
            argb = picture.argb();
            width = picture.width();
            height = picture.height();
            hotX = picture.hotspotX();
            hotY = picture.hotspotY();
        } else {
            CursorArt shape = cursor == Cursor.POINTER ? null : CursorBitmaps.artFor(cursor);
            if (shape == null) return null;
            argb = shape.draw();
            hotX = shape.hotspotX();
            hotY = shape.hotspotY();
            if (argb == null) return null;
        }
        byte[] rgba = new byte[argb.length * 4];
        for (int i = 0; i < argb.length; i++) {
            rgba[i * 4] = (byte) (argb[i] >> 16);
            rgba[i * 4 + 1] = (byte) (argb[i] >> 8);
            rgba[i * 4 + 2] = (byte) argb[i];
            rgba[i * 4 + 3] = (byte) (argb[i] >>> 24);
        }
        JsonObject art = new JsonObject();
        art.add("width", new JsonPrimitive(width));
        art.add("height", new JsonPrimitive(height));
        art.add("x", new JsonPrimitive(hotX));
        art.add("y", new JsonPrimitive(hotY));
        art.add("rgba", new JsonPrimitive(Base64.getEncoder().encodeToString(rgba)));
        return art;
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

    /** Whether a card points with a pointer of its own, sent into its application. */
    private boolean own(StudioCard card) {
        return card != hostCard && !gameScreen && !card.wants.isEmpty();
    }

    private void send(StudioCard card, float x, float y, int button, boolean pressed, float wheel) {
        CgUiScreen.run(() -> {
            ClientPortal portal = card.elements.portal();
            if (portal == null) throw new StudioFault(card.wants + " has no window to point in");
            portal.scriptPointer(x, y, button, pressed, wheel);
        });
    }

    private boolean point(StudioCard card, float x, float y) {
        if (!own(card)) return point(x, y);
        card.pointerX = x;
        card.pointerY = y;
        send(card, x, y, -1, false, 0f);
        return true;
    }

    private boolean button(StudioCard card, boolean down) {
        if (!own(card)) return button(down);
        send(card, card.pointerX, card.pointerY, 0, down, 0f);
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

    // ── Capturing ────────────────────────────────────────────────────────────────────────────────

    /** Time moved past every transition, then the stills, then the clips, all on the one clock. */
    private void capture() {
        batch.then("hold the carets still", () -> {
            setUpAt = System.nanoTime();
            for (StudioCard card : cards) guard(card, () -> card.elements.steadyCarets());
            // Every window as the one in front looks, which each is when taken alone
            CgUiScreen.run(() -> {
                for (StudioCard card : cards) {
                    WindowFrame frame = card.failed.isEmpty() && !gameScreen ? card.elements.window() : null;
                    if (frame != null) frame.setActive(true);
                }
            });
            return true;
        });
        double settle = flag(cards.get(0).shot, "opening") ? 0 : number(cards.get(0).shot, "settle", SETTLE);
        batch.then("move time on", () -> {
            clock.forward(settle);
            return true;
        });
        batch.add("time has moved on", StudioSteps.SECONDS, 1, clock::still);
        if (flag(cards.get(0).shot, "numbers")) stillNumbers();
        else stills();
        batch.then("start the clips", () -> {
            clips();
            return true;
        });
    }

    private List<StudioCard> pending(boolean clips) {
        List<StudioCard> out = new ArrayList<>();
        for (StudioCard card : cards) {
            if (card.clip() == clips && card.failed.isEmpty() && !card.done) out.add(card);
        }
        return out;
    }

    /** Each still read until two in a row match, every card's at once. */
    private void stills() {
        Map<StudioCard, Read> reads = new java.util.LinkedHashMap<>();
        double[] began = {0};
        batch.add("two pictures match", SCENE_SECONDS, 0, () -> {
            List<StudioCard> left = pending(false);
            if (left.isEmpty()) return true;
            double now = System.nanoTime() * 1e-9;
            if (began[0] == 0) began[0] = now;
            if (reads.isEmpty()) {
                if (!clock.still()) return false;
                for (StudioCard card : left) guard(card, () -> reads.put(card, ask(crop(card))));
                return false;
            }
            for (Read read : reads.values()) if (!read.answered()) return false;
            boolean soak = false;
            for (Map.Entry<StudioCard, Read> each : reads.entrySet()) {
                StudioCard card = each.getKey();
                Picture taken = each.getValue().arrived;
                guard(card, () -> {
                    // Every time, not only for a match: rain, for one, is why there isn't a match
                    check(card);
                    boolean moving = flag(card.shot, "moving");
                    // Two pictures match while a transition waits out its delay, too
                    boolean waiting = !moving && card.elements.transitioning();
                    if (!waiting && up(card) && card.last != null && Arrays.equals(card.last, taken.pixels())) {
                        files.pixels(out(card.id + ".rgb"), taken.pixels(), taken.width(), taken.height());
                        measure(card, taken);
                        finished(card);
                        return;
                    }
                    card.last = taken.pixels();
                    if (now - began[0] > StudioSteps.SECONDS) {
                        throw new StudioFault("'two pictures match' took longer than " + (int) StudioSteps.SECONDS
                                + " seconds" + (waiting
                                ? ": a transition is still running, or waiting to start" : ""));
                    }
                });
                soak |= !card.done && card.failed.isEmpty() && !flag(card.shot, "moving");
            }
            reads.clear();
            if (pending(false).isEmpty()) return true;
            if (soak) clock.forward(SOAK);
            batch.pause(FRAMES + 2);
            return false;
        });
    }

    /** As {@link #stills}, for shots that ask for numbers: each written once two dumps in a row match. */
    private void stillNumbers() {
        double[] began = {0};
        batch.add("two dumps match", SCENE_SECONDS, 0, () -> {
            List<StudioCard> left = pending(false);
            if (left.isEmpty()) return true;
            double now = System.nanoTime() * 1e-9;
            if (began[0] == 0) began[0] = now;
            if (!clock.still()) return false;
            boolean soak = false;
            for (StudioCard card : left) {
                guard(card, () -> {
                    check(card);
                    boolean moving = flag(card.shot, "moving");
                    boolean waiting = !moving && card.elements.transitioning();
                    String dump = numbers(card);
                    if (!waiting && laidOut() && (moving || dump.equals(card.lastNumbers))) {
                        files.text(out(card.id + ".numbers"), dump);
                        finished(card);
                        return;
                    }
                    if (now - began[0] > StudioSteps.SECONDS) {
                        throw new StudioFault("'two dumps match' took longer than " + (int) StudioSteps.SECONDS
                                + " seconds: " + (waiting ? "a transition is still running, or waiting to start"
                                : firstDifference(card.lastNumbers, dump)));
                    }
                    card.lastNumbers = dump;
                });
                soak |= !card.done && card.failed.isEmpty();
            }
            if (pending(false).isEmpty()) return true;
            if (soak) clock.forward(SOAK);
            batch.pause(FRAMES + 2);
            return false;
        });
    }

    /** Whether the batch has been up long enough, with nothing left to compile, for what {@code card} shows. */
    private boolean up(StudioCard card) {
        return (System.nanoTime() - setUpAt) * 1e-9 >= (flag(card.shot, "slow") ? UP_SLOW : UP)
                && CgPipelinePrecache.remaining() == 0;
    }

    /** What starts the clips moving, then a picture of each a frame, {@code 1 / fps} seconds apart. */
    private void clips() {
        List<StudioCard> moving = pending(true);
        if (moving.isEmpty()) return;
        double fps = moving.get(0).fps;
        int frames = 0;
        Map<StudioCard, List<Later>> later = new java.util.LinkedHashMap<>();
        for (StudioCard card : moving) {
            frames = Math.max(frames, card.frames);
            card.last = null;
            guard(card, () -> {
                JsonObject clip = card.shot.getAsJsonObject("clip");
                List<Later> of = new ArrayList<>();
                if (clip.has("later")) {
                    for (JsonElement each : clip.getAsJsonArray("later")) {
                        of.add(Later.of(each.getAsJsonArray(), card.fps, card.frames));
                    }
                }
                later.put(card, of);
                if (clip.has("start")) {
                    for (JsonElement action : clip.getAsJsonArray("start")) act(card, action.getAsJsonArray());
                }
            });
        }
        // Asked for and not yet written, in the order their frames were
        Deque<Asked> flying = new ArrayDeque<>();
        for (int i = 0; i < frames; i++) {
            int frame = i;
            // The first frame is what started, before it has moved
            if (frame > 0) batch.add("step the clock", StudioSteps.SECONDS, STEP_LAG, () -> {
                clock.step(1.0 / fps);
                return true;
            });
            // As with the first frame, an action's frame is what it started, before it has moved
            later.forEach((card, of) -> {
                for (Later each : of) {
                    if (each.glides()) glide(card, each, frame);
                    else if (each.frame == frame) act(card, each.action);
                }
            });
            if (flag(moving.get(0).shot, "numbers")) frameNumbers(moving, frame);
            else frame(moving, frame, flying);
        }
        batch.add("every frame is in", StudioSteps.SECONDS, 0, () -> written(flying, 0));
    }

    /** As {@link #up}, without the wait for shaders: what's still compiling draws nothing, and moves no box. */
    private boolean laidOut() {
        return (System.nanoTime() - setUpAt) * 1e-9 >= UP_SLOW;
    }

    /** A shot's dump: what the picture is cut to and where its pointer is, then every element in it. */
    private String numbers(StudioCard card) {
        int[] crop = crop(card);
        JsonElement pointer = pointer(card, crop[0], crop[1]);
        // The cursor's own pixels follow from its name
        if (pointer.isJsonObject()) pointer.getAsJsonObject().remove("art");
        String at = CgJsonOps.toText(pointer).replaceAll("\\s*\\n\\s*", " ");
        return "crop\t0\t" + Arrays.toString(crop) + "\t" + at + "\n" + card.elements.numbers();
    }

    /** The first line of two dumps that isn't the same, for saying what never settles. */
    private static String firstDifference(@Nullable String before, String after) {
        if (before == null) return "only one dump was taken";
        String[] was = before.split("\n"), now = after.split("\n");
        for (int i = 0; i < Math.min(was.length, now.length); i++) {
            if (was[i].equals(now[i])) continue;
            int at = 0;
            while (at < Math.min(was[i].length(), now[i].length()) && was[i].charAt(at) == now[i].charAt(at)) at++;
            int from = Math.max(0, at - 80);
            return "[" + was[i].substring(from, Math.min(was[i].length(), at + 80)) + "] became ["
                    + now[i].substring(from, Math.min(now[i].length(), at + 80)) + "]";
        }
        return was.length + " lines became " + now.length;
    }

    /** A clip's frame of numbers, and the whole clip's file once the last is in. */
    private void frameNumbers(List<StudioCard> moving, int frame) {
        batch.add("frame " + frame + " is written", StudioSteps.SECONDS, 0, () -> {
            if (!clock.still()) return false;
            if (frame == 0 && !laidOut()) return false;
            for (StudioCard card : moving) {
                if (!card.failed.isEmpty() || frame >= card.frames) continue;
                guard(card, () -> {
                    if (frame == 0) check(card);
                    card.numbers.append("# frame ").append(frame).append('\n').append(numbers(card));
                    if (++card.framesTaken < card.frames) return;
                    files.text(out(card.id + ".numbers"), card.numbers.toString());
                    finished(card);
                });
            }
            return true;
        });
    }

    private record Asked(StudioCard card, int frame, Read read, JsonElement pointer) {
    }

    /**
     * A clip's frame. The first is held to two reads that match, so nothing is still loading. After it only the clock
     * moves, one step at a time, and one read is the frame: it is asked for, and the clock goes on without waiting.
     */
    private void frame(List<StudioCard> moving, int frame, Deque<Asked> flying) {
        Map<StudioCard, Read> reads = new java.util.LinkedHashMap<>();
        boolean slow = moving.stream().anyMatch(card -> flag(card.shot, "slow"));
        batch.add("frame " + frame + " holds still", frame == 0 ? StudioSteps.SECONDS : CLIP_FRAME_SECONDS, 0, () -> {
            if (!clock.still()) return false;
            // A game's picture is redrawn as the game gets round to it, so a batch with one takes each frame in turn
            if (frame > 0 && !written(flying, slow ? 0 : IN_FLIGHT)) return false;
            if (reads.isEmpty()) {
                for (StudioCard card : moving) {
                    if (!card.failed.isEmpty() || frame >= card.frames || card.framesTaken > frame) continue;
                    guard(card, () -> {
                        Read read = ask(crop(card));
                        if (frame > 0 && !flag(card.shot, "every_frame")) {
                            flying.add(new Asked(card, frame, read, pointer(card, read.x, read.y)));
                            card.framesTaken++;
                        } else {
                            reads.put(card, read);
                        }
                    });
                }
                if (reads.isEmpty()) return true;
                return false;
            }
            for (Read read : reads.values()) if (!read.answered()) return false;
            boolean again = false;
            for (Map.Entry<StudioCard, Read> each : reads.entrySet()) {
                StudioCard card = each.getKey();
                Read read = each.getValue();
                Picture taken = read.arrived;
                // A picture that moves by itself (a walking entity) has no still frame to wait for
                boolean one = flag(card.shot, "moving") && !flag(card.shot, "every_frame");
                if ((one || card.last != null && Arrays.equals(card.last, taken.pixels())) && (frame > 0 || up(card))) {
                    guard(card, () -> {
                        if (frame == 0) {
                            check(card);
                            measure(card, taken);
                        }
                        files.pixels(out(String.format("%s-%04d.rgb", card.id, frame)), taken.pixels(),
                                taken.width(), taken.height());
                        card.pointers.add(pointer(card, read.x, read.y));
                        card.framesTaken++;
                        if (card.framesTaken == card.frames) finished(card);
                    });
                    card.last = null;
                } else {
                    card.last = taken.pixels();
                    again = true;
                }
            }
            reads.clear();
            if (!again) return true;
            batch.pause(1);
            return false;
        });
    }

    /** Writes the frames that have come back; true once no more than {@code leave} are still to come. */
    private boolean written(Deque<Asked> flying, int leave) {
        while (!flying.isEmpty() && flying.peek().read().answered()) {
            Asked next = flying.poll();
            Picture taken = next.read().arrived;
            StudioCard card = next.card();
            if (!card.failed.isEmpty()) continue;
            files.pixels(out(String.format("%s-%04d.rgb", card.id, next.frame())), taken.pixels(), taken.width(),
                    taken.height());
            card.pointers.add(next.pointer());
            if (next.frame() == card.frames - 1) finished(card);
        }
        return flying.size() <= leave;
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
    private void glide(StudioCard card, Later glide, int frame) {
        if (frame < glide.frame || frame > glide.frame + glide.lasts) return;
        String on = glide.action.get(1).getAsString();
        forCard(card, "glide to " + on, () -> {
            if (frame == glide.frame) {
                glide.fromX = own(card) ? card.pointerX : pointerX;
                glide.fromY = own(card) ? card.pointerY : pointerY;
            }
            float[] to = spot(card, on, glide.action);
            float part = (frame - glide.frame) / (float) glide.lasts;
            part = part * part * (3f - 2f * part);
            return point(card, glide.fromX + (to[0] - glide.fromX) * part, glide.fromY + (to[1] - glide.fromY) * part);
        });
    }

    private int[] crop(StudioCard card) {
        return card.crop(host.width(), host.height(), UiScale.desktop());
    }

    /** The world is as the scene asks, the pointer is where the shot put it, and the window hasn't moved. */
    private void check(StudioCard card) {
        String wrong = wrong(scene);
        if (wrong != null) throw new StudioFault(wrong);
        if (gameScreen && !screenShows(card)) throw new StudioFault("the app's game screen isn't in front");
        if (!gameScreen && !CgUiScreen.isOpen()) throw new StudioFault("the desktop isn't open");
        if (card.stage != null && !card.stage.current()) throw new StudioFault("the stage shows an older document");
        if (card.pointed != null) {
            if (!card.elements.find(card.pointed).hovered()) {
                throw new StudioFault("the pointer isn't over '" + card.pointed + "'");
            }
        } else if (!gameScreen && card.elements.anythingHovered()) {
            throw new StudioFault("the pointer is over the window, but the shot doesn't point at anything");
        }
        if (card.shot.has("window")) {
            Place now = card.elements.find(StudioElements.WINDOW);
            float scale = UiScale.desktop();
            JsonArray at = card.shot.getAsJsonArray("window");
            if (!near(now.x(), at.get(0).getAsFloat() * scale) || !near(now.y(), at.get(1).getAsFloat() * scale)) {
                throw new StudioFault("the window moved to " + now.x() + ", " + now.y());
            }
        }
    }

    /** Says so if the picture holds something only the game draws, so whoever sent it can take it there. */
    private void notice(StudioCard card, Picture taken) {
        if (!gameScreen && !card.wants.isEmpty()
                && card.elements.showsGame(taken.x(), taken.y(), taken.width(), taken.height())) {
            card.result.add("game", new JsonPrimitive(true));
        }
    }

    private void measure(StudioCard card, Picture taken) {
        notice(card, taken);
        JsonObject places = new JsonObject();
        if (card.shot.has("measure")) {
            for (JsonElement each : card.shot.getAsJsonArray("measure")) {
                places.add(each.getAsString(), card.elements.find(each.getAsString()).json(taken.x(), taken.y()));
            }
        }
        if (!card.wants.isEmpty() && !gameScreen) {
            places.add(StudioElements.WINDOW, card.elements.find(StudioElements.WINDOW).json(taken.x(), taken.y()));
        }
        card.result.add("places", places);
        card.result.add("x", new JsonPrimitive(taken.x()));
        card.result.add("y", new JsonPrimitive(taken.y()));
        card.result.add("width", new JsonPrimitive(taken.width()));
        card.result.add("height", new JsonPrimitive(taken.height()));
        card.result.add("scale", new JsonPrimitive(UiScale.desktop()));
        card.result.add("pointer", pointer(card, taken.x(), taken.y()));
    }

    private void finished(StudioCard card) {
        card.done = true;
        report(card);
    }

    /** Its result, and {@code <id>.done} so whoever waits can start on its picture. */
    private void report(StudioCard card) {
        JsonObject report = card.report();
        results.add(card.id, report);
        files.text(out(card.id + ".done"), CgJsonOps.toText(report));
    }

    private void finishBatch() {
        for (StudioCard card : cards) {
            if (card.done) continue;
            if (card.failed.isEmpty()) card.failed = "it was never taken";
            report(card);
        }
        long wall = System.nanoTime() - batchStart;
        CrystalGuiCore.LOGGER.info("[studio] end {}", ids());
        CrystalGuiCore.LOGGER.info("[studio] time {} cards: {} ms wall, {} frames, {} reads", cards.size(),
                wall / 1_000_000, batchFrames, batchReads);
        if (TIMINGS) CrystalGuiCore.LOGGER.info("[studio] costs:{}", batch.costs());
        cards = new ArrayList<>();
    }

    /** Something no one card did: the batch's shots, or a scene's whole job, fail. */
    private void failed(String why) {
        batch.clear();
        screenRead = null;
        if (cards.isEmpty()) {
            // The scene: none of the job's shots can be taken
            CrystalGuiCore.LOGGER.error("[studio] {} failed: {}", job, why);
            if (results == null) {
                host.fail("studio", why);
                return;
            }
            for (List<StudioCard> of : batches) {
                for (StudioCard card : of) {
                    card.failed = why;
                    report(card);
                }
            }
            batches.clear();
            return;
        }
        CrystalGuiCore.LOGGER.error("[studio] {} failed: {}", ids(), why);
        host.screenshot(out("failed-" + cards.get(0).id + ".png"));
        for (StudioCard card : cards) {
            if (card.done || !card.failed.isEmpty()) continue;
            card.failed = why;
            lost.add(pictureOf(card.id));
        }
        finishBatch();
        // Whatever it left pressed is not the next batch's
        letGo();
    }

    /** A shot's picture: its id without the panel's number, {@code page--picture} from {@code page--picture--2}. */
    private static String pictureOf(String shotId) {
        String[] parts = shotId.split("--");
        return parts.length >= 3 ? parts[0] + "--" + parts[1] : shotId;
    }

    // ── Pixels ───────────────────────────────────────────────────────────────────────────────────

    private Read ask(int[] at) {
        Read read = new Read(at);
        batchReads++;
        host.pixels(read.x, read.y, read.width, read.height, new StudioHost.Pixels() {
            @Override
            public void accept(int[] pixels) {
                read.arrived = new Picture(read.x, read.y, read.width, read.height, pixels);
            }

            @Override
            public void failed(String reason) {
                read.failed = reason;
            }
        });
        return read;
    }

    /** The whole screen, a few frames after it is first asked for; null until then. */
    @Nullable
    private Picture screen() {
        if (screenRead == null) {
            if (host.width() <= 0 || host.height() <= 0) return null;   // nothing has drawn yet
            screenRead = ask(new int[] {0, 0, host.width(), host.height()});
            return null;
        }
        if (!screenRead.answered()) return null;
        Picture arrived = screenRead.arrived;
        screenRead = null;
        return arrived;
    }

    private void png(Path file, Picture picture) {
        try {
            CgAtomicFile.write(file, host.png(picture.pixels(), picture.width(), picture.height()));
        } catch (IOException failed) {
            throw new StudioFault("couldn't write " + file + ": " + failed);
        }
    }

    // ── Files ────────────────────────────────────────────────────────────────────────────────────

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
}
