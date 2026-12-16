---
title: "@navigation and @location: style each page of an app"
description: How to write rules that are only used while your app is showing a certain page, or while it moves between two.
sidebar_position: 9
kind: reference
---

# @navigation and @location: style each page of an app

<!-- remake: python tools/studio/studio.py take css/reference/at-rules/navigation-queries -->

An app can have several pages, such as a shop's *home* page and a page for each offer, and it shows one at a time. You
might want the window's title gold on the offers and white everywhere else. **`@navigation` asks which page the app is
showing, the way [@media](media-and-container-queries.md#media) asks how big its window is.**

Every page has an **address**, which is what you ask about. It reads like the end of a web address:

| The app is showing | Its address |
|---|---|
| a page named `home` | `/home` |
| a page named `offers` | `/offers` |
| a record page `Offer`, for offer number 3 | `/offer/3` |

---

## @navigation

Uses the rules inside it only while the app's pages are as its condition says.

```css
.title {
    color: white;
}

@navigation (at: url-pattern("/offer/:number")) {
    .title {
        color: gold;
    }
}
```

On any offer's page the title is gold. Go back to the home page and it's white. In the pattern, `:number` stands for one
part of the address, whatever it is, so this matches `/offer/3` and `/offer/41`.

**Values**

| Condition | True when | Try |
|---|---|---|
| `at` and a name from [@location](#location) | the app is showing that page | `@navigation (at: --home) { .back { display: none; } }` |
| `at` and `url()` | the app is showing exactly that address | `@navigation (at: url("/offers")) { .title { color: gold; } }` |
| `at` and `url-pattern()` | the address fits the pattern. `:name` is one part of it, and `*` is anything at all | `@navigation (at: url-pattern("/offer/*")) { .title { color: gold; } }` |
| `from` | the app is in the middle of leaving that page | `@navigation (from: --home) { .page { opacity: 0; } }` |
| `to` | the app is in the middle of arriving at that page | `@navigation (to: --offers) { .page { opacity: 0; } }` |
| `between`, with two pages and `and` | it's in the middle of going from the first to the second | `@navigation (between: --home and --offers) { .page { opacity: 0; } }` |
| `history` with `back` | it's in the middle of going back | `@navigation (history: back) { .page { opacity: 0; } }` |
| `history` with `forward` | it's in the middle of going forward again | `@navigation (history: forward) { .page { opacity: 0; } }` |
| `history` with `traverse` | either of those two | `@navigation (history: traverse) { .page { opacity: 0; } }` |
| `history` with `reload` | it's reloading the page it's on | `@navigation (history: reload) { .page { opacity: 0; } }` |
| `phase` with `loading` | a page is on its way and isn't shown yet | `@navigation (phase: loading) { .spinner { display: flex; } }` |
| `phase` with `committed` | the page is shown | `@navigation (phase: committed) { .spinner { display: none; } }` |
| `preview` | the app is showing a page as a preview, before the player has chosen to go there | `@navigation (preview) { .page { opacity: 0.7; } }` |

**How it combines:**

- **`at`, and `phase` with `committed`, last as long as the page does. `from`, `to`, `between` and `history` last a moment:** they
  are true for one restyle, while the app changes page. That's what makes them useful with a
  [transition](../motion/transitions.md): write how the arriving page starts, and the transition carries it to how it
  ends up.
- **Conditions join with `and` and `or`, and `not` reverses one:** `@navigation not (at: --home)`.

**Used in:** no guides at the moment

---

## @location

Gives an address a name, so your `@navigation` rules can use the name and the address is written once.

```css
@location --offer {
    pathname: "/offer/:number";
}

@navigation (at: --offer) {
    .title {
        color: gold;
    }
}
```

The name starts with two hyphens. Inside, `pathname` is the address, or a pattern for it.

Here's an app with two pages, a quest board and the pack's rules. These are the only rules that know there are two:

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

<p><img src="../../../../images/css/reference/at-rules/navigation-queries/two-pages.webp" alt="A clip of one app window. On its main page, the quest board, the background is dark brown and the heading is gold. Pressing Pack rules goes to the rules page, where the background is dark green and the heading is green. Pressing Back makes it brown and gold again" width="880"></p>

[Style each page of an app](../../core/22-style-each-page-of-an-app-with-navigation.md) builds this app, step by step.

**Values**

| In `pathname` | It matches | Try |
|---|---|---|
| a plain address | exactly that page | `@location --home { pathname: "/home"; }` |
| `:` and a word | any one part of the address in that place | `@location --offer { pathname: "/offer/:number"; }` |
| `*` | anything, including more `/` | `@location --settings { pathname: "/settings/*"; }` |

**How it combines:** `pathname` is the only line a `@location` reads.

**Used in:** no guides at the moment
