# Writing Workbench Extensions

**This is the guide for people extending a CrystalGUI workbench, not building one.** A workbench is the
shell — the editor, the dock, the activity bar, the status bar. An *extension* is how anything optional
gets into it: a panel, a file type, a command, a status readout.

Everything the engine itself offers beyond an editor and a dock — the project tree, Problems,
Notifications, the Inspector — arrives through exactly this door, so nothing you write is second-class.
If you want a UI that is *not* part of a workbench, that is [`CGUI_BUILDING_UIS.md`](CGUI_BUILDING_UIS.md).

---

## Contents

1. [The shape of an extension](#1-the-shape-of-an-extension)
2. [Getting it found, and getting it turned on](#2-getting-it-found-and-getting-it-turned-on)
3. [An activity-bar panel](#3-an-activity-bar-panel)
4. [A file type](#4-a-file-type)
5. [Commands, menus and shortcuts](#5-commands-menus-and-shortcuts)
6. [A status-bar entry](#6-a-status-bar-entry)
7. [Decorating files in the explorer](#7-decorating-files-in-the-explorer)
8. [Reporting problems](#8-reporting-problems)
9. [Remembering things between sessions](#9-remembering-things-between-sessions)
10. [Following what the user is doing](#10-following-what-the-user-is-doing)
11. [Settings and scratch files](#11-settings-and-scratch-files)
12. [A whole product](#12-a-whole-product)
13. [Cheat sheet](#13-cheat-sheet)

---

## 1. The shape of an extension

One interface, one moment, one handle back.

```java
public final class MyFeature implements WorkbenchExtension {

    public static final String ID = "mymod:myfeature";

    /** ServiceLoader's rule: public, no arguments. */

    @Override public String id() { return ID; }

    @Override
    public Disposable activate(WorkbenchContext workbench) {
        return workbench.registerToolWindow(
                ToolWindowKind.of("myfeature", "My Feature")
                        .icon("mymod:icons/feature")
                        .view(new MyPanel()));
    }
}
```

That is a complete extension. Three things are worth knowing before you write more:

**`activate` runs while the workbench is being built.** The tree exists; a window does not. Anything that
needs geometry, a document or a frame waits for one rather than asking here — see
[§10](#10-following-what-the-user-is-doing).

**The handle is the contract.** Whatever you hand back is what the engine disposes, so nothing has to
enumerate what any extension did. Anything registered *on the workbench* needs no handle — it goes when
the workbench does. What needs one is anything **process-wide**: a global command, a static registry
entry. That is exactly the class of thing that otherwise gets left behind.

**One class per feature.** Put `activate` on the thing itself, not on a `MyFeatureExtension` beside it.

Several registrations? Group them:

```java
@Override
public Disposable activate(WorkbenchContext workbench) {
    ConnectionGroup lifetime = new ConnectionGroup();
    Disposable panel = workbench.registerToolWindow(...);
    lifetime.add(workbench.onDidOpenDocument().connect(path -> refresh()));

    return () -> {
        lifetime.disconnectAll();
        panel.dispose();
    };
}
```

---

## 2. Getting it found, and getting it turned on

These are two different things.

**Found** — a line in your jar's plug-in, and nothing calls it:

```java
add.workbenchExtension(MyFeature::new);       // in your CrystalGuiPlugin's register
```

**Turned on** — an application's manifest names your id:

```java
WorkbenchApplication.of(context)
        .with(ProjectExtension.ID, ProblemsExtension.ID, MyFeature.ID)
        .start();
```

Shipping the jar makes your feature *available*; a manifest naming its id is what makes it *on*. An id
nothing ships is a **logged absence, not an error** — which is what lets one manifest name a feature that
is simply not present on some hosts. The language stack's scripting support is named that way and is
absent wherever there is no engine band.

> Your extension is written against `WorkbenchContext`, never against `Workbench`. That is what lets it
> live outside `core/` entirely — the Run panel does, and it cannot see the workbench module's classes.

---

## 3. An activity-bar panel

Describe the panel once; the engine derives the rail button, the dock entry, the toggle command with its
accelerator, whether it opens on a fresh workspace, and the badge.

```java
Disposable panel = workbench.registerToolWindow(
        ToolWindowKind.of("myfeature", "My Feature")
                .icon("mymod:icons/feature")
                .region(DockRegion.AUXILIARY)          // left rail is SIDEBAR, bottom is PANEL
                .side(RegionSide.PRIMARY)              // which half of that region
                .view(panelInstance)
                .toggle("mymod.showMyFeature", "Mod+Shift+M")
                .openByDefault());
```

| Builder | Means |
|---|---|
| `.icon(name)` | The rail button's glyph. An SVG under `assets/<ns>/ui/icons/`. |
| `.region(...)` / `.side(...)` | Where it opens **by default**. |
| `.anchor(DockDropZone.SPLIT_DOWN)` | The same statement in the dock's own words. |
| `.view(panel)` | The panel. A factory overload exists for building it lazily. |
| `.view(id, title, panel)` | Call it more than once for a panel with several tabs. |
| `.toggle(commandId[, accel])` | Registers a show/hide command and binds it. |
| `.badge(installer)` | A dot or a count on the rail button. |
| `.openByDefault()` | Open on a workspace with no session record yet. |
| `.persistent()` | Keep the panel's state while it is closed. |

A badge is an installer rather than a value, because it is a *subscription* — the engine hands you the
sink and keeps the handle, so a withdrawn extension stops writing to a button that is gone:

```java
.badge((ctx, set) -> {
    Connection watch = myModel.onDidChangeCount.connect(
            count -> set.accept(count > 0 ? String.valueOf(count) : null));
    return watch::disconnect;
})
```

> Where a panel opens is a **default, never a rule**. A placement restored from a session outranks all
> three of `region`, `side` and `anchor` — a panel the user dragged to the other rail stays there, which
> is the whole point of persisting one.

### Buttons on the title line

A panel puts IntelliJ's title actions — `+`, locate, expand, collapse — before the header's ⋮ and Hide by
implementing `TitleActionsContributor`. Each is an `ActionButton`: a command it runs, or a menu it drops down
(which wears the dropdown gutter by itself).

```java
public final class MyPanel extends UIElement implements TitleActionsContributor {

    private final List<ActionButton> actions = List.of(
            ActionButton.menu("New Thing…", MY_NEW_MENU)
                    .icon("crystalgui:actions/add").context(tree),
            ActionButton.command(TreeViewCommands.EXPAND_SELECTED)
                    .icon("crystalgui:actions/expand-all").context(tree)
                    .hint(TreeViewCommands.EXPAND_ALL, "Press {} to expand all nodes"),
            ActionButton.command(TreeViewCommands.COLLAPSE_ALL)
                    .icon("crystalgui:actions/collapse-all").context(tree));

    public List<ActionButton> titleActions() { return actions; }

    public MenuId optionsMenu() { return MY_OPTIONS; }   // optional: rows above View Mode in ⋮
}
```

| Rule | Why |
|---|---|
| Name each button's `context` — the element the action is about | The header is outside your view, and in a floating window it is in the caption; commands resolve outward from the context |
| A view whose content is replaced passes `context(() -> current)` | The buttons are asked for once, when the view is mounted |
| Hand back the same buttons every time | The container keeps what it was given |
| ⋮ is every tool window's: your `optionsMenu()`, then View Mode ▸ Dock Pinned / Float / Window | Nothing to write for the modes |
| Actions show on hover, like Hide, and a disabled one dims in place | A button that disappeared would move the next one under the pointer |
| Implement `FocusableView` and answer the element that should hold the keys — the tree | A press anywhere on the header, a title action included, activates the tool window and focuses it; without an answer the first focusable element gets it, which for a focusable panel is the panel, not its list |

Any tree already answers `TreeViewCommands` — Expand Selected (Mod+=), Expand All (Mod+Shift+=), Collapse All
(Mod+-) — on its own keymap. The Project and Hierarchy panels are the worked examples.

### A panel that works the second time

**Declare what you follow; the engine decides when.** The dock takes a panel out and puts it back (hiding
it, rebuilding a layout), so a subscription held by hand dies the first time.

```java
public MyPanel(WorkbenchContext workbench) {
    whileConnected(() -> workbench.editors().onDidChangeActive.connect(tab -> follow()));
    whileConnected(() -> model.onChanged.connect(this::refresh));
    onConnected(this::refresh);        // ...and catch up on what moved while it was out
}
```

`whileConnected` re-subscribes on every attach and drops on every detach. `onConnected` runs after
them, and is where anything the document owns goes — a per-frame hook, a data provider — since those
are dropped on detach too. Both are `UINode`'s, so every widget has them, and both work when called
after the node is already in a tree.

**Follow the active editor with a signal, not a poll.** `editors().onDidChangeActive` fires when a
different tab comes to the front, and null when the last one closes. Pair it with `onDidLoad` if you
need the document itself: a tab is announced before the read behind it lands, so the first answer has
an active tab whose `editor()` is still null.

**A panel that describes ONE kind of document follows `editors().follow` instead.** The active tab is the
one with focus, and in a split that is often a file your panel has nothing to say about — a CSS file beside
a canvas. `follow` hands you the most recently active editor of your class *on screen*, now and whenever that
changes, and null only when none is visible:

```java
whileConnected(() -> workbench.editors().follow(MyEditor.class, this::show));   // show(@Nullable MyEditor)
```

It covers activation, a group's front tab changing, a tab opening, loading and closing — one call where the
active-editor route needs two signals and still empties for the wrong reason.

**Hand `view(...)` the panel, not a factory.**

```java
.view(new MyPanel(workbench))       // an instance; the trap below cannot be expressed
```

The dock asks for a view once and keeps the answer, so a factory returning a placeholder until
something loads returns the placeholder for good. The factory overload is still there for a panel that
needs the context or is worth building lazily — return the same instance every time.

**Being docked sizes your panel.** The engine stamps the class `panel-content` on every registered view and
the sheet gives it the fill idiom. What goes *inside* is yours, and a list or tree in a column still
needs `width: 100%; flex-basis: 0; flex-grow: 1` or it lays out at zero height — the rows exist, the
panel is the right size, and it reads as "the panel is empty". Assert on the box, not the model: a test
counting `visibleRows()` reports green against a blank panel.

**A panel that can be vacant says so** rather than going blank or disappearing: declare its note with
`EmptyState.of(this, heading, lines...)` and call `setVacant`; the container swaps it in (`CGUI_WIDGETS.md` §6b).

`HierarchyToolWindow` + `HierarchyPanel` (`app/uibuilder/panel/`) is the worked example, and
`HierarchyPanelFollowsTheOpenDocumentTest` is how to test one: through a real `Workbench` over a transport. A
directly constructed panel passes while the running one is empty.

---

## 4. A file type

A `DocumentKind` is the whole of what a mod writes to own a file format.

```java
public final class NotesKind implements WorkbenchExtension {

    public static final String ID = "mymod:notes";

    /** Data, so a launcher and an "open with" lookup can read it without activating anything. */
    public static final DocumentKind KIND = DocumentKind.of(ID, "Notes")
            .files(DocumentKind.FilePatterns.extension("notes"))
            .icon("crystalgui:files/text")
            .model((resource, bytes) -> NotesModel.decode(bytes))
            .editor(NotesView::new);

    public NotesKind() { }

    @Override public String id() { return ID; }

    @Override
    public Disposable activate(WorkbenchContext workbench) {
        return workbench.kinds().contribute(workbench.owner(), KIND);
    }
}
```

From those declarations: `.notes` files open with this icon, edits are undoable, `Ctrl+S` encodes and
writes with the etag, a change on the server reloads a clean document and marks a dirty one, an unsaved
list survives a quit, and the tab says which file it is — **none of which you write**, because all of it
is the document layer's.

> `DocumentEditor.view()` is a **getter**, not a factory: build the element once, in the constructor, and return
> the same one every time.

Matching files:

```java
DocumentKind.FilePatterns.extension("notes")     // *.notes
DocumentKind.FilePatterns.name("build.gradle")   // that exact filename
DocumentKind.FilePatterns.glob("**/*.test.js")   // a glob
```

For a text format, `.text(Language)` supplies the model for you. The languages that ship are
`Language.PLAIN`, `JAVA`, `JAVASCRIPT` and `GLSL`; a jar adds its own through a `LanguageKinds`
service, the same way an extension is found:

```java
DocumentKind.of("mymod:recipe", "Recipe")
        .files(DocumentKind.FilePatterns.extension("recipe"))
        .text(Language.PLAIN)           // TextDocumentModel over the bytes, tokenizer bound
        .editor(TextEditorView::new);
```

Other builders worth knowing: `.fallback()` claims anything nothing else matched (at most one kind may),
and `.status(document -> ...)` adds a status-bar contribution while that document is in front.

---

### Making one from `New ▸`

A `DocumentKind` says how to **open** your format. A `NewDocumentKind` says how to **make** one, and
puts a row in the explorer's `New ▸` and in `File ▸ New`:

```java
@Override
public Disposable activate(WorkbenchContext workbench) {
    return Disposable.of(
            workbench.kinds().contribute(workbench.owner(), KIND),
            workbench.newDocuments().contribute(workbench.owner(), NewDocumentKind.of(ID, "Notes")
                    .icon("crystalgui:files/text")
                    .suffix(".notes")
                    // What a brand new one starts out as. Omit it and the file is empty.
                    .template(target -> "# " + target.typeName() + "\n")));
}
```

**Where it is offered** is yours to decide, and it is asked per click rather than once at
registration:

```java
.where(at -> at.sourceRootHolds("java"))     // only in the Java source tree
.where(NewDocumentContext::outsideSourceRoots) // only where sources are not
.where(at -> at.directory().name().equals("shaders"))
```

A kind that says nothing is offered everywhere. `NewDocumentContext` carries the destination directory and the
source root containing it, and nothing else.

**Asking a second question.** Declare variants and the engine gives you IntelliJ's name-and-kind
prompt — a name field, and a list to pick from — with no widget of your own:

```java
NewDocumentKind.of("mymod:entity", "Entity")
        .suffix(".entity")
        .variant("mob",   "Mob",   "mymod:nodes/mob",   target -> mobTemplate(target.typeName()))
        .variant("block", "Block", "mymod:nodes/block", target -> blockTemplate(target.typeName()));
```

The first variant is the one the prompt opens on. A kind with no variants gets the plain name prompt,
and one that makes a `directory()` takes a name and no template at all.

**What the template is handed** is a `NewDocumentKind.Target`: the directory, the file name, and the
package the file lands in — `typeName()` is the name without its extension, and `inDefaultPackage()`
is how a Java template knows to omit its `package` line rather than write an empty one.

> **Ordering.** Rows sort by group, then by order. Orders below `NewDocumentKind.RESERVED` are the engine's, and
> a contributor's default order is that value, so your rows land after the built-ins. Nothing enforces it.

## 5. Commands, menus and shortcuts

A command is one declaration that a keybinding, a menu row and the palette all point at.

```java
Commands commands = Commands.process();
Disposable handle = commands.register(Command.of("mymod.reload", "Reload Recipes")
        .binding("Mod+Alt+R")
        .menu(MenuId.MAIN_FILE, "5_tools", 10)          // menu, group, order within it
        .run(context -> reload())
        .enabledWhen(context -> workbench.activeFilePath() != null));
```

The registry is **process-wide**, so this is exactly the case that needs a handle — and registering
hands you one. Return it from `activate` and the command goes when your feature does:

```java
return () -> { handle.dispose(); panel.dispose(); };   // one handle, everything you registered
```

Disposing removes the command only if it is still yours, so withdrawing your feature cannot delete an
override somebody else registered over the top of it. `contributeMenu` answers a handle the same way;
a contributor is a lambda closing over your panel, and one that outlives the feature keeps that panel
alive and draws rows for something that is gone.

| Builder | Means |
|---|---|
| `.binding("Mod+S", "F5")` | One or more accelerators. `Mod` is Ctrl, or Cmd on macOS. |
| `.menu(id, group, order)` | Where the row appears. Groups are sorted by name; use `1_`, `2_` prefixes. |
| `.run(ctx -> …)` / `.run(Runnable)` | What it does. |
| `.enabledWhen(ctx -> …)` | Greyed rather than hidden when false. |
| `.toggledWhen(ctx -> …)` | Draws a check. |
| `.when("expression")` | The same as `enabledWhen`, written as a context expression. |

Menu ids you will want: `MenuId.MAIN_FILE`, `MAIN_EDIT`, `MAIN_VIEW`, `MAIN_WINDOW`, `MAIN_HELP`,
`EXPLORER_CONTEXT`, `EDITOR_CONTEXT`, `EDITOR_TAB_CONTEXT`, `PALETTE`.

> **Resolve your subject from the context, never from "whatever is active".** A menu bar resolves against what
> is focused, a context menu against what was clicked; the active thing is wrong for the second.

A panel's own show/hide command needs none of this — `ToolWindowKind.toggle(id)` writes it.

---

## 6. A status-bar entry

```java
StatusBarEntry entry = new StatusBarEntry(
        "Recipes",                       // name, for the settings list
        "42 recipes",                    // the text on screen
        "Recipes loaded from this pack", // tooltip, nullable
        "mymod.reload",                  // command id to run on click, nullable
        StatusBarEntry.Kind.STANDARD);   // STANDARD | WARNING | ERROR

StatusBarEntryAccessor slot = workbench.statusBar()
        .addEntry(entry, "mymod.recipes", StatusBarAlignment.LEFT, 200);
```

The accessor is the handle: `slot.update(entry.withText("43 recipes"))` to change it,
`slot.dispose()` to take it away. Higher priority sits further from the edge.

**Withdraw an entry with nothing to say** rather than showing a permanent zero, as the Problems count does.

---

## 7. Decorating files in the explorer

A colour, a one-letter badge and a tooltip, keyed on a path:

```java
FileDecorationProvider provider = new FileDecorationProvider() {
    @Override public FileDecoration decorationFor(CgPath path) {
        return isDirty(path)
                ? FileDecoration.of(10, "decoration-modified", "M", "Modified")
                : null;
    }
    /** What to bubble up onto folders. */
    @Override public Collection<CgPath> decorated() { return dirtyPaths; }
};

Disposable handle = workbench.decorations().addProvider(provider);
return () -> workbench.decorations().removeProvider(provider);
```

Call `workbench.decorations().invalidate()` when your answers change. The colour comes from the style
class, in the built-in `workbench/file-states.css` — a decoration names a class, never a colour, so a theme can restyle it.

A folder gets the **colour** and not the letter.

---

## 8. Reporting problems

Diagnostics are per-resource and per-owner, so several producers can mark one file without fighting.

```java
DiagnosticSet set = workbench.markers().forResource(resource);
set.changeOne("mymod:linter", List.of(
        Diagnostic.onRow(12, DiagnosticSeverity.WARNING, "Unknown ingredient"),
        Diagnostic.error(new TextPoint(20, 4), new TextPoint(20, 9), "Unknown ingredient")));
```

`onRow` marks a whole line; `error`/`warning` take a start and an end point. They reach the Problems
panel, the editor's squiggles and the error stripe with nothing further from you. Withdraw yours with
`set.remove("mymod:linter")` — which touches nobody else's, because the set is keyed by owner.

> A diagnostic is a row and column, and it only means anything against the text your analysis actually
> saw. If you analyse off the frame thread, stamp the version you read and drop a result whose document
> has moved on — see `Versioned`.

---

## 9. Remembering things between sessions

A `SessionSlice` is your corner of the workbench's arrangement record.

```java
public final class MyFeature implements WorkbenchExtension, SessionSlice {

    @Override public String id() { return ID; }        // the slice key IS the extension id

    @Override public void write(CgStateMap<JsonElement> into) {
        into.putString("filter", currentFilter);
    }

    @Override public void read(CgStateMap<JsonElement> from) {
        currentFilter = from.getString("filter", "");   // empty map = ordinary first run
    }

    @Override public Disposable activate(WorkbenchContext workbench) {
        return workbench.registerSessionSlice(this);
    }
}
```

The key is your extension id, so an application that stops enabling your feature leaves its corner untouched.

**What belongs here is arrangement, not content**: a filter, a sort order, the selected tab. The user's data is a
file, and a session is per client, so view state never goes in a shared file.

---

## 10. Following what the user is doing

`activate` runs before there is a window, so anything that needs one subscribes and waits.

```java
ConnectionGroup lifetime = new ConnectionGroup();

lifetime.add(workbench.dock().onDidChangeActivePanel.connect(ref -> refresh()));
lifetime.add(workbench.onDidOpenDocument().connect(path -> refresh()));
lifetime.add(workbench.documents().onDidOpen.connect(document -> index(document)));
lifetime.add(workbench.markers().onDidChange.connect(resource -> recount()));
```

| Signal | Fires when |
|---|---|
| `editors().onDidChangeActive` | **A different editor is in front**, and null when the last one closed. What you want for "follow the editor". Its `editor()` may still be null — activation and the content landing are different events. |
| `editors().onDidLoad` | That tab's content is in. Pair it with the one above when you need the document itself. |
| `editors().follow(kind, follower)` | **The panel that describes one kind of editor.** The most recently active visible editor of that class, now and on every change; null while none is on screen. |
| `editors().onDidChangeVisible` | Which tabs are on screen changed — a group's front tab, or a group itself. `editors().visible()` is the set. |
| `dock().onDidChangeActivePanel` | The active *panel* changed — a tool window taking focus counts, and it fires while a read behind a tab is still in flight. |
| `dock().onDidChangeShownPanels` | The front panel of any group changed. What `onDidChangeVisible` is built from. |
| `onDidOpenDocument()` | A file's *content* landed. Not a tab change — it says nothing when you click between two files that are already open. |
| `documents().onDidOpen` | A document was opened, for indexing. |
| `markers().onDidChange` | Diagnostics moved. |

Subscribe through `whileConnected` ([§3](#3-an-activity-bar-panel)) rather than holding the connections
yourself, and take `onDidChangeActive` with `onDidLoad` if you follow the active file: a tab is announced
as soon as the dock has built its tree, which can be before the document behind it exists, and a restored
tab's content arrives some frames later.

Reading what is in front:

```java
CgPath path = workbench.activeFilePath();        // null when what is in front is not a file
Resource resource = workbench.activeResource();
TextEditor editor = workbench.activeEditor();    // null when it is not a text editor
List<CgPath> open = workbench.openPaths();
```

Opening things:

```java
workbench.open(Resource.of(path));
workbench.open(resource, EditorOpenOptions.DEFAULT.then(() -> mark(line)));   // after the read lands
workbench.open(resource, EditorOpenOptions.DEFAULT.at(point).focusing());     // at a place
```

> **Never do slow work on the frame thread.** Opening an archive, compiling, indexing, probing a
> classpath — those are pure functions of a snapshot and belong on `JobScheduler`, whose `onDone` hands
> the answer back on the frame thread. The engine times every provider call and will name yours if it
> costs a frame.

---

## 11. Settings and scratch files

Settings resolve outward from wherever they are asked, so a value read where it is used cannot go stale:

```java
public static final Setting<Boolean> AUTO_RELOAD =
        Setting.bool("mymod.autoReload", "Reload recipes on save", true);

if (workbench.resolve(AUTO_RELOAD)) reload();
```

`Setting` has `bool`, `string`, `integer`, `number` and `select`. Resolve it at the point of use — never
push it onto the engine through a setter, which makes the engine hold a field for you and fires on every
settings change whether or not it concerns you.

For anything on disk that is yours:

```java
Path cache = workbench.cacheDirectory("mymod");   // per host, yours alone
```

That is `crystalgui/cache/apps/<application>/mymod/`, and **it can be deleted at any moment**: compiled output, an
index, a thumbnail, never what a user would miss. It is null on a host with nowhere to write (a test), and an
extension must still work.

Ask for it while your extension is being activated, not later: extensions activate while the workbench
is being built, and that is when the root is set.

For what a user makes with your extension and would miss — their groups, a remembered view — your
extension's own store, as a typed record:

```java
// from connected(), not from activate(): the stores are supplied after the extensions activate
ConfigRecord<Shelf> shelf = ConfigRecord.in(workbench.extensionStore(ID), "shelf.json", Shelf.CODEC, Shelf.EMPTY);
shelf.update(s -> s.withPinned(kind));
```

That is `workspace-config/extensions/<your id>/`, the same in every application and workspace, and null on a
host with nowhere private to keep one. The builder's Library keeps its user groups there. See *Extension
records* in `CGUI_WORKBENCH_SERVICES.md`.

A **widget kind** your mod adds needs nothing from here to reach the builder's Library: it is listed under
your namespace as registered. Filing it, its card and what placing it inserts are the widget's declaration —
see *Say where the builder's Library files it* in `CGUI_WIDGETS.md`.

---

## 12. A whole product

An extension adds to somebody's workbench. If you want your *own* application — its own taskbar entry,
its own window, its own set of extensions — declare an `ApplicationKind`.

```java
public static final ApplicationKind KIND = ApplicationKind.define("mymod:recipes")
        .title("Recipe Editor")                     // or "@mymod.recipes.title", in the player's language
        .icon("mymod:logo")
        .opens(DocumentKind.FilePatterns.extension("recipe"))
        .needs(WorkspaceClient.class)               // a workbench is over a server's workspace
        .window(w -> w.hideOnClose())
        .launch(context -> WorkbenchApplication.of(context)
                .with(ProjectExtension.ID, ProblemsExtension.ID, MyFeature.ID)
                .start())
        .build();
```

A tool with one page needs no `Application` at all:

```java
public static final ApplicationKind PICKER = ApplicationKind.define("mymod:picker")
        .title("Picker")
        .window(w -> w.size(820, 460))
        .content(app -> new PickerView(app.storage()))
        .build();
```

- Opening a kind again brings back its open instance; `multiInstance()` opens another.
- It needs no server unless it says `needs(WorkspaceClient.class)`.
- `settings(...)` lists its settings on a page of their own; their ids start with its id (`mymod.recipes.*`).

### Where it shows: a window, a screen or the HUD

The same application shows in any of three frames, and only the frame differs:

```java
public static final ApplicationKind TRADER = ApplicationKind.define("mymod:trader")
        .title("Trader")
        .presents(Presentation.SCREEN)                 // its default; the launcher still opens it in a window
        .screen(s -> s.background(ApplicationKind.Screen.Background.BLUR).closedBy(CgKeyCodes.KEY_E))
        .compactBelow(480)                             // .compact on its root below 480 px of client width
        .content(app -> new TraderView(app))
        .build();

TRADER.open().show();                                  // as it presents: from a key, a command, anywhere
TRADER.open().as(Presentation.WINDOW).show();          // on the desktop
```

- A running single-instance application opened somewhere else **moves** there: its view, tree and state are kept.
  The player does the same from a taskbar entry (*Show as screen*) or a screen's *Show in a window*.
- One sheet lays it out for every frame: its root carries `.in-window`, `.in-screen` or `.in-hud`, and `.compact`.
- `app.close()` ends it as its frame's own close does: a window's X, a screen's Escape.
- `WindowChrome` on its content is honoured everywhere: in a window's caption, at a screen's top edge.
- A launch that throws is said where it was asked for: a screen shows *couldn't start* in a screen.

### Pages and navigation

An application with more than one page declares them as routes; its view is then a navigator that moves through
them as a browser's history does:

```java
record Offer(int index) { }

public static final ApplicationKind TRADER = ApplicationKind.define("mymod:trader")
        .title("Trader")
        .routes(r -> r
                .page("offers", app -> new OffersView(app))
                .page(Offer.class, (app, offer) -> new OfferView(app, offer.index()))
                .page(Receipt.class, (app, receipt) -> new ReceiptView(receipt)).once())
        .start(Route.named("offers"))
        .commands(c -> c.add("mymod.trader.refresh", "Refresh", app -> refresh(app)).key("F5")
                .enabledWhen(app -> connected(app)))
        .build();

// in a page:
app.nav().push(new Offer(3));
app.nav().dialog(new Confirm("@sell.all")).then(yes -> { if (Boolean.TRUE.equals(yes)) sell(); });
ActionButton.command("mymod.trader.refresh");          // greys while the command cannot run

// from outside: open it on a page, and reach in on its own thread
TRADER.open().at(new Offer(3)).show().then(view -> view.execute(() -> view.nav().page()));
```

- Back is Escape, Alt+Left and mouse 4; Forward is Alt+Right and mouse 5. They are the commands `nav.back` and
  `nav.forward`, so a keymap rebinds them. At the root with no dialog open, Escape falls through: a screen closes.
- A push discards what is ahead; `replace` leaves no entry; a dialog is never an entry, and Back closes it first.
- A page Back left is kept, out of the tree, so Forward returns to its scroll and its typed text and focus to where it
  was; a hidden page lays nothing out and runs no frame hook. A page implementing `Page` hears `shown()` and `hidden()`.
- `.once()` marks a page that is the result of an action: left, it leaves the history.
- `AppContext.of(element)` finds the application from any element in it, so a component in any page needs nothing
  passed to it. `Navigator.of(element)` finds the innermost navigator; `nested(name, start)` is a tab's own stack.

### Its life: shown, hidden, destroyed

An instance is shown, hidden or destroyed, the same in every host, and hears `shown()` and `hidden()` on each change:

| | hides it | destroys it |
|---|---|---|
| a window | minimise; its X under `window(w -> w.hideOnClose())` | its X (the default) |
| a screen | the player's close | its close under `screen(s -> s.destroyOnClose())` |
| the HUD | toggled off | removed |

- Hidden, it runs no frame and lays nothing out; work of its own outside its document (a world tick) follows
  `hidden()` and `shown()`, and a clock it keeps is never handed the hidden time.
- A screen hidden longer than the player's idle time (15 minutes, `UserSettings.IDLE_RESET`) opens at its start again,
  unless `screen(s -> s.neverTimesOut())`; nothing else resets it, not a change of world, server or dimension.
  `app.reset()` is the author's own, and `Application.reset()` is told either way.
- Hidden instances share the desktop's one cap (8): past it, the least recently used is evicted and rebuilt from its
  snapshot when opened again. The same snapshot brings an application back after a restart:

```java
// its navigator's stack, each page's widgets with an id (text, a selected tab, a scroll), kept by themselves
.routes(r -> r.page("offers", OffersView::new)
        .page(Offer.class, (app, offer) -> new OfferView(app, offer)).codec(o -> "" + o.index(), s -> new Offer(Integer.parseInt(s))))

// what else it needs back
@Override public void save(CgStateMap<?> out) { out.putString("filter", filter.getText()); }
@Override public void restore(CgStateMap<?> in) { filter.setText(in.getString("filter", "")); }
```

- A route an enum or a name is kept by itself; any other needs `.codec(...)`, or it is left out of the snapshot.
- A page's own state beyond its widgets goes in `Page.save` and `Page.restore`; a widget keeping how it is looked at
  implements `ViewState`.

Offer it to every desktop by listing it in your jar's plug-in:

```java
public final class MyModUi implements CrystalGuiPlugin {
    @Override public void register(Registrar add) {
        add.application(KIND);
    }
}
```
```
src/main/resources/META-INF/services/com.crystalgui.CrystalGuiPlugin   ->   mymod.MyModUi
```

`add.primaryApplication(KIND)` also makes it what the desktop's "open the application" key launches. CrystalGUI
claims that for Crystal Editor; the first claim wins and a second is logged.

The manifest is **data**: "open with" and a launcher read `opens` without launching anything.

### The loading view

Every application opened from the desktop answers the click at once. Its window opens on that frame, where the
application last had it and at its last size, showing the loading view, while the application builds on its own thread.
Once the application has drawn, the view fades off it, after a second at least, so that its icon is seen.
**It says more the longer it takes**:

| After | It shows |
|---|---|
| nothing | how the application looked when its window last closed, too small a picture to read; the theme's surface the first time |
| 0.1 s (0.3 s over a page that waits for its state) | its icon, with a light running round it |
| 2 s | what it is doing |
| 10 s | *This is taking longer than usual*, and **Cancel** |

The picture is kept in memory and never written anywhere, so each start of the game begins without one.

**Say what yours is doing**, from any thread. With a number, the light round the icon fills as it goes:

```java
Album(AppContext app) {
    app.loading("Finding your music");
    List<Path> files = find();
    for (int i = 0; i < files.size(); i++) {
        app.loading("Reading " + files.size() + " albums", i / (float) files.size());
        read(files.get(i));
    }
}
```

**A launch that throws** says why in that same window, with **Try again**, **Details** and **Close**. The message is your
exception's, so write it for the player: `throw new IllegalStateException("The music folder is missing")`.

The same view covers an application whose state has not arrived (`.state(KEY)`, read as `app.state(KEY)`), in a
window and on a screen. A HUD shows none. A kind may show its own in place of the icon and the words:

```java
public static final ApplicationKind KIND = ApplicationKind.define("mymod:shop")
        .title("Shop")
        .state(ShopApp.STOCK)
        .loadingView(() -> new UIText("Reaching the shop..."))
        .content(app -> new ShopView(app.state(ShopApp.STOCK)))
        .build();
```

- **Minimised meanwhile**, it builds and waits minimised; restoring it shows it ready.
- **Closed meanwhile**, the launch is cancelled and the application, if it built, quits unseen.
- **The desktop closed meanwhile**, it builds once the desktop is back.

---

## 13. Cheat sheet

```java
// The extension itself
public final class MyFeature implements WorkbenchExtension {
    public static final String ID = "mymod:myfeature";
    public MyFeature() { }
    @Override public String id() { return ID; }
    @Override public Disposable activate(WorkbenchContext w) { ... }
}
// your CrystalGuiPlugin:  add.workbenchExtension(MyFeature::new)
// ...then an ApplicationKind names MyFeature.ID in .with(...)
```

| I want to add… | Call | Handle |
|---|---|---|
| An activity-bar panel | `workbench.registerToolWindow(ToolWindowKind.of(...))` | returned |
| A file type | `workbench.kinds().contribute(workbench.owner(), kind)` | returned; goes with the workbench |
| …plus its extensions | `workbench.contribute(kind, "recipe", "rcp")` | with the workbench |
| A command | `Commands.process().register(Command.of(...))` | returned |
| A menu's computed rows | `Commands.process().contributeMenu(menuId, contributor)` | returned |
| A status entry | `workbench.statusBar().addEntry(entry, id, alignment, priority)` | `accessor.dispose()` |
| An explorer decoration | `workbench.decorations().addProvider(p)` | returned |
| Diagnostics | `workbench.markers().forResource(r).changeOne(owner, list)` | `remove(owner)` |
| Session state | `workbench.registerSessionSlice(slice)` | returned |
| A whole application | `ApplicationKind.define(...)…build()`, listed by your `CrystalGuiPlugin` | — |

**Six things that are silent when you get them wrong**

1. A process-wide registration with no handle — it outlives the workbench and the next one inherits it.
2. Following `onDidOpenDocument` alone — it is not a tab change. Use `editors().onDidChangeActive`.
3. `activate` asking for a window, a document or geometry — none exists yet.
4. An extension id in a manifest that nothing ships — a log line, not an error. Check the log if your
   feature simply is not there.
5. A subscription made in a constructor and held by hand — use `whileConnected`, or it is gone the first
   time the node leaves the tree. [§3](#3-an-activity-bar-panel)
6. A list or tree inside a panel with no fill idiom — it lays out at zero height and reads as "the panel
   is empty". Assert on the box, not the model. [§3](#3-an-activity-bar-panel)

---

## Where to read next

| For | Read |
|---|---|
| Making a UI that is not part of a workbench | [`CGUI_BUILDING_UIS.md`](CGUI_BUILDING_UIS.md) |
| What the services under a workbench offer | [`CGUI_WORKBENCH_SERVICES.md`](CGUI_WORKBENCH_SERVICES.md) |
| Styling anything you build | [`CGUI_STYLE_RENDER_PIPELINE.md`](CGUI_STYLE_RENDER_PIPELINE.md), [`CGUI_THEMING.md`](CGUI_THEMING.md) |
| The widgets you can put in a panel | [`CGUI_WIDGETS.md`](CGUI_WIDGETS.md) |

Worked examples in this repository, in increasing size: `NotesKind` (a file type, one class),
`InspectorExtension` (a panel that follows focus), `UiBuilderContribution` (a file type and a panel that
follows the active editor — the reference for everything in §3's *A panel that works the second time*),
`ProblemsExtension` (a panel, a status entry and an index), `ScriptWorkbench` (an extension living outside
`core/` entirely).
