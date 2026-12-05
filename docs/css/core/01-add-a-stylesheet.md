---
title: Add a stylesheet and see changes live
description: Connect a CSS file to your app, then change how the app looks while the game is running.
sidebar_position: 1
kind: task
---

# Add a stylesheet and see changes live

<!-- remake: python tools/studio/studio.py take css/core/01-add-a-stylesheet -->

A **stylesheet** is a text file of CSS **rules**. Each rule says how some of your elements should look, such as *make
the title gold*. You connect the stylesheet to your app once. After that, you can change a colour in the file and save
it while the game is running, and your app's open window changes too. This is called **live reload**.

Here's the starter quest board with the game running. On the left, its heading is gold. On the right, the heading's
colour has been changed to `lightgreen` in the stylesheet, and the file saved:

<img src="../../../images/css/core/01-add-a-stylesheet/live-reload.webp" alt="Two copies of the starter quest board. On the left, labelled color: #ffd257, the heading Wolf quests is gold. On the right, labelled color: lightgreen, the same heading is light green, and nothing else has changed" width="880">

Use a stylesheet when you want to choose your app's colours, sizes and layout. Live reload makes it quicker to find the
ones that look right, because you don't have to restart the game to see each change.

---

## What you need

- **[Introduction to CSS](../introduction/01-introduction-to-css.md), finished.** You'll use types, classes, ids,
  colours and sizes.
- **A fresh copy of [the starter quest board](00-get-the-starter-quest-board.md).** This page uses its stylesheet, and
  adds a second one in [Use more than one stylesheet](#use-more-than-one-stylesheet).

---

## The whole example

The starter quest board already has a stylesheet. It takes two pieces: the CSS file, and one line of Java that connects
it to the app.

The CSS file is `src/main/resources/assets/wolfquest/ui/styles/quest.css`. Its first rules style the board and its
heading:

```css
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
```

The line that connects it is in `src/main/java/com/example/wolfquest/WolfQuest.java`, where the app is set up:

```java
    public static final ApplicationKind APP = ApplicationKind.define("wolfquest:quest")
            .title("Wolf quest")
            .window(w -> w.size(800, 480))
            .sheet("wolfquest:quest")        // this connects your CSS file
            .routes(r -> r.page("main", app -> new QuestPage()))
            .start("main")
            .build();
```

`.sheet("wolfquest:quest")` tells CrystalGUI to use `quest.css` for this app. [How CrystalGUI finds the
file](#how-crystalgui-finds-the-file) explains how that name leads to the file. **To add a stylesheet to your own
app**, put your CSS file in your mod's `ui/styles` folder, and add a `.sheet(...)` line like this one.

Now see it change:

1. **Start the game from your project,** such as with `runClient` in Gradle, and open a world.
2. Press **left Alt** to show CrystalGUI's desktop. On CrystalGUI's taskbar, press **Start**, the button with a *C* and
   a gem on it. That opens the launcher, which lists the apps you can open. Choose **Wolf quest**.
3. Leave that window open. In `quest.css`, in the `#heading` rule, change `#ffd257` to `lightgreen`, then save the file.

**You should see:** the board, with *Wolf quests* in big gold letters at the top. When you save the file, *Wolf quests*
turns light green, and the game's log says `CrystalGUI hot reload: wolfquest:ui/styles/quest.css`. Change it back to
`#ffd257`, and save again.

**If you don't:**

- **The board has no dark brown background, and its text isn't gold:** look in the game's log for
  `StyleSheetRegistry: no stylesheet found for 'wolfquest:quest'`. If that message is there, check the CSS file's
  folders and name, then close the window and open it again. If it isn't, check that `QuestPage.java` is the starter's.
- **The heading stays gold after you save, and there's no `hot reload` message:** check that you changed `quest.css` in
  `src/main/resources`, not a copy in a folder such as `build`. [How live reload works](#how-live-reload-works) has more
  to check.
- **There's a `hot reload` message, but the heading stays gold:** CrystalGUI has read the file, so check the line you
  changed. It needs a colon after `color`, and a semicolon at the end.
- **The app isn't in the launcher:** check the file in `META-INF/services`. It has to say
  `com.example.wolfquest.WolfQuestPlugin`. Then restart the game.

---

## How it works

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

### What the stylesheet changes

The stylesheet works on **every page in this app**, but not on other apps. `.board` chooses the page, because
`QuestPage.java` gives it that class with `addClass("board")`. `#heading` chooses the heading, because `QuestPage.java`
gives it that id with `setId("heading")`. To find out more, see [Lesson 2: Use selectors to choose which elements your CSS changes](02-choose-elements-with-selectors.md).

> [!WARNING]
> Show your pages with `.routes(...)`, as `WolfQuest.java` does. At the moment, if you use `.content(...)` to show a
> page that's a Java class, such as `QuestPage`, CrystalGUI doesn't load the stylesheet from `.sheet(...)`. You can
> still [add it in Java](#add-a-stylesheet-in-java).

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

## Variations

Each variation starts from the example above.

### Use more than one stylesheet

A big app is easier to change when its CSS is in several files. For example, the rules that every page uses could have a
file of their own, called `shared.css`. Below, the rule for `text` works on every page. The rule for `.board` is only
there to show what happens when two files disagree. Put both rules in
`src/main/resources/assets/wolfquest/ui/styles/shared.css`:

```css
.board {
    background: darkgreen;
}

text {
    font-weight: bold;
}
```

Now connect it too. In `WolfQuest.java`, add its name before `"wolfquest:quest"`, with a comma between them. Then
restart the game and open **Wolf quest** again:

```java
            .sheet("wolfquest:shared", "wolfquest:quest")
```

**You should see:** the text that `QuestPage.java` makes is all bold now, because of the rule for `text` in
`shared.css`. You'll notice it most in the details under each title, and in *Quests accepted*. But the board's
background is still dark brown, not dark green.

Here's the *Feed the wolves* panel up close. On the left, with only `quest.css`. On the right, with `shared.css` listed
first: its details, *Reward* and *Emeralds* are bold, and the board around the panel is still dark brown:

<img src="../../../images/css/core/01-add-a-stylesheet/two-stylesheets.webp" alt="The Feed the wolves panel twice. On the left, labelled quest.css, its details are in normal letters. On the right, labelled shared.css, then quest.css, the details, Reward and Emeralds are bold, and the board behind the panel is the same dark brown" width="880">

**If you don't:** if the details aren't bold, look in the game's log for
`StyleSheetRegistry: no stylesheet found for 'wolfquest:shared'`. If it's there, check that `shared.css` is in the same
folder as `quest.css`.

The background stays brown because both files have a rule for `.board`, and the rules disagree about `background`.
**When two rules have the same selector, the one in the last stylesheet in the list wins.** Here, that's `quest.css`. So put the styles that every page uses first, and the styles for one page after them. You can now delete
the `.board` rule from `shared.css`.

When the selectors are different, the order doesn't always decide.
[Lesson 4: Use the cascade to fix CSS rules that disagree](04-fix-conflicting-rules-with-the-cascade.md) explains what else does.

To use the same rules in several apps, add the same stylesheet to each app.

> [!TIP]
> **A stylesheet can also bring in another one itself,** with a line called `@import`. Put `@import url("shared.css");`
> at the top of `quest.css`, before its rules, and your Java only has to name `"wolfquest:quest"`. It works like listing
> `shared.css` first. [url()](../reference/values/url.md) says how to write where the other file is.

> [!TIP]
> **Your stylesheets can share CSS variables.** A **CSS variable** is a name you give to a value, such as `--gold` for a
> colour. If you set it in a rule for `:root`, all of your app's stylesheets can use it. [Use CSS variables to reuse
> colours and sizes](09-reuse-colours-and-sizes-with-variables.md) shows how.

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
  them, even though this page added one. To style only this page, see [Lesson 8: Use scoped styles to change only one element and its contents](08-style-one-element-and-its-contents-with-scoped-styles.md).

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

## Related guides

- [Optional stylesheets](03-change-the-built-in-styles.md#optional-stylesheets) lists the ones that come with
  CrystalGUI. One of them is Ore, which uses pictures for buttons and other controls, and a Minecraft font for all text.
- [Lesson 2: Use selectors to choose which elements your CSS changes](02-choose-elements-with-selectors.md) shows how to choose
  exactly the elements you want.
- [Lesson 4: Use the cascade to fix CSS rules that disagree](04-fix-conflicting-rules-with-the-cascade.md) explains which rule
  wins, including when the rules are in different stylesheets.
- [Lesson 9: Use CSS variables to reuse colours and sizes](09-reuse-colours-and-sizes-with-variables.md) shows how to use the same
  values in many rules.
- [Lesson 8: Use scoped styles to change only one element and its contents](08-style-one-element-and-its-contents-with-scoped-styles.md) shows how to stop a stylesheet from changing
  other elements.
- [When styles go wrong](../styling/when-it-goes-wrong.md) helps when a change doesn't show up.
- [Lesson 3: Use your own rules to change CrystalGUI's built-in styles](03-change-the-built-in-styles.md) explains why elements
  already have colours and sizes before you add a stylesheet, and shows how to change them.
- [Element types](../reference/element-types.md) lists the elements you can use, and their names in CSS.
