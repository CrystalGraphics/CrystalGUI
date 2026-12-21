---
title: "At-rules: every rule that starts with @"
description: What an at-rule is, each one CrystalGUI has, and the page that explains it.
sidebar_position: 1
kind: reference
---

# At-rules: every rule that starts with @

<!-- remake: python tools/studio/studio.py take css/reference/at-rules/README -->

Most of a stylesheet is rules like this one: a selector, which picks elements, and the styles they get.

```css
.card {
    color: gold;
}
```

**An at-rule is a rule that starts with `@` instead of a selector.** It isn't about which elements to style. It says
something about the stylesheet itself: *only use these rules in a narrow window*, *this is what I mean by the font called
Quest Serif*, *read that other file first*.

```css
@media (max-width: 400px) {
    .card {
        color: tomato;
    }
}
```

That one has a condition and some ordinary rules inside it. Others have no rules inside at all. The word after the `@`
tells you which it is, so find that word below.

Here are six of them at work, each on the page it has below:

<p><img src="../../../../images/css/reference/at-rules/README/overview.webp" alt="Six cards, each labelled with an at-rule. @media: a shop's two cards stacked in a narrow window. @layer: a Buy button that's a gold round one, from the top layer. @scope: a quest card's titles gold and the board's heading white. @counter-style: a list numbered Gold, Silver and Bronze. @supports: a gold badge cut into a triangle. @mixin: three tags with the same border and padding" width="880"></p>

---

## Where to start

[The core ideas of CSS](../../core/README.md) teaches the ones you'll use most, each with something to build:
[@import](../../core/01-stylesheets.md), [@layer](../../core/06-cascade.md#10-put-it-in-a-layer),
[@scope](../../core/12-scoped-styles.md), [@property](../../core/13-variables.md#set-rules-for-a-variable),
[@mixin and @function](../../core/14-mixins-and-functions.md),
[@media, @container and @supports](../../core/17-media-and-container-queries.md),
[@keyframes](../../core/18-animations.md) and [@font-face](../../core/19-fonts.md). This page lists them all, with the page that
has each one's whole entry.

---

## To decide when rules are used

| At-rule | What it does |
|---|---|
| [@media](media-and-container-queries.md#media) | uses some rules only when the window is a certain size, or the theme is light or dark |
| [@container](media-and-container-queries.md#container-rule) | uses some rules only when a panel around the element is a certain size |
| [@custom-media](media-and-container-queries.md#custom-media) | gives a `@media` condition a name, so you write it once |
| [@supports](supports.md) | uses some rules only if CrystalGUI understands a property or a selector |
| [@navigation](navigation-queries.md#navigation) | uses some rules only while your app is showing a certain page |
| [@location](navigation-queries.md#location) | gives one of your app's addresses a name, for `@navigation` to ask about |

---

## To organise your stylesheets

| At-rule | What it does |
|---|---|
| [@import](import.md) | reads another stylesheet into this one |
| [@layer](layers.md) | puts rules in groups, so one group beats another |
| [@scope](scope.md) | keeps some rules to one element and what's inside it |

---

## To reuse CSS

| At-rule | What it does |
|---|---|
| [@mixin and @apply](functions-and-mixins.md#mixin) | names a set of styles, and puts that set into any rule |
| [@function](functions-and-mixins.md#function) | names a calculation, and works it out wherever you call it |
| [@property](../values/registered-variables.md) | gives a CSS variable a default value |

---

## To describe something CSS can then use

| At-rule | What it describes |
|---|---|
| [@keyframes](../motion/animations.md#keyframes) | the steps of an animation |
| [@starting-style](../motion/transitions.md#starting-style) | what an element looks like the moment before it appears, so it can transition in |
| [@font-face](../text/fonts.md#font-face) | a font file of yours |
| [@font-feature-values](../text/font-variants.md#font-variant-alternates) | names for a font's other letter shapes |
| [@font-palette-values](../text/emoji.md) | a set of colours for a colour font |
| [@counter-style](counter-styles.md) | a way of numbering things |
| [@position-try](../layout/positioning/anchor-positioning.md#position-try-rule) | another place for an element to go when it doesn't fit beside its anchor |

---

## From the web, with nothing to do here

`@page` and `@namespace` come along in stylesheets copied from websites and change nothing. `@view-transition` is
[taken](../motion/view-transitions.md#view-transition): it makes an app's page changes view transitions.
[Stylesheets written for a browser](../web-compatibility.md#at-rules-that-do-nothing) says why.
