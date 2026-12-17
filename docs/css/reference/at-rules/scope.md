---
title: "@scope: keep rules to one element and what's inside it"
description: How to write rules that only reach inside one kind of element, and stop before another.
sidebar_position: 7
kind: reference
---

# @scope: keep rules to one element and what's inside it

<!-- remake: python tools/studio/studio.py take css/reference/at-rules/scope -->

A house rule like *shoes off* stops at the front door. Nobody takes it to mean the whole street. **`@scope` gives CSS
rules a front door.** You name the element they start at, and the rules inside only reach what's in that element.

You want it when a short, natural name is used in more than one place. A quest board has a `.title` at the top, and each
quest card on it has a `.title` too. A rule for `.title` changes them all:

```css
.title {
    color: #ffd257;
}
```

Put the rule inside `@scope (.quest)`, and only the titles inside a quest card change:

```css
@scope (.quest) {
    .title {
        color: #ffd257;
    }
}
```

<p><img src="../../../../images/css/reference/at-rules/scope/overview.webp" alt="A quest board twice: the heading Quest board above a slate quest card titled Feed the wolves, with a dark tip inside it titled Wolves like bones. With .title on its own, all three are gold. Inside @scope (.quest), only the card's two titles are gold, and the heading stays white" width="880"></p>

[Lesson 8: Use scoped styles to change only one element and its contents](../../core/08-style-one-element-and-its-contents-with-scoped-styles.md)
teaches this from the start, with something to try, including scopes your Java gives a whole stylesheet. This page is for
looking things up.

---

## @scope

Uses the rules inside it only inside the elements that its first selector chooses. Here's the board's Java. The card
holds its title and a tip, and the tip has a title of its own:

```java
UIText heading = new UIText("Quest board");
heading.addClass("title");

UIElement quest = new UIElement();
quest.addClass("quest");
UIText name = new UIText("Feed the wolves");
name.addClass("title");
quest.append(name);

UIElement tip = new UIElement();
tip.addClass("tip");
UIText hint = new UIText("Wolves like bones");
hint.addClass("title");
tip.append(hint);
quest.append(tip);

board.append(heading, quest);
```

```css
@scope (.quest) {
    .title {
        color: #ffd257;
    }
}
```

*Feed the wolves* and *Wolves like bones* are gold, because both are inside the `.quest`. *Quest board* isn't touched.

**Values**

| Written | What the rules reach | Try |
|---|---|---|
| `@scope` and a selector in brackets | inside every element the selector chooses | `@scope (.quest) { .title { color: gold; } }` |
| `to` and a second selector | the same, stopping at any element the second selector chooses: that element and everything in it are left alone | `@scope (.quest) to (.tip) { .title { color: gold; } }` |
| `@scope` with no brackets | inside the element Java gave the stylesheet as its scope. In a stylesheet with no scope, that's the whole app | `@scope { .title { color: gold; } }` |
| `:scope`, in a rule inside | the element the scope starts at | `@scope (.quest) { :scope { background: #5c4526; } }` |

---

### Stop at an element with to

`to` and a second selector stop the scope at that element. The element and everything inside it are left alone, as if
they were outside the card:

```css
@scope (.quest) to (.tip) {
    .title {
        color: #ffd257;
    }
}
```

<p><img src="../../../../images/css/reference/at-rules/scope/to.webp" alt="The quest board twice. With @scope (.quest), the card's title and the tip's title are gold. With to (.tip) as well, the card's title is gold and the tip's title stays white" width="880"></p>

It's for a card that holds something with its own look, such as a tip, a picture's caption or another widget.

---

### Style the starting element with :scope

The rules inside `@scope` reach what's inside the element, but not the element itself. **`:scope` is the element the
scope starts at:**

```css
@scope (.quest) {
    :scope {
        background: #5c4526;
        border: 2px solid #ffd257;
    }
}
```

<p><img src="../../../../images/css/reference/at-rules/scope/scope-itself.webp" alt="The quest board twice. With .quest inside @scope (.quest), the slate card is unchanged. With :scope, the card is brown with a gold border" width="880"></p>

`.quest` inside `@scope (.quest)` chooses nothing: it would have to be a `.quest` inside the quest card. A rule can
also start with `>`, as in `> .title`, for the elements directly inside the starting element.

---

### @scope with no brackets

`@scope` with no brackets starts at whatever Java gave its stylesheet as its scope, such as a tip that brings its own
stylesheet. In a stylesheet with no scope, it reaches the whole app, so its rules work as they would with no `@scope`. Lesson 8 builds that tip
and pictures it, in
[step 5](../../core/08-style-one-element-and-its-contents-with-scoped-styles.md#5-make-a-tip-class-with-its-own-stylesheet).

---

## How scopes combine with the rest of the cascade

Each of these is about every `@scope` rule, whichever way it was written.

---

### A scoped rule beats one with no scope, until points decide

A selector inside `@scope` keeps its own points: `.title` there counts the same as `.title` anywhere else, so scoping
doesn't make a rule more specific. **When two rules have the same points, the scoped one wins, whichever is written
last.** When the other rule has more points, it wins:

```css
@scope (.quest) {
    .title {
        color: #ffd257;
    }
}

.title {
    color: #7cc4ff;
}
```

<p><img src="../../../../images/css/reference/at-rules/scope/against-no-scope.webp" alt="The quest board twice, with the scoped gold rule and a later light blue rule with no scope. Against .title, the heading turns light blue and the card's two titles stay gold. Against .quest .title, which has more points, the card's titles are light blue and the heading stays white" width="880"></p>

In the second panel, the later rule is `.quest .title`, with two classes: more points than the scoped `.title`.

---

### The nearer scope wins

When two scoped rules have the same points, the one whose scope starts closer to the element wins, wherever each is
written. Here the board and the card both have a scope, and the card is inside the board:

```css
@scope (.board) {
    .title {
        color: #7cc4ff;
    }
}

@scope (.quest) {
    .title {
        color: #ffd257;
    }
}
```

<p><img src="../../../../images/css/reference/at-rules/scope/nearer.webp" alt="The quest board twice, with the board's scope and the card's scope written in opposite orders. Both times the heading is light blue, from the board's scope, and the card's title is gold, from the card's nearer scope" width="880"></p>

Both pictures are the same: the order the two blocks are written in doesn't matter. The heading is only in the board's
scope, so it's light blue.

---

### Other at-rules inside @scope

[@media](media-and-container-queries.md#media), [@container](media-and-container-queries.md#container-rule),
[@supports](supports.md) and another `@scope` can go inside `@scope`. Their rules are used where both are true: inside the
scope, while the condition holds. An `@scope` inside another one starts inside the outer one's element. **[@layer](layers.md)
can't go inside it,** and is skipped with everything inside it, with a message in the log.

**Used in:** [Lesson 8: Use scoped styles to change only one element and its contents](../../core/08-style-one-element-and-its-contents-with-scoped-styles.md)
