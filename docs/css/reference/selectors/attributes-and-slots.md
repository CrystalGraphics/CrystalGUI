---
title: "Attribute selectors and :has-slotted: choose elements by what they hold"
description: How to style an item by how rare it is, or a widget by whether something was put in it.
sidebar_position: 19
kind: reference
---

# Attribute selectors and :has-slotted: choose elements by what they hold

<!-- remake: python tools/studio/studio.py take css/reference/selectors/attributes-and-slots -->

An **attribute** is a named value that an element carries, such as how rare an item is. An **attribute selector**,
written in square brackets, chooses elements by that value. Your Java sets the value, and your CSS decides what each
value looks like.

The same three pieces of text, each with its own rarity, and two rules that give the rare and legendary ones a colour:

```css
.item[rarity="rare"] {
    color: #7cc4ff;
    border-color: #7cc4ff;
}

.item[rarity="legendary"] {
    color: gold;
    border-color: gold;
}
```

<p><img src="../../../../images/css/reference/selectors/attributes-and-slots/attributes.webp" alt="Three slate cards. Stick, which is common, has white text and no border, Fang, which is rare, blue text and a blue border, and Crown, which is legendary, gold text and a gold border" width="880"></p>

| Selector | What it chooses |
|---|---|
| [[name] and its forms](#attribute-selectors) | elements by an attribute's value |
| [:has-slotted](#has-slotted) | a slot that something was put in |

---

## Attribute selectors

Your Java declares an attribute once, with its name and starting value, then sets it on elements:

```java
private static final Attribute<String> RARITY = Attribute.of("rarity", String.class, "");
```

```java
UIText fang = new UIText("Fang");
fang.addClass("item");
fang.set(RARITY, "rare");
```

```css
.item[rarity="rare"] {
    color: #7cc4ff;
}
```

*Fang* turns blue. When Java sets another value, the style follows.

| Selector | Chooses elements whose value | Try |
|---|---|---|
| `[name]` | is anything but empty or `false` | `[rarity]` |
| `[name="text"]` | is exactly the text | `[rarity="rare"]` |
| `[name~="text"]` | is a list of words with spaces between, and one of them is the text | `[tags~="cursed"]` |
| `[name\|="text"]` | is the text, or starts with the text and a hyphen | `[rarity\|="rare"]`, for `rare` and `rare-plus` |
| `[name^="text"]` | starts with the text | `[quest^="daily"]` |
| `[name$="text"]` | ends with the text | `[file$=".png"]` |
| `[name*="text"]` | has the text anywhere in it | `[title*="wolf"]` |

Each card is the same five items, each with a `rarity` and some `tags`, written under its name. One rule, with the
card's selector, gives what it chooses a gold outline and a brown background:

```css
.item[rarity="rare"] {
    outline: 3px solid #ffd257;
    background: #5c4526;
}
```

<p><img src="../../../../images/css/reference/selectors/attributes-and-slots/forms.webp" alt="Eight cards of the same five items: Stick, common, wood; Fang, rare, sharp shiny; Claw, rare-plus, sharp; Crown, legendary, shiny gold; Gem, Rare, shiny. [rarity] chooses all five. [rarity=rare] chooses Fang. [rarity=rare i] chooses Fang and Gem. [rarity|=rare] chooses Fang and Claw. [rarity^=le] chooses Crown. [rarity$=mon] chooses Stick. [rarity*=ar] chooses Fang, Claw, Crown and Gem. [tags~=shiny] chooses Fang, Crown and Gem" width="880"></p>

`[rarity|="rare"]` takes *rare-plus* because the text is followed by a hyphen, but `[rarity^="le"]` and `[rarity*="ar"]`
look at the letters alone: `[rarity*="ar"]` takes *Crown* too, because *legendary* has `ar` in it. `[tags~="shiny"]` takes *Crown*, whose tags are two words, one of them `shiny`.

- **Add an `i` to ignore capital letters,** as in `[rarity="rare" i]`, which also chooses `Rare`.
- **The value is compared as text.** A `Boolean` is `true` or `false`, and an `enum` constant such as `VERY_RARE` is
  written `very-rare`.
- **For a class or an id, write `.name` or `#name`.** `[class]` and `[id]` aren't accepted.
- **An attribute your Java never declared** is chosen by no selector.
- **It counts as much as a class** when two rules disagree: see
  [the cascade](../../core/04-fix-conflicting-rules-with-the-cascade.md).

**Used in:** [Lesson 2: Use selectors to choose which elements your CSS changes](../../core/02-choose-elements-with-selectors.md)

---

## :has-slotted

A **slot** is the position in a widget's shadow tree where the elements you add to the widget appear.
[Lesson 7: Use ::part() to style the parts of an element, such as a slider's handle](../../core/07-style-element-parts-with-part.md)
explains both. `:has-slotted` chooses a slot that has at least one of your elements in it, so a widget can show
something only while it's empty.

This is a widget's own Java: a slot with the text *No rewards yet* inside it, which shows while the slot is empty.

```java
ShadowRoot root = attachShadow();
UISlot slot = new UISlot();
slot.append(new UIText("No rewards yet"));
root.append(slot);
```

The widget gives its shadow tree a stylesheet once it's on the screen:

```java
document().styles().addStylesheet(StyleSheet.parse(css), root);
```

Where `css` is:

```css
slot {
    opacity: 0.5;
}

slot:has-slotted {
    opacity: 1;
}
```

While the widget holds nothing, the slot is faded. When Java appends an element to the widget, the slot has it, and
shows at full strength.

**Used in:** no guides at the moment
