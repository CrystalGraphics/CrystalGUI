---
title: "@scope: keep rules to one element and what's inside it"
description: How to write rules that only reach inside one kind of element, and stop before another.
sidebar_position: 7
kind: reference
---

# @scope: keep rules to one element and what's inside it

<!-- remake: python tools/studio/studio.py take css/reference/at-rules/scope -->


A house rule like *shoes off* stops at the front door. Nobody takes it to mean the whole street. **`@scope` gives CSS
rules a front door.** You name the element they start at, and the rules inside only reach that element and what's in it.

You want it when a short, natural name is used in more than one place. A quest card has a `.title`, and so does the
window around it. A rule for `.title` hits both.

[Lesson 8: Use scoped styles to change only one element and its contents](../../core/08-style-one-element-and-its-contents-with-scoped-styles.md)
teaches this from the start, with something to try. This page is for looking things up.

<p><img src="../../../../images/css/reference/at-rules/scope/overview.webp" alt="Two titles with the same class. Iron sword, inside the shop, is gold. Feed the wolves, outside it, is white: the scoped rule did not reach it" width="752"></p>

---

## @scope

Uses the rules inside it only within the elements that its first selector picks.

```java
UIElement card = new UIElement();
card.addClass("quest");
UIText title = new UIText("Feed the wolves");
title.addClass("title");
card.append(title);
```

```css
@scope (.quest) {
    .title {
        color: gold;
    }
}
```

*Feed the wolves* is gold, because it's inside a `.quest`. A `.title` anywhere else isn't touched.

**Values**

| Written | What the rules reach | Try |
|---|---|---|
| `@scope` and a selector in brackets | inside every element the selector picks | `@scope (.quest) { .title { color: gold; } }` |
| `to` and a second selector | the same, stopping at any element the second selector picks: that element and everything in it are left alone | `@scope (.quest) to (.tip) { .title { color: gold; } }` |
| `@scope` with no brackets | inside the element its stylesheet was installed on from Java. In an app's own stylesheet, that's the whole app | `@scope { .title { color: gold; } }` |
| `:scope`, in a rule inside | the element the scope starts at | `@scope (.quest) { :scope { background: #2b2118; } }` |

**How it combines:**

- **Only `:scope` reaches the starting element itself.** `@scope (.quest) { .quest { ... } }` doesn't style the card.
- **Scoping doesn't make a selector more specific.** `.title` inside a scope counts the same as `.title` outside one.
- **When two scoped rules are equally specific, the nearer scope wins:** the one whose starting element is closer to the
  element being styled, whichever rule is written last.
- **At-rules that hold rules can go inside it,** such as [@media](media-and-container-queries.md#media),
  [@supports](supports.md), [@container](media-and-container-queries.md#container-rule) and another `@scope`.
- **A whole stylesheet can be scoped from Java instead,** which suits an element that brings its own CSS. The lesson
  above shows both.

**Used in:** [Lesson 8: Use scoped styles to change only one element and its contents](../../core/08-style-one-element-and-its-contents-with-scoped-styles.md)
