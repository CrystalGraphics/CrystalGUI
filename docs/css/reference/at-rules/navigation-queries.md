---
title: "@navigation and @location: style each page of an app"
description: How to write rules that are only used while your app is showing a certain page, or while it moves between two.
sidebar_position: 9
kind: reference
---

# @navigation and @location: style each page of an app

<!-- remake: python tools/studio/studio.py take css/reference/at-rules/navigation-queries -->

An app can have several pages, such as a quest board and a page of the pack's rules, and it shows one at a time. You
might want the background green on the rules and brown everywhere else. **`@navigation` asks which page the app is
showing, the way [@media](media-and-container-queries.md#media) asks how big its window is.**

Every page has an **address**, which is what you ask about. It reads like the end of a web address, and comes from the
name you give the page in Java:

```java
.routes(r -> r.page("main", app -> new QuestPage())
        .page("rules", app -> new RulesPage()))
```

| The app is showing | Its address |
|---|---|
| the page named `main` | `/main` |
| the page named `rules` | `/rules` |
| a record page `Offer`, for offer number 3 | `/offer/3` |

Every example on this page uses a quest board with two pages. Its **Pack rules** button goes to the rules page, and **Back**
comes back. It's the [starter quest board](../../core/00-starter-quest-board.md) from the core lessons, with one new page. The
whole mod is in [navigation-queries](../../../../examples/css/reference/at-rules/navigation-queries/).

<details>
<summary>The Java for the second page</summary>

The page itself, `RulesPage.java`:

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

`WolfQuest.java` lists the app's pages. The name in quotes is what makes each page's address:

```java
            .routes(r -> r.page("main", app -> new QuestPage())
                    .page("rules", app -> new RulesPage()))
```

And a button in `QuestPage.java` goes there. `push` goes to a page and remembers where you were, which gives **Back**
somewhere to go back to:

```java
        Button rules = new Button("Pack rules");
        rules.addClass("rules");
        rules.onPressed.connect(() -> Navigator.of(this).push(Route.named("rules")));
        append(heading, options, quests, status, note, rules);
```

</details>

---

## @navigation

Uses the rules inside it only while the app's pages are as its condition says.

```css
@navigation (at: url("/rules")) {
    .board {
        background: #142012;
    }

    #heading {
        color: #7be08a;
    }
}
```

On the rules page the background is dark green and the heading green. Go back to the quest board, and the board's own
rules apply again:

<p><img src="../../../../images/css/reference/at-rules/navigation-queries/at.webp" alt="The quest board app twice. On its main page, the board's background is dark brown and the heading Wolf quests is gold. On the rules page, the background is dark green and the heading Pack rules is green" width="880"></p>

**Values**

| Condition | True when | Try |
|---|---|---|
| `at` and a name from [@location](#location) | the app is showing that page | `@navigation (at: --rules) { .back { display: none; } }` |
| `at` and `url()` | the app is showing exactly that address | `@navigation (at: url("/rules")) { .board { background: #142012; } }` |
| `at` and `url-pattern()` | the address fits the pattern. `:name` is one part of it, and `*` is anything at all | `@navigation (at: url-pattern("/offer/*")) { .title { color: gold; } }` |
| `from` | the app is in the middle of leaving that page | `@navigation (from: --main) { .board { opacity: 0; } }` |
| `to` | the app is in the middle of arriving at that page | `@navigation (to: --rules) { .board { opacity: 0; } }` |
| `between`, with two pages and `and` | it's in the middle of going from the first to the second | `@navigation (between: --main and --rules) { .board { opacity: 0; } }` |
| `history` with `back` | it's in the middle of going back | `@navigation (history: back) { .board { opacity: 0; } }` |
| `history` with `forward` | it's in the middle of going forward again | `@navigation (history: forward) { .board { opacity: 0; } }` |
| `history` with `traverse` | either of those two | `@navigation (history: traverse) { .board { opacity: 0; } }` |
| `history` with `reload` | it's reloading the page it's on | `@navigation (history: reload) { .board { opacity: 0; } }` |
| `phase` with `loading` | a page is on its way and isn't shown yet | `@navigation (phase: loading) { .spinner { display: flex; } }` |
| `phase` with `committed` | the page is shown | `@navigation (phase: committed) { .spinner { display: none; } }` |
| `preview` | the app is showing a page as a preview, before the player has chosen to go there | `@navigation (preview) { .board { opacity: 0.7; } }` |

In `url-pattern()`, `:number` stands for one part of the address, whatever it is, so `url-pattern("/offer/:number")`
matches `/offer/3` and `/offer/41`, but not `/offer/3/map`.

---

### Animate a page change with from, to and history

`at`, and `phase` with `committed`, last as long as the page does. **`from`, `to`, `between` and `history` last a
moment:** they're true for one restyle, while the app changes page. That's what makes them useful with a
[transition](../motion/transitions.md): write how the arriving page starts, and the transition carries it to how it
ends up. Here the rules page slides in from the right as it arrives, and the quest board slides back in from the left
when you press **Back**:

```css
.board {
    transition: opacity 0.6s, translate 0.6s;
}

@navigation (to: --rules) {
    .board {
        opacity: 0;
        translate: 60px 0;
    }
}

@navigation (history: back) {
    .board {
        opacity: 0;
        translate: -60px 0;
    }
}
```

<p><img src="../../../../images/css/reference/at-rules/navigation-queries/moments.webp" alt="A clip of the quest board app. The mouse presses Pack rules, and the green rules page fades in, sliding from the right to its place. Then it presses Back, and the brown quest board fades in, sliding from the left" width="880"></p>

A page you go back to arrives in the same way as a new one, even though CrystalGUI kept it while you were away, so its
transition and any [@starting-style](../motion/transitions.md#starting-style) play again.

`--rules` is the name `@location` gives the address `/rules`, as the next section shows.

---

### Join conditions

Conditions join with `and` and `or`, and `not` reverses one: `@navigation not (at: --rules)` is every page but the
rules.

**Used in:** [Lesson 17, Media and container queries: change styles to fit the space](../../core/17-media-and-container-queries.md)

---

<a id="location"></a>
## @location

Gives an address a name, so your `@navigation` rules can use the name and the address is written once.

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

The name starts with two hyphens. Inside, `pathname` is the address, or a pattern for it. These are the only rules in the
app's stylesheet that know there are two pages:

<p><img src="../../../../images/css/reference/at-rules/navigation-queries/two-pages.webp" alt="A clip of one app window. On its main page, the quest board, the background is dark brown and the heading is gold. Pressing Pack rules goes to the rules page, where the background is dark green and the heading is green. Pressing Back makes it brown and gold again" width="880"></p>

**Values**

| In `pathname` | It matches | Try |
|---|---|---|
| a plain address | exactly that page | `@location --rules { pathname: "/rules"; }` |
| `:` and a word | any one part of the address in that place | `@location --offer { pathname: "/offer/:number"; }` |
| `*` | anything, including more `/` | `@location --settings { pathname: "/settings/*"; }` |

`pathname` is the only line a `@location` reads.

**Used in:** [Lesson 17, Media and container queries: change styles to fit the space](../../core/17-media-and-container-queries.md)
