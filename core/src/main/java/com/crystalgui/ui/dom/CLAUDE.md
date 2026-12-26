# `ui/dom` — the node tree

> Loads itself: Claude Code reads this file the first time an agent reads any file in this folder or below. Moved verbatim from [`AGENTS.md`](../../../../../../../../AGENTS.md), which keeps the rules every session needs.

## Stack 1: the node tree — `ui/dom`

**A node has identity, attributes, children, a shadow root and events. It has no layout, no paint and
no geometry** — those are the box tree's, one stack down. That split is the whole point of the three-tree
design: the class it replaced carried 166 public members and answered every question about a widget,
which is why a change to any one of them could break the others.

### `UINode`

Both leaf and container, like a DOM `Element`. Its surface, by the sections the class itself is
divided into:

| Concern | Surface |
|---|---|
| Identity | `name()` (a `Name`, declared as a `NAME` constant on the class), `setId`, `addClass`/`removeClass`/`hasClass` |
| Attributes | `get`/`set` over typed `Attribute`s, each with an initial |
| Light tree | `append`/`insertAt`/`remove`/`removeAll`/`children()`/`parent()`/`indexOf`, and `moveDescribedChildTo` for a REORDER |
| Shadow tree | `attachShadow(delegatesFocus)`, `shadowRoot()`, `part` names; `appendStructural`/`insertStructuralAt` for a widget's own parts |
| Composed tree | `composedChildren()`, `composedSubtree()` — what paint and hit-testing walk |
| Lifecycle hooks | `connected()`, `disconnected()`, `slotChanged()` — queued during a mutation, drained after it |
| Subscriptions | `whileConnected(supplier)` and `onConnected(runnable)` — **declare them in the constructor**; the engine re-subscribes on every attach and drops them on every detach |
| Styleable | everything the cascade asks: id/classes/type, the light parent and the COMPOSED parent (two different questions), nine state predicates, the shadow host and part name |
| Interaction state | `setFocused`/`setHovered`/`setPressed` — the services write it, the cascade reads it |
| Focus | `setFocusPolicy`, `focusable()`, `tabbable()`, `delegatesFocus`, and `setRetainsFocus` — a subtree a press may not take focus OUT of. The engine's default is the web's: a press that finds no click-focusable ancestor CLEARS the owner, so pressing a dialog's caption left the window with no focus at all. It still defers to anything click-focusable inside, so a list row keeps taking its own press |
| Querying | `querySelector`/`querySelectorAll`/`getElementById`/`getElementsByClassName` — the light tree, and they STOP at a shadow boundary, as on the web |
| Scroll | `scrollTo`/`scrollTop`/`scrollLeft`/`scrollExtent`/`setScrollExempt` — per NODE, not per box, so it survives a box being rebuilt |
| Coordinates | `toLocal` — puts the node's OWN origin at zero (see the invariants; the old method did not) |
| Commands and keys | `registerCommands` (once per class, from `connected()`), `bindKeys`, `keymap()`, `commandParent()` |
| Events | pre-bound `EventListenerGroup<T>` fields, dispatched by `Input` over the COMPOSED tree with per-listener retargeting |
| Painting | `paintContent`, `paintDecoration` — content only; the BOX model is the painter's |
| Measuring | implement `Measurable` to be asked for a size; a widget that draws its own content and has no child nodes MUST |

**Scrolling is an ordinary node capability** driven by `overflow`, not a widget feature — and `box()` is
**nullable**, because a node that is hidden, frozen, `display: none` or simply not in a document has no
box at all.

### `UIDocument`

The root, and the owner of everything per-surface: the frame thread (`require`, asserted at every
mutation entry, per document), the `StyleEngine`, the four services, the top layer, the id index, the
tree observer, and document-level `DataProvider`s.

- `frame(delta, w, h)` is one whole frame: animation → style → layout → paint → the input diff.
- `layout(w, h)` alone, for a geometry assertion that needs no motion.
- `promote`/`demote` record top-layer membership **on the node**, not on a box — a box is destroyed and
  rebuilt whenever its subtree is hidden or restructured, so a flag written onto one is lost.
- `addDataProvider` — document-level, because the consumer of a key is often not an ancestor of the
  thing that asks.
- **`execute(work)` is the way onto the document's thread from anywhere**: at once when already there, else
  posted. Never reach for a sequence: a document has one seam in, `own(Owner)`, which only its viewport calls and
  whose `Ownership` alone reads extracts and gives the document back.

**A host runs a document through a `CgUiViewport`** (`com.crystalgui.viewport`, its own guide): sequenced by
default, in lockstep, or inline on the host's thread. The document knows only its `Owner`, which the viewport is.

**UI code reaches the game through `CgHostThread`** (`core.async`), never directly: `CgHostThread.CLIENT.run(...)`,
`CgHostThread.SERVER.call(...)` answering a `CgReply` on the UI's thread, and `UINode.extract(read, use)` for a value read
every frame and used when it changes. Instant where the named thread is the one framing the document; otherwise one
hop, the answer landing at the next frame. Each loader answers the threads through CrystalGraphics' `CgGameThreads`; the guide is
`dev-docs/CGUI_BUILDING_UIS.md` §4c.

**`startViewTransition`** (`ViewTransition`): both states are kept pictures (the new one drawn again each frame from the
real element, which the page does not paint while it runs; the root alone is drawn live), and `::view-transition-*` are
temporary elements in Chromium's tree: `view-transition-group._vt-<name>` > `view-transition-image-pair` > old and new,
nested groups in `view-transition-group-children`. While one runs the document holds the states
`:active-view-transition` and its types read. The old state is taken after the next layout, so a class added just before
the call can name an element. A name on two elements skips the animation, not the update, and is logged. **Everything that moves is an
ordinary CSS animation, as Chromium's**: each group's move is `-ua-view-transition-group-anim-<name>-<transition>`, from a user-agent
sheet made for the transition (so an author's `animation` on the group wins), and the transition ends when nothing on
its pseudo-elements still runs. The new pictures are made a frame after the update, so their animations are seeked
onto the transition's start (`align`).

**`exitOnRemove(true)`: a removal that waits**, ported from Framer Motion's `AnimatePresence`. `remove()` leaves the
element in place with `:state(exiting)`, inert (focus leaves it, as on removal), and it leaves once a style pass has run and nothing with an
end runs in its subtree. Adding it back cancels the exit; its parent leaving takes it at once (only the element removed
plays an exit). `UINode.remove` answers true at once; `isExiting()` says it is still there. `removeAll` walks a
snapshot for that reason. Hiding without removal stays `display` with `allow-discrete`.

**`playState(name, done)`: a state the sheet animates, and what follows it.** It holds `:state(name)` and runs `done` once
the animations that state started (on the element or inside it, found the tick after a style pass has seen it) have
ended; disconnecting it takes the state off and runs nothing. What already played inside the element does not hold it,
and nothing to play runs `done` that frame. The state stays after `done`, so a `both`-filled end holds until let go. Exits
are one (they wait on everything inside, an animation Java started before the removal too); so are the desktop's window,
taskbar and loading-mark motions, whose numbers are all in `desktop/taskbar.css`.

### `ShadowRoot` and `UISlot`

`attachShadow()` gives a widget a tree of its own. Its parts are addressable from outside only through
`::part(name)`; an ordinary selector cannot reach in, though an INHERITED value still does — that is the
DOM's behaviour and not a leak. A `UISlot` is where a caller's content lands, and **a widget that takes
content needs one**: a light child of a shadow-hosting node with no default slot is in no composed tree
at all — no box, no paint, no promotion, and nothing anywhere reporting a problem.

`ShadowRoot.parent()` is null by design; `host()` is the way up, and `commandParent()` answers the host
so a command invoked inside a composite can still resolve outward.

**Whether a node is in a tree is `parent() != null`, never `getParent()`.** `getParent()` is the light parent, what a
combinator walks, and is null at the top of a shadow tree. `Popover` asked it, so a dropdown's menu was moved out of
its dropdown's shadow tree on its first open and lost every `::part(menu)` rule.

### `Name` and `UIElementRegistry`

A kind's tag is a `Name` declared as a `NAME` constant **on the class it names**, and a subclass
inherits its parent's unless given its own — so a widget meant to be extended takes a `(Name, ...)`
constructor. `UIElementRegistry.bootstrap()` runs every `NodeKinds` service once, which makes the
registry's contents a function of the classpath rather than of a hand-written list.

### `TreeObserver` — the edit script

Four callbacks over the seam in `ui/dom`: `inserted` (with an index), `removed`, **`moved`**,
`attributeChanged`, `inlineStyleChanged`, `stateChanged`. A move is ONE event and never a
remove-then-insert, because a receiver applying those in order deletes the node — losing the instance
and everything in it — and then has nothing left to move.

**A shadow tree is invisible to the observer by construction**: shadow content is never a light child,
so a move across the boundary reaches the mirror as what the light tree saw. State is the exception —
`notifyStateChanged` walks OUT of every enclosing shadow tree to the nearest node the far side has
heard of, because a peer cannot act on a part it was never told about.
