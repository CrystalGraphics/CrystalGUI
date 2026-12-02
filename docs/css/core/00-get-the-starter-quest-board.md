---
title: Get the starter quest board that every core page starts from
description: Copy the quest board that grows the Introduction's panel, so you can try any core idea of CSS on it.
sidebar_position: 0
kind: task
---

# Get the starter quest board that every core page starts from

<!-- remake: python tools/studio/studio.py take css/core/00-get-the-starter-quest-board -->

<img src="../img/core/00-get-the-starter-quest-board/starter-board.webp" alt="The Wolf quest window. At the top is Wolf quests in large gold letters. Below it are two quest panels side by side, with gold borders and round corners: Feed the wolves and Find the lost wolf. Each has its details, then a dark row with emeralds, the words Reward and Emeralds, and a gold Accept button. Under them are an empty progress bar, a text box that says Name your wolf, a checkbox that says Hide accepted quests, and Come back tomorrow." width="636">

The **starter quest board** is a small Minecraft mod with one app in it: a board of quests for a wolf pack. It's the
quest panel you made in [Introduction to CSS](../introduction/1-introduction-to-css.md), grown into a whole board. Every
page in this part of the guide starts from a fresh copy of it.

These pages are the **core ideas of CSS**: selectors, built-in styles, the cascade, inheritance, states, parts, scopes,
variables and themes. **Each page teaches one idea on its own.** It starts from the starter board, changes it, and
leaves nothing that another page needs. If a page uses an idea from another page, it links to that page, but it never
needs that page's code. So once you've finished the Introduction, you can open the pages in any order. This order is
the one we suggest, because the earlier ideas come up most often:

| Page | What it teaches |
|---|---|
| [Add a stylesheet and see changes live](01-add-a-stylesheet.md) | how a stylesheet gets onto your app, and how to see your changes without restarting |
| [Use selectors to choose which elements your CSS changes](02-choose-elements-with-selectors.md) | every way a rule can choose elements |
| [Use your own rules to change CrystalGUI's built-in styles](03-change-the-built-in-styles.md) | the rules CrystalGUI gives every element, and how to change them |
| [Use the cascade to fix CSS rules that disagree](04-fix-conflicting-rules-with-the-cascade.md) | which rule wins when two set the same property |
| [Use inheritance to pass styles from a container to its contents](05-pass-styles-down-with-inheritance.md) | which styles pass from an element to the elements inside it |
| [Use states to style elements when they're hovered, pressed or disabled](06-style-hovered-pressed-and-disabled-states.md) | how an element changes while something is happening to it |
| [Use ::part() to style the parts of an element, such as a slider's handle](07-style-element-parts-with-part.md) | how to style the smaller elements an element is made from |
| [Use scoped styles to change only one element and its contents](08-style-one-element-and-its-contents-with-scoped-styles.md) | how to make rules change only one part of your page |
| [Use CSS variables to reuse colours and sizes](09-reuse-colours-and-sizes-with-variables.md) | how to keep a colour or size in one place |
| [Make and use themes, with global variables that work in every stylesheet](10-make-and-use-themes-with-global-variables.md) | how to change your app's colours, its window's and CrystalGUI's own elements' together |

This page shows what's on the board, how it's different from your quest panel, and how to get a copy.

---

## What you need

- **[Introduction to CSS](../introduction/1-introduction-to-css.md), finished.** The pages here use everything it
  teaches, and the starter grows its quest panel.
- **A Minecraft mod project that can run CrystalGUI,** such as the Introduction's. The starter's
  [README](../../../examples/css/core/starter/README.md) says which versions it's set up for.

---

## The whole example

The starter is in its own folder: [`starter`](../../../examples/css/core/starter/). **Copy the whole folder to a new
place before you start a page**, such as `wolfquest-selectors`, so each page starts from a copy with nothing else in it.
Its README says how to start the game, and what hasn't been tested.

These are its files. Three of them are different from the Introduction's mod: `QuestPage.java`, `WolfQuest.java` and
`quest.css`. The other two are the same:

<details>
<summary><code>src/main/java/com/example/wolfquest/QuestPage.java</code></summary>

```java
package com.example.wolfquest;

import com.crystalgraphics.mc.item.CgItemStack;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.control.Checkbox;
import com.crystalgui.widget.control.TextField;
import com.crystalgui.widget.game.ItemView;
import com.crystalgui.widget.text.UIText;

public final class QuestPage extends UIElement {

    private final UIElement progress = new UIElement();
    private int accepted = 0;

    public QuestPage() {
        addClass("board");

        UIText heading = new UIText("Wolf quests");
        heading.setId("heading");

        UIElement feedPanel = questPanel("Feed the wolves", "Bring 5 bones to the pack.", 10);
        UIElement findPanel = questPanel("Find the lost wolf", "Follow its tracks into the forest.", 5);

        UIElement quests = new UIElement();
        quests.setId("quests");
        quests.append(feedPanel, findPanel);

        progress.addClass("progress");

        UIElement bar = new UIElement();
        bar.addClass("bar");
        bar.append(progress);

        TextField name = new TextField();
        name.addClass("name");
        name.setPlaceholder("Name your wolf");
        name.setPlaceholderShownUnfocused(true);
        name.attachListener(wolf -> heading.setText(wolf.isEmpty() ? "Wolf quests" : wolf + "'s quests"));

        Checkbox hide = new Checkbox("Hide accepted quests");

        UIElement options = new UIElement();
        options.addClass("options");
        options.append(name, hide);

        append(heading, quests, bar, options, new UIText("Come back tomorrow."));
    }

    // One quest's panel, like the Introduction's: its title, its details, and a row with the reward and Accept
    private UIElement questPanel(String quest, String task, int emeralds) {
        UIText title = new UIText(quest);
        title.addClass("title");

        UIText details = new UIText(task);
        details.addClass("details");

        ItemView item = new ItemView(CgItemStack.of("minecraft:emerald", emeralds));
        item.addClass("item");

        UIText rewardLabel = new UIText("Reward");
        rewardLabel.addClass("reward-label");

        UIText itemName = new UIText("Emeralds");
        itemName.addClass("item-name");

        UIElement words = new UIElement();
        words.addClass("words");
        words.append(rewardLabel, itemName);

        Button accept = new Button("Accept");
        accept.addClass("accept");        // a class, because each panel has its own button

        UIElement bottom = new UIElement();
        bottom.addClass("bottom");
        bottom.append(item, words, accept);

        UIElement panel = new UIElement();
        panel.addClass("panel");
        panel.append(title, details, bottom);

        accept.onPressed.connect(() -> {
            panel.addClass("accepted");
            accept.setEnabled(false);
            accepted++;
            progress.layout(l -> l.widthPercent(accepted * 50));
        });
        return panel;
    }
}
```

</details>

<details>
<summary><code>src/main/java/com/example/wolfquest/WolfQuest.java</code></summary>

```java
package com.example.wolfquest;

import com.crystalgui.application.ApplicationKind;

public final class WolfQuest {

    public static final ApplicationKind APP = ApplicationKind.define("wolfquest:quest")
            .title("Wolf quest")
            .window(w -> w.size(800, 440))
            .sheet("wolfquest:quest")        // this connects your CSS file
            .routes(r -> r.page("main", app -> new QuestPage()))
            .start("main")
            .build();

    private WolfQuest() {
    }
}
```

</details>

<details>
<summary><code>src/main/resources/assets/wolfquest/ui/styles/quest.css</code></summary>

```css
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

.bottom:hover .item {
    border: 1px solid #ffe08a;
    background: #5a4430;
}

.bar {
    height: 12px;
    border: 1px solid #5c4526;
    border-radius: 6px;
    background: #1b140e;
}

.progress {
    width: 0%;
    height: 100%;
    border-radius: 6px;
    background: #ffd257;
    transition: width 0.5s ease-out;
}

.options {
    flex-direction: row;
    align-items: center;
    gap: 12px;
}

.name {
    flex-grow: 1;
}

textfield {
    padding: 6px;
    border: 1px solid #5c4526;
    border-radius: 8px;
    background: #1b140e;
    color: #f4e9d8;
}
```

</details>

<details>
<summary><code>src/main/java/com/example/wolfquest/WolfQuestPlugin.java</code></summary>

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

</details>

<details>
<summary><code>src/main/resources/META-INF/services/com.crystalgui.CrystalGuiPlugin</code></summary>

```text
com.example.wolfquest.WolfQuestPlugin
```

</details>

Start the game, and open **Wolf quest** from CrystalGUI's launcher, the list where players choose an app to open.

**You should see:** a dark brown window with *Wolf quests* in large gold letters at the top. Below it are two quest
panels side by side, with gold borders and round corners. Each one has a gold title, its details in cream, and a darker row with ten
or five emeralds, the words *Reward* and *Emeralds*, and a gold **Accept** button. Under the panels are the empty
progress bar, the text box with *Name your wolf* in it, the checkbox, and *Come back tomorrow.* When you press
**Accept**, the bar fills up by half.

**If you don't:**

- **There's only one quest panel:** the game is still using the Introduction's `QuestPage.java`. Check that your
  project has the starter's, then restart the game.
- **The Accept buttons are grey:** your `quest.css` still says `#accept`. Use the starter's `quest.css`, which says
  `.accept`.
- **You can't see *Come back tomorrow.*:** make the window taller by dragging its bottom edge. CrystalGUI may have
  remembered the Introduction's smaller window.

---

## How it works

### What's on the board

Your quest panel from the Introduction had one quest. The board has two, side by side, with a few more elements around
them:

- **A heading**, *Wolf quests*, at the top.
- **Two quest panels**, *Feed the wolves* and *Find the lost wolf*. Each one is your panel from the Introduction: a
  title, its details, then a row with the emeralds you get, the word *Reward* and an **Accept** button.
- **A progress bar.** Each time you accept a quest, it fills up by half.
- **A text box** with the hint *Name your wolf*. When you type a name, the heading changes, such as to *Luna's quests*.
- **A checkbox**, *Hide accepted quests*. Ticking it doesn't do anything yet. [Use states to style elements when they're
  hovered, pressed or disabled](06-style-hovered-pressed-and-disabled-states.md) makes it hide your accepted quests.
- ***Come back tomorrow.*** at the bottom.

Here's how the board's Java puts its elements inside each other. Each name in the tree is the element's class or id,
which is how your CSS finds it:

```text
.board                      the whole page
├─ #heading                 Wolf quests
├─ #quests                  holds both quests
│  ├─ .panel                Feed the wolves
│  │  ├─ .title
│  │  ├─ .details
│  │  └─ .bottom            the row along the bottom
│  │     ├─ .item           the emeralds
│  │     ├─ .words
│  │     │  ├─ .reward-label    Reward
│  │     │  └─ .item-name       Emeralds
│  │     └─ .accept         the Accept button
│  └─ .panel                Find the lost wolf, with the same elements inside
├─ .bar                     the progress bar's background
│  └─ .progress             the part that fills up
├─ .options                 a row
│  ├─ .name                 the text box
│  └─ checkbox              Hide accepted quests
└─ text                     Come back tomorrow.
```

### What's changed since the Introduction

Most of the board is new, but your panel's names are all still there, so the rules you wrote still work. These are
the differences you'll notice:

| In the Introduction | On the board | Why |
|---|---|---|
| `QuestPage` made one panel | a method called `questPanel(...)` makes each panel, so both quests have the same elements | the board needs two panels that work the same way |
| the button had the id `accept`, and the rules for it started with `#accept` | it has the class `accept`, and its rules start with `.accept` | an id names only one element. Each panel has its own button, so they share a class instead |
| the panel was `400px` wide, in the middle of the window | the two panels are side by side, and share the board's width | `#quests` is a row, and each panel has `flex-grow: 1`, so they grow to fill it |
| the title was `28px` | it's `22px`, and the heading is `32px` | the heading is now the biggest text |
| the window was `480px` by `360px` | it's `800px` by `440px` | the board needs more room |

**Pressing Accept also does three things that CSS can use.** It gives the quest's panel the class `accepted`, makes
the button **disabled** so players can't press it again, and fills the progress bar by half. The starter's CSS doesn't
use the class `accepted` yet. [Use selectors to choose which elements your CSS
changes](02-choose-elements-with-selectors.md) shows how to style an accepted quest.

The starter's CSS only uses what you learned in the Introduction. It doesn't use anything from these pages, so each
page can teach its own idea from the start.

---

## Variations

### Change the mod you made in the Introduction

If you'd rather keep working in the mod you made in the Introduction, replace three of its files with the starter's:
`QuestPage.java`, `WolfQuest.java` and `quest.css`. The other files are the same. Then restart the game. Before each
page, put those three files back to the starter's, so the page starts from the same board.

---

## Related guides

- [Finish the quest panel, then make it yours](../introduction/9-finish-the-quest-panel.md) is where the quest panel
  that the board grows from was finished.
- [Use selectors to choose which elements your CSS changes](02-choose-elements-with-selectors.md) is the suggested first
  idea to learn with the board.
- [Element types](../reference/element-types.md) lists the type of every element on the board, such as `checkbox`.
