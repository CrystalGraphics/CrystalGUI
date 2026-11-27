# Building UIs with CrystalGUI

**The guide for using CrystalGUI**: a UI that lives on the client, and a UI a server owns and a client shows, and
how to choose. Nothing here assumes you have read the rest of `docs/`.

## Contents

0. [Setting up your build](#0-setting-up-your-build)
1. [Which kind of UI do I want?](#1-which-kind-of-ui-do-i-want)
2. [A client-only UI](#2-a-client-only-ui)
3. [Styling](#3-styling)
4. [A UI over server state](#4-a-ui-over-server-state)
4b. [A UI the client has no code for](#4b-a-ui-the-client-has-no-code-for)
5. [Reacting to the user](#5-reacting-to-the-user)
6. [Asking the server](#6-asking-the-server)
7. [Pages](#7-pages)
7b. [Long lists: inventories, logs and files](#7b-long-lists-inventories-logs-and-files)
7c. [Reading and changing the game](#7c-reading-and-changing-the-game)
8. [Opening and closing](#8-opening-and-closing)
9. [Remembering things](#9-remembering-things)
10. [Owning a file type](#10-owning-a-file-type)
11. [Writing your own widget](#11-writing-your-own-widget)
11b. [Drawing under or over the UI](#11b-drawing-under-or-over-the-ui)
12. [Cheat sheet](#12-cheat-sheet)

## 0. Setting up your build

[`CGUI_SETUP.md`](CGUI_SETUP.md): the `com.crystalgui` plugin for one Minecraft version, singlejar-logic's
`targets {}` for one jar across many, and building against a CrystalGUI checkout.

## 1. Which kind of UI do I want?

| You want… | Use | Runs on |
|---|---|---|
| A settings screen, a HUD, a tool panel: nothing another player needs to see | **client-only** | the client |
| A machine, a shop, a shared control panel: a server owns the truth | **an application over server state** | the server owns it, the client shows it: [§4](#4-a-ui-over-server-state) |
| The client has the data, but a button must reach the server | **client-only, plus a request** | the client: [§6](#6-asking-the-server) |
| A server-side mod's screen, for players who never install it | **pages from documents** | the client, from the server's files: [§4b](#4b-a-ui-the-client-has-no-code-for) |
| A file format of your own, opening in the editor | **a document kind** | the client, over the workspace: [§10](#10-owning-a-file-type) |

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
field.attachListener(text -> …);             // String, per keystroke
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
overflows. Do not set `flexShrink(1)`: it squashes content below its own size.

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
- Selectors: `tag`, `.class`, `#id`, `:hover` `:focus` `:focus-visible` `:active` `:checked` `:disabled` `:blank` `:occluded`
  `:invalid` `:enabled`, descendant and child combinators. Not supported: `:nth-child`, attribute selectors, `~`/`+`,
  `@media`, `@import`.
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

## 4. A UI over server state

The server owns an object; each player who opens the application sees it through a **replica** on their client, kept
current by the engine. You write the object, a view of it, and what a player may ask. Nothing is sent by hand.

### The model: a class and its codec

```java
public final class Furnace {
    public boolean running;
    public float burn;                      // 0..1
    public String label = "Furnace";
    public static final CgObjectCodec<Furnace> CODEC = CgCodecs.fieldsOf(Furnace.class)
            .readOnly("burn").readOnly("label").range("burn", 0, 1).build();
}
```

Each field is a key. A key a viewer may change is edited from the client, under its `range`; `readOnly` keys are the
server's alone, and `serverOnly` ones never leave it. A keyed list (`keyedListOf`) sends an element that changed, not
the list.

### The kind and its state

```java
public static final CgNetCommand<Void> PURGE = CgNetCommand.of("purge");
public static final CgNetType<Furnace> TYPE = CgNetType.define("mymod:furnace", Furnace.CODEC).commands(PURGE).build();
public static final StateKey<Furnace> STATE = StateKey.of(TYPE);

public static final ApplicationKind KIND = ApplicationKind.define("mymod:furnace").title("Furnace")
        .state(STATE).content(FurnaceView::new).build();
```

### The view: read, edit, ask

```java
FurnaceView(AppContext app) {
    Replica<Furnace> furnace = app.state(FurnaceApp.STATE);
    power.bindBidirectional(Switch.CHECKED, furnace.edited(f -> f.running, (f, on) -> f.running = on));
    burn.bind(ProgressBar.FRACTION, furnace.value(f -> f.burn));
    purge.onPressed.connect(() -> furnace.send(FurnaceApp.PURGE, null));
}
```

- `value` reads, `edited` reads and changes (shown at once; a refusal marks the control `:invalid`), `list` is an
  `ObservableList` a list widget takes, `present()` is false until the state has arrived (the host shows its loading
  view meanwhile).
- `send` asks the server to act and asks nothing back; `call` answers ([§6](#6-asking-the-server)).

### Opening it

The server opens it for a player, on the object that player is looking at:

```java
FurnaceApp.KIND.open(player).on(FurnaceApp.STATE, furnace).stillValid(() -> !furnace.isRemoved()).show();
```

A client asks instead, from its launcher or a key: `FurnaceApp.KIND.open().show()` reaches the kind's `onAsk` on the
server, which opens it or refuses with a reason:

```java
FurnaceApp.KIND.onAsk(ask -> ask.open().on(FurnaceApp.STATE, furnaceNear(ask.player())).show());
```

### What runs where

| Where | What |
|---|---|
| server | the model; `onCommand`, `onCall` and `onAsk`; `open(player)` |
| client | the view; what it binds and what it asks |
| both | the declarations: the codec, the type, the kind, the commands. Common code, at init |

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
| `on: { event: actions }` | the widget's event runs actions in order: `send('cmd', v)`, `call('ask', v, 'into')` (its control disabled in flight), `notify`, `set('name', v)`, `push` / `replace` / `dialog('page', {values})`, `answer`, `back`, `forward`, `close`, `focus('id')` |
| `each: "item in list"`, `key` | the node's children once a value, keyed so a row keeps its widgets as the list changes |
| `when: expr` | the node shows while true |
| `"@key"` in a text slot | the player's text for the key; `t('key', args…)` in an expression, `num(n)` in their locale |

Names resolve nearest first: a row's value, a value the page `set`, a widget's id (`amount.value`), a state's key
(`gold`), a value the page was opened with. A bare key in `bind` (`"bind": { "text": "nickname" }`) is two-way when the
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

## 5. Reacting to the user

A widget's events are local: connect to them as you would anywhere (`button.onPressed.connect(...)`,
`Slider.VALUE_CHANGED.attach(slider, v -> ...)`). What reaches the server is one of two things:

- **An edit**, through `edited`: the server stores it if the key may be edited, clamped to its `range`, and every viewer
  sees the result.
- **A command**, through `send`: the type's `onCommand` runs on the server with who sent it.

```java
FurnaceApp.TYPE.onCommand(FurnaceApp.PURGE, (furnace, player, none) -> furnace.purge());   // server, at init
```

### The server does not take your client's word for it

The sender is always the connection's, never a field. An edit outside a key's rules is refused, a command from a
player who is not watching the object is refused, and each is counted. A client that skips its own grey-out reaches
the same refusal.

## 6. Asking the server

| You want | Use |
|---|---|
| An answer | a call: `CgNetCall` on the type, `furnace.call(CALL, arg)` on the client, `TYPE.onCall` on the server |
| The server telling every viewer something | an event: `CgNetEvent`, the server's `obj.emit(EVENT, value)`, the client's `furnace.on(EVENT, ...)` |
| A message with no type of its own | by name: `app.call(name, payload)` and `app.notify(name, payload)`, the kind's `onCall(name, ...)` and `onNotify(name, ...)` on the server |
| A command anyone's palette lists | a server command: `.commands(c -> c.server(id, label).permission(P))` and `KIND.onServerCommand(id, ...)` |

```java
public static final CgNetCall<String, String> RENAME = CgNetCall.of("rename", CgCodecs.STRING, CgCodecs.STRING);

TYPE.onCall(RENAME, (furnace, player, name, reply) -> {                       // server
    if (name.isBlank()) reply.fail("mymod.furnace.blank");
    else reply.ok(furnace.label = name);
});
furnace.call(RENAME, typed).reply()                                           // client
        .then(now -> status.setText("renamed " + now))
        .onError(e -> status.setText("refused: " + e.code()));               // the reason is the code
```

A call's `pending()` is true until it answers: a button disabled by it does not send twice.

### If your UI is client-only

Its data is the client's, but an action may still be the server's: a `CgRequest` from CrystalGraphics is a question
with one answer, asked with `REQUEST.ask(value)` and answered by `REQUEST.onServer(...)`.

## 7. Pages

An application with more than one screen has routes; a page is a function of the application's context, and the
navigator keeps the stack:

```java
ApplicationKind.define("mymod:machine").state(STATE)
        .routes(r -> r.page("main", MainPage::new).page("engine", EnginePage::new)).start("main").build();

engine.onPressed.connect(() -> app.nav().push("engine"));
back.onPressed.connect(() -> app.nav().back());
```

The server may open at a page (`.at("engine")`). `com.crystalgui.app.machine` is a worked example of three pages over
one machine.

## 7b. Long lists: inventories, logs and files

- **A list the size of a screen or two**: a keyed list in the model (`CgCodecs.keyedListOf`), read with
  `replica.list(...)`. An element that changes is sent alone.
- **A list too long to send** (thousands of rows): a `RowWindow`. Each viewer's window is a per-player object whose
  bounds the client sets as it scrolls; the server fills it from a `RowSource`, and only those rows cross.

```java
public static final RowWindow<Line> LOG = RowWindow.of("mymod:machine/log", Line.CODEC, l -> l.index);
KIND = ApplicationKind.define("mymod:machine").perPlayer(LOG.type())...build();
KIND.onOpen(session -> LOG.serve(session, machine.logSource()));         // server

RowWindow.Rows<Line> rows = LOG.rows(app);                               // client
ListView<Line> view = new ListView<>(rows.model());
rows.follow(view);                                                       // asks for what the list shows
```

- **Someone else's protocol already serves it** (the workspace's files): read it there, through its own client.

## 7c. Reading and changing the game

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

## 8. Opening and closing

**Opening is the server's decision**, as Minecraft opens containers: `KIND.open(player)...show()`, or the kind's
`onAsk` answering a client that asked ([§4](#opening-it)).

**Closing** comes from either end, with one reason both sides see (`CloseReason`: `SERVER`, `CLIENT`, `NOT_VALID`,
`CONNECTION_LOST`, `UNSUPPORTED`, `REFUSED`, `NOT_ARRIVED`, `RETENTION`):

```java
AppSession session = KIND.open(player).on(STATE, furnace).stillValid(() -> !furnace.isRemoved()).show();
session.close(CloseReason.SERVER);                       // the server ends it
session.onClosed(reason -> forget(furnace));             // either end did
```

Minimised or hidden, an application keeps its session and stops being sent its state; shown again, it arrives
current.

### Seeing what it does

The launcher's **Application Inspector** lists every running application and, under each, its replicas: every field's
value, how many properties read it, what it sent and asked, what the server refused and why, and the bytes a second
its state costs. A refused edit or call shows there with its reason, the code `reply.fail` gave.

## 9. Remembering things

For a **client-only** UI, widget state survives a restart. Give the widget a stable id and opt in:

```java
divider.setId("furnace.split");
divider.setSessionPersistent(true);
```

What is remembered is the widget's own authored state (a divider's position, a field's text, a selection), for any
widget with a contract. View state (scroll, hover, focus) is neither remembered nor sent.

## 10. Owning a file type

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
(what it is: a tab's glyph) and `locate`, each a `CgReply`. `openResource` then opens it as it opens a file.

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

## 11. Writing your own widget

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

## 11b. Drawing under or over the UI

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

## 12. Cheat sheet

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
