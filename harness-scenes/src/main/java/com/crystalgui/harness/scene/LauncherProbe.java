package com.crystalgui.harness.scene;

import com.crystalgraphics.platform.input.CgKeyCodes;
import com.crystalgraphics.platform.input.CgMouseCodes;
import com.crystalgraphics.platform.input.CgSystemInput;
import com.crystalgraphics.storage.config.CgInMemoryConfigStorage;
import com.crystalgui.app.frameprofiler.FrameProfiler;
import com.crystalgui.app.inspector.AppInspector;
import com.crystalgui.application.ApplicationKind;
import com.crystalgui.desktop.Desktop;
import com.crystalgui.desktop.launcher.Launcher;
import com.crystalgui.desktop.launcher.LauncherPins;
import com.crystalgui.desktop.launcher.LauncherView;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.UIElement;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * {@code -Dcrystalgui.harness.desktop.launcher=true}: the launcher in each of its states, driven by real pointer and key
 * events and captured: {@code launcher-home}, {@code -hover}, {@code -keyboard}, {@code -search}, {@code -no-match},
 * {@code -reorder}, {@code -joining}, {@code -group}, {@code -menu}, {@code -empty}, {@code -many} and a light and a plain
 * theme's, and the desktop's menus: {@code -desktop-menu}, {@code -taskbar-menu} and
 * {@code -taskbar-button-menu}. Then the run ends.
 *
 * <p>With {@code .launcher.clip=true} it is every frame of opening it, dragging an application onto another and opening the
 * group they make, as {@code launcher-<nnn>}. Nothing is saved: the desktop's record is in memory for the run.</p>
 */
final class LauncherProbe {

    static final boolean CLIP = Boolean.getBoolean("crystalgui.harness.desktop.launcher.clip");

    /** Frames each step has to settle. */
    private static final int STEP = 40;

    private interface Step {
        void run();
    }

    private record Shot(@Nullable String name, Step step) {
    }

    /** More than the applications ask for: tiles to drag past, and a group. */
    private static final List<LauncherPins.Item> ARRANGED = List.of(new LauncherPins.App("crystalgui:editor"),
            new LauncherPins.App("crystalgui:vfx-lab"), new LauncherPins.App("crystalgui:cue-selector"),
            new LauncherPins.App("crystalgui:game-gallery"),
            new LauncherPins.Group("tools", "Tools", List.of(FrameProfiler.ID, AppInspector.ID)));

    private final Desktop desktop;
    private final Launcher launcher;
    private final List<Shot> shots = new ArrayList<>();
    private int frame;
    private float x, y;

    LauncherProbe(Desktop desktop) {
        this.desktop = desktop;
        this.launcher = desktop.taskbar().start().launcher();
        // The run arranges its own launcher: nothing reaches the player's record
        desktop.persistTo(new CgInMemoryConfigStorage(), "launcher-probe");
        if (CLIP) clip();
        else states();
    }

    private void states() {
        String editor = "crystalgui:editor", lab = "crystalgui:vfx-lab";
        shot("start", () -> move(desktop.taskbar(), 0.1f, 0.5f));
        shot("start-pointed", () -> move(desktop.taskbar().start(), 0.5f, 0.5f));
        shot("start-pressed", () -> press(desktop.taskbar().start(), 0.5f, 0.5f));
        shot(null, () -> {
            move(desktop.taskbar(), 0.1f, 0.5f);
            release();
        });
        desktopMenus("");
        shot("home", () -> desktop.taskbar().start().toggle());
        shot("folder", () -> click(launcher.folder("Examples"), CgMouseCodes.LEFT_BUTTON));
        shot(null, () -> launcher.refill());
        for (LauncherView view : new LauncherView[] {LauncherView.GRID, LauncherView.LIST}) {
            shot("view-" + view.id(), () -> desktop.launcherFolders().show(view));
        }
        shot("view-menu", () -> click(launcher.querySelector("." + Launcher.VIEW_CLASS), CgMouseCodes.LEFT_BUTTON));
        shot(null, () -> {
            click(launcher.searchField(), CgMouseCodes.LEFT_BUTTON);
            desktop.launcherFolders().show(LauncherView.CATEGORY);
        });
        shot("app-menu", () -> click(launcher.rowOf(desktop.applications().byId(lab)), CgMouseCodes.RIGHT_BUTTON));
        shot(null, () -> click(launcher.searchField(), CgMouseCodes.LEFT_BUTTON));
        shot("own-folder", () -> {
            for (String id : new String[] {lab, "crystalgui:cue-selector"}) {
                desktop.launcherFolders().move(desktop.applications().byId(id), "Effects");
            }
            launcher.openFolder("Effects", true);
        });
        shot(null, () -> launcher.refill());
        shot("empty-folder", () -> {
            desktop.launcherFolders().make("Later");
            launcher.openFolder("Later", true);
        });
        shot(null, () -> launcher.refill());
        shot("pinned-menu", () -> {
            move(launcher.tileOf("crystalgui:editor"), 4f, 0.5f);
            send(CgMouseCodes.RIGHT_BUTTON, true);
            send(CgMouseCodes.RIGHT_BUTTON, false);
        });
        shot(null, () -> click(launcher.searchField(), CgMouseCodes.LEFT_BUTTON));
        shot("folder-menu", () -> {
            // Its empty lower half: the middle is on an icon
            move(launcher.rowOf(desktop.applications().byId(lab)).parentElement(), 0.4f, 0.75f);
            send(CgMouseCodes.RIGHT_BUTTON, true);
            send(CgMouseCodes.RIGHT_BUTTON, false);
        });
        shot(null, () -> {
            click(launcher.searchField(), CgMouseCodes.LEFT_BUTTON);
            desktop.launcherFolders().restore(Map.of(), List.of(), LauncherView.CATEGORY);
        });
        shot(null, () -> desktop.launcherPins().restore(ARRANGED));
        shot("hover", () -> move(launcher.tileOf(lab), 0.5f, 0.5f));
        shot("keyboard", () -> {
            move(launcher.searchField(), 0.5f, 0.5f);
            key(CgKeyCodes.KEY_DOWN);
            key(CgKeyCodes.KEY_RIGHT);
        });
        shot("search", () -> launcher.search("e"));
        shot("no-match", () -> launcher.search("spreadsheet"));
        shot(null, () -> launcher.refill());
        shot(null, () -> press(launcher.tileOf(editor), 0.5f, 0.4f));
        shot(null, () -> move(launcher.tileOf(lab), 0.5f, 0.4f));
        shot("reorder", () -> move(launcher.tileOf(lab), 0.95f, 0.45f));
        shot("joining", () -> move(launcher.tileOf("crystalgui:cue-selector"), 0.5f, 0.35f));
        shot(null, this::release);
        shot("grouped", () -> move(launcher.searchField(), 0.5f, 0.5f));
        shot("group", () -> {
            for (LauncherPins.Group group : desktop.launcherPins().groups()) {
                if (group.name().equals("Tools")) launcher.openGroup(group.key(), false);
            }
        });
        shot("group-naming", () -> launcher.openGroup(desktop.launcherPins().groups().get(0).key(), true));
        shot(null, () -> launcher.refill());
        shot("menu", () -> click(launcher.tileOf(lab) == null ? launcher.tileOf("crystalgui:game-gallery") : launcher.tileOf(lab),
                CgMouseCodes.RIGHT_BUTTON));
        shot(null, () -> click(launcher.searchField(), CgMouseCodes.LEFT_BUTTON));
        shot("pinned-folders", () -> desktop.launcherPins().restore(List.of(new LauncherPins.App(editor), folder("Two", "Cues", "VFX Lab"),
                folder("Three", "Game Gallery", "Machine Example", "Application Inspector"),
                folder("Four", "Crystal Editor", "Inventory", "Frame Profiler", "VFX Lab"), new LauncherPins.App(lab))));
        shot("empty", () -> desktop.launcherPins().restore(List.of()));
        shot("many", () -> {
            desktop.launcherPins().restore(ARRANGED);
            List<LauncherPins.Item> items = new ArrayList<>(desktop.launcherPins().items());
            for (int i = 0; i < 48; i++) {
                String[] names = {"Atlas", "Quest Log", "Bank", "Machine Monitor", "Recipe Book", "Skin Studio", "Beacon", "Chunk Map"};
                ApplicationKind kind = ApplicationKind.define("harness:app-" + i).title(names[i % names.length] + (i < 8 ? "" : " " + i / 8))
                        .content(app -> new UIElement()).build();
                desktop.applications().install(kind);
                if (i < 14) items.add(new LauncherPins.App(kind.id()));
            }
            desktop.launcherPins().restore(items);
            launcher.refill();
        });
        // A light theme, and the harness's of variables alone: what stays dark, blue or round is something a theme can't reach
        for (String theme : new String[] {"crystalgui:crystal-light", "harness:phosphor"}) {
            String name = theme.substring(theme.indexOf(':') + 1);
            shot(name, () -> {
                desktop.document().setTheme(theme);
                desktop.launcherPins().restore(ARRANGED);
                move(launcher.tileOf(lab), 0.5f, 0.5f);
            });
            shot(name + "-search", () -> launcher.search("e"));
            shot(name + "-group", () -> {
                launcher.refill();
                launcher.openGroup(desktop.launcherPins().groups().get(0).key(), false);
            });
            shot(null, () -> launcher.refill());
            shot(name + "-menu", () -> click(launcher.tileOf(editor), CgMouseCodes.RIGHT_BUTTON));
            shot(null, () -> click(launcher.searchField(), CgMouseCodes.LEFT_BUTTON));
            shot(name + "-view-menu", () -> click(launcher.querySelector("." + Launcher.VIEW_CLASS), CgMouseCodes.LEFT_BUTTON));
            shot(null, () -> click(launcher.searchField(), CgMouseCodes.LEFT_BUTTON));
            shot(null, () -> desktop.taskbar().start().toggle());
            desktopMenus(name + "-");
            shot(null, () -> desktop.taskbar().start().toggle());
        }
    }

    /** The desktop's own menu, and a taskbar button's, with the launcher closed. */
    private void desktopMenus(String prefix) {
        shot(prefix + "desktop-menu", () -> {
            move(desktop, 0.02f, 0.3f);
            send(CgMouseCodes.RIGHT_BUTTON, true);
            send(CgMouseCodes.RIGHT_BUTTON, false);
        });
        ApplicationKind editor = desktop.applications().byId("crystalgui:editor");
        shot(null, () -> {
            key(CgKeyCodes.KEY_ESCAPE);
            desktop.pins().pin(editor);
        });
        shot(prefix + "taskbar-menu", () -> {
            move(desktop.taskbar(), 0.1f, 0.5f);
            send(CgMouseCodes.RIGHT_BUTTON, true);
            send(CgMouseCodes.RIGHT_BUTTON, false);
        });
        shot(null, () -> key(CgKeyCodes.KEY_ESCAPE));
        // By now the button has slid in, and takes presses again
        shot(prefix + "taskbar-button-menu", () -> click(desktop.taskbar().pinEntryFor(editor), CgMouseCodes.RIGHT_BUTTON));
        shot(null, () -> {
            key(CgKeyCodes.KEY_ESCAPE);
            desktop.pins().unpin(editor);
        });
    }

    private void clip() {
        String editor = "crystalgui:editor", lab = "crystalgui:vfx-lab", cues = "crystalgui:cue-selector";
        shot(null, () -> {
            desktop.launcherPins().restore(ARRANGED);
            desktop.taskbar().start().toggle();
        });
        shot(null, () -> press(launcher.tileOf(editor), 0.5f, 0.4f));
        for (int i = 1; i <= 3; i++) {
            float at = i / 3f;
            shot(null, () -> glideTo(launcher.tileOf(at < 0.6f ? lab : cues), at < 0.6f ? 0.95f : 0.5f, 0.4f));
        }
        shot(null, this::release);
        shot(null, () -> launcher.openGroup(desktop.launcherPins().groups().get(0).key(), false));
        shot(null, () -> desktop.taskbar().start().toggle());
    }

    private void shot(@Nullable String name, Step step) {
        shots.add(new Shot(name == null ? null : "launcher-" + name, step));
    }

    /** One frame, on the desktop's thread: what to capture after it, or null. */
    @Nullable
    String frame() {
        int at = frame++;
        glide();
        int step = at / STEP;
        if (step >= shots.size()) return null;
        if (at % STEP == 0) shots.get(step).step().run();
        if (CLIP) return String.format("launcher-%03d", at);
        return at % STEP == STEP - 1 ? shots.get(step).name() : null;
    }

    boolean done() {
        return frame > STEP * (shots.size() + 1);
    }

    // ── The pointer ─────────────────────────────────────────────────────────────────────────────────

    private float fromX, fromY, toX, toY;
    private int gliding;

    private void glideTo(@Nullable UIElement element, float fx, float fy) {
        fromX = x;
        fromY = y;
        if (!aim(element, fx, fy)) return;
        toX = x;
        toY = y;
        gliding = STEP - 10;
    }

    private void glide() {
        if (gliding <= 0) return;
        float t = 1f - --gliding / (float) (STEP - 10), eased = t * t * (3f - 2f * t);
        x = fromX + (toX - fromX) * eased;
        y = fromY + (toY - fromY) * eased;
        send(CgMouseCodes.NONE, false);
    }

    private boolean aim(@Nullable UIElement element, float fx, float fy) {
        Box box = element == null ? null : element.box();
        if (box == null) return false;
        x = box.worldX() + box.width() * box.zoom() * fx;
        y = box.worldY() + box.height() * box.zoom() * fy;
        return true;
    }

    /** A pinned folder of the applications with these names. */
    private LauncherPins.Group folder(String name, String... apps) {
        List<String> ids = new ArrayList<>();
        for (String app : apps) {
            for (ApplicationKind kind : desktop.applications().listed()) if (kind.displayName().equals(app)) ids.add(kind.id());
        }
        return new LauncherPins.Group("", name, ids);
    }

    private void move(@Nullable UIElement element, float fx, float fy) {
        if (aim(element, fx, fy)) send(CgMouseCodes.NONE, false);
    }

    private void press(@Nullable UIElement element, float fx, float fy) {
        move(element, fx, fy);
        send(CgMouseCodes.LEFT_BUTTON, true);
    }

    private void release() {
        send(CgMouseCodes.LEFT_BUTTON, false);
    }

    private void click(@Nullable UIElement element, int button) {
        move(element, 0.5f, 0.4f);
        send(button, true);
        send(button, false);
    }

    private void send(int button, boolean pressed) {
        desktop.document().input().consumeMouseEvent(new CgSystemInput.Mouse.Event((int) x, (int) y, 0, 0, button, pressed, 0f, -1L));
    }

    private void key(int code) {
        desktop.document().input().consumeKeyboardEvent(new CgSystemInput.Keyboard.Event('\0', code, true, false, -1L));
        desktop.document().input().consumeKeyboardEvent(new CgSystemInput.Keyboard.Event('\0', code, false, false, -1L));
    }
}
