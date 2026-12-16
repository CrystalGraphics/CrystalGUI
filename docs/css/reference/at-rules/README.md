---
title: "At-rules: every rule that starts with @"
description: What an at-rule is, each one CrystalGUI has, and the page that explains it.
sidebar_position: 1
kind: reference
---

# At-rules: every rule that starts with @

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

## To decide when rules are used

| At-rule | What it does |
|---|---|
| [@media](media-and-container-queries.md#media) | uses some rules only when the window is a certain size, or the theme is light or dark |
| [@container](media-and-container-queries.md#container-rule) | uses some rules only when a panel around the element is a certain size |
| [@custom-media](media-and-container-queries.md#custom-media) | gives a `@media` condition a name, so you write it once |
| [@supports](supports.md) | uses some rules only if CrystalGUI understands a property or a selector |
| [@navigation](navigation-queries.md#navigation) | uses some rules only while your app is showing a certain page |
| [@location](navigation-queries.md#location) | gives one of your app's addresses a name, for `@navigation` to ask about |

## To organise your stylesheets

| At-rule | What it does |
|---|---|
| [@import](import.md) | reads another stylesheet into this one |
| [@layer](layers.md) | puts rules in groups, so one group beats another |
| [@scope](scope.md) | keeps some rules to one element and what's inside it |

## To reuse CSS

| At-rule | What it does |
|---|---|
| [@mixin and @apply](functions-and-mixins.md#mixin) | names a set of styles, and puts that set into any rule |
| [@function](functions-and-mixins.md#function) | names a calculation, and works it out wherever you call it |
| [@property](../values/registered-variables.md) | gives a CSS variable a default value |

## To describe something CSS can then use

| At-rule | What it describes |
|---|---|
| [@keyframes](../motion/animations.md#keyframes) | the steps of an animation |
| [@starting-style](../motion/transitions.md#starting-style) | what an element looks like the moment before it appears, so it can transition in |
| [@font-face](../text/fonts.md#font-face) | a font file of yours |
| [@font-feature-values](../text/font-variants.md#font-variant-alternates) | names for a font's other letter shapes |
| [@font-palette-values](../text/emoji.md) | a set of colours for a colour font |
| [@counter-style](counter-styles.md) | a way of numbering things |
| [@position-try](../layout/anchor-positioning.md#position-try-rule) | another place for an element to go when it doesn't fit beside its anchor |

## From the web, with nothing to do here

`@page`, `@view-transition` and `@namespace` come along in stylesheets copied from websites and change nothing.
[Stylesheets written for a browser](../web-compatibility.md#at-rules-that-do-nothing) says why.
