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

## The first rule

**Read `aaa-rules`, in the project's plan folder, and follow its rule 1**, above every other line here, in every stage
and every pass: one implementation, and its reference for the design. Where that rule needs the user's agreement, ask;
that one decision is not yours.

**In CrystalGUI there are two references: Unreal for the CrystalGraphics side (rendering, the world, the engine),
Chromium for the CrystalGUI side (documents, style, layout, input, windows).** A design that crosses both reads both,
and either may speak to either. Read the source of each for **every part** of the design that is its side, not for the
one part that first brought it to mind.

*Here:* an input router was designed from Unreal's world pointer and Chromium's cross-process router, while focus, drag,
cursor and text input, all Chromium's side, had not been read.

## Rules for the whole run

- **Write into the plan as you go**, not at the end. Use the project's plan location and format, and follow its rules
  files (read them first).
- **Put the user's own words in the plan**, at the start for the goal and the bar.
- **If this is a detour**, record what you came from and what is left there.
- **You decide.** Every open question and design decision is yours (save what the first rule gives the user). Record each with its reason
  in a *Decided* table, so the review is quick. This covers the design, not pushing, releasing, paying or destroying anything.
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
- Read how the reference implementation does it (the first rule).
- Table: need, what exists, so **kept, rewritten or deleted**. List what is truly missing.

*Here:*

- Following and in hand are `CgAttachment` with `CgEntityAttachments`, which already knows hands, head and any marked
  point. A new anchor type had been designed instead.
- Input before the game is `CgInputStage`, needing one new stage. A new input-claim class had been designed.
- The fit check is `CgCollisionWorld.overlap(CgBox)`; the ghost's motion is `CgSpringInterp`; showing a screen through
  walls is `CgOutline`.
- `CgHitbox` looked right for aiming and is not: it is gameplay, so a sword would hit a screen. Read the class, not its
  name.
- The reference gave the panel's redraw budget and how a hit becomes a position on the panel.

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

**Essential: build as fast as this machine allows. Never spawn another agent, subagent or workflow unless the user
specifically tells you to**, however large the step. Speed comes from the rules below, never from skipping a proof.

When the user says to start, invoke the `loop` skill (self-paced) with the plan as its prompt, and keep going until the
plan is completely finished or they tell you to stop. A blocked step is noted and the next one taken; questions are
decided, not waited on.

### The step table

**A plan opens with its steps**, before any design, so its state is the first thing read:

| Step | Batch | Done when |
|---|---|---|
| **✅ S1** the session and its solver | 1 | recorded aim paths replay with one snap |
| S2 the server's save | 2 | a screen survives a restart |

**Mark a step ✅ yourself, in the commit that finishes it**, never later and never in a pass at the end. No ✅ without
its *Done when* shown.

### Build in batches

**Essential: every plan with more than one step is built this way.** Before the first line of code, write the batches in
the step table and tell the user the workflow.

1. **Group steps by the code they share**, not by their number. Each batch is one pass over one set of files.
2. **Write the whole batch before testing any of it.**
3. **Test once a batch**, with one command naming every class it affects.
4. **Long jobs run in the background** (native builds, tests, harness runs) while you write the next batch.
5. **Keep a live task list** the user can watch, and mark each step in the plan as its batch passes.
6. **Commit each batch** that passed, by the user's commit rules.
7. **Close once, at the end**: one harness or end-to-end run, `/rv`, the report.

A step the plan marks as a risk is proven on its own before a batch leans on it. For a layout or UI bug, print the real
layout boxes before changing anything: guessing from pictures costs run after run.

*Here:* the eleven steps of a media engine's first two milestones went in a few batches, in a fraction of the time the
user expected from one step at a time.

### Execution rules

**Never wait**
- A build, test or run goes in the background while you write the next thing. No sleeping or polling loops.
- Start your build beside others; never wait for another session's. A slower machine for a while is fine.
- **Time a small slice before a long run.** A script that is too slow is fixed before it is run again.

**Do it once**
- **List what a step keeps, rewrites and deletes** before its first line. Replacing: the new code passes first, and the
  old is deleted in the same step.
- **Stuck is two fixes based on two different causes.** Then write it down and take the next step; no third guess.
- **A correction fixes the whole kind of mistake**, everywhere it appears, not only the case pointed at.

**Trust the result**
- **Read the log before saying how a run ended.** An exit code of 0 can hide a crash.
- In a shared checkout, check for others' edits, commit by exact path, and leave it compiling at every pause.
- **Close with the user's own test list**: what to try, in order, with the program restarted for them.

### In this repository

CrystalGUI and CrystalGraphics; their `AGENTS.md` has the commands.

- **Never Gradle** to build, test or run: `CrystalGraphics/tools/devbuild/`'s `tests.py` (name the classes),
  `harness.py` and `mc.py`. Gradle only where they fail, and say so.
- **`checkAllTargets` once**, only for finished work on a Minecraft host.
- **Build against the harness, not Minecraft.** A game launch costs about 50 to 70 harness runs, so it waits for the
  close.

**The loop is a safety net, never the pace.** It only wakes you if you have stopped by mistake.

- Finish a step and start the next **in the same turn**. Never end a turn, or report and stop, while there is work you
  can do.
- Arm the wakeup once and keep working. A long run goes in the background while you take the next thing.
- End the turn only when everything is done, or all that is left waits on the user or on a run with nothing beside it.

*Here:* a world UI run ended its turn after nearly every step and sat about 20 minutes each time until the loop woke it,
hours in all, with the next step already known.
