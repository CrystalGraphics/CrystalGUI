---
title: Get the starter quest board that every core page starts from
description: Copy the quest board that grows the Introduction's panel, so you can try any core idea of CSS on it.
sidebar_position: 0
kind: task
---

# Get the starter quest board that every core page starts from

<!-- remake: python tools/studio/studio.py take css/core/00-get-the-starter-quest-board -->

<img src="../../../images/css/core/00-get-the-starter-quest-board/starter-board.webp" alt="The Wolf quest window. At the top is Wolf quests in large gold letters. Under it, a text box that says Search quests, and a checkbox that says Hide accepted quests. Below them are two quest panels side by side, with gold borders and round corners: Feed the wolves and Find the lost wolf. Each has its details, then a dark row with emeralds, the words Reward and Emeralds, and a gold Accept button. Under the panels, a dark strip says Quests accepted, 0 of 2, above an empty bar. At the bottom, in small letters: New quests arrive every morning." width="636">

The **starter quest board** is a small Minecraft mod with one app in it: a board of quests for a wolf pack. It's the
quest panel you made in [Introduction to CSS](../introduction/01-introduction-to-css.md), grown into a whole board. Every
page in this part of the guide starts from a fresh copy of it.

These pages are the **core ideas of CSS**: selectors, built-in styles, the cascade, inheritance, states, parts, scopes,
variables and themes, then finding mistakes, nesting, sizes that adapt, animations, fonts and the other rules that
start with `@`. **Each page teaches one idea on its own.** It starts from the starter board, changes it, and
leaves nothing that another page needs. If a page uses an idea from another page, it links to that page, but it never
needs that page's code. So once you've finished the Introduction, you can open the pages in any order. This order is
the one we suggest, because the earlier ideas come up most often:

| Page | What it teaches |
|---|---|
| [Page 1: Add a stylesheet and see changes live](01-add-a-stylesheet.md) | how a stylesheet gets onto your app, and how to see your changes without restarting |
| [Lesson 2: Use selectors to choose which elements your CSS changes](02-choose-elements-with-selectors.md) | every way a rule can choose elements |
| [Lesson 3: Use your own rules to change CrystalGUI's built-in styles](03-change-the-built-in-styles.md) | the rules CrystalGUI gives every element, and how to change them |
| [Lesson 4: Use the cascade to fix CSS rules that disagree](04-fix-conflicting-rules-with-the-cascade.md) | which rule wins when two set the same property |
| [Lesson 5: Use inheritance to pass styles from a container to its contents](05-pass-styles-down-with-inheritance.md) | which styles pass from an element to the elements inside it |
| [Lesson 6: Use states to style elements when they're hovered, pressed or disabled](06-style-hovered-pressed-and-disabled-states.md) | how an element changes while something is happening to it |
| [Lesson 7: Use ::part() to style the parts of an element, such as a slider's handle](07-style-element-parts-with-part.md) | how to style the smaller elements an element is made from |
| [Lesson 8: Use scoped styles to change only one element and its contents](08-style-one-element-and-its-contents-with-scoped-styles.md) | how to make rules change only one part of your page |
| [Lesson 9: Use CSS variables to reuse colours and sizes](09-reuse-colours-and-sizes-with-variables.md) | how to keep a colour or size in one place |
| [Lesson 10: Make and use themes, with global variables that work in every stylesheet](10-make-and-use-themes-with-global-variables.md) | how to change your app's colours, its window's and CrystalGUI's own elements' together |
| [Lesson 11: Find what CSS did with a mistake, using the game's log](11-find-what-css-did-with-a-mistake-in-the-log.md) | how to find out from the game's log what CrystalGUI did with a rule it couldn't read |
| [Lesson 12: Nest rules inside rules, so everything about an element is in one place](12-nest-rules-inside-rules.md) | how to write an element's rules inside each other, and what `&` stands for |
| [Lesson 13: Choose sizes that adapt to the text and the window, with em, vw, clamp() and calc()](13-choose-sizes-that-adapt-with-em-vw-and-clamp.md) | how to choose sizes that grow with the text or the window, and keep them between limits |
| [Lesson 14: Change the look with the size of the window or a panel, with @media and @container](14-change-the-look-by-size-with-media-and-container.md) | how to change the look when the window or a panel is narrow |
| [Lesson 15: Add text and numbers with ::before, ::after and counters](15-add-text-and-numbers-with-before-after-and-counters.md) | how to add words, numbers and marks to elements from CSS |
| [Lesson 16: Animate with @keyframes, for movement that starts on its own](16-animate-with-keyframes.md) | how to make an element move on its own, once or over and over |
| [Lesson 17: Bring other stylesheets and pictures into your CSS, with @import and url()](17-bring-in-other-stylesheets-and-pictures-with-import-and-url.md) | how to use rules and pictures from other files |
| [Lesson 18: Use your own fonts, with @font-face](18-use-your-own-fonts-with-font-face.md) | how to draw your text in a font you bring |
| [Lesson 19: Give a variable a default, and choose whether it's inherited, with @property](19-give-a-variable-a-default-with-property.md) | how to give a variable a default value, and stop it passing to the contents |
| [Lesson 20: Reuse whole sets of styles and sums, with @mixin, @function and if()](20-reuse-whole-sets-of-styles-and-sums-with-mixin-and-function.md) | how to name a set of styles or a sum and use it again, and choose a value with a condition |
| [Lesson 21: Use a feature only where it works, with @supports](21-use-a-feature-only-where-it-works-with-supports.md) | how to use a feature only where CrystalGUI can draw it |
| [Lesson 22: Style each page of an app, with @navigation and @location](22-style-each-page-of-an-app-with-navigation.md) | how to give each page of an app its own look |

This page shows what's on the board, how it's different from your quest panel, and how to get a copy.

---

## What you need

- **[Introduction to CSS](../introduction/01-introduction-to-css.md), finished.** The pages here use everything it
  teaches, and the starter grows its quest panel.
- **A Minecraft mod project that can run CrystalGUI,** such as the Introduction's. The starter's
  [README](../../../examples/css/core/starter/README.md) says which versions it's set up for.

---

## The whole example

The starter is in its own folder: [starter](../../../examples/css/core/starter/). **Copy the whole folder to a new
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

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class QuestPage extends UIElement {

    private static final int QUESTS = 2;

    private final List<UIElement> panels = new ArrayList<>();
    private final List<String> titles = new ArrayList<>();
    private final UIElement progress = new UIElement();
    private final UIText count = new UIText("0 of " + QUESTS);
    private final TextField search = new TextField();
    private final Checkbox hide = new Checkbox("Hide accepted quests");
    private int accepted = 0;

    public QuestPage() {
        addClass("board");

        UIText heading = new UIText("Wolf quests");
        heading.setId("heading");

        // The toolbar: search the quests, or hide the ones you've accepted
        search.addClass("search");
        search.setPlaceholder("Search quests");
        search.setPlaceholderShownUnfocused(true);
        search.setUpdateMode(TextField.UpdateMode.IMMEDIATE);      // filter as the player types
        search.attachListener(text -> showMatchingQuests());
        hide.attachListener(on -> showMatchingQuests());

        UIElement options = new UIElement();
        options.addClass("options");
        options.append(search, hide);

        UIElement quests = new UIElement();
        quests.setId("quests");
        quests.append(questPanel("Feed the wolves", "Bring 5 bones to the pack.", 10),
                questPanel("Find the lost wolf", "Follow its tracks into the forest.", 5));

        // How many quests you've accepted: in words, then as a bar
        UIText statusLabel = new UIText("Quests accepted");
        statusLabel.addClass("status-label");
        count.addClass("count");

        UIElement statusRow = new UIElement();
        statusRow.addClass("status-row");
        statusRow.append(statusLabel, count);

        progress.addClass("progress");
        UIElement bar = new UIElement();
        bar.addClass("bar");
        bar.append(progress);

        UIElement status = new UIElement();
        status.addClass("status");
        status.append(statusRow, bar);

        UIText note = new UIText("New quests arrive every morning.");
        note.addClass("note");

        append(heading, options, quests, status, note);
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
            count.setText(accepted + " of " + QUESTS);
            progress.layout(l -> l.widthPercent(accepted * 100 / QUESTS));
            showMatchingQuests();
        });
        panels.add(panel);
        titles.add(quest.toLowerCase(Locale.ROOT));
        return panel;
    }

    // Shows each quest whose title has the searched words, unless it's accepted and those are hidden
    private void showMatchingQuests() {
        String wanted = search.getText().trim().toLowerCase(Locale.ROOT);
        for (int i = 0; i < panels.size(); i++) {
            UIElement panel = panels.get(i);
            boolean hidden = hide.isChecked() && panel.hasClass("accepted");
            panel.setDisplayed(titles.get(i).contains(wanted) && !hidden);
        }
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
            .window(w -> w.size(800, 480))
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

**You should see:** a dark brown window with *Wolf quests* in large gold letters at the top. Under it are a text box
with *Search quests* in it, and the checkbox *Hide accepted quests*. Below them are two quest panels side by side, with
gold borders and round corners. Each one has a gold title, its details in cream, and a darker row with ten or five
emeralds, the words *Reward* and *Emeralds*, and a gold **Accept** button. Under the panels, a dark strip says *Quests
accepted* and *0 of 2*, above an empty bar. *New quests arrive every morning.* is at the bottom, in small letters.

When you press **Accept**, the strip says *1 of 2* and the bar fills up by half. Click the text box and type *lost*, and only
*Find the lost wolf* stays, grown to fill the row.

**If you don't:**

- **There's only one quest panel:** the game is still using the Introduction's `QuestPage.java`. Check that your
  project has the starter's, then restart the game.
- **The Accept buttons are grey:** your `quest.css` still says `#accept`. Use the starter's `quest.css`, which says
  `.accept`.
- **You can't see *New quests arrive every morning.*:** make the window taller by dragging its bottom edge. CrystalGUI
  may have remembered the Introduction's smaller window.

---

## How it works

### What's on the board

Your quest panel from the Introduction had one quest. The board has two, side by side, with a few more elements around
them:

- **A heading**, *Wolf quests*, at the top.
- **A row of options** under the heading:
  - **a text box** with the hint *Search quests*. As you type, the board shows only the quests whose titles have
    exactly what you've typed in them. *lost wolf* finds *Find the lost wolf*, but *wolf lost* doesn't, because the
    words aren't in that order in the title;
  - **a checkbox**, *Hide accepted quests*. Tick it, and the quests you've accepted disappear.
- **Two quest panels**, *Feed the wolves* and *Find the lost wolf*. Each one is your panel from the Introduction: a
  title, its details, then a row with the emeralds you get, the word *Reward* and an **Accept** button.
- **A status strip** under the quests. It says how many quests you've accepted, such as *1 of 2*, and has a progress
  bar that fills up by half each time.
- **A note**, *New quests arrive every morning.*, at the bottom.

The search and the checkbox work in Java, so your CSS doesn't have to do anything for them. When the board hides a
quest, the other panel grows to fill the row.

Here's how the board's Java puts its elements inside each other. Each name in the tree is the element's class or id,
which is how your CSS finds it. The checkbox has neither, so it has its type, `checkbox`, which CSS can use too:

```text
.board                      the whole page
├─ #heading                 Wolf quests
├─ .options                 the row of options
│  ├─ .search               the text box
│  └─ checkbox              Hide accepted quests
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
├─ .status                  the status strip
│  ├─ .status-row           a row
│  │  ├─ .status-label      Quests accepted
│  │  └─ .count             0 of 2
│  └─ .bar                  the progress bar's background
│     └─ .progress          the part that fills up
└─ .note                    New quests arrive every morning.
```

Here are the same elements on the board itself. Each number marks one element, and the list beside the board gives its
type and class or id, then what it is. `.progress` has no number, because it has no width until you accept a quest:

<img src="../../../images/css/core/00-get-the-starter-quest-board/board-map.webp" alt="The starter board with a coloured outline around each of its elements, numbered 1 to 22, and a list beside it: the board, the heading, the row of options with its text box and checkbox, the two quests' container, the Feed the wolves panel and everything inside it, the Find the lost wolf panel, the status strip with its row, Quests accepted, 0 of 2 and the progress bar, and the note at the bottom" width="880">

### What's changed since the Introduction

Most of the board is new, but your panel's classes are all still there, so most of the rules you wrote still work.
The button is different: it has a class instead of an id, so your rules that start with `#accept` don't choose it any
more. These are the differences you'll notice:

| In the Introduction | On the board | Why |
|---|---|---|
| `QuestPage` made one panel | a method called `questPanel(...)` makes each panel, so both quests have the same elements | the board needs two panels that work the same way |
| the button had the id `accept`, and the rules for it started with `#accept` | it has the class `accept`, and its rules start with `.accept` | an id names only one element. Each panel has its own button, so they share a class instead |
| the panel was `400px` wide, in the middle of the window | the two panels are side by side, and share the board's width | `#quests` is a row, and each panel has `flex-grow: 1`, so they grow to fill it |
| the title was `28px` | it's `22px`, and the heading is `32px` | the heading is now the biggest text |
| the window was `480px` by `360px` | it's `800px` by `480px` | the board needs more room |

**Pressing Accept also changes the board in ways that CSS can use.** It gives the quest's panel the class `accepted`,
and makes the button **disabled** so players can't press it again. It also changes the count, such as to *1 of 2*, and
fills the progress bar by half. The starter's CSS doesn't
use the class `accepted` yet. [Lesson 2: Use selectors to choose which elements your CSS changes](02-choose-elements-with-selectors.md) shows how to style an accepted quest.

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

- [Finish the quest panel, then make it yours](../introduction/09-finish-the-quest-panel.md) is where the quest panel
  that the board grows from was finished.
- [Lesson 2: Use selectors to choose which elements your CSS changes](02-choose-elements-with-selectors.md) is the suggested first
  idea to learn with the board.
- [Element types](../reference/element-types.md) lists the type of every element on the board, such as `checkbox`.
