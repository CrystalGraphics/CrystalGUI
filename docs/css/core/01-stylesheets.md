---
title: "Stylesheets: add them to your app and split them up"
description: Connect CSS files to your app, see changes while the game runs, and share one file of styles between several apps.
sidebar_position: 2
kind: lesson
---

# Stylesheets: add them to your app and split them up

<!-- remake: python tools/studio/studio.py take css/core/01-stylesheets -->

The [starter quest board](00-starter-quest-board.md) keeps all its CSS in one file, `quest.css`. That's fine for one board.
But say you build a shop next, and you want its buttons to be these same gold buttons. You could copy the rules across.
Then one day you make the buttons thick and glossy, in one of the two files, and your shop and your board no longer match.

A **stylesheet** is a text file of CSS rules, and **an app can use as many as you like.** In this lesson, you'll change the
board while the game is running, then move its buttons into a file of their own that any app can read. Here's the board at
the end. Its buttons are thick, glossy and go *down* when you press them. All of that comes from the shared file, and only their
width is the board's own:

<img src="../../../images/css/core/01-stylesheets/finished.webp" alt="A clip of both quest panels at the end of the lesson. The Accept buttons are thick golden pills, lighter at the top, with a dark edge under them. The pointer presses one, and it sinks onto its edge and springs back" width="880">

**Get ready to:**

- find the line of Java that connects a stylesheet, and change a colour without restarting the game
- split a stylesheet into two files with `@import`
- change a shared style in one place, and override it in another
- give a whole app a new look with one line

---

## Where you'd use it

Any app that should look like your other ones. These four are different apps, and all of them read the same `buttons.css`.
Change the gold in that file, and every button in the game changes:

<p><img src="../../../images/css/core/01-stylesheets/make.webp" alt="Four small game windows: a shop selling a potion, a party invite, a daily reward and a question about leaving a dungeon. They look different, but every button in them has the same round shape, and all but one are the same gold" width="880"></p>

- **A shop:** its own stylesheet puts the potion beside its price.
- **A party invite:** a purple card, with the same button.
- **A daily reward:** a wide banner.
- **A question:** two buttons, and only the second one changes the shared colours.

<details>
<summary>The CSS for these</summary>

**`buttons.css`, the same for all four**

```css
.btn {
    padding: 6px 18px;
    border: 2px solid #fff0b8; border-radius: 18px;
    background: linear-gradient(to bottom, #ffe08a, #e0962a); box-shadow: 0 5px 0 #8a5212;
}
.btn text {
    color: #2b1d0c;
    font-size: 16px; font-weight: bold;
}
```

**A shop**

```css
.card {
    width: 240px;
    flex-direction: row; align-items: center; gap: 14px;
    padding: 14px;
    border-radius: 16px; background: #1d2431;
}
.side { gap: 6px; align-items: flex-start; }
.icon { font-size: 58px; }
.name { font-weight: bold; }
.cost { color: #7be08a; }
```

**A party invite**

```css
.card {
    width: 220px;
    align-items: center; gap: 10px;
    padding: 14px;
    border-radius: 16px; background: #4b3a73;
}
.icon { font-size: 50px; }
.name { font-size: 16px; }
```

**A daily reward**

```css
.card {
    width: 250px;
    flex-direction: row; align-items: center; justify-content: space-between;
    padding: 22px 14px;
    border-radius: 16px; background: #2f6f5d;
}
.name { font-size: 22px; font-weight: bold; }
.icon { font-size: 44px; }
```

**A question**

```css
.card {
    width: 230px;
    align-items: center; gap: 16px;
    padding: 20px 14px;
    border-radius: 16px; background: #1d2431;
}
.name { font-size: 18px; font-weight: bold; }
.row { flex-direction: row; gap: 12px; }
.no {
    border-color: #ffb3b3; background: linear-gradient(to bottom, #ff8f8f, #c94a4a);
    box-shadow: 0 5px 0 #6b1f1f;
}
```

</details>

---

## How a stylesheet gets onto your app

The starter already has a stylesheet. It takes two pieces: the CSS file, and one line of Java that connects it. The file
is `src/main/resources/assets/wolfquest/ui/styles/quest.css`, and the line is in `WolfQuest.java`, where the app is set up:

```java
    public static final ApplicationKind APP = ApplicationKind.define("wolfquest:quest")
            .title("Wolf quest")
            .window(w -> w.size(800, 480))
            .sheet("wolfquest:quest")        // this connects your CSS file
            .routes(r -> r.page("main", app -> new QuestPage()))
            .start("main")
            .build();
```

`.sheet("wolfquest:quest")` says *use `quest.css`, from `wolfquest`'s assets, for every page of this app*. **To add one to
your own app**, put a CSS file in your mod's `ui/styles` folder, and write a `.sheet(...)` line like this one.

Think of the decorator from the Introduction. A stylesheet is the list you hand them. `.sheet(...)` is you handing it
over. A list that's still in your pocket changes nothing, however good it is.

---

## What you need

- **[Introduction to CSS](../introduction/01-introduction-to-css.md), finished.**
- **A fresh copy of [the starter quest board](00-starter-quest-board.md),** open in your editor.
- **`src/main/resources/assets/wolfquest/ui/styles/quest.css`,** and the game's log where you can see it. You won't
  touch the Java.

---

## See changes while the game runs

### 1. Change a colour without restarting

Finding the right gold takes a few tries, and you don't want to restart Minecraft for each one. **You don't have to.**
When you start the game from your project, CrystalGUI watches your CSS files, and reads one again whenever you save it.
That's called **live reload**.

1. **Start the game from your project,** such as with `runClient` in Gradle, and open a world.
2. Press **left Alt** to show CrystalGUI's desktop. On CrystalGUI's taskbar, press **Start**, the button with a *C* and a
   gem on it. That opens the launcher, which lists the apps you can open. Choose **Wolf quest**.
3. Leave that window open. In `quest.css`, in the `#heading` rule, change `#ffd257` to `lightgreen`, then save the file.

**You should see:** *Wolf quests* turns light green as soon as you save, and the game's log says
`CrystalGUI hot reload: wolfquest:ui/styles/quest.css`:

<img src="../../../images/css/core/01-stylesheets/live-reload.webp" alt="Two copies of the starter quest board. On the left, labelled color: #ffd257, the heading Wolf quests is gold. On the right, labelled color: lightgreen, the same heading is light green, and nothing else has changed" width="880">

**If you don't:**

- **The board has no dark brown background, and its text isn't gold:** look in the game's log for
  `StyleSheetRegistry: no stylesheet found for 'wolfquest:quest'`. If that message is there, check the CSS file's
  folders and name, then close the window and open it again.
- **The heading stays gold, and there's no `hot reload` message:** check that you changed `quest.css` in
  `src/main/resources`, not a copy in a folder such as `build`. [How live reload works](#how-live-reload-works) has more
  to check.
- **There's a `hot reload` message, but the heading stays gold:** CrystalGUI has read the file, so check the line you
  changed. It needs a colon after `color`, and a semicolon at the end.

Change it back to `#ffd257`, and save again. From now on, save after every change and watch the window.

---

## Give the buttons a file of their own

A recipe for a pie says *make the pastry on page 12*. It doesn't print the pastry recipe again. When you get to that line,
you turn to page 12, do what it says, and come back. CSS has a line like that, and it's called **`@import`**.

### 2. Move the rules out

First, the file to read. In the same folder as `quest.css`, make a new file called `buttons.css`. **Cut** the four rules
for the **Accept** button out of `quest.css`, from `.accept {` to the end of `.accept:focus-visible`, and paste them in:

```css
.accept {
    width: 112px;
    height: 40px;
    border: 1px solid #ffe08a;
    border-radius: 8px;
    background: #d9a93f;
    color: #2b1d0c;
    font-weight: bold;
    transition: background 0.2s ease-out;
}

.accept:hover {
    background: #f0c865;
}

.accept:active {
    background: #b8862b;
}

.accept:focus-visible {
    outline: 2px solid #f4e9d8;
    outline-offset: 2px;
}
```

Save both files.

**You should see:** the **Accept** buttons lose their gold, and go back to how CrystalGUI draws a button by default.
**That's right for now.** Your Java connects one stylesheet to the app, `quest.css`. A file sitting next to it isn't read
by anybody until something points at it.

<img src="../../../images/css/core/01-stylesheets/step-2.webp" alt="The bottom row of Feed the wolves up close. The Accept button is plain: grey, with light grey letters and small round corners, and none of the gold" width="880">

**If you don't:** if the buttons are still gold, the rules are still in `quest.css`. You've copied them where this step
needs them cut.

### 3. Read them back in

Add this as the **very first line** of `quest.css`, above everything, and save:

```css
@import "wolfquest:ui/styles/buttons.css";

/* The quest board's styles */

.board {
    padding: 24px;
    gap: 12px;
    background: #140f0a;
    color: #f4e9d8;
}
```

Only the first line is new. It says *read `buttons.css`, and use its rules as if they were written here*. Here's the
address in pieces:

```text
"wolfquest:ui/styles/buttons.css"
 └───┬───┘ └────────┬──────────┘
  whose it is    where it is, inside that mod's assets folder
```

`wolfquest` is your mod's id, so this is `src/main/resources/assets/wolfquest/ui/styles/buttons.css`. It's how Minecraft
names its own files too. `@import` is an **at-rule**: a line that starts with `@` is an instruction about the stylesheet
itself, not a style for some elements.

**You should see:** the buttons are gold again, exactly as they started.

**If you don't:** search the game's log for `@import`.

- **`no such file`** means the address is wrong. Check the file's name and folder against the line.
- **`it applies only before every other rule`** means there's a rule above your `@import`. Move the line to the top. CSS
  wants to know everything it's reading before it starts on your own rules.

### 4. Change the shared file

Here's what the split is for. Leave `quest.css` alone, and make the buttons in `buttons.css` worth sharing. Right now they're
flat. Let's give them something to press. Change these three rules:

```css
.accept {
    width: 112px;
    height: 40px;
    border: 2px solid #fff0b8;
    border-radius: 20px;
    background: linear-gradient(to bottom, #ffe08a, #e0962a);
    box-shadow: 0 6px 0 #8a5212;
    color: #2b1d0c;
    font-weight: bold;
    transition: all 0.1s ease-out;
}

.accept:hover {
    background: linear-gradient(to bottom, #fff0b8, #f2ae45);
}

.accept:active {
    box-shadow: 0 1px 0 #8a5212;
    transform: translateY(5px);
}
```

| Line | What it does |
|---|---|
| `linear-gradient(...)` | light at the top, darker at the bottom, as if a lamp were above it |
| `box-shadow: 0 6px 0` | a hard dark edge, `6px` deep, so the button looks thick |
| in `:active`, `translateY(5px)` with a `1px` shadow | while it's pressed, the button goes down `5px` and its edge nearly disappears. That's the push |

Save `buttons.css`.

**You should see:** both buttons turn into fat golden pills, straight away. **Press one and hold it: it goes down.** CrystalGUI
knows `quest.css` read this file, so saving either one updates the board. A shop that imported the same file would have these
buttons too.

<img src="../../../images/css/core/01-stylesheets/step-4.webp" alt="A clip of Feed the wolves up close. The Accept button is a thick golden pill with a dark edge under it. The pointer presses it, and it sinks down onto its edge, then springs back" width="880">

**If you don't:** check that you changed the rules in `buttons.css`. If the button doesn't go down, look at the last one, `:active`.

### 5. Disagree with it, in your own file

A shared file won't always be right for one app. Suppose the board's buttons should be wider than everybody else's. Add
this to the **end** of `quest.css`:

```css
.accept {
    width: 150px;
}
```

Now two files set the width of the same button: `112px` over there, `150px` here. Guess which wins, then save.

**You should see:** wider buttons. **Imported rules count as if they were typed where the `@import` is,** and that's the
top of the file. So your rule is the lower of the two, and when two rules are otherwise even, the lower one wins.

<img src="../../../images/css/core/01-stylesheets/step-5.webp" alt="The bottom row of Feed the wolves up close. The thick golden button is wider than before" width="880">

**If you don't:** check that the rule is in `quest.css` and not in `buttons.css`.

That's a shared stylesheet you can still argue with. **Put what your apps agree on in one file, and what's different about
each one in its own.**

---

## Shorter addresses

An address without a mod's id in front **starts from the folder the stylesheet is in**. `quest.css` is in
`assets/wolfquest/ui/styles/`, so from there:

| You write | The file that's read |
|---|---|
| `"buttons.css"` | `assets/wolfquest/ui/styles/buttons.css`, next to it |
| `"shared/buttons.css"` | `assets/wolfquest/ui/styles/shared/buttons.css`, in a folder next to it |
| `"../../textures/gui/paw.png"` | `assets/wolfquest/textures/gui/paw.png`. Each `../` goes up one folder |

Pictures have addresses in the same form, inside `url(...)`, as in
`background-image: url("minecraft:textures/item/bone.png");`. [url()](../reference/values/url.md) has every kind, and
[@import](../reference/at-rules/import.md) has the rest of what an import can do.

---

## Three other ways to add a stylesheet

| You want to | Use |
|---|---|
| have one CSS file bring in another | `@import`, as you did above |
| list several files for one app, in your Java | `.sheet(...)` with more than one name |
| add a file only while one page is on the screen | `addStylesheet(...)` |
| use a ready-made look | an [optional stylesheet](#optional-stylesheets) |

### List several in `.sheet(...)`

This connects the same two files without the `@import` line:

```java
            .sheet("wolfquest:buttons", "wolfquest:quest")
```

**When two rules have the same selector, the one in the last stylesheet in the list wins.** So put what every page shares
first, and your own page after it. Java only changes when the game starts, so you'd restart after this.

When the selectors are different, the order doesn't always decide.
[Lesson 6, The cascade: decide which rule wins](06-cascade.md) explains what else does.

### Add a stylesheet in Java

A page can also add a stylesheet while it's on the screen, and remove it afterwards. You need this if you use
`.content(...)` to show a page that's a Java class, such as `QuestPage`. It's also useful when only one page needs a
stylesheet.

In `src/main/java/com/example/wolfquest/QuestPage.java`, add these imports:

```java
import com.crystalgui.style.StyleEngine;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.style.sheet.StyleSheetRegistry;
```

Then add this to the end of the constructor, below `append(...)`:

```java
        whileConnected(() -> {
            StyleSheet sheet = StyleSheetRegistry.of("wolfquest:quest");
            StyleEngine styles = document().styles();
            styles.addStylesheet(sheet);                       // when the page opens
            return () -> styles.removeStylesheet(sheet);       // when it closes
        });
```

Now remove the `.sheet(...)` line from `WolfQuest.java`, and restart the game. The window looks the same as before, and live
reload still works.

- **`whileConnected(...)`** runs the first part when the page joins the app's window. When the page leaves, it runs the
  part after `return`.
- **`StyleSheetRegistry.of(...)`** finds the file in the same way as `.sheet(...)`, with the same kind of name.
- **`document()`** is the app's own document, which holds every element in the app. Its stylesheets can style all of
  them, even though this page added one. To style only this page, see [Lesson 12, Scoped styles: change only one part of your app](12-scoped-styles.md).

> [!WARNING]
> **Only add a stylesheet from one place at a time.** `removeStylesheet(sheet)` removes it from the whole app, even if
> `.sheet(...)` or another page added it too.

### Change a stylesheet with a resource pack

Players and modpack makers can replace your stylesheet without changing your mod. In the resource pack, they put their
own file at the same path, `assets/wolfquest/ui/styles/quest.css`. Their file replaces your **whole** file, so it also
needs any of your rules that they want to keep.

In a game that you start from your project, CrystalGUI uses the file in your project instead of the one in the resource
pack. To test a resource pack, use your mod's jar in a normal game.

---

## Optional stylesheets

CrystalGUI comes with two stylesheets that your app only uses if you ask for them. **`crystalgui:ore` gives every control
Minecraft's own look**, with its pictures and its font. These are the same controls with the same Java, without it and with
it:

<img src="../../../images/css/core/01-stylesheets/ore.webp" alt="The same five controls twice: a button, a text box, a checkbox, a switch and a slider. On the left they have CrystalGUI's flat dark look. On the right, with Ore, they're drawn with Minecraft's stone and wood pictures, and its pixel font" width="880">

To use it, put its name in `.sheet(...)`, **before your own stylesheet**:

```java
            .sheet("crystalgui:ore", "wolfquest:quest")        // your own stylesheet goes last
```

**Your own rules always win over Ore's**, even if Ore's selector is more specific. Ore keeps its rules in
[layers](../reference/at-rules/layers.md), and a rule that isn't in a layer wins over every rule that is. If you put your
own rules in layers too, the last layer wins. That's why your stylesheet goes last.

### Ore

Ore uses pictures instead of flat colours for buttons, dropdowns, text fields, checkboxes, switches, sliders, tabs,
scrollbars and the dividers in a `SplitView`. It also makes these changes:

- **Every element uses the Minecraft font that comes with CrystalGraphics,** the mod that CrystalGUI uses to draw
  everything. Its `font-size` is `20px`. All text is `2px` lower than usual. Ore gives every element its own
  `font-family`, so elements don't inherit one from their container. To use another font, give it to the text itself.
- **Buttons, dropdowns, text fields, switches, sliders and tabs have square corners,** because any round corners are
  part of their pictures.
- **Some sizes are different:** text fields and switches are `28px` tall, and tabs are `36px` tall.
- **Some small controls keep their built-in look,** because Ore's wouldn't fit. These include the buttons in a window's
  title bar, and the text fields and dropdowns beside a port in a `GraphView`.
- **The class `panel` has styles too:** a picture for its background, a `gap` of `8px`, and `10px` of padding, except
  for `14px` at the bottom. Any of your own elements with the class `panel` get these styles too, except for properties
  you set in your own `.panel` rule. Your quest board's `.panel` rule already sets its `gap`, `padding` and
  `background`, so its panels keep your own.

**Ore has its own rules for states,** such as `button:hover`, and your rules win over those too. If your `.accept` rule
changes a button's `background`, the button looks the same when players point at it. To change it then as well, add a rule
of your own for `.accept:hover`.

### Decorations

In apps with an editor and a list of files, CrystalGUI can give a file or its tab a class, such as when the file has an
error. This stylesheet gives each of these classes a text colour:

`decoration-modified`, `decoration-added`, `decoration-deleted`, `decoration-renamed`, `decoration-untracked`,
`decoration-conflict`, `decoration-ignored`, `decoration-error`, `decoration-warning`, `decoration-info`,
`decoration-dirty`, `decoration-readonly` and `decoration-running`.

It also draws a line through text with the class `decoration-deleted`. **You don't need to add these classes yourself.**
CrystalGUI adds them, and this stylesheet only chooses how they look.

---

## How it all works

### How CrystalGUI finds the file

`.sheet("wolfquest:quest")` connects the stylesheet. It gives CrystalGUI the file's name in two parts, with a colon
between them:

- **`wolfquest`** is a folder inside `assets`. It's normally your mod's id.
- **`quest`** is the CSS file's name, without `.css`. CrystalGUI always looks in the `ui/styles` folder.

You can also put your stylesheets in folders of their own:

| In your Java | The file, inside `src/main/resources` |
|---|---|
| `.sheet("wolfquest:quest")` | `assets/wolfquest/ui/styles/quest.css` |
| `.sheet("wolfquest:shop/prices")` | `assets/wolfquest/ui/styles/shop/prices.css` |

Use only lowercase letters, numbers, `_` and `-` in the names of your folders and CSS files. Some Minecraft versions
can't find files with capital letters or spaces in their names.

**Don't mix this up with the name in `define("wolfquest:quest")`.** That's the app's unique name, and it doesn't choose
a file. On the starter board the two names happen to be the same, but they do different jobs, so they don't have to
match.

### How live reload works

When you start the game **from your project**, CrystalGUI finds your project's own `src/main/resources` folder, and
watches the `assets` folder inside it. You don't have to turn anything on. When you save a CSS file that's in use,
CrystalGUI reads it again. Every open window that uses the file then changes.

- **This works in normal Gradle, IntelliJ, Eclipse and VS Code projects.** The game's log says which folders CrystalGUI
  is watching, in messages that start with `[hot reload] watching`. If none of them has your `assets` folder, add
  `-Dcrystalgraphics.resourceOverrideDirs=` to the JVM arguments you start the game with. Straight after the `=`, put
  the full path of your `src/main/resources` folder. Then restart the game.
- **If there's a mistake in a rule, CrystalGUI can skip part or all of that rule.** The log normally says what it
  skipped. If you leave out a `}`, CrystalGUI can skip the next rule too.
- **Live reload is for CSS, not Java.** If you change a Java file, including its `.sheet(...)` line, restart the game.

**A normal game doesn't have live reload.** There, CrystalGUI reads every stylesheet again when Minecraft reloads its
resources. Minecraft does that when you change resource packs. You can also do it yourself: go back to the game, with no
menus or windows open, then hold **F3** and press **T**. The log then says how many stylesheets CrystalGUI read, in a
message that starts with `CrystalGUI resource reload:`.

---

## Try it yourself

The search box and the status strip share a look too. Move the starter's `textfield` rule into a new file called
`inputs.css`, and have `quest.css` read it as well. Then make the search box's corners completely round, **without
opening `quest.css` again**.

<details>
<summary>The answer</summary>

Make `inputs.css` beside `buttons.css`, with the `textfield` rule cut out of `quest.css` and its `border-radius` changed:

```css
textfield {
    padding: 6px;
    border: 1px solid #5c4526;
    border-radius: 20px;
    background: #1b140e;
    color: #f4e9d8;
}
```

Then read it in, at the top of `quest.css`. Both `@import` lines go before every rule:

```text
@import "wolfquest:ui/styles/buttons.css";
@import "wolfquest:ui/styles/inputs.css";
```

**You should see:** the search box with round ends, like the buttons.

**If you don't:** if the search box turned grey, `inputs.css` isn't being read. Search the log for `@import`.

</details>

---

## The finished files

The starter with every step of this lesson in it. There are two stylesheets now. The whole mod is in
[01-stylesheets](../../../examples/css/core/01-stylesheets/).

<details>
<summary><code>src/main/resources/assets/wolfquest/ui/styles/quest.css</code></summary>

```css
@import "wolfquest:ui/styles/buttons.css";

/* The quest board's styles */

.board {
    padding: 24px;
    gap: 12px;
    background: #140f0a;
    color: #f4e9d8;
}

#heading {
    color: #ffd257;
    font-size: 32px;
    font-weight: bold;
}

#quests {
    flex-direction: row;
    gap: 12px;
}

.title {
    color: #ffd257;
    font-size: 22px;
    font-weight: bold;
}

.panel {
    flex-grow: 1;
    padding: 16px;
    border: 2px solid #c9a15a;
    border-radius: 14px;
    gap: 10px;
    background: #2b2118;
}

.bottom {
    flex-direction: row;
    align-items: center;
    gap: 12px;
    padding: 10px;
    border: 1px solid #5c4526;
    border-radius: 10px;
    background: #1b140e;
}

.item {
    width: 48px;
    height: 48px;
    padding: 7px;
    border: 1px solid #c9a15a;
    border-radius: 8px;
    background: #3d2e20;
}

.words {
    flex-grow: 1;
}

.reward-label {
    color: #b8a88f;
    font-size: 14px;
}

.item-name {
    color: #7be08a;
}

.bottom:hover .item {
    border: 1px solid #ffe08a;
    background: #5a4430;
}

.options {
    flex-direction: row;
    align-items: center;
    gap: 16px;
}

.search {
    flex-grow: 1;
}

textfield {
    padding: 6px;
    border: 1px solid #5c4526;
    border-radius: 8px;
    background: #1b140e;
    color: #f4e9d8;
}

.status {
    gap: 8px;
    padding: 12px;
    border: 1px solid #5c4526;
    border-radius: 10px;
    background: #1b140e;
}

.status-row {
    flex-direction: row;
    align-items: center;
}

.status-label {
    flex-grow: 1;
    color: #b8a88f;
    font-size: 14px;
}

.count {
    color: #ffd257;
    font-size: 14px;
    font-weight: bold;
}

.bar {
    height: 10px;
    border: 1px solid #5c4526;
    border-radius: 5px;
    background: #2b2118;
}

.progress {
    width: 0%;
    height: 100%;
    border-radius: 5px;
    background: #ffd257;
    transition: width 0.5s ease-out;
}

.note {
    color: #b8a88f;
    font-size: 14px;
}

.accept {
    width: 150px;
}
```

</details>

<details>
<summary><code>src/main/resources/assets/wolfquest/ui/styles/buttons.css</code></summary>

```css
.accept {
    width: 112px;
    height: 40px;
    border: 2px solid #fff0b8;
    border-radius: 20px;
    background: linear-gradient(to bottom, #ffe08a, #e0962a);
    box-shadow: 0 6px 0 #8a5212;
    color: #2b1d0c;
    font-weight: bold;
    transition: all 0.1s ease-out;
}

.accept:hover {
    background: linear-gradient(to bottom, #fff0b8, #f2ae45);
}

.accept:active {
    box-shadow: 0 1px 0 #8a5212;
    transform: translateY(5px);
}

.accept:focus-visible {
    outline: 2px solid #f4e9d8;
    outline-offset: 2px;
}
```

</details>

---

## You can now

- connect a stylesheet to your app, and change it while the game is running
- keep styles that several apps share in one file, and read them in with `@import`
- override a shared style for one app, from that app's own stylesheet
- give an app Minecraft's look with Ore

---

## Next

Once you save a file and nothing happens, you need to know why. [Lesson 2: Find and fix mistakes in your
CSS](02-find-and-fix-mistakes.md) breaks a rule on purpose, then finds out from the game's log what CrystalGUI did with it.
It starts from a fresh copy of the starter.
