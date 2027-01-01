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

## Rules for the whole run

- **Write into the plan as you go**, not at the end. Use the project's plan location and format, and follow its rules
  files (read them first).
- **Put the user's own words in the plan**, at the start for the goal and the bar.
- **If this is a detour**, record what you came from and what is left there.
- **You decide.** Every open question and design decision is yours. Record each with its reason in a *Decided* table,
  so the review is quick. This covers the design, not pushing, releasing, paying or destroying anything.
- **No code while planning.** Planning ends when the user says so.
- State what is proven and what is only read or assumed.

## 1. Understand

- What capability is behind the request? Design that, not the symptom: a blurry caption may be "any UI in the world".
- Who else would use it, and what will they want next?

## 2. Inventory, before designing anything

- Search **every** module and package for each thing you expect to need. Not only what the user names.
- Read the package guides and class docs; read the classes you will build on.
- Read how the reference implementation does it (the project's named engine or library, from source, never memory),
  and research where it is not local.
- Table: need, what exists, so what changes. List what is truly missing.
- **Extend what exists.** A second system beside one that exists is the worst outcome.

## 3. Experience

- Walk the user's journey from their first click, moment by moment: how they start, what they see, how they finish,
  change it later, undo it, get rid of it.
- List every form it can take and every place it can start from.
- Design the most intuitive version: context decides, over modes and forms.
- Answer the concrete questions ("how far away does it open?").
- Comfort pass: nothing ever lost; never in the way; little effort; teaches itself; reduced motion, accessibility,
  rebinding, controller; other people cannot grief it.

## 4. Completeness

- **Everything supported, by design**, including features not written yet. No "we drop X here": give it a correct
  fallback route instead.
- Fundamentals: persistence, permissions, multiplayer, failure, performance budgets, every platform, tools and
  diagnostics.
- Delights: what would make someone love it. Record all, ordered; none may be designed against.

## 5. Engineering

- Who owns what, as a table with what each layer **never** does. Dependencies run one way.
- One value type and one check shared by every side; the authority is named.
- General where there is a real second user, named for the general thing; no plugin layer before it is needed.
- Packages: one subsystem each, nothing dumped at a root.
- The API, as the code a caller writes. Challenge it: is this the best? Is it parallel to something?
- Order of steps, each with its proof; the riskiest first.

## 6. Proof

- What "it works" and "it feels right" mean, as measurable targets.
- What only the user can judge, and how they will tune it (live values, no restarts).
- Each step opens by re-checking its rows of the inventory.

## 7. Audit, then stop

- Reread the conversation and the plan side by side: everything said is in it; nothing in it is stale.
- Ask of yourself once more: what am I missing? Then check that.
- Report: the design in brief, what you decided and why, what is unproven. The user reviews and adjusts.

## Executing

When the user says to start, invoke the `loop` skill (self-paced) with the plan as its prompt, and keep going until the
plan is completely finished or they tell you to stop. Each tick: the next step, its proof, commit (by the user's commit
rules), mark it in the plan. A blocked step is noted and the next one taken; questions are decided, not waited on.
