package com.crystalgui.application;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;

import javax.annotation.Nullable;

import com.crystalgraphics.job.CgHostThread;
import com.crystalgraphics.platform.service.CgI18n;
import com.crystalgui.core.CrystalGuiCore;
import com.crystalgui.core.data.DataKey;
import com.crystalgui.core.settings.Setting;
import com.crystalgui.document.DocumentKind;
import com.crystalgui.fs.Resource;
import com.crystalgui.fs.client.WorkspaceClient;
import com.crystalgui.ui.dom.UIElement;

/**
 * An application's declaration: what it is called, what it shows, what it opens and how each host treats it, all
 * answerable without launching it. Declared once, as a constant in common code, and listed by the jar's
 * {@link com.crystalgui.CrystalGuiPlugin}.
 *
 * <pre>{@code
 * public static final ApplicationKind SETTINGS = ApplicationKind.define("mymod:settings")
 *         .title("@mymod.settings.title")                    // a translation key; plain text works too
 *         .content(app -> new SettingsView())
 *         .build();
 * }</pre>
 *
 * <p>An application that owns more than its page (a workbench, a service) hands over an {@link Application}:</p>
 *
 * <pre>{@code
 * public static final ApplicationKind EDITOR = ApplicationKind.define("mymod:editor")
 *         .title("My Editor").icon("mymod:logo")
 *         .opens(DocumentKind.FilePatterns.extension("java"))
 *         .needs(WorkspaceClient.class)                       // offered only with a server
 *         .window(w -> w.size(1100, 720).minSize(480, 320))
 *         .launch(app -> WorkbenchApplication.of(app).with("crystalgui:explorer").start())
 *         .build();
 * }</pre>
 *
 * <ul>
 *   <li>{@code build()} freezes it; the kind has no setters. One {@code define … build} a kind.</li>
 *   <li>Opening a kind again brings back the instance that is open; {@link Builder#multiInstance()} opens another.</li>
 *   <li>It needs no server unless it says what it needs ({@link Builder#needs}).</li>
 *   <li>Its settings' ids start with its id ({@code mymod:settings} owns {@code mymod.settings.*}); another id
 *       fails at {@code build()}, by name.</li>
 * </ul>
 */
public final class ApplicationKind {

    /**
     * The application an element stands for: a taskbar entry, a pin, a launcher row. What a command placed in
     * {@code MenuId.APPLICATION} or {@code MenuId.TASKBAR_ENTRY} acts on.
     */
    public static final DataKey<ApplicationKind> DATA_KEY = DataKey.create("applicationKind", ApplicationKind.class);

    private final String id;
    private final String title;
    @Nullable
    private final String icon;
    private final List<String> keywords;
    private final List<DocumentKind.Matcher> opens;
    @Nullable
    private final Function<AppContext, Application> factory;
    private final boolean multiInstance;
    private final boolean preventPinning;
    private final List<Class<?>> needs;
    private final boolean startingWindow;
    @Nullable
    private final Consumer<AppContext> autostart;
    private final Presentation presents;
    private final Window window;
    private final Screen screen;
    private final Hud hud;
    private final List<Setting<?>> settings;
    private final List<KindCommand> commands;
    private final float compactBelow;

    private ApplicationKind(Builder b) {
        this.id = b.id;
        this.title = b.title == null ? b.id : b.title;
        this.icon = b.icon;
        this.keywords = List.copyOf(b.keywords);
        this.opens = List.copyOf(b.opens);
        this.factory = b.factory;
        this.multiInstance = b.multiInstance;
        this.preventPinning = b.preventPinning;
        this.needs = List.copyOf(b.needs);
        this.startingWindow = b.startingWindow;
        this.autostart = b.autostart;
        this.presents = b.presents;
        this.window = b.window;
        this.screen = b.screen;
        this.hud = b.hud;
        this.settings = List.copyOf(b.settings);
        this.commands = List.copyOf(b.commands);
        this.compactBelow = b.compactBelow;
    }

    /**
     * Starts the declaration of the application {@code id}.
     *
     * @param id namespaced and stable: a session record, a window key and its settings' ids are keyed on it
     */
    public static Builder define(String id) {
        return new Builder(id);
    }

    public String id() {
        return id;
    }

    /** Its title in the player's language now: a key it was given as {@code "@key"} translated, else the text itself. */
    public String displayName() {
        return text(title);
    }

    /** {@code "@key"} as the player's language says it now, the key itself where no table holds it; other text as is. */
    public static String text(String declared) {
        if (declared.length() < 2 || declared.charAt(0) != '@') return declared;
        String key = declared.substring(1);
        return CgI18n.translate(key, key);
    }

    /** @see Builder#keywords(String...) */
    public List<String> keywordList() {
        return keywords;
    }

    @Nullable
    public String icon() {
        return icon;
    }

    /** One instance a key: opening it again brings the open one back. False for {@link Builder#multiInstance()}. */
    public boolean isSingleInstance() {
        return !multiInstance;
    }

    /** Whether a pin could start it again: it has a launch factory and does not {@link Builder#preventPinning}. */
    public boolean isPinnable() {
        return factory != null && !preventPinning;
    }

    /** Whether it needs a server: it declared a service only a connection gives. */
    public boolean requiresConnection() {
        return needs.contains(WorkspaceClient.class);
    }

    /** @see Builder#startingWindow() */
    public boolean hasStartingWindow() {
        return startingWindow;
    }

    /** Whether this application declares it opens {@code resource}. @see Builder#opens */
    public boolean handles(Resource resource) {
        String name = resource.name();
        for (DocumentKind.Matcher matcher : opens) {
            if (matcher.matches(name)) return true;
        }
        return false;
    }

    /** What builds an instance, or null for a kind that launches none. */
    @Nullable
    public Function<AppContext, Application> factory() {
        return factory;
    }

    @Nullable
    Consumer<AppContext> autostartHook() {
        return autostart;
    }

    /** The host it opens in unless an open names another. */
    public Presentation presents() {
        return presents;
    }

    /** How a window treats it. */
    public Window window() {
        return window;
    }

    /** How a game screen treats it. */
    public Screen screen() {
        return screen;
    }

    /** How the HUD treats it. */
    public Hud hud() {
        return hud;
    }

    /** Its settings, listed on its own page of the settings. */
    public List<Setting<?>> settings() {
        return settings;
    }

    /** The settings page its settings are listed on: its id with {@code :} as {@code .}. */
    public String settingsPath() {
        return id.replace(':', '.');
    }

    /** Its commands, as declared. */
    public List<KindCommand> commands() {
        return commands;
    }

    /** The client width below which its root carries {@code .compact}; 0 for never. */
    public float compactBelow() {
        return compactBelow;
    }

    /**
     * Opens it on the client: where it presents by default, or where {@link Opening#as} says. A single instance already
     * running moves there with its state.
     *
     * <pre>{@code
     * Trader.KIND.open().show();                              // as the kind presents
     * Trader.KIND.open().as(Presentation.WINDOW).show();      // on the desktop
     * }</pre>
     */
    public Opening open() {
        return new Opening(this);
    }

    /** An open of a kind, until {@link #show()}. */
    public static final class Opening {
        private final ApplicationKind kind;
        private Presentation as;

        Opening(ApplicationKind kind) {
            this.kind = kind;
            this.as = kind.presents;
        }

        /** Where it shows. */
        public Opening as(Presentation presentation) {
            this.as = presentation;
            return this;
        }

        /** Opens it: in the runtime of the document whose thread this is, else the client's. Any thread. */
        public void show() {
            Presentation where = as;
            ApplicationRuntime here = ApplicationRuntime.current();
            if (here != null) {
                here.host().execute(() -> here.applications().open(kind, here.workspace(), where));
                return;
            }
            CgHostThread.CLIENT.run(() -> {
                ApplicationRuntime client = ApplicationRuntime.client();
                if (client == null) {
                    CrystalGuiCore.LOGGER.warn("[cgui] '{}' was not opened: no client runtime here", kind.id());
                    return;
                }
                client.host().execute(() -> client.applications().open(kind, client.workspace(), where));
            });
        }
    }

    /** @see Window#width() */
    public float windowWidth() {
        return window.width;
    }

    /** @see Window#height() */
    public float windowHeight() {
        return window.height;
    }

    /** @see Window#fraction() */
    public float windowFraction() {
        return window.fraction;
    }

    @Override
    public String toString() {
        return id;
    }

    /**
     * An application's declaration as it is written, frozen by {@link #build()}.
     *
     * <pre>{@code
     * ApplicationKind.define("mymod:cues").title("Cues").window(w -> w.fraction(0.5f)).launch(Cues::new).build();
     * }</pre>
     */
    public static final class Builder {

        private final String id;
        @Nullable
        private String title;
        @Nullable
        private String icon;
        private final List<String> keywords = new ArrayList<>();
        private final List<DocumentKind.Matcher> opens = new ArrayList<>();
        @Nullable
        private Function<AppContext, Application> factory;
        private boolean multiInstance;
        private boolean preventPinning;
        private final List<Class<?>> needs = new ArrayList<>();
        private boolean startingWindow;
        @Nullable
        private Consumer<AppContext> autostart;
        private Presentation presents = Presentation.WINDOW;
        private final Window window = new Window();
        private final Screen screen = new Screen();
        private final Hud hud = new Hud();
        private final List<Setting<?>> settings = new ArrayList<>();
        private final List<KindCommand> commands = new ArrayList<>();
        private float compactBelow;
        private boolean built;

        private Builder(String id) {
            if (id == null || id.indexOf(':') <= 0) throw new IllegalArgumentException("an application's id is namespaced, mymod:name: " + id);
            this.id = id;
        }

        /** Its title: text, or {@code "@key"} for the player's language. Its id when it names none. */
        public Builder title(String text) {
            this.title = text;
            return this;
        }

        public Builder icon(String iconName) {
            this.icon = iconName;
            return this;
        }

        /**
         * Other words the launcher's search finds it by, beside its title: {@code "fps"} for a profiler, {@code "code"}
         * for an editor.
         */
        public Builder keywords(String... words) {
            if (words != null) {
                for (String word : words) {
                    if (word != null && !word.isBlank()) keywords.add(word.trim());
                }
            }
            return this;
        }

        /** The files it opens: answerable with nothing running, which "open with" needs. */
        public Builder opens(DocumentKind.Matcher... files) {
            for (DocumentKind.Matcher matcher : files) opens.add(matcher);
            return this;
        }

        /**
         * What it shows: its one page, built in its own document. The host puts it in its main window.
         *
         * <pre>{@code
         * .content(app -> new SettingsView(app.storage()))
         * }</pre>
         */
        public Builder content(Function<AppContext, ? extends UIElement> view) {
            this.factory = app -> new Shown(view.apply(app));
            return this;
        }

        /** An application that owns more than its page: {@code factory} answers it, and its {@code content()}. */
        public Builder launch(Function<AppContext, Application> factory) {
            this.factory = factory;
            return this;
        }

        /** Opening it again opens another instance, where by default the open one is brought back. */
        public Builder multiInstance() {
            this.multiInstance = true;
            return this;
        }

        /** Never pinned to the taskbar: for one that only makes sense opened from somewhere else. */
        public Builder preventPinning() {
            this.preventPinning = true;
            return this;
        }

        /**
         * A service it cannot work without. {@code WorkspaceClient.class} is a server's: the kind is offered only with a
         * connection, and its launch without one is refused by name.
         */
        public Builder needs(Class<?> service) {
            needs.add(service);
            return this;
        }

        /** Opens its frame at once while it builds into it. Goes when the host's loading view replaces it. */
        public Builder startingWindow() {
            this.startingWindow = true;
            return this;
        }

        /**
         * Work to do when a runtime starts, whether or not it is ever opened: quick, no window, with its own storage.
         *
         * <pre>{@code
         * .autostart(app -> MySettings.load(app.storage()).applyAtLaunch())
         * }</pre>
         */
        public Builder autostart(Consumer<AppContext> hook) {
            this.autostart = hook;
            return this;
        }

        /** The host it opens in unless an open names another; {@link Presentation#WINDOW} by default. */
        public Builder presents(Presentation host) {
            this.presents = host;
            return this;
        }

        /** How a window treats it. */
        public Builder window(Consumer<Window> edit) {
            edit.accept(window);
            return this;
        }

        /** How a game screen treats it. */
        public Builder screen(Consumer<Screen> edit) {
            edit.accept(screen);
            return this;
        }

        /** How the HUD treats it. */
        public Builder hud(Consumer<Hud> edit) {
            edit.accept(hud);
            return this;
        }

        /**
         * Its settings, listed on a page of their own under its title. Each id starts with the kind's id, its {@code :}
         * a dot.
         *
         * <pre>{@code
         * static final Setting<Boolean> HINTS = Setting.bool("mymod.trader.hints", "Show hints", true);
         * ApplicationKind.define("mymod:trader").settings(HINTS)...
         * }</pre>
         */
        public Builder settings(Setting<?>... declared) {
            for (Setting<?> setting : declared) settings.add(setting);
            return this;
        }

        /**
         * Its commands: what keys, menus and buttons run, by id.
         *
         * <pre>{@code
         * .commands(c -> c.add("trader.refresh", "@mymod.trader.refresh", app -> refresh(app)).key("F5"))
         * }</pre>
         */
        public Builder commands(Consumer<KindCommands> declare) {
            declare.accept(new KindCommands(commands));
            return this;
        }

        /**
         * Its root carries {@code .compact} while its client box is narrower than {@code width}, in any host: one sheet
         * lays it out as a row when wide and a column when narrow.
         */
        public Builder compactBelow(float width) {
            this.compactBelow = width;
            return this;
        }

        /** Freezes it. Once a builder. */
        public ApplicationKind build() {
            if (built) throw new IllegalStateException("'" + id + "' is built already");
            built = true;
            String path = id.replace(':', '.') + ".";
            for (Setting<?> setting : settings) {
                if (!setting.getId().startsWith(path)) {
                    throw new IllegalStateException("'" + id + "' declares setting '" + setting.getId()
                            + "', whose id must start with '" + path + "' to list on its page");
                }
            }
            return new ApplicationKind(this);
        }
    }

    /** How a window treats an application. */
    public static final class Window {
        private float width;
        private float height;
        private float fraction;
        private float minWidth;
        private float minHeight;
        private boolean hideOnClose;
        private boolean untitled;

        Window() {
        }

        /** The size its main window opens at, in logical pixels, until one is recorded; clamped to the desktop. */
        public Window size(float width, float height) {
            this.width = width;
            this.height = height;
            return this;
        }

        /** The size it opens at as a fraction of the desktop, for a small tool; a pixel size wins over it. */
        public Window fraction(float fraction) {
            this.fraction = fraction;
            return this;
        }

        /** The smallest a user may resize it to. */
        public Window minSize(float width, float height) {
            this.minWidth = width;
            this.minHeight = height;
            return this;
        }

        /** Its X hides it rather than ending it. */
        public Window hideOnClose() {
            this.hideOnClose = true;
            return this;
        }

        /** Its caption shows no title text, for a product whose icon is its name; the taskbar still reads the title. */
        public Window untitled() {
            this.untitled = true;
            return this;
        }

        public boolean titleShown() {
            return !untitled;
        }

        /** 0 when it names none. */
        public float width() {
            return width;
        }

        /** 0 when it names none. */
        public float height() {
            return height;
        }

        /** 0 when it names none. */
        public float fraction() {
            return fraction;
        }

        public float minWidth() {
            return minWidth;
        }

        public float minHeight() {
            return minHeight;
        }

        public boolean hidesOnClose() {
            return hideOnClose;
        }
    }

    /** How a game screen treats an application. */
    public static final class Screen {
        private boolean pausesGame = true;
        private boolean destroyOnClose;
        private boolean neverTimesOut;
        private Background background = Background.DIM;
        private boolean fills;
        private int[] closeKeys = new int[0];

        /** What is drawn behind its content. */
        public enum Background {
            /** The game, as it is. */
            NONE,
            /** The game, darkened. */
            DIM,
            /** The game, blurred. */
            BLUR
        }

        Screen() {
        }

        /** What is drawn behind it; the game darkened by default. */
        public Screen background(Background background) {
            this.background = background;
            return this;
        }

        /** Its content fills the game window, where by default it is centred at its own size. */
        public Screen fills() {
            this.fills = true;
            return this;
        }

        /** Keys that close it while no text field has focus, beside Escape: {@code CgKeyCodes.KEY_E} for an inventory. */
        public Screen closedBy(int... keys) {
            this.closeKeys = keys.clone();
            return this;
        }

        public Background background() {
            return background;
        }

        public boolean filling() {
            return fills;
        }

        public boolean closesOn(int key) {
            for (int k : closeKeys) if (k == key) return true;
            return false;
        }

        /** Whether the game pauses under it in single player; it does by default. */
        public Screen pausesGame(boolean pauses) {
            this.pausesGame = pauses;
            return this;
        }

        /** Its close ends it rather than hiding it. */
        public Screen destroyOnClose() {
            this.destroyOnClose = true;
            return this;
        }

        /** Hidden, it is kept however long it stays hidden. */
        public Screen neverTimesOut() {
            this.neverTimesOut = true;
            return this;
        }

        public boolean pausesGame() {
            return pausesGame;
        }

        public boolean destroysOnClose() {
            return destroyOnClose;
        }

        public boolean neverTimesOutWhenHidden() {
            return neverTimesOut;
        }
    }

    /** How the HUD treats an application. */
    public static final class Hud {
        Hud() {
        }
    }

    /** A command a kind declares: run by id from a key, a menu or a button. */
    public record KindCommand(String id, String label, Consumer<AppContext> run, @Nullable String key) {
    }

    /** Where a kind's commands are declared. */
    public static final class KindCommands {
        private final List<KindCommand> into;

        KindCommands(List<KindCommand> into) {
            this.into = into;
        }

        /** A command, its label text or {@code "@key"}. */
        public Added add(String id, String label, Consumer<AppContext> run) {
            into.add(new KindCommand(id, label, run, null));
            return new Added(into, into.size() - 1);
        }

        /** A command just added, to bind a key to. */
        public static final class Added {
            private final List<KindCommand> into;
            private final int at;

            Added(List<KindCommand> into, int at) {
                this.into = into;
                this.at = at;
            }

            /** Its default key, as the keymap writes one ({@code "F5"}, {@code "ctrl+R"}). */
            public void key(String stroke) {
                KindCommand c = into.get(at);
                into.set(at, new KindCommand(c.id(), c.label(), c.run(), stroke));
            }
        }
    }

    /** The application a {@link Builder#content} kind runs: its one page, nothing else. */
    private static final class Shown implements Application {
        private final UIElement view;

        Shown(UIElement view) {
            this.view = view;
        }

        @Override
        public UIElement content() {
            return view;
        }
    }
}
