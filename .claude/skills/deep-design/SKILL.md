---
name: deep-design
description: Design a large engine feature, system or API into a complete plan before any code, in three passes - the real capability, what already exists, the user experience, completeness, clean engineering, proof - deciding open questions yourself, then the user reviews. Use it by yourself when a large or foundational engine feature comes up, when several systems or a public API are at stake, or on "what's the best design"; and for executing such a plan. Not for small changes, fixes or single widgets: it is intensive.
---

# Deep design

Produce the plan the user would otherwise have to walk you to, question by question. Run every stage unprompted, then
bring back the finished plan.

## When to run it

Your judgement. It is expensive and thorough, so never for a small change, a fix or one widget. It is not kept for
enormous projects only either: run it whenever getting the design wrong would be costly, such as a new engine service,
a public API others build on, or work crossing several systems or hosts. The user may also ask for it.

## Three passes

Run stages 1-7 **three times** before reporting: the later passes find vital details the earlier ones cannot see. Take
full time on each; a pass that only rereads the plan has not run.

| Pass | Looks at it as | Does what the one before did not |
|---|---|---|
| 1 | the designer | builds the plan |
| 2 | the code | opens every class, host and API the plan leans on and proves each claim; walks the journey with real keys and state |
| 3 | an adversary | tries to break it: hostile players, other mods, bad networks, crashes, every version and side |

Each pass records in the plan what it changed and why.

Found in the design of placing video screens in the world, by pass:

- **1**: pick a screen up and hang it; a `CgPlacement`, a pure solver, one session; saved on the server.
- **2**: Crystal Cinema releases its player when the window closes (`CinemaView.drop`), so "placing never restarts the
  video" was false: playback has to leave the window. No host takes input with no screen open.
- **3**: Shift, Ctrl and F were already sneak, sprint and swap hands; a placement cancelled while the server was still
  answering would leave an orphan screen.

## The first rule: one implementation, Unreal's design

Above every other line here. In every stage and every pass.

**One implementation.**
- Nothing is built beside the old. Each system the design touches is **kept, rewritten in place, or deleted**, and the
  plan says which.
- What is rewritten is rewritten in its own classes. What is deleted goes in the same step that replaces it.
- No wrapper, adapter or second system, and nothing "for now". No backwards compatibility.
- Replacing is two commits: the new with its gates green beside the old, then the deletion, callers moved and docs
  swept. Both in one step: the old never survives it.

**Unreal decides** the shape, the names, the order of operations and the edge cases.
- Every design question is answered from Unreal's source, cited by file and type, **before code is written**.
- **Read the implementation, every time; never from memory.** Not what you believe or were taught, and not a class
  name, a header or the documentation alone: open the `.cpp` that does the work (a local copy, else
  `gh api repos/EpicGames/UnrealEngine/contents/<path>?ref=release`) and follow the path to the behaviour. Cite it as
  `file:line` with what it does. A design that cannot point to the lines it follows is not done.
- Departing from Unreal is allowed only where Minecraft forces it, with the constraint recorded and **the user's
  agreement**. This one decision is not yours: ask.
- **Read, never copied.** Match its behaviour in our own code. Where code is needed, port an MIT, BSD or Apache
  equivalent (Godot, Jolt, O3DE) and attribute it; GPL is read for shape only.

Where Unreal has no counterpart, say so in the plan and name the reference used instead.


- **Write into the plan as you go**, not at the end. Use the project's plan location and format, and follow its rules
  files (read them first).
- **Put the user's own words in the plan**, at the start for the goal and the bar.
- **If this is a detour**, record what you came from and what is left there.
- **You decide.** Every open question and design decision is yours (departing from Unreal excepted). Record each with its reason in a *Decided* table,
  so the review is quick. This covers the design, not pushing, releasing, paying or destroying anything.
- **No code while planning.** Planning ends when the user says so.
- State what is proven and what is only read or assumed.

## 1. Understand

- What capability is behind the request? Design that, not the symptom: a blurry caption may be "any UI in the world".
- Who else would use it, and what will they want next?

*Here:* unreadable captions on a watch party's screen. The first answer was a better copy of that one picture; the
capability was **any CrystalGUI painting in the world**, apps and the desktop included.

## 2. Inventory, before designing anything

- Search **every** module and package for each thing you expect to need. Not only what the user names.
- Read the package guides and class docs; read the classes you will build on.
- Read how Unreal does it (the first rule), and research where its source is not local.
- Table: need, what exists, so **kept, rewritten or deleted**. List what is truly missing.

*Here:*

- Following and in hand are `CgAttachment` with `CgEntityAttachments`, which already knows hands, head and any marked
  point. A new anchor type had been designed instead.
- Input before the game is `CgInputStage`, needing one new stage. A new input-claim class had been designed.
- The fit check is `CgCollisionWorld.overlap(CgBox)`; the ghost's motion is `CgSpringInterp`; showing a screen through
  walls is `CgOutline`.
- `CgHitbox` looked right for aiming and is not: it is gameplay, so a sword would hit a screen. Read the class, not its
  name.
- Unreal: `UWidgetComponent::ShouldDrawWidget` gave the redraw budget, `GetLocalHitLocation` the panel input.

## 3. Experience

- Walk the user's journey from their first click, moment by moment: how they start, what they see, how they finish,
  change it later, undo it, get rid of it.
- List every form it can take and every place it can start from.
- Design the most intuitive version: context decides, over modes and forms.
- Answer the concrete questions ("how far away does it open?").
- Comfort pass: nothing ever lost; never in the way; little effort; teaches itself; reduced motion, accessibility,
  rebinding, controller; other people cannot grief it.

*Here:* drag the video out of its window; aim at a wall and it lies flush, at the ground and it stands, at air and it
floats. "How far away does it open?" became a rule (about 60% of the view). The video keeps playing while carried, a
refusal leaves it in the hand, and any viewer can hide another's screen.

## 4. Completeness

- **Everything supported, by design**, including features not written yet. No "we drop X here": give it a correct
  fallback route instead.
- Fundamentals: persistence, permissions, multiplayer, failure, performance budgets, every platform, tools and
  diagnostics.
- Delights: what would make someone love it. Record all, ordered; none may be designed against.

*Here:* a wall must show whatever CrystalGUI draws, so panels paint flat off screen by default and only proven
primitives draw directly. Nothing is "not supported in the world". The desktop needed no moved nodes: `CgUiViewport`
already paints a document wherever its `Content` says.

## 5. Engineering

- Who owns what, as a table with what each layer **never** does. Dependencies run one way.
- One value type and one check shared by every side; the authority is named.
- General where there is a real second user, named for the general thing; no plugin layer before it is needed.
- Packages: one subsystem each, nothing dumped at a root.
- The API, as the code a caller writes. Challenge it: is this the best? Is it parallel to something?
- Order of steps, each with its proof; the riskiest first.

*Here:*

- World UI is `Presentation.WORLD` on `ApplicationKind`, not a `UIWorldPanelType` beside it.
- CrystalGraphics owns placement and its session (no UI, media or loader named); CrystalGUI adds hints, drag-out and
  undo; hosts only fire input.
- A mod placing a model writes `CgPlacementSession.pick(rules).preview(model).commit(target).start()`.
- `world.placement` with `solve/`, `session/`, `server/`: nothing new dumped in `com.crystalgraphics.world`.

## 6. Proof

- What "it works" and "it feels right" mean, as measurable targets.
- What only the user can judge, and how they will tune it (live values, no restarts).
- Each step opens by re-checking its rows of the inventory.

*Here:* recorded aim paths replayed headless (one snap change on a shaky edge, same motion at 30 and 300 fps);
`CollisionFakes` for the world, `CgNetTestRig` for the server; the harness with live feel values for what only a hand
can judge.

## 7. Audit, then stop

- Reread the conversation and the plan side by side: everything said is in it; nothing in it is stale.
- Ask of yourself once more: what am I missing? Then check that.
- Report: the design in brief, what you decided and why, what is unproven. The user reviews and adjusts.

*Here:* the reread found floating screens' privacy and the unused permission to move classes missing from the plan, and
a line still saying Shift after the keys had changed.

## Executing

When the user says to start, invoke the `loop` skill (self-paced) with the plan as its prompt, and keep going until the
plan is completely finished or they tell you to stop. Each tick: the next step, its proof, commit (by the user's commit
rules), mark it in the plan. A blocked step is noted and the next one taken; questions are decided, not waited on.
