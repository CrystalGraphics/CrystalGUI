# Building UIs with CrystalGUI

**The guide for using CrystalGUI**: a UI that lives on the client, and a UI a server owns and a client shows, and
how to choose. Nothing here assumes you have read the rest of `docs/`.

## Contents

0. [Setting up your build](#0-setting-up-your-build)
1. [Which kind of UI do I want?](#1-which-kind-of-ui-do-i-want)
2. [A client-only UI](#2-a-client-only-ui)
3. [Styling](#3-styling)
4. [An application](#4-an-application): its state, pages, asking the server, settings, slots, sizes, closing, testing
4b. [A UI the client has no code for](#4b-a-ui-the-client-has-no-code-for)
4c. [Reading and changing the game](#4c-reading-and-changing-the-game)
5. [Remembering things](#5-remembering-things)
6. [Owning a file type](#6-owning-a-file-type)
7. [Writing your own widget](#7-writing-your-own-widget)
7b. [Drawing under or over the UI](#7b-drawing-under-or-over-the-ui)
8. [Cheat sheet](#8-cheat-sheet)

## 0. Setting up your build

[`CGUI_SETUP.md`](CGUI_SETUP.md): the `com.crystalgui` plugin for one Minecraft version, singlejar-logic's
`targets {}` for one jar across many, and building against a CrystalGUI checkout.

## 1. Which kind of UI do I want?

| You want… | Use | Runs on |
|---|---|---|
| A settings screen, a HUD, a tool panel: nothing another player needs to see | **client-only** | the client |
| A machine, a shop, a shared control panel: a server owns the truth | **an application over server state** | the server owns it, the client shows it: [§4](#4-an-application) |
| The client has the data, but a button must reach the server | **client-only, plus a request** | the client: [§4.4](#44-asking-the-server) |
| A server-side mod's screen, for players who never install it | **pages from documents** | the client, from the server's files: [§4b](#4b-a-ui-the-client-has-no-code-for) |
| A file format of your own, opening in the editor | **a document kind** | the client, over the workspace: [§6](#6-owning-a-file-type) |

**Does the client already have the data?** A chest pauses before it opens, because the server must say what is
inside; your inventory opens at once. If a server owns the data, build an application over its state and let the
server send it; if the client has it, build a client-only one.

**Who owns the effect?** Your inventory opens locally and every click still goes to the server: the client shows, the
server does. That is the third row. Over server state, the server checks every edit against its field's rules for you;
in a client-only one **you validate by hand** against your model, so choose it when an action is easy to check alone
(a coordinate, an id, one of a fixed set).

The kinds mix freely: one application can show server state on one page and nothing but the client's on another.

## 2. A client-only UI

A UI is a tree of `UINode`s under a `UIDocument`, shown by a `CgUiViewport`.

```java
UIDocument document = new UIDocument();
document.styles().addStylesheet(StyleSheet.DEFAULT);          // the widgets' own geometry: not applied for you

UINode root = new UINode();
root.layout(l -> l.paddingAll(16).gapAll(8));

UIText title = new UIText("Furnace");
Button light = new Button("Light it");
Checkbox keepLit = new Checkbox("Keep lit");
root.append(title, light, keepLit);
document.append(root);

light.attachListener(() -> System.out.println("lit!"));
keepLit.attachListener(on -> System.out.println("keep lit: " + on));

CgUiViewport viewport = CgUiViewport.open(document, CgUiViewport.Threading.INLINE, "mymod:furnace");
CgUiViewport.Content content = CgUiViewport.Content.whole(document);
```

Each GUI stage frame, and for each input event:

```java
viewport.frame(stage, content);               // at CgRenderStage.SCREEN
viewport.consumeMouseEvent(event);            // from CgInputStage.SCREEN
viewport.consumeKeyboardEvent(event);
viewport.close();                             // when the screen goes
```

**A `UIDocument` is not a Minecraft screen**, so you own the host: an engine screen (CrystalGraphics' `CgScreens`)
takes the cursor and keys. The desktop's `screen.CgUiScreen` is a working example. `SEQUENCED` threading records on
a sequence of its own while the render thread presents; `INLINE` runs on the host's thread.

### Widgets you have

`Button` `Checkbox` `Switch` `Slider` `TextField` `SearchField` `Dropdown` `ColorSelector` `ProgressBar` `UIText`
`Tooltip` `Dialog` `Menu` `MenuItem` `Popover` `Tab` `TabView` `SplitView` `ScrollerView` `ListView` `TableView`
`TreeView`, plus the workbench's own (`CGUI_WIDGETS.md`). Each reports through a signal:

```java
button.attachListener(() -> …);              // pressed
checkbox.attachListener(checked -> …);       // Boolean
slider.attachListener(value -> …);           // Float
field.attachListener(text -> …);             // String, when they've finished: Enter, or a press elsewhere
field.onTextChanged.connect(text -> …);      // String, per keystroke
field.onSubmit.connect(text -> …);           // String, on Enter or blur
dropdown.onSelectionChanged.connect(i -> …); // Integer
picker.onColorChanged.connect(argb -> …);    // Integer
```

### Layout

Flexbox, through `layout(…)`:

```java
row.layout(l -> l
        .flexDirection(FlexDirection.ROW)
        .gapAll(8)
        .alignItems(AlignItems.CENTER)
        .paddingAll(6));
```

**The idiom for "why is my panel zero-high"**:

```java
content.layout(l -> l.widthPercent(100f).height(0).flexGrow(1f));   // fill the parent
```

`flex-shrink` defaults to `0` here, so a growing child needs a zero basis or it keeps its content size and
overflows. Do not set `flexShrink(1)`: it squashes content below its own size. In a subtree on the web's starting
values (`Attribute.CSS_DEFAULTS`), it defaults to `1`, and the idiom is `flex: 1; min-height: 0`.

## 3. Styling

Structure goes in Java; sizes, colours and timings go in CSS.

```java
button.addClass("danger");
```

```css
button.danger {
    background-color: #AA3333FF;
    padding: 8px;
    transition: background-color 150ms;
}
button.danger:hover { background-color: #CC4444FF; }
```

```java
document.styles().addStylesheet(StyleSheet.parse(CSS));                 // inline text
document.styles().addStylesheet(StyleSheetRegistry.of("mymod:panel"));  // assets/mymod/ui/styles/panel.css
document.styles().addStylesheet(StyleSheet.DEFAULT);                    // the built-in widget geometry
```

- `StyleSheet.DEFAULT` is **not** applied for you; without it widgets have no default geometry.
- 8-digit hex is `#RRGGBBAA`, alpha last.
- Selectors: `tag`, `.class`, `#id`, every state in `dev-docs/CGUI_WIDGETS.md`'s table (`:hover`, `:checked`, `:read-only`,
  `:popover-open` and the rest), `:empty`, positions such as `:first-child` and `:nth-child(odd)`, `:is()` `:where()`
  `:not()` `:has()` `:state()`, `::part()`, `:host`, `::slotted()`, attributes such as `[hidden]`, and all four combinators.
- At-rules: `@media`, `@container`, `@import`, `@layer`, `@scope`, `@supports`, `@keyframes`, `@font-face` and the rest in
  `docs/css/reference/at-rules/`.
- **Sizes belong in CSS**: a pixel value typed into a widget wants to be a rule, which is what makes theming
  possible.

### Scale: a `px` is a pixel at 100 %

`font-size: 20px` is twenty real pixels on a display at 100 %. A document draws at three numbers multiplied, owned by
`UiScale`:

| Part | Set by | Stored as |
|---|---|---|
| The screen | the operating system's display scaling, per monitor (`CgDisplayScale`) | nothing: read each frame |
| The desktop | Settings › Appearance › Scale | `appearance.scale`, e.g. `"125%"` |
| The application | Ctrl + / Ctrl − / Ctrl 0 inside it, in browser steps | `appearance.zoom.<app id>` |

```java
Connection follow = UiScale.bind(document, "mymod:inventory");   // follows all three
float now = UiScale.of("mymod:inventory");
```

- Minecraft's GUI scale does not apply; only the HUD canvas keeps it.
- A zoom never makes the desktop smaller than 1024 × 640 logical pixels.
- `boxes().setUiScale` by hand stops a document following; a fixed-scale screen does that on purpose.
- Files written before this (`.cgui` format 1, graphs `v` 1, desktop sessions 2, workbench sessions 6) are read at twice
  their lengths once, then saved in the new form.

## 4. An application

Anything a player opens is an **application**: a window on the desktop, a screen in the game, a panel on the HUD,
the same code in each. When a server owns what it shows, the server holds an object, each player who opens the
application sees it through a **replica** on their client, and the engine keeps it current. You write the object, the
pages that show it, and what a player may ask; nothing is sent by hand.

This chapter builds one, a furnace, from `com.crystalgui.example.furnace`. Every block below is that package's code,
and `FurnaceExampleTest` runs it on a server and a client in one test.

### 4.1 Its state: a class and its codec

```java

/** A viewer may switch it, so its client edits it. */
public boolean lit;
/** 0 to 1, the server's alone. */
public float burn;
public int smelted;
public String label = "Furnace";

public static final CgObjectCodec<Furnace> CODEC = CgCodecs.fieldsOf(Furnace.class)
        .readOnly("burn").readOnly("smelted").readOnly("label").range("burn", 0, 1).build();
```

Each field is a **key**. A key a viewer may change is edited from the client, under its `range`; a `readOnly` key is
the server's alone, and a `serverOnly` one never leaves it. A `keyedListOf` list sends the element that changed, not
the list (§4.8).

### 4.2 What crosses, and the kind

```java
/** A command: the server acts, and answers nothing. */
public static final CgNetCommand<Void> PURGE = CgNetCommand.of("purge");
/** A call: the server answers once, or refuses with a reason. What must not run twice is a call. */
public static final CgNetCall<String, String> RENAME = CgNetCall.of("rename", CgCodecs.STRING, CgCodecs.STRING);

public static final CgNetType<Furnace> TYPE = CgNetType.define("cguiexample:furnace", Furnace.CODEC)
        .commands(PURGE).calls(RENAME).comparesOnTouch().build();
public static final StateKey<Furnace> STATE = StateKey.of(TYPE);

public static final ApplicationKind KIND = ApplicationKind.define("cguiexample:furnace").title("Furnace")
        .state(STATE)
        .settings(HINTS)
        .routes(r -> r.page("main", FurnacePage::new).page("stats", StatsPage::new)).start("main")
        // a client command: a key, a menu or a palette runs it, here
        .commands(c -> c.add("cguiexample.furnace.purge", "Purge the furnace", app -> app.state(STATE).send(PURGE, null)))
        .server(FurnaceApp::serve)                                  // its server half, below
        .build();
```

A mod lists the kind in its `CrystalGuiPlugin`, as it lists any application, and that is all the wiring there is: its
server half (`.server(...)`, §4.4) runs once at common init, on a dedicated server and on a client for its
integrated server.

```java
public final class FurnacePlugin implements CrystalGuiPlugin {
    @Override
    public void register(Registrar add) {
        add.application(FurnaceApp.KIND).application(FurnaceSlots.KIND);
    }
}
// META-INF/services/com.crystalgui.CrystalGuiPlugin  ->  com.crystalgui.example.furnace.FurnacePlugin
```

- **`comparesOnTouch()`**: the server compares the object only when told, `TYPE.touch(furnace)` after a change, and a
  client's edit touches it for you. Without it the server encodes the object every tick to find what changed:
  correct, and the cost of a quiet tick.
- **Pages are routes**: a page is a function of the application's context, `app.nav()` keeps the stack, and moving
  between pages is the client's alone, so it sends nothing. The server may open at one (`.at("stats")`).
- **Its look** is the kind's too: `.sheet("mymod:panel")` styles its routes' pages, and takes several sheets, the
  last winning a tie: `.sheet("mymod:shared", "mymod:panel")`. `.icon("mymod:logo")` is an SVG
  (`assets/mymod/ui/icons/logo.svg`), and `.icon(CgItemStack.of("minecraft:gold_block", 1))` an item as Minecraft draws
  it. A page that fills its window may have glass of its own, `backdrop-filter: blur(16px) saturate(1.25)` under a
  translucent `background`, which then replaces the window's. Any other element's filter changes what the page has
  drawn behind it, and never the game.
  `.window(w -> w.glass())` is the window's own frosted glass behind the page instead, for a tint alone.

### 4.3 A page: read, edit, ask

```java
FurnacePage(AppContext app) {
    addClass("furnace");
    Replica<Furnace> furnace = app.state(FurnaceApp.STATE);

    lit.bindBidirectional(Switch.CHECKED, furnace.edited(f -> f.lit, (f, on) -> f.lit = on));   // edited: the server checks it
    burn.bind(ProgressBar.FRACTION, furnace.value(f -> f.burn));                                 // read
    summary.bind(UIText.TEXT, furnace.value(f -> f.label + ": " + f.smelted + " smelted"));

    purge.onPressed.connect(() -> furnace.send(FurnaceApp.PURGE, null));                        // a command
    rename.onPressed.connect(() -> {
        var call = furnace.call(FurnaceApp.RENAME, name.getText());                             // a call
        rename.setEnabled(false);                                                               // never twice at once
        call.pending().changed.connect((was, now) -> rename.setEnabled(!now));
        call.reply().then(now -> status.setText("Renamed " + now))
                .onError(e -> status.setText("Refused: " + e.code()));
    });
    stats.onPressed.connect(() -> app.nav().push("stats"));                                     // a page

    append(summary, lit, burn, name, rename, purge, stats, status, hint);
    // a preference is read where the page is, walking out to whoever holds it
    whileConnected(() -> {
        hint.setDisplayed(resolve(FurnaceApp.HINTS));
        return () -> { };
    });
}
```

- **`value`** reads a key and **`edited`** reads and changes one: shown at once, sent, and checked on the server; a
  refusal marks the control `:invalid`. **`list`** is an `ObservableList` a list widget takes. **`present()`** is false
  until the state has arrived, and the host shows its loading view meanwhile.
- **`send`** is a command: the server acts and answers nothing. **`call`** answers once, or refuses with a reason, the
  error's **code**. `pending()` is true until then.

### 4.4 Asking the server

**"Command" means two things here.** A *networked command* (`CgNetCommand`) is a player asking the server to act on
an object: `send`. An *application command* (`.commands(c -> c.add(...))`) is something a key, a menu or the palette
runs on the client, by id; it may well send a networked command, as the furnace's purge does. A server's own command,
listed in every client's palette and refused without its permission, is the second kind declared with
`c.server(id, label).permission(P)` and answered by `KIND.onServerCommand(id, ...)`.

**An action that must not run twice is a call.** A command can be sent again before the first has landed; a call's
`pending()` disables its button until the server has answered, and the answer says what happened.

| You want | Use |
|---|---|
| the server to act, nothing back | a command: `CgNetCommand`, `replica.send`, `TYPE.onCommand` |
| an answer, or a refusal with its reason | a call: `CgNetCall`, `replica.call`, `TYPE.onCall` |
| the server telling every viewer something | an event: `CgNetEvent`, the server's `obj.emit`, the client's `replica.on` |
| a message with no type of its own | by name: `app.call(name, payload)`, `app.notify(name, payload)`; the kind's `onCall(name, ...)`, `onNotify(name, ...)` |
| a client-only UI asking once | a `CgRequest`: `REQUEST.ask(value)`, `REQUEST.onServer(...)` |

The server's half, the kind's `.server(FurnaceApp::serve)`: handed the built kind, run once a process for every kind
a plug-in lists, so it registers handlers and nothing else.

```java
/** The server's half: what a command and a call do, and what answers a client that asks to open it. */
private static void serve(ApplicationKind kind) {
    TYPE.onCommand(PURGE, (furnace, player, none) -> {
        furnace.lit = false;
        furnace.burn = 0f;
        TYPE.touch(furnace);                                    // compared on touch: say it changed
    });
    TYPE.onCall(RENAME, (furnace, player, name, reply) -> {
        if (name == null || name.isBlank()) {
            reply.fail("cguiexample.furnace.blank");            // the client's onError gets this as its code
            return;
        }
        furnace.label = name.strip();
        TYPE.touch(furnace);
        MEMORY.of(player.id()).set(LAST_LABEL, furnace.label);
        reply.ok(furnace.label);
    });
    // a client asked (its launcher, a key): open it on the furnace that player is at, or refuse
    kind.onAsk(ask -> {
        Furnace furnace = furnaceOf(ask.player().id());
        ask.open().on(STATE, furnace).stillValid(() -> FURNACES.get(ask.player().id()) == furnace).show();
    });
}

/** Opens it for {@code player} on {@code furnace}: what a right click on the block does. Server. */
public static AppSession open(UUID player, Furnace furnace) {
    AppSession session = KIND.open(player).on(STATE, furnace).stillValid(() -> FURNACES.get(player) == furnace).show();
    session.onClosed(reason -> {
        if (reason == CloseReason.NOT_VALID) FURNACES.remove(player, furnace);
    });
    return session;
}
```

**The server does not take a client's word for it.** The sender is always the connection's, never a field. An edit
outside a key's rules, a command from a player not watching the object and a call the handler refuses are each
refused and counted; a client that skips its own grey-out reaches the same refusal.

### 4.5 What the player chose, and what the server remembers

```java
/** A preference: this client's, kept with its desktop, listed under the application in Settings. */
public static final Setting<Boolean> HINTS = Setting.bool("cguiexample.furnace.hints", "Show hints", true);

/** The server's memory of a player: their last name for a furnace, saved with the world, theirs on every server. */
public static final CgNetField<String> LAST_LABEL = CgNetField.of("last_label", CgCodecs.STRING).serverOnly();
public static final CgNetType<CgNetObject> MEMORY = CgNetType.define("cguiexample:furnace_memory")
        .fields(LAST_LABEL).perHolder().persisted().build();
```

- **A player's preference is a setting**: declared on the kind (`.settings(HINTS)`), listed under the application in
  Settings, kept with that client's desktop. A page reads it where it is, `resolve(HINTS)`, walking out to whoever
  holds it.
- **What the server remembers of a player is a `perHolder()`, `persisted()` object**: one per player, made on first
  `MEMORY.of(player)`, saved with the world and theirs on every client they join from. Neither is the application's
  state, which lives as long as the object it shows.
- A client-only widget's own state survives a restart with an id and `setSessionPersistent(true)` (§5).

### 4.6 Its slots

Item slots are the game's menu, the one thing that is not a key: recipe viewers and sorting mods look there. A menu
type must exist before the game's registries close, and it does: the plug-in's listing loads the class at start.

```java
public static final ContainerType TYPE = ContainerType.define("cguiexample:furnace")
        .group("fuel", 1).group("input", 1)
        .group("output", 1).accepts(ContainerType.NOTHING)            // the furnace fills it; a player only takes
        .playerInventory()
        .build();
public static final ApplicationKind KIND = ApplicationKind.define("cguiexample:furnace_slots").title("Furnace")
        .state(FurnaceApp.STATE).container(TYPE).content(FurnaceSlots::page).build();

private static UIElement page(AppContext app) {
    UIElement page = new UIElement();
    page.append(new ItemSlot().bind("fuel:0"), new ItemSlot().bind("input:0"), new ItemSlot().bind("output:0"));
    return page;
}

/** Server: the menu opens with the application, over the furnace's own storages. */
public static AppSession open(UUID player, Furnace furnace, CgItemStorage fuel, CgItemStorage input, CgItemStorage output) {
    return KIND.open(player).on(FurnaceApp.STATE, furnace)
            .container(c -> c.storage("fuel", fuel).storage("input", input).storage("output", output)).show();
}
```

- A slot binds when it joins the tree, on any page or dialog; one naming a group its container lacks is reported once.
- **In a window, the slots are the host's**: while the application shows, the host's own container screen is the
  screen under the desktop, its panel the window's client box, so recipe viewers and sorting mods see the slots as
  they would in a game screen. Hidden, the menu closes; shown again, it reopens. One menu a player is the game's rule:
  a second container application's menu ends the first's, whose slots then read empty.
- Forge 1.7.10 and Forge 1.8–1.12 have no menu types to register; a container application there answers its absent
  value.

### 4.7 Where it shows, and one sheet for every size

The same application shows in a desktop window, as a game screen or on the HUD (`.presents(...)`, or the player's
choice). Its root carries the host's size class, so **one sheet serves every host**:

```css
.furnace.in-window { padding: 8px; }
.furnace.in-screen { padding: 16px; }
.furnace.compact   { flex-direction: column; }   /* a narrow window, or a small game window */
```

`.in-window`, `.in-screen`, `.in-hud`, and `.compact` while the client box is narrower than the kind's
`.compactBelow(width)`. A `px` is a pixel at 100 % (§3), so the sheet does not change with the player's scale.

### 4.8 Long lists

- **A screen or two of rows**: a keyed list in the model (`CgCodecs.keyedListOf`), read with `replica.list(...)`.
- **Thousands**: a `RowWindow`. Each viewer's window is a per-player object whose bounds the client sets as it scrolls;
  the server fills it from a `RowSource`, and only those rows cross. `com.crystalgui.app.machine` uses one for its log.

```java
public static final RowWindow<Line> LOG = RowWindow.of("mymod:machine/log", Line.CODEC, l -> l.index);
KIND = ApplicationKind.define("mymod:machine").perPlayer(LOG.type())...build();
KIND.onOpen(session -> LOG.serve(session, machine.logSource()));         // server

RowWindow.Rows<Line> rows = LOG.rows(app);                               // client
rows.follow(new ListView<>(rows.model()));
```

### 4.9 Opening, closing and coming back

**Opening is the server's decision**, as Minecraft opens containers: `KIND.open(player)...show()` (a block's right
click), or the kind's `onAsk` answering a client that asked from its launcher or a key (§4.4).

**Closing** comes from either end, with one reason both sides see (`CloseReason`: `SERVER`, `CLIENT`, `NOT_VALID`,
`CONNECTION_LOST`, `UNSUPPORTED`, `REFUSED`, `NOT_ARRIVED`, `RETENTION`). `stillValid` is asked each tick; false ends it
as `NOT_VALID`, as a broken block ends a container. `session.close(reason)` ends it from the server and
`session.onClosed(...)` hears either end.

**Minimised or hidden**, an application keeps its session and stops being sent its state; shown again, it shows what
it held at once and is current a round trip later.

### 4.10 Testing it, with no game

`AppTestRig` is a server and clients in one JVM, with real frames and pages, on a dedicated server's classpath:

```java
rig = AppTestRig.of(1, FurnaceApp.KIND);
rig.client(0).open(FurnaceApp.KIND, "");                      // the client asks; onAsk opens it
rig.tick(8);
Application app = rig.client(0).running(FurnaceApp.KIND).get(0);
FurnacePage page = (FurnacePage) rig.client(0).documentOf(app).getElementsByClassName("furnace").get(0);
rig.client(0).run(app, () -> page.lit.setChecked(true));      // on the application's thread
rig.tick(30);
assertTrue(FurnaceApp.furnaceOf(rig.client(0).id()).lit);
```

The rig runs each kind's server half as common init would, so a test calls nothing first. `rig.client(i).hide(app)`
and `show(app)`, `close(app)`, `latencyTicks(n)` and `net()` (its bytes) are the rest;
`FurnaceExampleTest` is the whole of it.

### Seeing what it does

The launcher's **Application Inspector** lists every running application and, under each, its replicas: every field's
value, how many properties read it, what it sent and asked, what the server refused and why, and the bytes a second
its state costs.

## 4b. A UI the client has no code for

A mod that lives on the server alone can still show players an application: its pages are `.cgui` documents, its state
a networked type, and a client with CrystalGUI but without the mod builds the application from the server's files as
it joins. Nothing is written twice: the server's Java declarations are described into files for the client.

```java
public final class Bank {
    public static final class Account {
        public int gold;
        public int carried = 100;
        public List<String> history = new ArrayList<>();
        public static final CgObjectCodec<Account> CODEC = CgCodecs.fieldsOf(Account.class).build();
    }

    public static final CgNetCommand<Integer> DEPOSIT = CgNetCommand.of("deposit", CgCodecs.INT);
    public static final CgNetType<Account> ACCOUNT = CgNetType.define("mybank:account", Account.CODEC)
            .commands(DEPOSIT).build();
    public static final StateKey<Account> ACCOUNT_KEY = StateKey.of(ACCOUNT);

    static {
        ACCOUNT.onCommand(DEPOSIT, (account, player, amount) -> {
            if (amount <= 0 || amount > account.carried) return;      // the server decides, always
            account.carried -= amount;
            account.gold += amount;
            account.history.add("+" + amount);
        });
    }

    public static final ApplicationKind APP = ApplicationKind.define("mybank:bank").title("@mybank.title")
            .state(ACCOUNT_KEY).sheet("mybank:bank").window(w -> w.size(320, 300))
            .routes(r -> r.page("main", "mybank:ui/bank").page("history", "mybank:ui/history"))
            .start("main")
            .offered()                                                  // every player's launcher lists it
            .openedBy((player, page) -> APP.open(player).on(ACCOUNT_KEY, accounts.of(player)).at(page).show())
            .build();
}
```

```json
{ "cgui": 2, "root": { "kind": "element", "id": "bank", "children": [
  { "kind": "text", "id": "balance", "bind": { "text": "t('mybank.balance', num(gold))" } },
  { "kind": "textfield", "id": "amount", "state": { "text": "10" } },
  { "kind": "button", "state": { "text": "@mybank.deposit" },
    "bind": { "disabled": "int(amount.value) > carried" },
    "on":   { "activate": "send('deposit', int(amount.value))" } },
  { "kind": "button", "state": { "text": "@mybank.history" }, "on": { "activate": "push('history')" } }
] } }
```

```json
{ "kind": "element", "id": "lines", "each": "line in history", "key": "line",
  "children": [ { "kind": "text", "bind": { "text": "line" } } ] }
```

The documents, the sheet (`ui/styles/bank.css`) and the language files (`lang/en_us.json`, `lang/de_de.json`) sit in the
mod's `assets/mybank/` as usual. A kind whose routes name documents offers itself as it is built: its documents are
checked, and its `application` file and its state's `net_type` file are served beside them.

| In a document | Does |
|---|---|
| `bind: { slot: expr }` | the widget's slot from an expression, re-run only when what it read changed. Also `disabled`, `visible` and `label` on any element |
| `on: { event: actions }` | the widget's event runs actions in order: `send('cmd', v)`, `call('ask', v, 'answer', 'refused')` (the answer into one page value, a refusal's code into the other, null until then; its control disabled until it is answered), `notify`, `set('name', v)`, `push` / `replace` / `dialog('page', {values})`, `answer`, `back`, `forward`, `close`, `focus('id')` |
| `each: "item in list"`, `key` | the node's children once a value, keyed so a row keeps its widgets as the list changes |
| `when: expr` | the node shows while true |
| `"@key"` in a text slot | the player's text for the key; `t('key', args…)` in an expression, `num(n)` in their locale |

Names resolve nearest first: a row's value, a value the page `set`, a widget's id (`amount.value`), a state's key
(`gold`), a value the page was opened with. A value the page sets is null until it does. An object in a state or an
answer is read by its codec's keys (`entry.amount`). A bare key in `bind` (`"bind": { "text": "nickname" }`) is two-way when the
type lets a viewer set it. Expressions are a small subset of CEL: arithmetic on whole and decimal numbers that never
mix silently, comparisons, `&&`, `||`, `? :`, lists, maps and `size`, `has`, `contains`, `startsWith`, `min`, `max`,
`abs`; they are pure and bounded.

**What is checked, and when.** As the kind is built, every document is checked against what the kind declares: a
name nothing gives, a slot or event the widget lacks, a command or call no state's type has, a page no route names, a
key `en_us` lacks, a widget whose id hides a state's key. A problem fails the server's start, naming the file and the
node (`mybank:ui/bank: #deposit: bind.disabled reads 'carryed', which nothing names`). A client checks the same again
and refuses a kind that fails.

**Opening it.** As any kind: `APP.open(player).on(...).show()` on the server, the launcher for an `offered()` kind (or
one the server lists for a player with `APP.offerTo(player)`), or `/cgui open <player> <app> [page]` for a kind with
`openedBy` (`me` is the sender; opening for another player takes the `crystalgui:app.open` permission, operators by
default). On the client it wears the host's mark, a chip naming the server's namespace in its caption, which its
documents cannot reach.

**Without a server.** `context.state(ACCOUNT_KEY).fixture(Map.of("gold", 40, "history", List.of("+40")))` stands a
plain tree in for the state, for a harness scene or a test; what the page sends goes nowhere. **While editing**,
`-Dcrystalgui.pages.liveReload=true` redraws an open page when its document is saved (on a dev server, as its source
changes): what the player typed is kept, everything else is the new document's.

### Scripts, where an expression is not enough

A document's root names a script (`"script": "mybank:ui/scripts/interest.js"`); it runs on the player's client with no
round trip, over the page it belongs to and nothing else. JavaScript and Java see the same page:

```js
// interest.js
function update() {
    var rate = Number(page.slot('rate', 'value')) || 0;
    page.set('interest', 'text', page.t('mybank.interest', Math.round(page.number('gold') * rate / 100)));
}
page.on('rate', 'text', update);
page.watch('gold', update);
update();
```

```java
// Chart.java: one public class, the file's name, implementing PageScript
public class Chart implements PageScript {
    public void start(Page page) {
        page.watch("history", lines -> page.draw("chart", c -> c.rect(0, 0, c.width(), c.height(), 0xFF15151A)));
    }
}
```

| `page.` | Does |
|---|---|
| `slot(id, slot)`, `set(id, slot, value)` | a widget's contract slot, or `disabled`, `visible`, `label` |
| `state(key)`, `number(key)`, `local(name[, value])` | the application's state as the client has it; the page's own values |
| `on(id, event, fn)`, `watch(name, fn)` | a widget's event; a state key or page value changing |
| `send(command, value)`, `call(name, value, fn)` | the application's own commands and calls, the only network a script has |
| `push(page, values)`, `back()`, `forward()` | navigation |
| `after(ticks, fn)`, `every(ticks, fn)` | timers at the game's tick rate, ended with the page |
| `draw(canvasId, painter)` | a `canvas` element drawn when the script asks, kept and replayed between draws |
| `t(key, args…)`, `sound(id)`, `log(line)` | the player's text, an engine sound, a log line |

**What a script can never do**, whoever the server is: read or write a file, start a process, open a socket or a link,
read the clipboard, talk in chat, run a command, move the player, touch another application or store anything on the
client. In JavaScript no Java class is reachable at all; in Java the source is compiled on the client and refused unless
it names only the page's own types, the language's basics and the collections a page needs (`ServerJava`). Every call
into a script runs under a budget of steps and memory; one over it stops the script for the session and the player is
told.

**Where it runs**: only with the language mod on the client, and for a server's script only once the player allowed that
server's scripts (the engine asks once). Without either, the page shows without its script and says so; a kind that
cannot work without (`.requiresScripts()`) is refused instead.

## 4c. Reading and changing the game

A window may run on a thread of its own, and the game's world, player and inventories live on the game's threads. UI
code asks a **`CgHostThread`** (CrystalGraphics' `com.crystalgraphics.job`) to do the work there and gets the answer
where the UI runs.

### Showing something that changes: `extract`

```java
public class HealthBar extends UIElement {
    private final ProgressBar bar = new ProgressBar();

    public HealthBar() {
        append(bar);
        extract(() -> player().getHealth() / player().getMaxHealth(), bar::setFraction);
    }
}
```

Each frame the read runs on the game's client thread; when its answer changes, `bar.setFraction` runs on the UI's. It
starts when the widget joins a window and stops when it leaves.

```java
extract(() -> List.copyOf(player().getInventory().items), slots::show);       // a copy, never the live list
extract(CgHostThread.SERVER, () -> level().getDayTime(), clock::setTime);       // the integrated server's world
extract(CgHostThread.RENDER, () -> camera().position(), compass::point);        // where frames are drawn
```

### Doing something, or asking once: `run` and `call`

```java
drop.onPressed.connect(() -> CgHostThread.CLIENT.run(() -> player().drop(stack, false)));

CgHostThread.SERVER.call(() -> level().getBlockState(pos))                       // runs on the server thread...
        .then(state -> label.setText(state.getBlock().getName().getString())); // ...answered on the UI's
```

`call` answers a `CgReply` (`onError`, `map`, `cancel`).

### The threads

| `CgHostThread` | What lives there | 1.7.10, Forge 1.8–1.12 | Modern |
|---|---|---|---|
| `CLIENT` (the default) | the client world, the player, inventories, screens | the main thread, which also draws | Minecraft's own task queue |
| `SERVER` | the authoritative world, in single player | the integrated server's thread | the integrated server's task queue |
| `RENDER` | the camera, interpolated positions, what is on screen | the main thread | the thread that draws |

### What to know

- **A read answers a snapshot** (`List.copyOf(items)`): the UI reads it later on its own thread.
- **Never touch a widget inside the work**: touch it in `then`, or in an extract's use.
- **It is instant where it can be**: where the named thread draws the frame, the read happens as the frame starts and a
  `call` is answered before it returns; otherwise at the next frame.
- **An extract's use runs only when the answer changes** (by `equals`).
- **`SERVER` is single player only**: connected to a server, `CgHostThread.SERVER.isAvailable()` is false, an extract
  reads nothing, `run` drops the work with a warning and `call` fails with `CgHostThread.UNAVAILABLE`. Use an
  application over server state for the server's truth.

## 5. Remembering things

For a **client-only** UI, widget state survives a restart. Give the widget a stable id and opt in:

```java
divider.setId("furnace.split");
divider.setSessionPersistent(true);
```

What is remembered is the widget's own authored state (a divider's position, a field's text, a selection), for any
widget with a contract. View state (scroll, hover, focus) is not remembered.

## 6. Owning a file type

A file format of your own that opens in the editor like any other: **one declaration**.

```java
public final class NotesKind {
    public static final DocumentKind KIND = DocumentKind.of("mymod:notes", "Notes")
            .files(FilePatterns.extension("notes"))     // a name, an extension or a glob
            .icon("mymod:notes")
            .model((resource, bytes) -> NotesModel.decode(bytes))   // what it IS
            .editor(NotesView::new);                                 // one way of looking at it

    public static Disposable register(DocumentKinds kinds, Owner owner) {
        return kinds.contribute(owner, KIND);
    }
}
```

From that call: `.notes` files open with your icon, Ctrl+Z reaches your edits, Ctrl+S encodes and writes with the
etag, a server change reloads a clean document and marks a dirty one, unsaved work survives a quit, and each person's
view comes back. Registration refuses a kind with no model, and returns a `Disposable`. The whole example is
`com.crystalgui.example.notes`, about two hundred lines.

### The model is what the document IS

```java
public final class NotesModel extends AbstractDocumentModel {

    static NotesModel decode(byte[] bytes) { … }

    @Override public byte[] encode() { … }          // what a save writes
    @Override public void adopt(byte[] bytes) { … }  // the file changed underneath you

    public void add(String text) { apply(new AddEdit(text)); }   // every change, through apply
}
```

- **`apply(Edit)` is the one door**: it runs the edit, moves the version and records it, so Ctrl+Z works and dirtiness
  is a version comparison.
- **`adopt` is not an edit**: a reload goes through `adopted()`, moving the version with nothing on the undo stack.
- **A model names no widget**, so the document can be analysed, saved and searched with no tab open.

### The view is only a view

```java
public final class NotesView implements DocumentEditor {
    public NotesView(Document document) {
        this.model = document.as(NotesModel.class);
        this.subscription = model.onItemsChanged.connect(this::rebuild);
    }

    @Override public UIElement view() { return root; }
    @Override public void disposeView() { subscription.disconnect(); }
}
```

Every gesture calls the model, and the view follows the **model's** signal, never its widgets, so split panes, previews
and diffs need no synchronisation and an undo or reload reaches every view alike. `disposeView` releases what the view
owns; the model outlives it.

### Where somebody was looking is theirs

```java
@Override public <T> void writeViewState(CgStateMap<T> out) { out.putFloat("zoom", zoom); }
@Override public <T> void readViewState(CgStateMap<T> in)   { zoom = in.getFloat("zoom", 1f); }
```

Caret, scroll, folds, pan, zoom, the open panel: stored per person by the session. **Never in `encode()`**: the
workspace is shared, so the last saver's camera would be everybody's.

### Reaching the workspace

```java
workspace.files().read(resource).then(answer -> …).onError(error -> …);
workspace.files().write(resource, bytes, etag).then(newEtag -> …);
workspace.files().batch("move files", batch -> batch.rename(from, to, false));

workspace.watch(folder, true).onChanged.connect(changes -> …);
workspace.presence().whoIsEditing(resource);
workspace.capabilities().isValidName(typed);
workspace.health().roundTripMillis();
```

Every answer is a `CgReply` (`then`, `onError`, `map`, `all`), its continuations on the frame thread. A failure is
structured: `error.code()`, `error.detail()`, and for a conflict the etag the file holds. The document layer reads and
writes for a file type; this is for a tree, a picker or a panel looking at the workspace itself.

### Content that is not on disk

```java
workspace.registerScheme("mymod-generated", new MyProvider());   // this server's
ContentProviders.contribute("mymod-generated", new MyProvider()); // the process's
```

`contribute` when you register at mod init with no workspace. A provider answers `read`, and optionally `symbolOf`
(what it is: a tab's glyph) and `locate`, each a `CgReply`. `open(resource)` then opens it as it opens a file.

### When it does not work

| What you see | What it is |
|---|---|
| Registration throws | the kind has no `.model(…)` |
| Your file opens as plain text | nothing claims the extension: check `.files(…)`; a leading dot means a whole name (`.gitignore`) |
| Ctrl+Z moves the camera instead of undoing | a view-state write went through `apply` |
| Ctrl+Z resurrects text a reload replaced | `adopt` went through `apply`: use `adopted()` |
| The tab is dirty the moment it opens | `encode()` does not round-trip what `decode` was given (a trailing newline, a field order) |
| Everyone sees the same scroll position | view state is in `encode()`: use `writeViewState` |
| A second split pane shows a stale copy | the view follows its widgets, not the model's signal |

## 7. Writing your own widget

For a widget of your own that **carries state** or **reports interactions**. One declaration is read by everything:
the `.cgui` codec, a document's `bind` and `on`, and session persistence. Without it a widget works in code but
cannot be written in a document or remembered.

```java
State<W, V>              // one piece of state: a wire name and a getter/setter pair
Event<W, P>              // one interaction: how to listen, and what it carries
WidgetContract<W>        // the two lists, registered under the widget's tag
```

### A worked example

A dial that holds an angle and reports when you turn it:

```java
public class Dial extends UINode {

    // ── the contract, first thing in the class ──────────────────────────────

    /** The angle, 0..1. */
    public static final State<Dial, Float> ANGLE =
            State.of("angle",              // the name on the wire
                     StateTypes.FLOAT,     // how it is encoded
                     Dial::getAngle,       // read it
                     Dial::setAngle,       // write it
                     0f);                  // what an absent value means

    /** The dial was turned. */
    public static final Event<Dial, Float> TURNED = Event.of(
            "value",                                             // the kind: what a document's `on` names
            (dial, sink) -> dial.onTurned.connect(sink::accept)); // how to listen to one

    public static final WidgetContract<Dial> CONTRACT = WidgetContracts.register(
            WidgetContract.of(Dial.class, "dial")
                    .state(ANGLE)
                    .event(TURNED)
                    .primary(ANGLE)        // "a Dial IS its angle" — see below
                    .build());

    // ── the widget itself ───────────────────────────────────────────────────

    public final Signal.Value<Float> onTurned = new Signal.Value<>();

    private float angle;

    public float getAngle() { return angle; }

    public Dial setAngle(float value) {
        if (value == angle) return this;      // idempotent — see below
        angle = value;
        notifyStateChanged();
        return this;
    }
}
```

Now, with no further code:

```java
Dial.TURNED.attach(dial, angle -> preview(angle));                 // typed, by its constant
dial.setSessionPersistent(true);                                   // remembered across restarts
```

### The parts, one at a time

**`State.of(name, type, getter, setter, fallback)`**: `name` is the key a document writes (renaming it is a format change).
`StateTypes` has `STRING` `INT` `FLOAT` `DOUBLE` `BOOL`, `enumOf(Class)`, `stringListUnder(key)`,
`doubleArrayUnder(key)`.

```java
State.of(...).omittedWhen("")             // write nothing when it is the default
State.of(...).sanitizedBy(v -> clamp(v))  // clean a value read from a document
```

`omittedWhen` keeps a default-valued widget's state absent, so identical trees hash the same.

**`.primary(slot)`**: which slot someone means when they want this widget to show a value: what a replica's
`bindByName` binds a matching key to, and nothing else. Leave it off when there is no honest answer (`SplitView` has
none; `Slider` declares `VALUE`). A widget with none is reported by `bindByName` and bound by hand:

```java
divider.bind(SplitView.WEIGHTS, machine.value(m -> m.paneWeights));
```

**`Event.of(kind, attach)`**: `attach` is how to subscribe, `(widget, sink) -> …`, so a document's `on` never names your
class. A valueless event is `Event.signal`:

```java
public static final Event<Dial, Void> RESET =
        Event.signal("reset", (dial, sink) -> dial.onReset.connect(sink));
```

`kind` is yours, unique within the widget's own contract only.

### Four rules worth following

1. **Declaration order is apply order**: a range before the value it clamps, a list before an index into it.
2. **A slot needs a real getter**: a stub like `d -> 0f` makes it write-only and never sent.
3. **State is what was authored**, never hover, focus, caret or scroll: if reloading ought to give it back, it is state.
4. **Declare a `primary` only if one slot is what the widget is**: a wrong guess binds the wrong slot.

Make setters **idempotent**, returning early when unchanged: a binding sets a value every time its source changes, and a
setter that always reports a change restyles the widget each time.

### If your widget carries nothing

```java
WidgetContracts.localOnly(MyOverlay.class,
        "View state: a drag ghost positioned by the input layer, with nothing a document could say of it.");
```

## 7b. Drawing under or over the UI

Something that is not a widget (a HUD badge, a picture behind every screen) draws at one of CrystalGraphics' GUI
stages: `CgRenderStage.SCREEN` (over any screen) or `CgRenderStage.HUD` (over the in-game HUD). CrystalGUI's desktop
is a renderer on each at `CgUiScreen.ORDER`, so your order says which side of it you land on.

```java
CgMaterial material = CgMaterial.load("mymod:shaders/badge.shader");   // a #domain ui material

CgRenderStage.Registration badge = CgRenderStage.HUD.register(CgUiScreen.ORDER + 1, frame ->   // over the windows
        frame.canvas().box(8f, 8f, 32f, 32f).fill(0xFFFF8800).material(material).draw());
badge.close();   // and it stops
```

- **Coordinates** are the window's device pixels, origin top left (`frame.canvas()`); `frame.scaled()` uses
  Minecraft's GUI pixels; `frame.host().width()`/`height()` is the surface.
- **Once a frame each**, on the render thread. `SCREEN` fires whoever's screen is up; neither fires on a server, and
  Fabric below 1.16 has no `SCREEN`.
- **Below `COMPOSITOR` is under the pinned windows**, above it over them; ties draw in registration order.
  `COMPOSITOR` is `CgRenderStage.SCREEN_WIDGETS`. World-following widgets (damage numbers, name plates) register at
  `CgRenderStage.WORLD_WIDGETS`, under every window.
- **What you record executes at once**; nothing is kept, so record every frame.
- **`SCREEN` is rehearsed behind the loading screen** (`CgRehearsal`), your renderer included; `CgRehearsal.active()`
  says when.
- The stage canvas: CrystalGraphics' [`docs/UI.md`](../CrystalGraphics/docs/UI.md). A world-space effect belongs in
  CrystalGraphics' scene or world stages (`CgScene.client()`, `CgRenderStage.TRANSLUCENT`;
  [`docs/SETUP.md`](../CrystalGraphics/docs/SETUP.md) § *Drawing from your mod*).

## 8. Cheat sheet

```java
// ── client-only ────────────────────────────────────────────────────────────
UIDocument document = new UIDocument();
document.styles().addStylesheet(StyleSheet.DEFAULT);
document.append(new UINode().layout(l -> l.paddingAll(12).gapAll(6))
        .append(new Button("Go").attachListener(() -> …)));
CgUiViewport viewport = CgUiViewport.open(document, CgUiViewport.Threading.INLINE, "mymod:thing");
// per GUI frame: viewport.frame(stage, CgUiViewport.Content.whole(document));

// ── over server state ──────────────────────────────────────────────────────
CgNetType<Model> TYPE = CgNetType.define("mymod:thing", Model.CODEC).commands(CMD).build();
ApplicationKind KIND = ApplicationKind.define("mymod:thing").state(StateKey.of(TYPE)).content(View::new).build();
KIND.open(player).on(STATE, model).show();               // server
Replica<Model> m = app.state(STATE);                     // client
m.value(x -> x.v)   m.edited(get, set)   m.send(CMD, v)   m.call(CALL, v)

// ── client-only, but the server does the work ──────────────────────────────
REQUEST.ask(value).then(answer -> show(answer));         // CgRequest.toServer(...)

// ── layout ─────────────────────────────────────────────────────────────────
l.widthPercent(100f).height(0).flexGrow(1f)      // fill the parent
l.flexDirection(FlexDirection.ROW).gapAll(8)     // a row
```

**Where to look when something is wrong:**

| Symptom | Usually |
|---|---|
| Nothing is styled | `StyleSheet.DEFAULT` was not added, or the document was never framed |
| A panel is zero-high | missing `height(0).flexGrow(1)`: `flex-shrink` is `0` here |
| One widget never updates while the rest do | it reads the replica once instead of binding `value(...)` |
| Nothing on screen ever updates | the state never arrived: the kind does not hold it, or the server opened it on another key |
| An edit snaps back | the key is `readOnly` or outside its `range` on the server |
| A command does nothing | the type does not list it, or the sender is not watching the object |
