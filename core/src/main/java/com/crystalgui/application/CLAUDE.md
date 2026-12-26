# application — the runtime every UI runs in

An application is anything a player opens: a desktop window, a game screen, a HUD panel. This package is the runtime
around it, apart from where it shows. **Using it: `dev-docs/CGUI_BUILDING_UIS.md` §4**, built from
`com.crystalgui.example.furnace`. This guide is where each part lives and the rules a change here must keep.

| Package | Owns |
|---|---|
| root | `ApplicationKind` (the manifest), `ApplicationRegistry` (kinds and running instances), `ApplicationRuntime` (one per shell), `AppContext` (what a page is handed), `ApplicationFrame`, `SizeClasses` |
| `nav` | `Navigator`, routes and pages, `NavCommands` |
| `state` | `Replica` (a networked object's copy on the application's thread; its inspection counts), `StateKey`, `Draft`, `RowWindow`, `RowSource` |
| `session` | `AppSession` (the server's, one open application for a player), `ServerSessions`, `ClientSessions`, `SessionWire`, `KindHandlers`, `CloseReason`, `AppTestRig` |
| `page` | `DocumentPage`, `ApplicationFiles`, `PageValidator`, scripted pages |

## Rules

- **State is a networked object's fields**, and nothing else crosses for it: no tree, no patch format. A need of state
  that any object could have is CrystalGraphics' (`net.object`), never a second mechanism here.
- **A quiet tick allocates nothing and sends nothing**, on the server or a client: `MachineCostTest` holds it. A type
  this package declares compares on touch (`comparesOnTouch()`, touched where it changes); per-tick loops walk lists by
  index, never a copy or a map's iterator; a primitive key declared by hand reads through `CgObjectCodec.readsFloat`
  and its siblings.
- **A replica follows the object that is there**: a watched type's object is despawned on a hide and spawned again on
  the show under the same id, so a bound state whose object is removed is bound again (`ClientSessions.bind`).
- **The inspector costs nothing closed**: counts are volatile increments, recent requests are kept only while
  `Replica.inspecting()` is open.

## Sessions


An application whose state is the server's is opened **by the server**, for one player, and answers an `AppSession`:

```java
AppSession session = Shop.KIND.open(player)            // a platform player, its UUID or its CgPeer
        .on(Shop.STOCK, stock)                         // a plain model, networked by its codec for this session
        .on(petObject)                                 // or an object networked already
        .at("buy").stillValid(() -> shop.isLoaded())
        .show();
session.navigate("checkout");
session.notify("shop/restocked", p -> p.putInt("items", 12));    // heard by app.onNotify on the client
session.onClosed(reason -> shop.release(player));
```

A client asks with `KIND.open().at(route).show()`; for a kind declaring `.state(...)` that goes to the server, which
answers through the kind's `onAsk` by opening or refusing (`ask.refuse(reason)` reaches the client's `show()` as its
error). Another mod adds its own state in `KIND.onOpen(session -> session.on(KEY, obj))`. The by-name channel needs no
constants on the client: `app.call(name, p -> ...)` is answered by `KIND.onCall(name, (session, payload, reply) -> ...)`,
`app.notify` heard by `KIND.onNotify`; an unhandled name is refused (`app/unhandled`) and logged once on each side.
`KIND.notifyUser(player, severity, key, args).at(route)` is a toast with no session open, whose action asks to open it.

- **Every launch of a kind holding state asks its server**: the launcher, a pin, a key and a restored session go
  through `ApplicationRegistry.start`, which sends the ask (`launchLater` answers once the server has opened it); with
  no server it is refused, by name. `openHere` alone builds one without asking: `ClientSessions` at the server's open,
  and a preview with no server.
- **The server half is the kind's**: `.server(kind -> ...)` registers its handlers (`onAsk`, `onCall`, its types'
  `onCommand`), and `ApplicationKind.serve()` runs it once a process. Common init serves every kind a plug-in lists and
  `AppTestRig` its own kinds, so a mod calls nothing; a kind no plug-in lists (the bank, which a client must build from
  the server's files) is served by the run that adds it.
- **The wire**: two messages of CrystalGUI's own, `crystalgui:app/open` and `crystalgui:app/close`, either way. The
  session itself is a networked object (`crystalgui:app/session`) watched by its one player; visibility, the by-name
  channel and navigation are its commands, call and event. `AppSession.declare()` runs at common pre-init, before any
  hello.
- **Its life**: shown, it watches its states for its player; hidden (the client's application put away) it unwatches
  them, so it costs no bytes, and a model's object that ended at that unwatch is made again on the show and rebound by
  its new id. It ends with the same `CloseReason` on both sides: `SERVER`, `CLIENT`, `NOT_VALID`, `CONNECTION_LOST`,
  `UNSUPPORTED` (the client has no such kind, answered at once and counted), `REFUSED`, `NOT_ARRIVED` (its state did not
  arrive in time; the client shows the error and closes).
- **Per-player state**: `.perPlayer(TYPE)` spawns one object for each session, watched by its player alone.
- **A container** (`ApplicationKind.Builder.container(type)`): `.container(c -> c.storage("input", input))` opens the
  game's menu for the player as the session shows, its id in the open message, and the client pairs the two. Hidden,
  the menu closes and the session stays; shown, it reopens; the menu closing ends the session as `CLIENT`, the session
  ending closes the menu. A menu the server could not open ends the session `UNSUPPORTED`.
- **Versions**: by name and tolerant; an open is refused only under a `.floor(namespace, version)` the kind names.
- **`AppTestRig`** (main, beside `CgNetTestRig`): a server and clients in one JUnit test, each client its own runtime,
  each application a real document on a sequence the rig drains each tick. It does not lay out: a test that checks
  layout runs in `core/src/test`, where fonts are.

