---
title: Style each page of an app, with @navigation and @location
description: Give your quest board a second page for the pack's rules, and make that page green from your stylesheet.
sidebar_position: 22
kind: lesson
---

# Style each page of an app, with @navigation and @location

<!-- remake: python tools/studio/studio.py take css/core/22-style-each-page-of-an-app-with-navigation -->

The [starter quest board](00-get-the-starter-quest-board.md) is one page. Real apps grow more: a shop gets a page for
each offer, a guild gets a page for its members. And then you want the pages to feel a little different from each other,
while still being one app with one stylesheet.

**CSS can ask which page the app is showing.** In this lesson you'll give the board a second page, for the pack's rules,
behind a button. Then you'll turn that page forest green without touching its Java, and the board will be brown again the
moment you press **Back**.

Here's the rules page at the end of the lesson:

<img src="../../../images/css/core/22-style-each-page-of-an-app-with-navigation/finished.webp" alt="The Wolf quest window showing its second page at the end of the lesson. The heading, Pack rules, is green, on a forest green page, above two rules and a Back button" width="636">

**Get ready to:**

- add a second page to the app, with a button to reach it
- use rules only while that page is showing, with `@navigation`
- give the page a name in your CSS, with `@location`

---

## Pages have addresses

Every page of a website has an address, and you know roughly where you are from it: `/shop`, `/about`, `/rules`.

A CrystalGUI app's pages have them too. You give each page a name when you add it to the app, and **its address is that
name with a `/` in front.** The starter has one page, and its Java calls it `main`, so right now your app is at `/main`.
We're about to add one called `rules`, which will be at `/rules`.

That's the thing CSS asks about. `@media` asks *how wide is the window?*, and **`@navigation` asks *what's the
address?***

---

## What you need

- **[Introduction to CSS](../introduction/01-introduction-to-css.md), finished.**
- **A fresh copy of [the starter quest board](00-get-the-starter-quest-board.md),** open in your editor. This lesson
  changes some Java in the first section, and all of it is given in full.
- **`src/main/resources/assets/wolfquest/ui/styles/quest.css`,** for the second section.

---

## Add a second page

This section is setup, not CSS. There has to be a second page before CSS can tell two apart.

### 1. Write the page

We want a page with a heading, two rules of the pack and a way back. In `src/main/java/com/example/wolfquest/`, next to
`QuestPage.java`, make a new file called `RulesPage.java`:

```java
package com.example.wolfquest;

import com.crystalgui.application.nav.Navigator;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.text.UIText;

public final class RulesPage extends UIElement {

    public RulesPage() {
        addClass("board");

        UIText heading = new UIText("Pack rules");
        heading.setId("heading");

        UIText first = new UIText("Never howl before sunrise.");
        UIText second = new UIText("Share every bone.");

        Button back = new Button("Back");
        back.addClass("back");
        back.onPressed.connect(() -> Navigator.of(this).back());

        append(heading, first, second, back);
    }
}
```

It's built like `QuestPage`: some elements, appended. It uses the class `board` and the id `heading`, the same as the
quest page, so it'll pick up the starter's styles for both. The one new line is in the middle:
`Navigator.of(this).back()` means *find what's moving this app between pages, and go back one*.

**You should see:** nothing yet. It's a page that isn't part of the app until the app is told about it.

**If you don't:** if your editor underlines an import in red, check that the file is in the same folder as
`QuestPage.java`.

### 2. Add it to the app

`WolfQuest.java` is where the app lists its pages. It has one line for `main`. Add a second, for `rules`:

```java
            .routes(r -> r.page("main", app -> new QuestPage())
                    .page("rules", app -> new RulesPage()))
```

Read the new line as *the page called `rules` is a new `RulesPage`*. That name in quotes is what makes its address
`/rules`.

**You should see:** nothing yet, again. The page exists, and nothing goes there.

**If you don't:** count the brackets. The first `page(...)` has lost one from its end, and the second has gained it.

### 3. Put a button on the board

Last bit of Java. In `QuestPage.java`, add two imports with the others at the top:

```java
import com.crystalgui.application.nav.Navigator;
import com.crystalgui.application.nav.Route;
```

Then find the line near the end of the constructor that begins `append(heading,`, and replace it with these:

```java
        Button rules = new Button("Pack rules");
        rules.addClass("rules");
        rules.onPressed.connect(() -> Navigator.of(this).push(Route.named("rules")));

        append(heading, options, quests, status, note, rules);
```

`push` means *go to this page, and remember where we were*, which is what gives **Back** somewhere to go back to.

Java only changes when the game starts, so close the game and start it again. Open **Wolf quest**, press **Pack rules**
at the bottom of the board, then press **Back**.

**You should see:** **Pack rules** takes you to a brown page that says *Pack rules*, with the two rules under it, and
**Back** brings the board back.

<img src="../../../images/css/core/22-style-each-page-of-an-app-with-navigation/step-3.webp" alt="A clip of the Wolf quest window. The mouse presses Pack rules at the bottom of the quest board, and the rules page opens, on the same dark brown, with a gold heading. Then the mouse presses Back, and the quest board comes back" width="636">

**If you don't:** if there's no button, make the window taller. It's the last thing on the board.

That's an app with two pages. From here on, it's all CSS.

---

## Style one of them

### 4. Make the rules page green

Both pages have the class `board`, so both are the same brown. We want the rules page forest green. Add this to the end
of `quest.css`:

```css
@navigation (at: url("/rules")) {
    .board {
        background: #142012;
    }
}
```

It's shaped like a `@media` rule: a question, and ordinary rules inside. The words in the brackets ask *is the app **at** the address `/rules`?*

Save, and go to the rules page and back.

**You should see:** the rules page is dark forest green, and the board is brown, as it always was.

<img src="../../../images/css/core/22-style-each-page-of-an-app-with-navigation/step-4.webp" alt="The Wolf quest window showing the rules page, now forest green. The heading, Pack rules, is still gold" width="636">

**If you don't:** check the `/` in front of `rules`, and that the name matches the one in `WolfQuest.java`.

### 5. Give the address a name

The heading should be green on that page too, and there'll be more. Writing `url("/rules")` every time is how one of them
ends up saying `/rule`. **`@location` gives an address a name**, once. Change what you just wrote to this:

```css
@location --rules {
    pathname: "/rules";
}

@navigation (at: --rules) {
    .board {
        background: #142012;
    }

    #heading {
        color: #7be08a;
    }
}
```

The first block says *`--rules` means the address `/rules`*. `pathname` is the web's word for the address. Then
`@navigation` asks the same question as before, using the name, and both rules inside are only used there.

**You should see:** on the rules page, *Pack rules* is green on forest green. On the board, *Wolf quests* is still gold.

<img src="../../../images/css/core/22-style-each-page-of-an-app-with-navigation/step-5.webp" alt="The heading Pack rules up close, green, on the forest green page" width="450">

**If you don't:** check the two hyphens in front of `rules`, in both places.

That's it: one app, one stylesheet, and each page can have its own look.

---

## More to ask

For looking up later:

| You want rules | Write |
|---|---|
| on every page except one | `@navigation not (at: --rules)` |
| on a whole family of pages, such as `/offer/3` and `/offer/41` | `@navigation (at: url-pattern("/offer/:number"))` |
| on either of two pages | `@navigation (at: --rules) or (at: --members)` |
| for the moment the player is going back | `@navigation (history: back)` |

[@navigation and @location](../reference/at-rules/navigation-queries.md) has the rest, including how to animate from one
page to the next.

---

## Try it yourself

On the rules page only, make the text cream white instead of the board's usual colour: `#f4fbe9`. The text gets its
colour from `.board`.

<details>
<summary>The answer</summary>

Add this to the end of `quest.css`:

```css
@location --rules {
    pathname: "/rules";
}

@navigation (at: --rules) {
    .board {
        color: #f4fbe9;
    }
}
```

You already have the `@location`, so only the second block is new. To undo it, delete that block.

</details>

---

## The finished files

The starter with every step of this lesson in it. The whole mod is in
[22-style-each-page-of-an-app-with-navigation](../../../examples/css/core/22-style-each-page-of-an-app-with-navigation/), and these are the files that changed.

<details>
<summary><code>src/main/java/com/example/wolfquest/RulesPage.java</code></summary>

```java
package com.example.wolfquest;

import com.crystalgui.application.nav.Navigator;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.text.UIText;

public final class RulesPage extends UIElement {

    public RulesPage() {
        addClass("board");

        UIText heading = new UIText("Pack rules");
        heading.setId("heading");

        UIText first = new UIText("Never howl before sunrise.");
        UIText second = new UIText("Share every bone.");

        Button back = new Button("Back");
        back.addClass("back");
        back.onPressed.connect(() -> Navigator.of(this).back());

        append(heading, first, second, back);
    }
}
```

</details>

<details>
<summary><code>src/main/java/com/example/wolfquest/QuestPage.java</code></summary>

```java
package com.example.wolfquest;

import com.crystalgraphics.mc.item.CgItemStack;
import com.crystalgui.application.nav.Navigator;
import com.crystalgui.application.nav.Route;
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

        Button rules = new Button("Pack rules");
        rules.addClass("rules");
        rules.onPressed.connect(() -> Navigator.of(this).push(Route.named("rules")));

        append(heading, options, quests, status, note, rules);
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
            .routes(r -> r.page("main", app -> new QuestPage())
                    .page("rules", app -> new RulesPage()))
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

@location --rules {
    pathname: "/rules";
}

@navigation (at: --rules) {
    .board {
        background: #142012;
    }

    #heading {
        color: #7be08a;
    }
}
```

</details>

---

## You can now

- add a second page to an app, and move between the two
- use rules only while a certain page is showing, with `@navigation`
- name a page's address once with `@location`

---

## Next

That's the last of the core ideas. Java can also change the styles of one element, with no stylesheet at all. [Use Java
to set and read an element's styles](../styling/set-and-read-styles-in-java.md) shows you how, and when to use CSS
instead.
