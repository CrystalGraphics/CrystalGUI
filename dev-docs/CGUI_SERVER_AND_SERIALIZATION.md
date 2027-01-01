# CrystalGUI on a Server — Serialization and Documents

> Reference for `serialization/`, `ui/contract/` and `template/` (the `.cgui` format and its codec, `template/mirror/`),
> and the documents a server serves (`application/page/`). An application's sessions are `application/CLAUDE.md`. The codecs, requests,
> networked objects and byte transport under them are CrystalGraphics' (`com.crystalgraphics.serialization`,
> `com.crystalgraphics.net`, its `docs/NETWORKING.md`).
>
> Companions: `CGUI_BUILDING_UIS.md` (start there to **use** this), `CGUI_WIDGETS.md`, `CGUI_STYLE_RENDER_PIPELINE.md`.

## 0. The problem this solves

A dedicated server has no GL context, no fonts and no resource manager, yet decides what a UI shows: it owns the
state, answers requests and may serve the documents a client builds its pages from, while the client draws.

```
SERVER                                          CLIENT
an object and its codec ──── its fields ────►  a Replica, read by the view
onCommand, onCall          ◄──── requests ────  a control's edit, a button's command
.cgui documents, a mount   ──── its files ───►  pages built from them, cached by hash
```

1. **A document is describable without being renderable**: nothing on a server path touches `CgIO`, fonts or GL.
2. **State is a networked object's fields**, and nothing else crosses for state: no tree, no patch format.

## 1. Codecs

CrystalGraphics' `serialization/`: `CgCodec`, `CgDynamicOps`, `CgCodecs`, `CgPlainOps`; JSON is
`serialization/format/CgJsonOps`. DFU-shaped, with no dependency on DFU:

```java
public interface CgCodec<A> {
    <T> T encode(CgDynamicOps<T> ops, A input);
    <T> A decode(CgDynamicOps<T> ops, T input);
}
```

`CgDynamicOps<T>` is a tree interface (`createMap`, `createList`, `getMap`, …); every accessor throws
`CgCodecException` on a type mismatch, so a malformed packet fails at the wrong field.

| Ops | Backing | Used for |
|---|---|---|
| `CgJsonOps` | Gson `JsonElement` | debugging, tests, files (`CgFiles.JSON`) |
| `CgPlainOps` | plain `Map`/`List`/`String`/`Number`/`Boolean` | the default: no Gson on the server path |

`CgCodecs` holds `STRING`/`INT`/`FLOAT`/`DOUBLE`/`LONG`/`BOOL`, `xmap`, `enumOf` (**by constant name, never
ordinal**), and the record-shaped pair:

```java
CgCodecs.map(ops).field("t", Codecs.STRING, tag)
               .field("v", Codecs.FLOAT, value)
               .build();

var in = CgCodecs.read(ops, input);
String tag = in.field("t", Codecs.STRING);
float v    = in.optional("v", Codecs.FLOAT, 0f);
```

**Everything is `LinkedHashMap`-ordered**, so one tree encodes to the same bytes twice (§4).

## 2. Widget state — `CgStateMap` and the contract that fills it

`serialization/CgStateMap.java`, `ui/contract/`. A widget declares what it carries; the engine derives the encoding:

```java
public static final State<Slider, Float> VALUE =
        State.of("value", StateTypes.FLOAT, Slider::getValue, Slider::setValue, 0f)
                .sanitizedBy(v -> Float.isNaN(v) ? 0f : v);

public static final WidgetContract<Slider> CONTRACT = WidgetContracts.register(
        WidgetContract.of(Slider.class, "slider")
                .state(MIN).state(MAX).state(STEP).primary(VALUE)
                .event(VALUE_CHANGED)
                .build());
```

- **Declaration order is apply order**: a slider's range before its value, a dropdown's options before its index, a
  text field's mode before its text, a colour selector's mode, original, then colour.
- A slot at its default writes nothing, and an empty map is dropped. Every read has a fallback, so a slot added later
  decodes from an older sender with no version bump.
- **A slot that is settable and never written** is the defect to watch for: `ClientSmokeTest` round-trips every
  contracted widget over a loopback wire.
- 28 widgets carry a contract; the rest are on `WidgetCensus` with a reason each, and a coverage test fails on a class
  that is neither.

## 3. Descriptions — `UIElementMirror`

`template/mirror/UIElementMirror.java`, `ui/dom/UIElementRegistry.java`. Encodes a subtree: tag, id, classes, flags,
inline styles, per-widget state, children. The tag comes from `UIElementRegistry` (a `Name` to a factory and a
contract; `bootstrap()` is idempotent and driven by the `NodeKinds` services). A widget with no registered kind
cannot be described.

**What counts as a child is `describedChildren()`**: a widget whose own parts are light children overrides it, or a
document read back builds its parts twice (`Tab`, `TabView`, `Dialog`, `SplitView`, `ConfigControl`, `ColorSelector` do).
Encoding is sparse: flags pack into one int (bit 0 enabled, bit 1 hit-testable) and defaults are omitted.

**Only `INLINE`-origin style values travel** (`serialization/style/`). `StyleValueCodecs` keys codecs by value type;
`InlineStyleCodec` walks an element's inline slots.

- A declaration switched off inline travels as its comment (`"color": "/* #FFF8CB */"`); `ElementStyle.inlineText`
  keeps the written text beside the live value.
- A widget's `DEFAULT`-origin styling is never written: the widget makes it. A document names its sheets, not their
  computed results.
- `forProperty` returning `null` is an **error naming the property**, never "skip it".
- **An element's states are not written**: it sets its own again when it is made. Every class is the author's, so every class is.
- `calc()` values are rejected: there is no parser to rebuild one.

## 4. Content addressing — `CgContentHash`

```java
String hash = CgContentHash.of(ops, encodedDescription);   // lowercase hex SHA-256
byte[] canon = CgContentHash.canonicalBytes(ops, value);   // for tests / equality
```

The canonical form tags each container with its type and count, and sorts map keys. A document's hash is its
identity: a server's mount sends a file a client lacks by its hash, and a page's live reload compares it.

## 5. Applications from a server's files — `ApplicationFiles`, `DocumentPage`

What lets a client without a mod run its application ([`CGUI_BUILDING_UIS.md` §4b](CGUI_BUILDING_UIS.md#4b-a-ui-the-client-has-no-code-for)):

| Step | Where |
|---|---|
| The server offers a namespace's files: a mod's own folder, or `ApplicationFiles.source(ns, folder)` for one no mod mounts. Generated entries ride with them: `Offer.generated(path, body)`, and `Offer.type(type)` writing a type's `net_types/<path>.yaml` from `CgNetTypeCompiler.describe` | CrystalGraphics' `CgServerMounts` |
| A kind whose routes name documents is checked (`PageValidator`) and offers `application/<path>.json` (`ApplicationFiles.describe`) and its own namespace's state types | `ApplicationKind.Builder.build` → `ApplicationFiles.offer` |
| The client asks for each namespace it lacks, by hash; a second open sends hashes only. Allowed kinds: `page` (`.cgui`), `sheet` (`.css`), `application`, `lang`, `net_type` | `ApplicationFiles.allowKinds`, at pre-init on both sides |
| As a namespace mounts, its `net_type` files are declared for that connection alone, and its `application` files are built into kinds (`ApplicationFiles.fromMount`), checked again, marked `fromServer`, and installed in that client's runtime. An open of such a kind waits while the mount is on its way (`CgServerMounts.mounting`) | `ClientSessions.mounted` |
| A page is `Routes.page(name, documentAsset)`: `DocumentPage.build` inflates it live (`UiTemplate.inflateLive`) and wires `bind`, `on`, `each` and `when` over the application's `Replica`s; after that it is an ordinary element (`DocumentPagesAreOrdinaryTest`) | `application.page` |
| A remount after the source changed keeps a kind still declared and drops its documents; under `crystalgui.pages.liveReload` a shown page redraws through the navigator's snapshot, keeping slots the player changed | `ClientSessions.mounted`, `DocumentPage.redraw` |
| The connection closes: every session ends, hidden ones too, and the server's kinds are taken away | `ClientSessions`, `CgServerMounts.onMounts` |
| A document's root `script` (kind `script`, `.js` or `.java` source) runs through `PageScripts`, an SPI the language mod provides (`LanguagePageScripts`): over a `Page` facade (`ScriptedPage`), on the application's sequence, each call under a budget, only with the player's consent for the server | `application.page.script`, `language.page` |

- **On the wire a codec field is a `CgPlainOps` tree**, so a client decodes a value it has no class for; a page's
  action turns its plain value into the command's codec (`CgNetCommand.codec()`, `CgNetCall.args()`).
- **One process serving itself** (an integrated server, the harness) declares the type already: the mount skips its
  `net_type` file and the process's own type is used.
- **The language a page reads**: the host's translation first, then the namespace's own mounted table
  (`LangTables`), the player's language over `en_us`.
- **A server's pictures, fonts and imports from the web** arrive through the server (CrystalGraphics' `CgWebRoute`),
  so a player contacts only the server they joined. The addresses its sheets, documents and application files name are
  allowed for each player as they take them (`ApplicationFiles.allowKinds`); a server's code naming one at runtime
  calls `CgWebRoute.allow` first and marks it with `CgWeb.ofServer`.
- **What a document cannot do**: name a class, reach the shell's chrome (the host's mark lives in the caption, outside
  its document), run anything but the listed actions, or exceed the expression caps (`Expr.MAX_*`).

## 6. Known gaps

- **A part of a state is not opened from a page**: a child object of a codec type reaches a client only once the
  server watches it for that viewer, and a `Replica` does not ask for one yet.
- **`TextEditor` and `GraphView` have no `.cgui` state**: a document is the filesystem's business.

## 7. The headless contract

`core/src/headlessTest/`, its own source set in `core/build.gradle.kts`, attached to `check`. Its classpath is a
dedicated server's: CrystalGraphics `core` and `platform`, no GL context or fonts. If a class runs here, it runs on a
server.

```bash
python -I CrystalGraphics/tools/devbuild/tests.py <Class>...    # name its classes; Gradle only if this fails
```

| Test | Guards |
|---|---|
| `HeadlessClasspathSanityTest` | what must be on the classpath, `StyleSheet` included |
| `HeadlessTreeSmokeTest` | build, attach and lay out a tree with no GL |
| `UIElementTreeTest`, `UIElementTreeSourceContractTest` | the node tree and the `ui.dom` seam |
| `WidgetContractRoundTripTest` | the named widgets, including the four whose slot order matters |
| `UiTemplateRoundTripTest` | every kind written to a document and read back, with no display anywhere |
| `AppSessionTest` | an application opened by the server: its states, its life, its by-name channel |
| `RowWindowTest` | ten thousand rows on the server, only the window a client shows on the wire |
| `ServerCommandsTest` | a server's command from its files: enabled by its permission, refused for another player |
| `ContentHashTest` | canonical form and collision resistance |
| `MachineExampleTest` | the worked example over two clients, with no fonts |
| `TextStylePropertiesTest`, `TransformStylePropertiesTest` | those properties at value level |
