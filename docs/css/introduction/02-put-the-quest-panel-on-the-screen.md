---
title: Put the quest panel on the screen
description: Copy the quest panel's Java, open it in the game, and find the name CSS uses for any element.
sidebar_position: 2
kind: lesson
---

# Put the quest panel on the screen

You know how a UI is made: Java makes its elements, and CSS chooses how they look. But there's nothing to decorate yet.
So let's start with Java's half.

This lesson is setup, not CSS. Before anyone can paint the walls, Java has to build the house. You'll copy five files,
then open a window with the quest panel in it. After that, you won't change the Java again.

While you copy, look at **which elements are inside which**, and at **the names Java gives them**. CSS will use both.

This is what you'll open. It looks plain, and that's right, because it doesn't have any of your CSS yet:

<!-- remake: python tools/studio/studio.py take css/introduction/02-put-the-quest-panel-on-the-screen -->

<img src="../../../images/css/introduction/01-introduction-to-css/before-css.webp" alt="The Wolf quest window with four pieces of plain white text, a tiny emerald between the second and third, and a grey Accept button that stretches across the window" width="520">

**Get ready to:**

- copy the Java that makes the quest panel
- open the quest panel in its own window
- find the name that CSS uses for any kind of element

---

## What you need

- **A Minecraft mod that uses CrystalGUI.** [Add it to your mod](../../CGUI_SETUP.md#one-version) if you haven't yet.
  You only need the *One version* section. [The CSS home page](../README.md) says which version of CrystalGUI these
  pages need.
- **Enough Java to add a class to your mod.** You don't need to know any CSS.

---

## 1. Copy the files and open the window

CSS can't decorate a panel that doesn't exist, so these files make one and put it in a window. Keep all the names as
they are. If you do change one, change it in every file that uses it.

**Start with the page.** Put this in `src/main/java/com/example/wolfquest/QuestPage.java`:

```java
package com.example.wolfquest;

import com.crystalgraphics.mc.item.CgItemStack;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.game.ItemView;
import com.crystalgui.widget.text.UIText;

public final class QuestPage extends UIElement {

    public QuestPage() {
        UIText title = new UIText("Feed the wolves");
        title.addClass("title");        // CSS can find it by this name

        UIText details = new UIText("Bring 5 bones to the pack.");
        details.addClass("details");

        ItemView item = new ItemView(CgItemStack.of("minecraft:emerald", 10));
        item.addClass("item");

        UIText rewardLabel = new UIText("Reward");
        rewardLabel.addClass("reward-label");

        UIText itemName = new UIText("Emeralds");
        itemName.addClass("item-name");

        UIElement words = new UIElement();
        words.addClass("words");
        words.append(rewardLabel, itemName);

        Button accept = new Button("Accept");
        accept.setId("accept");

        UIElement bottom = new UIElement();
        bottom.addClass("bottom");
        bottom.append(item, words, accept);

        UIElement panel = new UIElement();
        panel.addClass("panel");
        panel.append(title, details, bottom);

        append(panel);
    }
}
```

This file makes the elements in the picture at the top of this page. `UIText` makes a piece of text, and `Button` makes
a button. A plain `UIElement` makes a **container**, which is any element that holds other elements, like a room in our
house. You can't see a container until CSS gives it a background or a border.

`ItemView` shows a Minecraft item. `CgItemStack.of(...)` says which item, and how many. `minecraft:emerald` is the
emerald's name in Minecraft, so to show another item, use the name you'd type in Minecraft's `/give` command. `ItemView`
only shows the emeralds. It doesn't give them to the player.

The **page** fills the window. It's a container too, so `QuestPage` says `extends UIElement`. `append(...)` puts
elements inside a container. With no name in front of it, as in the last `append`, it puts them inside the page.

`addClass(...)` and `setId(...)` give elements names that CSS can use. A **class** is a name that several elements can
share, and it isn't the same as a Java class. An **id** is a name for only one element. This map shows which elements
are inside which, with their classes and ids:

```text
the page                                      fills the window
└─ panel                 class: panel         the quest panel
   ├─ title              class: title         Feed the wolves
   ├─ details            class: details       Bring 5 bones to the pack.
   └─ bottom             class: bottom        a container for the reward and the button
      ├─ item            class: item          the emerald
      ├─ words           class: words         a container that stays invisible
      │  ├─ rewardLabel  class: reward-label  Reward
      │  └─ itemName     class: item-name     Emeralds
      └─ accept          id: accept           the Accept button
```

Come back to this map whenever you need a class or an id.

Here's the finished panel, with a numbered outline around each element that has a class or an id. You'll never see the
outlines or numbers in the game. They're only here so that you can find each element, even `words`, which stays
invisible. In the list beside the panel, a dot in front of a name means it's a class, and a hash means it's an id:

![The finished quest panel with nine numbered outlines, and a list of their names: 1 .panel, 2 .title, 3 .details, 4 .bottom, 5 .item, 6 .words, 7 .reward-label, 8 .item-name and 9 #accept. Outline 6 goes around Reward and Emeralds, and is listed as an invisible container](../../../images/css/introduction/02-put-the-quest-panel-on-the-screen/panel-map.webp)

**Next, make an app to show the page.** Put this in `src/main/java/com/example/wolfquest/WolfQuest.java`:

```java
package com.example.wolfquest;

import com.crystalgui.application.ApplicationKind;

public final class WolfQuest {

    public static final ApplicationKind APP = ApplicationKind.define("wolfquest:quest")
            .title("Wolf quest")
            .window(w -> w.size(480, 360))
            .sheet("wolfquest:quest")        // this connects your CSS file
            .routes(r -> r.page("main", app -> new QuestPage()))
            .start("main")
            .build();

    private WolfQuest() {
    }
}
```

The line to remember is `.sheet("wolfquest:quest")`, because it connects your stylesheet. `wolfquest` is a folder inside
your mod's `assets` folder, and `quest` is the name of the CSS file, without `.css`. You'll make that file at the end of
this step.

The other lines set up the app. `define` gives the app a unique name, and `build` finishes setting it up. `title` is the
name on its window, and `window` sets the window's size when it first opens. `routes` adds your page to the app and
calls it `main`, and `start` makes `main` the first page that opens.

**Now add the app to CrystalGUI's launcher**, the list where players choose an app to open. Put this in
`src/main/java/com/example/wolfquest/WolfQuestPlugin.java`:

```java
package com.example.wolfquest;

import com.crystalgui.CrystalGuiPlugin;

public final class WolfQuestPlugin implements CrystalGuiPlugin {

    @Override
    public void register(Registrar add) {
        add.application(WolfQuest.APP);
    }
}
```

CrystalGUI calls `register` when the game starts, and `add.application(...)` adds your app to the launcher.

**Tell CrystalGUI to use `WolfQuestPlugin`.** To do that, you put the class's full name, including its package, in a
text file. The file's own name doesn't end in `.txt`. Put this line in
`src/main/resources/META-INF/services/com.crystalgui.CrystalGuiPlugin`. If your mod already has that file, keep the
lines that are in it, and add this one below them:

```text
com.example.wolfquest.WolfQuestPlugin
```

**Finally, make your stylesheet.** Put this in `src/main/resources/assets/wolfquest/ui/styles/quest.css`:

```css
/* The quest panel's styles */
```

That's a **comment**: a note between `/*` and `*/` that CrystalGUI ignores. There are no instructions in the file yet,
so your panel will look like the one at the top of this page. CrystalGUI always looks for stylesheets in `ui/styles`,
and [Stylesheets: add them to your app and split them up](../core/01-stylesheets.md) shows other ways to connect a stylesheet.
**From now on, we'll call this file `quest.css`.**

Now you can open your window:

1. Start the game from your project, and open a world.
2. Press **left Alt** to show CrystalGUI's desktop, where its windows open. If you've changed that key, look for **Show
   Desktop** in Minecraft's controls to see which one you chose.
3. On CrystalGUI's taskbar, press **Start**, the button with a *C* and a gem on it. That opens the launcher, where you
   can choose **Wolf quest**. The other apps in your launcher may be different.

![CrystalGUI's desktop. The Start button is in the middle of the taskbar at the bottom of the screen. Above it, the launcher is open with Wolf quest highlighted](../../../images/css/introduction/02-put-the-quest-panel-on-the-screen/start-menu.webp)

Find the game's **log** too. It's the list of messages the game writes as it runs, and it can show why a change didn't
work. If you start the game from an editor such as IntelliJ, you'll find the log under *Run* in that editor.

**You should see:** a window called *Wolf quest*. From top to bottom, it has *Feed the wolves*, *Bring 5 bones to the
pack.*, a tiny emerald, *Reward* and *Emeralds*. All four pieces of text are white. Below *Emeralds*, the **Accept**
button stretches across the window. The panel that holds all of these is there too, but it has no background or border
yet, so you can't see it. Point at the emerald, and Minecraft's own tooltip appears. You can press **Accept**, but it
won't start a quest, because the Java doesn't connect the button to one.

![The Wolf quest window with four pieces of plain white text, a tiny emerald between the second and third, and a grey Accept button that stretches across the window](../../../images/css/introduction/01-introduction-to-css/before-css.webp)

**If you don't:**

- **Wolf quest isn't in the launcher:** check the text file that names `WolfQuestPlugin`. The file has to be called
  exactly `com.crystalgui.CrystalGuiPlugin`, and have exactly `com.example.wolfquest.WolfQuestPlugin` on its own line.
  Then restart the game.
- **The window is white, and you can't see any text:** CrystalGUI is using its light theme, and you can't see white text
  on a white window. In the next lesson, you'll turn the text gold, then put a dark background behind it.
- **The log says `StyleSheetRegistry: no stylesheet found for 'wolfquest:quest'`:** check the folders and name of
  `quest.css`. Once both are right, close the *Wolf quest* window and open it again.

The house is built, but it isn't decorated yet. Leave the *Wolf quest* window open, because you'll soon see it change.

---

## What is a UIElement?

Before we decorate, CSS needs to know which elements you mean. So let's take a closer look at the ones Java made.

Think about the furniture in our house. Beds and chairs look different and do different jobs, but they're all furniture.
It's the same in your window: text and buttons look different and do different jobs, but they're all elements. In Java,
every element is a **`UIElement`**. Classes such as `UIText` and `Button` extend `UIElement`, and each one adds its own
job. A plain `UIElement`, like your panel, only holds other elements.

On the decorator's list, the word *beds* meant every bed. CSS has a word like that for each kind of element, called its
**type**. Here are some examples, including two that aren't in your panel, `Switch` and `Slider`:

| Java class | What it's for | What it looks like | Its type in CSS |
|---|---|---|---|
| `UIText` | showing a piece of text | ![White text that says Feed the wolves](../../../images/css/introduction/02-put-the-quest-panel-on-the-screen/uitext.webp) | `text` |
| `Button` | a button players can press | ![A dark grey button that says Accept](../../../images/css/introduction/02-put-the-quest-panel-on-the-screen/button.webp) | `button` |
| `ItemView` | showing a Minecraft item | ![An emerald with a small 10 in its bottom-right corner](../../../images/css/introduction/02-put-the-quest-panel-on-the-screen/itemview.webp) | `itemview` |
| `Switch` | a switch players can turn on or off | ![A switch with its round handle on the left, turned off](../../../images/css/introduction/02-put-the-quest-panel-on-the-screen/switch.webp) | `switch` |
| `Slider` | a handle players can drag to choose a number | ![A slider with its round handle halfway along, and green to the left of the handle](../../../images/css/introduction/02-put-the-quest-panel-on-the-screen/slider.webp) | `slider` |
| `UIElement` | holding other elements | invisible, until CSS gives it a background or a border | `element` |

So in CSS, `text` means every piece of text you make with `UIText`, and `slider` means every slider you make with
`Slider`.

### Find the type of any element

Most types are the class's name in lowercase, such as `checkbox` for `Checkbox`. Some are different, such as `text` for
`UIText`. To find out for certain, look inside the class:

1. Open the class in your editor. In IntelliJ, hold **Ctrl** (**⌘** on a Mac) and click the class's name in your code,
   such as `UIText` in `QuestPage.java`.
2. Look for `NAME`. The word in quotes on that line is the type.

In `UIText`, the line looks like this, so its type is `text`:

```java
public static final Name NAME = Name.of("text");
```

If a class has no `NAME` of its own, it normally uses the one from the class it extends. Your `QuestPage` extends
`UIElement`, so its type is `element`. You can also find types in [Element
types](../reference/element-types.md), which lists the elements you can use.

---

## Try it yourself

What type does CSS use for each of these three Java classes? **Write down your three types before you open the answer:**

1. `ProgressBar`, which shows how much of something is done
2. `ItemSlot`, which extends `ItemView` and looks like a slot in Minecraft's inventory
3. `ActionButton`, which extends `Button` and shows an icon

To open them, add these lines below the other imports in `QuestPage.java`. Then open each class as you did for `UIText`:

```java
import com.crystalgui.widget.composite.ActionButton;
import com.crystalgui.widget.display.ProgressBar;
import com.crystalgui.widget.game.ItemSlot;
```

<details>
<summary>Answer</summary>

| Java class | Its type | Why |
|---|---|---|
| `ProgressBar` | `progressbar` | that's its `NAME` |
| `ItemSlot` | `itemslot` | it has its own `NAME`, so it doesn't use `ItemView`'s |
| `ActionButton` | `button` | it has no `NAME` of its own, so it uses `Button`'s |

**You should see:** a `NAME` line in `ProgressBar` and `ItemSlot`, with the type in quotes. There isn't one in
`ActionButton`. To find its type, open `Button`, the class after `extends`, and look for `NAME` there.

**If you don't:** check that you opened the right class. `ItemView` has a `NAME` too, so if your second answer is
`itemview`, you opened `ItemView` instead of `ItemSlot`.

When you're done, delete those three imports.

</details>

---

## The files

Here's the whole mod as it should be now:
[02-put-the-quest-panel-on-the-screen](../../../examples/css/introduction/02-put-the-quest-panel-on-the-screen/).
If your quest panel looks different, compare your files with these. The mod's
[README](../../../examples/css/introduction/02-put-the-quest-panel-on-the-screen/README.md)
says how to run it, and what hasn't been tested.

| File | What it does | New or changed |
|---|---|---|
| [quest.css](../../../examples/css/introduction/02-put-the-quest-panel-on-the-screen/src/main/resources/assets/wolfquest/ui/styles/quest.css) | is your stylesheet | **new** |
| [QuestPage.java](../../../examples/css/introduction/02-put-the-quest-panel-on-the-screen/src/main/java/com/example/wolfquest/QuestPage.java) | makes the quest panel | **new** |
| [WolfQuest.java](../../../examples/css/introduction/02-put-the-quest-panel-on-the-screen/src/main/java/com/example/wolfquest/WolfQuest.java) | sets up the app | **new** |
| [WolfQuestPlugin.java](../../../examples/css/introduction/02-put-the-quest-panel-on-the-screen/src/main/java/com/example/wolfquest/WolfQuestPlugin.java) | adds the app to the launcher | **new** |
| [com.crystalgui.CrystalGuiPlugin](../../../examples/css/introduction/02-put-the-quest-panel-on-the-screen/src/main/resources/META-INF/services/com.crystalgui.CrystalGuiPlugin) | tells CrystalGUI to use `WolfQuestPlugin` | **new** |
| [mods.toml](../../../examples/css/introduction/02-put-the-quest-panel-on-the-screen/src/main/resources/META-INF/mods.toml) | tells Forge about the mod | **new** |
| [pack.mcmeta](../../../examples/css/introduction/02-put-the-quest-panel-on-the-screen/src/main/resources/pack.mcmeta) | lets Minecraft load the mod's `assets` folder | **new** |

These files set up the project, and they're all new:
[build.gradle.kts](../../../examples/css/introduction/02-put-the-quest-panel-on-the-screen/build.gradle.kts),
[settings.gradle.kts](../../../examples/css/introduction/02-put-the-quest-panel-on-the-screen/settings.gradle.kts),
[gradle.properties](../../../examples/css/introduction/02-put-the-quest-panel-on-the-screen/gradle.properties),
[gradlew](../../../examples/css/introduction/02-put-the-quest-panel-on-the-screen/gradlew),
[gradlew.bat](../../../examples/css/introduction/02-put-the-quest-panel-on-the-screen/gradlew.bat),
[gradle-wrapper.jar](../../../examples/css/introduction/02-put-the-quest-panel-on-the-screen/gradle/wrapper/gradle-wrapper.jar),
[gradle-wrapper.properties](../../../examples/css/introduction/02-put-the-quest-panel-on-the-screen/gradle/wrapper/gradle-wrapper.properties),
[.gitignore](../../../examples/css/introduction/02-put-the-quest-panel-on-the-screen/.gitignore).

---

## You can now

- **add a UI to your mod**, and open it in its own window
- **use the map** to see which elements are inside which, and to find their classes and ids
- **find the type of any element**

---

## Next

Now that you know what `text` means in CSS, you're ready to use it. In [Lesson 3: Write your first rules](03-write-your-first-rules.md), you'll start decorating the panel, and watch it change while the game is running.
