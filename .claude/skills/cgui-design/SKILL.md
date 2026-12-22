---
name: cgui-design
description: Design a CrystalGUI interface that looks made for its subject, then draw it, look at it and fix it. Use it by yourself, before writing any code, whenever the task is to make or restyle a UI in CrystalGUI or a mod built on it, such as a game screen, HUD, app, window, panel, menu, dialog or widget, or one that works but looks plain, generic or crowded. Not for a CSS bug, a rename or a tidy-up.
---

# Designing a UI for CrystalGUI

You're the designer as well as the programmer. Correct CSS isn't the goal here. It's the least that's expected. **First decide
which of these it is:**

- **Something people play with**, such as a game screen, a menu or the HUD, looks like **a modern AAA game**: GTA, Call of Duty, the
  PS5's own menus. Sharp, professional and confident, and never a phone game. A player can tell what it belongs to with its
  title covered up.
- **Something people work in**, such as the workbench, Crystal Editor or a lab, looks like **a professional editor**: Blender and
  Unreal for scenes, graphs, materials and time, and IntelliJ and VS Code for code. ArtCraft's open-source apps, such as
  MaterialCraft and FilmCraft, show how to build one.

The user's words always win. If they ask for a look this file warns about, make it well.

| Read | When |
|---|---|
| [`references/aaa-look.md`](references/aaa-look.md) | first, for something people play with |
| [`references/tool-look.md`](references/tool-look.md) | first, for something people work in |
| [`references/kinds-of-ui.md`](references/kinds-of-ui.md) | always, the part for your kind of UI |
| [`references/toolbox.md`](references/toolbox.md) | before you plan the look: what CrystalGUI can draw, and what will catch you out |
| [`references/ai-slop.md`](references/ai-slop.md) | when you attack your plan, and again with the pictures open |
| [`references/see-it.md`](references/see-it.md) | before you draw it |
| `docs/css/` | for what CrystalGUI adds to CSS, and to check a detail |
| `core/src/main/resources/assets/crystalgui/ui/CLAUDE.md` | if you're changing CrystalGUI's own sheets. Its rules win over this file |

## It's a browser. Use it like one

**CrystalGUI is built for full parity with Chromium's CSS, so write what you'd write for the web or Electron.** Grid,
container queries, `:has()`, `@layer`, `@scope`, nesting, anchor positioning, scroll-driven animations, view transitions,
masks, blend modes, SVG, `color-mix()`: reach for the best tool, not the safest one. On top of that it has shaders, real
glass and live Minecraft objects, which no browser has. **It's made to be pushed, so push it.** A timid design that sticks to
flexbox and round corners is wasting it.

- **Try it before you doubt it.** Never leave something out, or build a workaround in Java, because you think a game's UI
  probably can't do it. Write it, draw it and read the log.
- **What's different is short.** Elements start with `flex-direction: column`, `flex-shrink: 0` and `box-sizing: border-box`. The
  tree is made in Java, not HTML. The few known gaps are under *What CrystalGUI refuses* at the end of
  `docs/css/reference/web-compatibility.md`. You may find another.
- **If the web has something you need and it's missing or wrong here, bring it up.** Tell the user what you wrote, what
  Chromium does, what happened here and what it would have made better. Carry on with the nearest thing that works, but
  never quietly: a gap nobody hears about never gets fixed.

## 1. Write the brief

Save it as `build/design/<name>/brief.md`. If the user didn't say something, decide it and mark it *assumed*. Ask only when
a wrong guess would waste the whole design.

- **What it's about**, in the game's world: not *a shop*, but *the black market under the harbour, where stolen gear is sold*.
- **Who uses it, and when.** Once, or a hundred times a day? Standing safely, or in the middle of a fight?
- **The one thing it's for**, and what the player's eye has to land on first.
- **Where it shows:** a window, a game screen or the HUD. This decides more than anything else.
- **Its real contents.** Real names, real prices, the longest name and the biggest number. Never *Item 1*.
- **Whose look it is:**

| | The player's theme | A look of its own |
|---|---|---|
| For | tools, settings, editors, and anything used beside other windows | a place, a character, a boss or a moment |
| Colours | theme variables only, so it follows light and dark | its own, named once on its root element |
| Its character comes from | layout, contents, and one detail | its picture, light, font and accent (`aaa-look.md`) |

## 2. Plan it, before any code

Add these to the brief. Keep it under a page.

1. **The picture.** What real place, item or character fills the screen, from where, and in what light? The colours and the
   accent come from it. A tool that follows the player's theme doesn't need one.
2. **Colours:** four to six, each with a job. Say which one means *press this*, and use it for nothing else.
3. **Text:** which font does which job, and three or four sizes. Body text at `20px` is CrystalGUI's normal.
4. **Layout:** two or three quick ASCII sketches that are really different, then your choice and why.
5. **The one memorable thing.** One. In a game screen it's usually the picture, or the name set huge across it. Everything round it stays
   quiet.
6. **What moves**, and what each movement tells the player.

### Then attack the plan

**Swap the subject for another one: a farm for the black market.** The layout may survive, because good layouts do. The
picture, light, accent and words shouldn't. If they still fit, they were defaults. Write down what you changed.

**For a game screen, ask whether it's a phone game.** Go down the table at the top of [`aaa-look.md`](references/aaa-look.md). Anything drawn, cute,
puffy or pretending to be an object goes. **For a tool, name the program and the panel you're
following**, and go down the lists in [`tool-look.md`](references/tool-look.md) instead of swapping the subject.

**Then read [`ai-slop.md`](references/ai-slop.md)**, which has the patterns that give away a design nobody chose, and what to do
instead. These are the ones CrystalGUI designs fall into first. Any of them can be right if the subject asks for it:

| Default | What it usually hides |
|---|---|
| near-black panel, purple and gold, a glowing border | *RPG*, but not which one |
| glass on every panel | nobody chose a surface. Glass is for seeing the game behind, once |
| everything in the same rounded card, and cards inside cards | nobody decided what matters most |
| a grey bevelled box | vanilla, copied without vanilla's reason. For a real vanilla look, use the Ore stylesheet |
| parchment, wooden signs, scrolls and paper tags | the first idea everybody has, and it's a phone game's |
| a scene or a character built out of CSS shapes | there was no real picture, so find one |
| emoji as icons | a placeholder that stayed. Use the real item, block or mob, or an SVG |
| small capitals above every heading, `A · B · C`, an arrow on every button | web-page habits |
| everything fades and slides in; every card grows on hover | movement that says nothing |
| a big title, then a sentence explaining the screen | the player opened it, so they know |

> **Before:** *"A dark panel with gold borders. Potions in a grid of rounded cards that glow on hover."* It could sell
> anything.
>
> **After:** *"One bottle fills the right half, live in 3D, lit from behind so the liquid glows green. Its name is set huge and
> condensed on the left, with the price and what it does in small white text under it, then one solid white* Buy *button.
> The rest of the stock is a row of dim bottles along the bottom, and the chosen one is bright, with a clean white outline.
> Behind it all is her hut at night, dark and out of focus."* The liquid is the only colour on the screen, so it's the one
> bold thing.

## 3. Cover every state

List the ones this UI can really be in, with what the player sees and what they can do next:

| State | Good | Bad |
|---|---|---|
| **Empty** | *"No quests yet. Talk to a villager to get one."* | a blank panel |
| **Loading**, such as waiting for the server | the same layout with its places held, so nothing jumps | a spinner on an empty page |
| **Can't do it** | the button is disabled, and the reason is beside it: *"You need 4 more emeralds"* | a grey button and silence |
| **Went wrong** | what happened, and what to do: *"The stall sold out of this. Pick another."* | *"Error"* |
| **Done** | the thing itself changes: the bottle is gone from the row | a message about it |
| **Too much** | 200 rows, a 40-letter name, `1,284,000` | a design that only fits the sample |

Then each control: pointed at, pressed, focused by the keyboard, chosen, disabled. **Focus has to be visible.** The theme
draws an outline, so keep it or replace it with something as clear.

### And how it behaves

- **Undo beats *"Are you sure?"*** Do it at once and offer *Undo*. Only ask first when it can't be undone.
- **Never lose what somebody typed** because something failed.
- **Don't complain too early.** Check a text box when the player leaves it, not at the first letter, and take the error away as
  soon as it's fixed.
- **Never use colour alone.** Red and green look the same to some players, so add a shape, an icon or a word.
- **Read-only isn't disabled.** Something to read stays easy to read. Only what can't be used right now is faint.
- **Leaving is quicker than arriving**, at about two thirds of the time.
- **Movement never makes anybody wait.** The UI works while things are still moving, and a second click takes over from the
  first.
- **If it shows data, the question picks the chart:** a line for change over time, bars for comparing, one bar with a mark on it
  for *how close am I?* Three numbers don't need a chart.

## 4. Build it

- **Structure in Java, looks in CSS.** A state is `setState("sold-out", true)` and `:state(sold-out)`, never a colour set
  from Java.
- **Use the widgets there are** (`docs/css/reference/element-types.md`) and restyle them. A clickable `UIElement` is not a
  button: the keyboard can't reach it.
- **Name classes for what they are**, `.price-tag` and not `.gold-box`, and keep selectors one or two names long.
- **A look of your own is a set of variables** on the root element, so there's one place to change it.
- **The words are part of the design.** Short, plain, from the player's side. A button says what happens: *"Buy"*, not
  *"Confirm"*, and the same thing keeps the same word everywhere.

## 5. Draw it, look at it, fix it

**You haven't designed anything until you've seen it.** [`see-it.md`](references/see-it.md) draws your CSS in the real engine.
Take the whole set at once: the normal size, the narrowest, the fullest contents, each state, and both Crystal themes or
the bright and dark worlds behind it.

Open every picture, and go through these in order. Write down what you see, not what you meant:

1. **Half-close your eyes.** What stands out first? Is it the thing from the brief?
2. **Is every control obviously a control?** The easiest mistake is a button that's the same colour as its card.
3. **Read every word.** Is anything cut off, touching an edge, or too faint? Aim for a contrast of 4.5 to 1, or 3 to 1 for
   text from `28px`.
4. **Follow the edges.** Do things that belong together line up, and sit closer to each other than to the rest?
5. **Cover the title.** What is this UI about? If you can't tell, change the picture. More decoration won't fix it. Then put
   it beside the real thing in your mind, such as a PS5 menu or Unreal's Details panel: what looks homemade?
6. **Do the count** at the end of [`ai-slop.md`](references/ai-slop.md).
7. **Take one thing away.** There's nearly always a border, shadow or label it's better without.

Fix the biggest problem first, then draw it again. **At least two rounds.** Stop when a round only finds matters of taste.
If two rounds in a row don't improve it, the plan is wrong and not the CSS.

## 6. Show the user

- the pictures, best one first, and where the files are
- the idea in two sentences, and the one memorable thing
- what you assumed, and what you couldn't see, such as real items or how it feels in a fight
- **anything the web has that you needed and couldn't use**, or that looked different from Chromium
- one or two decisions that are really theirs. Not a list of every choice

**Size, scale and taste are the user's call.** Offer an alternative once, then do what they say.

---

*The way of working (start from the subject, plan, attack the plan, one bold thing, take one away) is adapted from
Anthropic's [`frontend-design`](https://github.com/anthropics/skills/tree/main/skills/frontend-design) (Apache 2.0). The
table of states and the check on real pictures are adapted from
[`frontend-design-direction`](https://github.com/affaan-m/ECC/tree/main/skills/frontend-design-direction) (MIT, © 2026
Affaan Mustafa). Some of *how it behaves* is adapted from
[`ui-ux-pro-max`](https://github.com/nextlevelbuilder/ui-ux-pro-max-skill) (MIT). All of it is rewritten for games and
CrystalGUI.*
