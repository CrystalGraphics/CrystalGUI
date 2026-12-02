---
title: Add a stylesheet and see changes live
description: Connect a CSS file to your app, then change how the app looks while the game is running.
sidebar_position: 1
kind: task
---

# Add a stylesheet and see changes live

A **stylesheet** is a text file of CSS **rules**. Each rule says how some of your elements should look, such as *make
the title gold*. You connect the stylesheet to your app once. After that, you can change a colour in the file and save
it while the game is running, and your app's open window changes too. This is called **live reload**.

Use a stylesheet when you want to choose your app's colours, sizes and layout. Live reload makes it quicker to find the
ones that look right, because you don't have to restart the game to see each change.

---

## What you need

- **A Minecraft mod that uses CrystalGUI.** [Add it to your mod](../../CGUI_SETUP.md#one-version) if you haven't yet.
  You only need the *One version* section. [The CSS home page](../README.md) says which version of CrystalGUI these
  pages need.
- **The basics of CSS.** You'll use types, classes, colours and sizes. If any of those are new, start with
  [Introduction to CSS](../introduction/1-introduction-to-css.md).

---

## The whole example

This makes a small *Welcome back* window, with a stylesheet that you can change while the window is open. **Do you
already have an app that shows its pages with `.routes(...)`?** Use that app instead. You only need a CSS file and the
`.sheet(...)` line. [How CrystalGUI finds the file](#how-crystalgui-finds-the-file) shows how to write that line for
your own mod.

Put the styles in `src/main/resources/assets/mymod/ui/styles/welcome.css`:

```css
.welcome-page {
    padding: 24px;
    gap: 10px;
    color: #f4e9d8;
    background: #2b2118;
}

.welcome-page .title {
    color: gold;
    font-size: 28px;
}
```

Put the page in `src/main/java/com/example/mymod/WelcomePage.java`:

```java
package com.example.mymod;

import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.text.UIText;

public final class WelcomePage extends UIElement {

    public WelcomePage() {
        addClass("welcome-page");        // CSS can find the page by this name

        UIText title = new UIText("Welcome back");
        title.addClass("title");

        append(title, new UIText("Your wolves missed you."));
    }
}
```

Put the app in `src/main/java/com/example/mymod/MyApp.java`:

```java
package com.example.mymod;

import com.crystalgui.application.ApplicationKind;

public final class MyApp {

    public static final ApplicationKind APP = ApplicationKind.define("mymod:welcome_app")
            .title("Welcome back")
            .window(w -> w.size(420, 240))
            .sheet("mymod:welcome")        // assets/mymod/ui/styles/welcome.css
            .routes(r -> r.page("main", app -> new WelcomePage()))
            .start("main")
            .build();

    private MyApp() {
    }
}
```

List the app in `src/main/java/com/example/mymod/MyPlugin.java`:

```java
package com.example.mymod;

import com.crystalgui.CrystalGuiPlugin;

public final class MyPlugin implements CrystalGuiPlugin {

    @Override
    public void register(Registrar add) {
        add.application(MyApp.APP);
    }
}
```

Add this line to `src/main/resources/META-INF/services/com.crystalgui.CrystalGuiPlugin`, so CrystalGUI can find
`MyPlugin`. If your mod doesn't have that file yet, make it. If it does, keep the lines that are already in it:

```text
com.example.mymod.MyPlugin
```

Now see it change:

1. **Start the game from your project,** such as with `runClient` in Gradle, and open a world.
2. Press **left Alt** to show CrystalGUI's desktop. On CrystalGUI's taskbar, press **Start**, the button with a *C* and
   a gem on it. That opens the launcher, which lists the apps you can open. Choose **Welcome back**.
3. Leave that window open. In `welcome.css`, change `gold` to `lightgreen`, then save the file.

**You should see:** a dark brown window with a big gold title, and cream text below it. When you save the file, the
title turns light green, and the game's log says `CrystalGUI hot reload: mymod:ui/styles/welcome.css`.

**If you don't:**

- **There's no dark brown, and the title isn't gold:** look in the game's log for
  `StyleSheetRegistry: no stylesheet found for 'mymod:welcome'`. If that message is there, check the CSS file's folders
  and name, then close the window and open it again. If it isn't, check the spelling of the two classes in both
  `WelcomePage.java` and `welcome.css`.
- **The title stays gold after you save, and there's no `hot reload` message:** check that you changed `welcome.css` in
  `src/main/resources`, not a copy in a folder such as `build`. [How live reload works](#how-live-reload-works) has more
  to check.
- **There's a `hot reload` message, but the title stays gold:** CrystalGUI has read the file, so check the line you
  changed. It needs a colon after `color`, and a semicolon at the end.
- **The app isn't in the launcher:** check the file in `META-INF/services`. The file's name and the line you added have
  to match the ones above exactly. Then restart the game.

---

## How it works

### How CrystalGUI finds the file

`.sheet("mymod:welcome")` connects the stylesheet. It gives CrystalGUI the file's name in two parts, with a colon
between them:

- **`mymod`** is a folder inside `assets`. It's normally your mod's id.
- **`welcome`** is the CSS file's name, without `.css`. CrystalGUI always looks in the `ui/styles` folder.

You can also put your stylesheets in folders of their own:

| In your Java | The file, inside `src/main/resources` |
|---|---|
| `.sheet("mymod:welcome")` | `assets/mymod/ui/styles/welcome.css` |
| `.sheet("mymod:shop/prices")` | `assets/mymod/ui/styles/shop/prices.css` |

Use only lowercase letters, numbers, `_` and `-` in the names of your folders and CSS files. Some Minecraft versions
can't find files with capital letters or spaces in their names.

**Don't mix this up with the name in `define("mymod:welcome_app")`.** That's the app's unique name, and it doesn't
choose a file. The two names do different jobs, so they don't have to match.

### What the stylesheet changes

The stylesheet works on **every page in this app**, but not on other apps. `.welcome-page` chooses the page, because
`WelcomePage.java` gives it that class. `.welcome-page .title` chooses every element with the class `title` inside the
page. To find out more, see [Use selectors to choose which elements your CSS
changes](02-choose-elements-with-selectors.md).

> [!WARNING]
> Show your pages with `.routes(...)`, as in the example. At the moment, if you use `.content(...)` to show a page
> that's a Java class, such as `WelcomePage`, CrystalGUI doesn't load the stylesheet from `.sheet(...)`. You can still
> [add it in Java](#add-a-stylesheet-in-java).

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
file of their own, called `shared.css`. Below, the rule for `text` works on every page. The rule for `.welcome-page` is
only there to show what happens when two files disagree. Put both rules in
`src/main/resources/assets/mymod/ui/styles/shared.css`:

```css
.welcome-page {
    background: darkgreen;
}

text {
    font-weight: bold;
}
```

Now connect it too. In `src/main/java/com/example/mymod/MyApp.java`, add its name before `"mymod:welcome"`, with a comma
between them. Then restart the game and open **Welcome back** again:

```java
            .sheet("mymod:shared", "mymod:welcome")
```

**You should see:** all the text is bold now, because of the rule for `text` in `shared.css`. But the background is
still dark brown, not dark green.

**If you don't:** if the text isn't bold, look in the game's log for
`StyleSheetRegistry: no stylesheet found for 'mymod:shared'`. If it's there, check that `shared.css` is in the same
folder as `welcome.css`.

The background stays brown because both files have a rule for `.welcome-page`, and the rules disagree about
`background`. **When two rules have the same selector, the one in the last stylesheet in the list wins.** Here, that's
`welcome.css`. So put the styles that every page uses first, and the styles for one page after them. You can now delete
the `.welcome-page` rule from `shared.css`.

When the selectors are different, the order doesn't always decide.
[Use the cascade to fix CSS rules that disagree](04-fix-conflicting-rules-with-the-cascade.md) explains what else does.

To use the same rules in several apps, add the same stylesheet to each app.

> [!TIP]
> **Your stylesheets can share CSS variables.** A **CSS variable** is a name you give to a value, such as `--gold` for a
> colour. If you set it in a rule for `:root`, all of your app's stylesheets can use it. [Use CSS variables to reuse
> colours and sizes](07-reuse-colours-and-sizes-with-variables.md) shows how.

### Add a stylesheet in Java

A page can also add a stylesheet while it's on the screen, and remove it afterwards. You need this if you use
`.content(...)` to show a page that's a Java class, such as `WelcomePage`. It's also useful when only one page needs a
stylesheet.

In `src/main/java/com/example/mymod/WelcomePage.java`, add these imports:

```java
import com.crystalgui.style.StyleEngine;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.style.sheet.StyleSheetRegistry;
```

Then add this to the end of the constructor, below `append(...)`:

```java
        whileConnected(() -> {
            StyleSheet sheet = StyleSheetRegistry.of("mymod:welcome");
            StyleEngine styles = document().styles();
            styles.addStylesheet(sheet);                       // when the page opens
            return () -> styles.removeStylesheet(sheet);       // when it closes
        });
```

Now remove the `.sheet(...)` line from `MyApp.java`, and restart the game. The window looks the same as before, and live
reload still works.

- **`whileConnected(...)`** runs the first part when the page joins the app's window. When the page leaves, it runs the
  part after `return`.
- **`StyleSheetRegistry.of(...)`** finds the file in the same way as `.sheet(...)`, with the same kind of name.
- **`document()`** is the app's own document, which holds every element in the app. Its stylesheets can style all of
  them, even though this page added one. To style only this page, see [Use scoped styles to change only one element and
  its contents](10-style-one-element-and-its-contents-with-scoped-styles.md).

> [!WARNING]
> **Only add a stylesheet from one place at a time.** `removeStylesheet(sheet)` removes it from the whole app, even if
> `.sheet(...)` or another page added it too.

### Change a stylesheet with a resource pack

Players and modpack makers can replace your stylesheet without changing your mod. In the resource pack, they put their
own file at the same path, `assets/mymod/ui/styles/welcome.css`. Their file replaces your **whole** file, so it also
needs any of your rules that they want to keep.

In a game that you start from your project, CrystalGUI uses the file in your project instead of the one in the resource
pack. To test a resource pack, use your mod's jar in a normal game.

---

## Related guides

- [Optional stylesheets](03-change-the-built-in-styles.md#optional-stylesheets) lists the ones that come with
  CrystalGUI. One of them is Ore, which uses pictures for buttons and other controls, and a Minecraft font for all text.
- [Use selectors to choose which elements your CSS changes](02-choose-elements-with-selectors.md) shows how to choose
  exactly the elements you want.
- [Use the cascade to fix CSS rules that disagree](04-fix-conflicting-rules-with-the-cascade.md) explains which rule
  wins, including when the rules are in different stylesheets.
- [Use CSS variables to reuse colours and sizes](07-reuse-colours-and-sizes-with-variables.md) shows how to use the same
  values in many rules.
- [Use scoped styles to change only one element and its
  contents](10-style-one-element-and-its-contents-with-scoped-styles.md) shows how to stop a stylesheet from changing
  other elements.
- [When styles go wrong](../styling/when-it-goes-wrong.md) helps when a change doesn't show up.
- [Use your own rules to change CrystalGUI's built-in styles](03-change-the-built-in-styles.md) explains why elements
  already have colours and sizes before you add a stylesheet, and shows how to change them.
- [Element types](../reference/element-types.md) lists the elements you can use, and their names in CSS.
