package com.crystalgui.style;

import com.crystalgui.fs.Resource;
import static org.junit.Assume.assumeTrue;

import com.crystalgraphics.easing.CgEasing;
import com.crystalgraphics.net.CgInMemoryTransport;
import com.crystalgraphics.net.protocol.CgProtocolConnection;
import com.crystalgraphics.net.protocol.CgProtocols;
import com.crystalgraphics.storage.config.CgInMemoryConfigStorage;
import com.crystalgraphics.platform.input.CgKeyCodes;
import com.crystalgraphics.serialization.CgPlainOps;
import com.crystalgui.app.crystal.Crystal;
import com.crystalgui.app.cues.CueSelector;
import com.crystalgui.app.frameprofiler.FrameProfiler;
import com.crystalgui.app.frameprofiler.FrameProfilerPanel;
import com.crystalgui.app.gallery.GalleryPanel;
import com.crystalgui.app.gallery.GalleryRoute;
import com.crystalgui.app.gamegallery.GameGallery;
import com.crystalgui.app.inspector.AppInspector;
import com.crystalgui.app.machine.MachineExample;
import com.crystalgui.app.screens.InventoryScreen;
import com.crystalgui.app.screens.ScreenExample;
import com.crystalgui.app.vfxlab.VfxLab;
import com.crystalgui.application.Application;
import com.crystalgui.application.ApplicationKind;
import com.crystalgui.application.ApplicationRuntime;
import com.crystalgui.core.command.CommandContext;
import com.crystalgui.core.command.Commands;
import com.crystalgui.core.notify.NotificationService;
import com.crystalgui.core.settings.UserSettings;
import com.crystalgui.desktop.Desktop;
import com.crystalgui.fs.CgPath;
import com.crystalgui.fs.client.WorkspaceClient;
import com.crystalgui.fs.project.ProjectRegistry;
import com.crystalgui.fs.project.WorkspaceProject;
import com.crystalgui.fs.provider.InMemoryFileSystem;
import com.crystalgui.fs.server.FileLane;
import com.crystalgui.fs.server.ProjectManager;
import com.crystalgui.fs.server.WorkspaceActor;
import com.crystalgui.fs.server.WorkspaceBinding;
import com.crystalgui.fs.server.WorkspacePermission;
import com.crystalgui.fs.server.WorkspaceService;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.sheet.SourcePlace;
import com.crystalgui.style.sheet.StyleRule;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.style.sheet.StyleSheetRegistry;
import com.crystalgui.style.theme.ResolvedTheme;
import com.crystalgui.style.theme.ThemeRegistry;
import com.crystalgui.style.theme.ThemeSet;
import com.crystalgui.style.theme.UiTheme;
import com.crystalgui.style.theme.UiThemeManager;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.Name;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.dom.UIElementRegistry;
import com.crystalgui.widget.display.FrameStatsOverlay;
import com.crystalgui.workbench.Workbench;
import com.crystalgui.workbench.app.WorkbenchApplication;
import com.crystalgui.workbench.chrome.menu.ChromeCommands;
import com.crystalgui.workbench.toolwindow.ToolWindowState;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.io.IOException;
import java.lang.reflect.Array;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * Writes what the built-in stylesheets come to: every element's final values and box, on the built-in applications and
 * widgets, in both themes and with each state forced on. Two of them, compared by {@code tools/style/compare.py}, say
 * what a change to the sheets changed.
 *
 * <pre>
 * CGUI_STYLE_SNAPSHOT=before ./gradlew :core:test --tests "com.crystalgui.style.StyleSnapshotTest" --rerun
 * CGUI_STYLE_SNAPSHOT=after  ./gradlew :core:test --tests "com.crystalgui.style.StyleSnapshotTest" --rerun
 * python tools/style/compare.py before after
 * </pre>
 *
 * <p>{@code CGUI_STYLE_SNAPSHOT_THEME} is a theme file to write beside the two: what it leaves as Crystal has it is what
 * no theme can change.</p>
 *
 * <p>An element is named by its place in the tree, never its classes, so a snapshot survives a class being renamed. With
 * no {@code CGUI_STYLE_SNAPSHOT} it is skipped. It writes to {@code core/build/style-snapshots}.</p>
 */
public class StyleSnapshotTest extends UiDocumentTestBase {

    private static final String NAME = System.getenv("CGUI_STYLE_SNAPSHOT");
    private static final String PROJECT = "scratch";
    /** A theme file of any other place, such as a mod's, to write as well. */
    private static final String EXTRA = System.getenv("CGUI_STYLE_SNAPSHOT_THEME");
    private static final List<String> THEMES =
            new ArrayList<>(List.of("crystalgui:crystal-dark", "crystalgui:crystal-light"));
    private static final PseudoClasses[] STATES = {PseudoClasses.HOVER, PseudoClasses.ACTIVE,
            PseudoClasses.FOCUS_VISIBLE, PseudoClasses.CHECKED, PseudoClasses.DISABLED};

    private static final String PROFILER = ":" + FrameProfilerPanel.NAME;

    private Path out;
    /** Each distinct set of values, and its number: most elements share theirs with others. */
    private final Map<String, Integer> styles = new LinkedHashMap<>();
    /** The built-in rules that some element used, by their order in the sheet. */
    private final Set<Integer> matched = new HashSet<>();

    private CgInMemoryTransport<Object>[] link;
    private CgProtocolConnection<Object> serverEnd;
    private CgProtocolConnection<Object> clientEnd;
    private WorkspaceClient workspace;

    @Before
    public void open() throws IOException {
        assumeTrue("CGUI_STYLE_SNAPSHOT names the snapshot to write", NAME != null && !NAME.isEmpty());
        out = Files.createDirectories(Paths.get("build", "style-snapshots", NAME));
        CgProtocols.resetForTesting();
        InMemoryFileSystem files = new InMemoryFileSystem()
                .seed(PROJECT + ":Main.java", "/** Greets. */\nclass Main {\n    int count = 3; // three\n}\n")
                .seed(PROJECT + ":notes.md", "# Notes\n\nSome *text* and `code`.\n")
                .seed(PROJECT + ":panel.css", ".panel { color: gold; }\n")
                .seed(PROJECT + ":test.shadergraph", "{}")
                .seed(PROJECT + ":card.cgui", new String(StyleSnapshotTest.class.getResourceAsStream(
                        "/assets/crystalgui/uibuilder/starters/card.cgui").readAllBytes(), StandardCharsets.UTF_8));
        WorkspaceService service = new WorkspaceService(new ProjectRegistry().register(() -> List.of(
                new WorkspaceProject(PROJECT, "Scratch", Paths.get("/srv/scratch")))), files,
                WorkspacePermission.ALLOW_ALL);
        link = CgInMemoryTransport.pair();
        serverEnd = CgProtocols.open(link[0], CgPlainOps.INSTANCE, () -> { }, "host");
        clientEnd = CgProtocols.open(link[1], CgPlainOps.INSTANCE, () -> { }, null);
        new WorkspaceBinding<>(service, new ProjectManager(service, FileLane.inline()), WorkspaceActor.LOCAL, "host", CgPlainOps.INSTANCE)
                .installOn(serverEnd);
        workspace = WorkspaceClient.of(clientEnd);
        viewport(1600, 900);
        withDefaultStyles();
        UiThemeManager.getInstance().installInto(document.styles());
        UiThemeManager.getInstance().followUserSettings();
        if (EXTRA != null) {
            String css = Files.readString(Paths.get(EXTRA));
            ThemeRegistry.registerSource(css);
            String id = css.replaceFirst("(?s).*?@id\\s+(\\S+).*", "$1");
            if (!THEMES.contains(id)) THEMES.add(id);
        }
    }

    @After
    public void close() {
        if (serverEnd == null) return;
        UiThemeManager.getInstance().resetForTesting();
        clientEnd.close("done");
        serverEnd.close("done");
        CgProtocols.resetForTesting();
    }

    @Test
    public void write() throws IOException {
        variables();
        everyTheme("widgets", this::widgets);
        document.removeAll();
        Desktop desktop = Desktop.of(document);
        everyTheme("projects", () -> launchWelcome(desktop));
        closeAll(desktop);
        for (ApplicationKind kind : List.of(Crystal.KIND, VfxLab.KIND, CueSelector.KIND, FrameProfiler.KIND,
                AppInspector.KIND, MachineExample.KIND, ScreenExample.KIND, InventoryScreen.KIND)) {
            everyTheme("app-" + kind.id().replace(':', '-'), () -> launch(desktop, kind));
            if (kind == Crystal.KIND) editor(desktop);
            closeAll(desktop);
        }
        for (GalleryRoute page : GameGallery.GALLERY.pages()) {
            if (!page.built()) continue;
            document.removeAll();
            everyTheme("gallery-" + page.id().replaceAll("[^\\w-]", "-"), () -> {
                GalleryPanel panel = new GalleryPanel(GameGallery.GALLERY);
                document.append(panel);
                panel.show(page);
            });
        }
        write("styles.txt", numbered());
        write("unmatched.txt", unmatched());
        write("rules.txt", rules());
    }

    /** The same widgets, editor and desktop with {@code crystalgui:ore} over them, into {@code <name>-ore}. */
    @Test
    public void writeOre() throws IOException {
        out = Files.createDirectories(out.resolveSibling(NAME + "-ore"));
        document.styleEngine().addStylesheet(StyleSheetRegistry.of("crystalgui:ore"));
        everyTheme("widgets", this::widgets);
        document.removeAll();
        Desktop desktop = Desktop.of(document);
        everyTheme("app-editor", () -> launch(desktop, Crystal.KIND));
        editor(desktop);
        write("styles.txt", numbered());
    }

    // ── What is on screen ────────────────────────────────────────────────────

    /** One of every widget a layout can name, each in a frame of its own. */
    private void widgets() {
        TreeMap<String, Name> names = new TreeMap<>();
        for (Name each : UIElementRegistry.names()) names.put(each.toString(), each);
        for (Map.Entry<String, Name> each : names.entrySet()) {
            if (!UIElementRegistry.isBuildable(each.getValue())) continue;
            UIElement frame = new UIElement().setId("w-" + each.getKey());
            layout(frame, l -> l.width(400).height(200));
            try {
                frame.append(UIElementRegistry.create(each.getValue()));
                document.append(frame);
            } catch (RuntimeException refused) {
                System.out.println("[snapshot] " + each.getKey() + " is not shown on its own: " + refused);
            }
        }
    }

    private void launch(Desktop desktop, ApplicationKind kind) {
        desktop.applications().install(kind);
        // The editor with no project is the projects window, snapshotted as itself
        List<Resource> open = kind == Crystal.KIND ? List.of(Resource.of(CgPath.ofProject(PROJECT))) : List.of();
        Application launched = desktop.applications().launch(kind, workspace, new CgInMemoryConfigStorage(), null, open);
        if (launched instanceof WorkbenchApplication editor) {
            for (String file : List.of("Main.java", "notes.md", "panel.css")) {
                editor.workbench().open(Resource.of(CgPath.of(PROJECT, file)));
            }
        }
    }

    private void launchWelcome(Desktop desktop) {
        desktop.applications().install(Crystal.KIND);
        desktop.applications().launch(Crystal.KIND, workspace, new CgInMemoryConfigStorage());
    }

    private void closeAll(Desktop desktop) {
        for (Application running : new ArrayList<>(desktop.applications().running())) {
            desktop.applications().dispose(running);
        }
        settle();
    }

    /** The editor's other documents and every tool window, then what opens over the desktop. */
    private void editor(Desktop desktop) throws IOException {
        Workbench workbench = desktop.applications().running().stream()
                .filter(WorkbenchApplication.class::isInstance).map(WorkbenchApplication.class::cast)
                .findFirst().orElseThrow().workbench();
        for (String file : List.of("card.cgui", "test.shadergraph")) {
            workbench.open(Resource.of(CgPath.of(PROJECT, file)));
            settle();
            darkTheme("editor-" + file.replace('.', '-'));
        }
        for (ToolWindowState each : new ArrayList<>(workbench.toolWindows().all())) {
            workbench.toolWindowManager().showPanel(each.typeId());
            settle();
            darkTheme("editor-panel-" + each.typeId().replaceAll("[^\\w-]", "-"));
        }
        Commands.process().run(ChromeCommands.SHOW_COMMANDS, CommandContext.of(workbench));
        settle();
        darkTheme("over-commands");
        keyPress(CgKeyCodes.KEY_ESCAPE);
        settle();
        NotificationService notices = ApplicationRuntime.of(document).notifications();
        notices.info("Saved");
        notices.warning("Slow");
        notices.error("Failed");
        frames(2, 0.25f);
        write("over-notifications.crystal-dark.txt", elements());
        desktop.taskbar().start().toggle();
        settle();
        darkTheme("over-launcher");
        desktop.taskbar().start().toggle();
    }

    private void darkTheme(String screen) throws IOException {
        choose(UserSettings.THEME, THEMES.get(0));
        write(screen + ".crystal-dark.txt", elements());
        force(PseudoClasses.HOVER, true);
        write(screen + ".crystal-dark.hover.txt", elements());
        force(PseudoClasses.HOVER, null);
    }

    // ── Writing it ───────────────────────────────────────────────────────────

    /** Every theme variable's value, in each theme and each editor scheme. */
    private void variables() throws IOException {
        List<String> lines = new ArrayList<>();
        for (UiTheme theme : ThemeRegistry.themes()) variables(lines, UserSettings.THEME, theme.id());
        choose(UserSettings.THEME, THEMES.get(0));
        for (UiTheme scheme : ThemeRegistry.schemes()) variables(lines, UserSettings.SCHEME, scheme.id());
        choose(UserSettings.SCHEME, null);
        write("variables.txt", lines);
    }

    private void variables(List<String> lines, String preference, String id) {
        choose(preference, id);
        new TreeMap<>(ThemeSet.current().player().variables().values())
                .forEach((name, value) -> lines.add(id + "\t" + name + "\t" + value));
    }

    /** Chooses a theme or a scheme, and waits for it: it is built on another thread. Null is the default. */
    private void choose(String preference, String value) {
        UserSettings.update(p -> p.with(preference, value));
        boolean theme = preference.equals(UserSettings.THEME);
        String wanted = value != null ? value : theme ? UiThemeManager.DEFAULT_THEME : UiThemeManager.DEFAULT_SCHEME;
        long giveUp = System.nanoTime() + 10_000_000_000L;
        while (true) {
            settle();
            ResolvedTheme player = ThemeSet.current().player();
            if (wanted.equals(theme ? player.id() : player.schemeId())) return;
            if (System.nanoTime() > giveUp) throw new AssertionError(wanted + " never arrived");
        }
    }

    private void everyTheme(String screen, Runnable show) throws IOException {
        choose(UserSettings.THEME, THEMES.get(0));
        show.run();
        for (String theme : THEMES) {
            choose(UserSettings.THEME, theme);
            String file = screen + "." + theme.substring(theme.indexOf(':') + 1);
            write(file + ".txt", elements());
            for (PseudoClasses state : STATES) {
                force(state, true);
                write(file + "." + state.name().toLowerCase() + ".txt", elements());
                force(state, null);
            }
        }
    }

    private void force(PseudoClasses state, Boolean on) {
        for (UIElement top : tops()) for (UIElement each : top.composedSubtree()) each.forceState(state, on);
        frames(6, 1f);
    }

    /** Long enough for a transition to end, a file to arrive and a page to build. */
    private void settle() {
        frames(24, 0.25f);
    }

    private void frames(int count, float seconds) {
        for (int i = 0; i < count; i++) {
            frame(seconds);
            link[0].deliver();
            link[1].deliver();
            serverEnd.tick();
            clientEnd.tick();
        }
    }

    private List<UIElement> tops() {
        List<UIElement> tops = new ArrayList<>();
        document.children().forEach(each -> {
            if (each instanceof UIElement element) tops.add(element);
        });
        return tops;
    }

    private List<String> elements() {
        List<String> lines = new ArrayList<>();
        int index = 0;
        for (UIElement top : tops()) walk(top, step(top, index++), lines);
        return lines;
    }

    private static String step(UIElement element, int index) {
        return "/" + index + ":" + element.name();
    }

    private void walk(UIElement element, String path, List<String> lines) {
        // It shows this machine's frame times, and so does the profiler, whose boxes fit them
        if (element instanceof FrameStatsOverlay) return;
        Box box = path.contains(PROFILER) ? null : element.box();
        String place = box == null ? "-" : box.x() + "," + box.y() + "," + box.width() + "," + box.height();
        lines.add(path + "\t" + new TreeSet<>(element.getClasses()) + "\t" + place + "\t" + style(element));
        ElementStyle style = element.getStyle();
        if (style.applied != null) {
            for (StyleEngine.Matched each : style.applied.match().declarations()) {
                long order = each.slot().sourceOrder();
                int sheet = StyleEngine.sheetIndexOf(order);
                if (sheet >= 0 && document.styles().getSheets().get(sheet) == StyleSheet.DEFAULT) {
                    matched.add(StyleEngine.ruleOrderOf(order));
                }
            }
        }
        List<UIElement> children = element.composedChildren();
        for (int i = 0; i < children.size(); i++) walk(children.get(i), path + step(children.get(i), i), lines);
    }

    private int style(UIElement element) {
        ComputedStyle computed = element.computedStyle();
        if (computed == null) return -1;
        TreeMap<String, String> values = new TreeMap<>();
        for (StyleProperty<?> each : computed.setProperties()) values.put(each.name, text(computed.get(each)));
        return styles.computeIfAbsent(values.toString(), text -> styles.size());
    }

    /** The built-in rules nothing here used, so no comparison says anything about them. */
    private List<String> unmatched() {
        List<String> lines = new ArrayList<>();
        int all = 0;
        for (StyleRule rule : StyleSheet.DEFAULT.getRules()) {
            if (rule.declarations().isEmpty()) continue;
            all++;
            SourcePlace at = rule.place();
            if (!matched.contains(rule.sourceOrder())) lines.add(at.sheet() + ":" + at.line() + "\t" + at.selectors());
        }
        System.out.println("[snapshot] " + (all - lines.size()) + " of " + all + " built-in rules used");
        return lines;
    }

    /** Every built-in rule's selector, and each value as it is written: what the ones no screen uses are compared by. */
    private static List<String> rules() {
        List<String> lines = new ArrayList<>();
        for (StyleRule rule : StyleSheet.DEFAULT.getRules()) {
            TreeMap<String, String> values = new TreeMap<>();
            for (StyleRule.Declaration each : rule.declarations()) values.put(each.property().name, each.value().rawValue);
            if (values.isEmpty()) continue;
            lines.add(rule.place().sheet() + ":" + rule.place().line() + "\t" + text(rule.selector()) + "\t"
                    + rule.media() + "\t" + text(values.toString()));
        }
        return lines;
    }

    private List<String> numbered() {
        List<String> lines = new ArrayList<>();
        styles.forEach((text, number) -> lines.add(number + "\t" + text));
        return lines;
    }

    private void write(String file, Collection<String> lines) throws IOException {
        List<String> flat = new ArrayList<>();
        for (String line : lines) flat.add(line.replaceAll("\\R\\s*", " "));
        Files.write(out.resolve(file), flat, StandardCharsets.UTF_8);
    }

    // ── A value as text ──────────────────────────────────────────────────────

    private static String text(Object value) {
        StringBuilder text = new StringBuilder();
        append(text, value, new IdentityHashMap<>(), 0);
        return text.toString().replace('\n', ' ').replace('\t', ' ');
    }

    /** Its {@code toString()} where its class wrote one, else its fields: an identity hash would differ every run. */
    private static void append(StringBuilder out, Object value, Map<Object, Object> open, int depth) {
        if (value == null || value instanceof CharSequence || value instanceof Number || value instanceof Boolean
                || value instanceof Enum) {
            out.append(value);
            return;
        }
        if (value instanceof CgEasing curve) {
            out.append("easing ").append((float) curve.ease(0.25)).append(' ').append((float) curve.ease(0.5))
                    .append(' ').append((float) curve.ease(0.75));
            return;
        }
        if (value instanceof Collection<?> all) {
            out.append('[');
            for (Object each : all) {
                append(out, each, open, depth + 1);
                out.append(' ');
            }
            out.append(']');
            return;
        }
        if (value.getClass().isArray()) {
            out.append('[');
            for (int i = 0; i < Array.getLength(value); i++) {
                append(out, Array.get(value, i), open, depth + 1);
                out.append(' ');
            }
            out.append(']');
            return;
        }
        String own = value.toString();
        if (!own.matches("(?s).*@[0-9a-f]{4,}.*")) {
            out.append(own);
            return;
        }
        out.append(value.getClass().getSimpleName());
        if (depth > 6 || open.put(value, value) != null) return;
        out.append('{');
        for (Class<?> type = value.getClass(); type != null && type != Object.class; type = type.getSuperclass()) {
            for (Field field : type.getDeclaredFields()) {
                if (Modifier.isStatic(field.getModifiers()) || Modifier.isTransient(field.getModifiers())) continue;
                try {
                    field.setAccessible(true);
                    out.append(field.getName()).append('=');
                    append(out, field.get(value), open, depth + 1);
                } catch (IllegalAccessException | RuntimeException hidden) {
                    out.append('?');
                }
                out.append(' ');
            }
        }
        out.append('}');
        open.remove(value);
    }
}
