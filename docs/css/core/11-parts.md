---
title: "Parts: style the pieces inside an element"
description: Learn what parts, light trees and shadow trees are, then find and style the parts of checkboxes, sliders and buttons.
sidebar_position: 12
kind: lesson
---

# Parts: style the pieces inside an element

<!-- remake: python tools/studio/studio.py take css/core/11-parts -->

Here's how you'd make the small quest panel from [Introduction to CSS](../introduction/01-introduction-to-css.md):

```java
UIText title = new UIText("Feed the wolves");        // a piece of text
Button accept = new Button("Accept");                // a button

UIElement panel = new UIElement();                   // an empty panel
panel.append(title, accept);                         // put the text and the button inside it
```

This was your very first rule:

```css
text {
    color: gold;
}
```

It says ***"Find all the text, and make it gold."*** *Feed the wolves* turns gold. But the word *Accept* doesn't, even
though it's text too. **So why does the rule miss it?**

Look at the Java again. You made *Feed the wolves* yourself, with `new UIText(...)`. But for *Accept*, you only gave the
button a word:

```java
Button accept = new Button("Accept");
```

**The button then made its own `UIText` to show that word.** So players see two pieces of text, but you only made one of
them. Your rule finds the text you made. It doesn't find the text that the button made for itself.

The word *Accept* is one of the button's **parts**. **Parts are the smaller elements that an element is made from.** A
checkbox has parts too: the square that players tick, and the words beside it.

To style a part, you need a kind of selector you haven't used yet, called **`::part()`**. **In this lesson, you'll learn
how it works, then use it on the [starter quest board](00-starter-quest-board.md).** You'll change the
checkbox's square, add a slider with a gold handle, and make the word on a button move when players press it.

Here's the board at the end of this lesson. The checkbox's square is dark brown, the slider is gold, and the mouse is
over *Find the lost wolf*, so its *Accept* is underlined:

<img src="../../../images/css/core/11-parts/finished.webp" alt="The board at the end of the lesson. The checkbox is ticked, the slider's line and handle are gold, and the mouse is over Find the lost wolf, so the word Accept in that panel is underlined" width="636">

**Get ready to:**

- turn the word *Accept* gold, and find out why your first rule couldn't
- find the name of any part, so you can style it
- change a part when players point at its element, press it or tick it
- choose exactly which elements' parts you change

We'll start with the word *Accept*. You don't need to copy any code until step 1, where you'll go back to the quest
board.

---

## Where you'd use it

On every control CrystalGUI gives you. A slider, a checkbox, a progress bar and a dropdown all come with pieces inside them that
you didn't make. Here, each of those pieces has a look of its own:

<p><img src="../../../images/css/core/11-parts/make.webp" alt="Four small game UIs whose controls have had their parts styled: a volume slider with a thick orange line and a round white handle, a settings list with green round ticks, a boss's health bar that fades from red to orange, and an open dropdown with a purple list" width="880"></p>

- **`slider::part(thumb)`:** the handle, and the line on each side of it.
- **`checkbox::part(mark)`:** the square that gets ticked.
- **`progressbar::part(fill)`:** how much of a boss's health is left.
- **`dropdown::part(menu)`:** the list that opens.

<details>
<summary>The CSS for these</summary>

**`slider::part(thumb)`**

```css
.col { width: 220px; gap: 18px; }
.col text { font-size: 22px; font-weight: bold; }
.v { width: 220px; height: 34px; }
.v::part(fill) { height: 12px; background: #ff9f43; }
.v::part(spacer) { height: 12px; background: #141a26; }
.v::part(thumb) { border: 4px solid #ff9f43; background: white; }
```

**`checkbox::part(mark)`**

```css
.col { width: 200px; gap: 16px; }
checkbox { color: #f8fafc; font-size: 20px; }
checkbox::part(mark) {
    border: 2px solid #56657f; border-radius: 50%; background: #1d2431;
}
checkbox:checked::part(mark) { border-color: #54d98c; background: #2f8f5d; }
checkbox:checked::part(label) { color: #54d98c; }
```

**`progressbar::part(fill)`**

```css
.col {
    width: 230px;
    gap: 12px; align-items: center;
}
.col text { font-size: 22px; font-weight: bold; }
.hp {
    width: 230px; height: 26px;
    border: 3px solid #141a26; border-radius: 13px; background: #141a26;
}
.hp::part(fill) { border-radius: 10px; background: linear-gradient(to right, #b01e1e, #ff9f43); }
```

**`dropdown::part(menu)`**

```css
.col { height: 170px; }
.d {
    height: 40px;
    padding-left: 14px;
    border-radius: 12px; background: #4b3a73; color: white;
    font-size: 19px;
}
.d::part(menu) {
    border-radius: 12px; background: #2a2140; color: #cbb0ff;
}
menuitem::part(label) { padding: 6px 14px; }
```

</details>

---

## Parts: the elements you didn't make

Suppose the builder brings a wardrobe into the house. It's one piece of furniture, but it has doors and handles. **The
builder didn't make those.** They came with the wardrobe. Now your list says:

> - Paint **every door** white.

You mean the doors that the builder put into the house, so those are the ones the decorator paints. They leave the
wardrobe's doors alone. To change those, your list has to mention the wardrobe too:

> - Paint **the wardrobe's doors** gold.

Your button is like the wardrobe. You put the button in the panel, and its word came with it. A rule for `text` is like
*every door*, so it leaves the word alone. To change the word, your rule has to say **which element** it belongs to, and
**which part** of that element it is.

### Turn the word Accept gold

You know which element it is: the button. But which part? **Each part you can style has a name.** Here's a shorter
version of the Java inside `Button` that makes the word and names it:

```java
UIText label = new UIText("Accept");        // makes the word
label.set(Attribute.PART, "label");         // gives it the part name "label"
```

You use `addClass(...)` to give an element a class. In the same way, `Button` uses `set(Attribute.PART, ...)` to give
the word a **part name**. Its name is `label`, so now you have both halves:

```css
button::part(label) {
    color: gold;
}
```

| In the rule | What it chooses |
|---|---|
| `button` | the **element**: every button |
| `::part(label)` | the **part** of it called `label`. Write two colons, then `part`, then the part's name in brackets |

There are no spaces in `button::part(label)`. The rule says ***"Find every button, and make its label gold."*** **Now
the word *Accept* turns gold.**

Here's the small quest panel with each rule. On the left, `text` turns *Feed the wolves* gold, but not *Accept*. On the
right, `button::part(label)` turns *Accept* gold:

<img src="../../../images/css/core/11-parts/accept-gold.webp" alt="A small panel with Feed the wolves and an Accept button, twice. With text and gold, Feed the wolves is gold but Accept isn't. With button::part(label) and gold, Accept is gold but Feed the wolves isn't" width="880">

**Why two colons?** One colon starts a state, such as `:hover`, which is about the element you've already chosen: is the
mouse over it? Two colons tell CSS that you're choosing a **different element**, a piece of the one before them. CSS
calls a piece like that a **pseudo-element**, and writes it with two colons, so you can tell the two kinds apart at a
glance.

Here are both of your rules, beside the decorator's list:

| On the decorator's list | In CSS | What it chooses |
|---|---|---|
| every door | `text` | the text you made, *Feed the wolves* |
| the wardrobe's doors | `button::part(label)` | the word that the button made, *Accept* |

A rule that doesn't use `::part()`, like the first one, is an **ordinary rule**. **Ordinary rules can't choose parts.**

### Other elements have parts too

A checkbox makes its square in the same way. Here's how CrystalGUI's `Checkbox` does it, with the rest of its code left
out. This time, the name is in a constant called `MARK_PART`:

```java
public static final String MARK_PART = "mark";        // the name

UIElement mark = new UIElement();                     // makes the square
mark.set(Attribute.PART, MARK_PART);                  // gives it that name
```

**What would you write before the `{` to choose the square?** Decide, then compare it with this rule:

```css
checkbox::part(mark) {
    border-radius: 50%;
}
```

This says ***"Find every checkbox, and make the corners of its mark completely round."*** The square becomes a circle,
and the words stay the same. Some other elements have parts too, but not all of them do:

| In Java | What you see | The names of its parts |
|---|---|---|
| `new Button("Accept")` | a button with a word on it | `label` is the word |
| `new Checkbox("Hide accepted quests")` | a square with words beside it | `mark` is the square, and `label` is the words |
| `new ProgressBar()` | a bar that fills up | `fill` is the coloured bar that shows how much is done |
| `new UIText("Feed the wolves")` | a piece of text | it doesn't have any |
| `new UIElement()` | nothing, until CSS gives it a background or a border | it doesn't have any |

Here's a button, a checkbox and a slider, with each part outlined and its name beside it:

<img src="../../../images/css/core/11-parts/parts-map.webp" alt="A button, a checkbox and a slider, with six numbered outlines: the button's label, the checkbox's mark and label, and the slider's fill, thumb and spacer" width="880">

- **You don't choose a part's name.** It comes from the Java class that makes the part. In [step
  5](#5-find-the-names-of-its-parts), you'll find the names of a slider's parts yourself.
- **The names have to match exactly**, including capital letters. `::part(Mark)` doesn't find `"mark"`.
- **Different elements can use the same name.** The words on a button and beside a checkbox are both called `label`.
  `button::part(label)` only chooses the words on buttons.
- **A part name isn't a class or an id.** `.mark` and `#mark` don't choose the square.
- **If a part doesn't have a name, `::part()` can't choose it.**

You can style parts now, but there's still one question left. The word *Accept* is a `UIText`, and so is *Feed the
wolves*. **So how can CSS tell them apart?** It doesn't know who made each one. It only looks at which **tree** they're
in.

---

## The light tree and the shadow tree

The maps in these lessons show which elements are inside which. A map like that is called a **tree**, because it divides
into branches. **An element can keep other elements in two separate trees:**

- **Its light tree** holds the elements that you put inside it with `append(...)`.
- **Its shadow tree** holds the elements that it's made from, such as its parts.

Think of a bedroom and its wardrobe. The bed and the wardrobe are **in** the bedroom, because the builder put them
there. That's like the light tree. The wardrobe's doors are part **of** the wardrobe, because it came with them. That's
like the shadow tree.

The names don't mean that one is bright and the other is dark. **Players see the elements in both trees.** The
difference is that ordinary rules can find elements in a light tree, but they can't look inside a shadow tree.

### The light tree: what you put inside an element

You already use light trees. Each time your Java puts one element inside another, `append(...)` adds it to a **light
tree**:

```java
UIElement panel = new UIElement();
panel.addClass("panel");

panel.append(title, accept);        // puts both of them in the panel's light tree
```

`append(...)` is used on `panel`, so the title and the button go into the **panel's** light tree:

```text
panel
└─ its light tree
   ├─ title         Feed the wolves
   └─ accept        the button
```

A space means *anywhere inside*, and [&gt;](../reference/selectors/selectors.md#inside-another-element) means *directly inside*. **Both of them look through light trees**, so this
rule finds the title:

```css
.panel text {
    color: gold;
}
```

It says ***"Find all the text anywhere inside a panel, and make it gold."*** It looks in the panel's light tree, then in
the light tree of each element there, and so on. *Feed the wolves* turns gold. The word *Accept* doesn't, because it
isn't in the panel's light tree or the button's.

- **Every space and `>` you've used in these lessons looked through light trees.** Your app's page has a light tree too,
  and that's how a selector with only one name, such as `text`, finds its elements.
- **In Java, `children()` gives you the elements directly inside a light tree.** Here, `panel.children()` gives you the
  title and the button.

### The shadow tree: what an element is made from

So where's the word *Accept*? You've already seen how `Button` makes it and names it. The first and last lines here are
new, and they say where it goes:

```java
ShadowRoot shadow = attachShadow();        // gives the button a shadow tree

UIText label = new UIText("Accept");       // makes the word
label.set(Attribute.PART, "label");        // gives it the part name "label"

shadow.append(label);                      // puts it in the shadow tree
```

- **`attachShadow()`** gives the button its own **shadow tree**. The **shadow root** it returns is the top of that tree.
  In Java, that's a `ShadowRoot`.
- **`shadow.append(label)`** puts the word in the shadow tree. **Look at what comes before `.append(...)`.** It's
  `shadow`, the shadow root, not the button. That's the only difference from `panel.append(title, accept)`.

Here's the map again, with the button's shadow tree:

```text
panel
└─ its light tree
   ├─ title               Feed the wolves
   └─ accept              the button
      └─ its shadow tree
         └─ label         the word Accept
```

An ordinary rule can find the button, because it's in the panel's light tree. **But it can't look inside the button's
shadow tree**, so it never finds the word. These two rules show the difference:

```css
button text {
    color: gold;             /* looks in the button's light tree: no text there */
}

button::part(label) {
    color: gold;             /* looks for its part called label: the word Accept */
}
```

**Only the second rule turns the word gold.** The first says ***"Find all the text anywhere inside a button."*** That
means text in its light tree, and there isn't any.

- **A shadow tree hides everything inside it.** If an element in a shadow tree has its own light tree, ordinary rules
  can't look inside that light tree either. [A dropdown's list](#a-dropdowns-list) is like this.
- **In Java, `shadowRoot()` gives you an element's shadow root.** `accept.children()` is empty, because nothing is in
  its light tree. The word is in `accept.shadowRoot().children()`.
- **Java's `querySelector(...)` finds an element with a CSS selector, and only searches light trees.**
  `accept.querySelector("text")` gives you `null`, but `accept.shadowRoot().querySelector("text")` gives you the word.
- **Not every element has a shadow tree.** If it doesn't, such as a `UIText` or your panel, `shadowRoot()` gives you
  `null`.

### The same text in each tree

To see that only the tree matters, let's put the same text in both. The first quest keeps its title in its **light
tree**:

```java
UIText lightTitle = new UIText("Feed the wolves");

UIElement lightQuest = new UIElement();
lightQuest.addClass("quest");
lightQuest.append(lightTitle);                        // in its light tree
```

The second keeps its title in its **shadow tree**, and gives it a part name:

```java
UIText shadowTitle = new UIText("Feed the wolves");
shadowTitle.set(Attribute.PART, "title");

UIElement shadowQuest = new UIElement();
shadowQuest.addClass("quest");

ShadowRoot shadow = shadowQuest.attachShadow();
shadow.append(shadowTitle);                           // in its shadow tree
```

Both quests have the class `quest`, and both titles are a `UIText`. On the screen, **they look exactly the same**.
Here's a rule that tries to change them both:

```css
.quest text {
    color: gold;
}
```

**Which title turns gold?** Decide before you look at the table. Then do the same for the other two rules:

| Rule | The title in the light tree | The title in the shadow tree |
|---|---|---|
| `.quest text { color: gold; }` | **turns gold** | doesn't change, because an ordinary rule can't look inside a shadow tree |
| `.quest::part(title) { color: gold; }` | doesn't change. `::part()` only chooses elements in a shadow tree | **turns gold** |
| `.quest { color: gold; }` | **turns gold**, because it inherits the colour | **turns gold**, because it inherits the colour too |

Here are the two quests, first with no rule, then with the first rule. The top title is in the light tree, and the
bottom one is in the shadow tree. Only the top one turns gold:

<img src="../../../images/css/core/11-parts/same-text.webp" alt="Two lines that both say Feed the wolves, twice. With no rule, both are white. With .quest text, only the top one, in the light tree, is gold" width="880">

The last row might surprise you. **An ordinary rule can't choose an element in a shadow tree, but that element can still
inherit.** The rule only chooses the two quests. They both pass their colour down to their titles, whichever tree each
title is in. In the same way, the starter's `.accept` rule makes the word *Accept* dark brown.

### One element can use both

Some elements come with parts, and also hold the elements you give them. A `ScrollerView` is one. It lets players scroll
its contents, so it needs scrollbars **and** your elements:

```java
ScrollerView list = new ScrollerView();
list.append(new UIText("Feed the wolves"));        // in its light tree
```

Your Java adds the text to its light tree. `ScrollerView` keeps the scrollbars in its shadow tree:

```text
list
├─ its light tree
│  └─ text                Feed the wolves
└─ its shadow tree
   ├─ slot                shows everything in the light tree here
   ├─ v-scroller          the scrollbar on the right
   ├─ h-scroller          the scrollbar along the bottom
   └─ corner              the square where they meet
```

The shadow tree also has a **slot**. **It's the position where the elements from the light tree appear.** In Java, it's
a `UISlot`. It isn't an item slot, like the ones in your inventory. Your text appears in the slot, but **it's still in
the light tree**, so ordinary rules can choose it:

| Selector | What it chooses |
|---|---|
| `scrollerview text` | *Feed the wolves*, because it's in the light tree |
| `scrollerview scroller` | nothing. The type of each scrollbar is `scroller`, but they're both in the shadow tree |
| `scrollerview::part(v-scroller)` | the scrollbar on the right, by its part name |

**If an element has a shadow tree with no slot, the elements in its light tree don't appear on the screen.** A button's
shadow tree has a slot too, after its word. We left it out of the map above. A checkbox doesn't have one, so compare the
two:

```java
Button accept = new Button("Accept");
Checkbox hide = new Checkbox("Hide accepted quests");

accept.append(new UIText("!"));         // appears after the word Accept
hide.append(new UIText("New"));         // doesn't appear
```

The `!` is in the button's light tree, and the word *Accept* is in its shadow tree. So `button > text` chooses the `!`,
but not the word. They're both a `UIText`, so **only their trees are different.**

### Both trees side by side

| | Light tree | Shadow tree |
|---|---|---|
| **What's in it** | the elements you put inside another element | the elements that an element is made from |
| **On your board** | each panel's title, details and bottom row | each button's word, and the checkbox's square and words |
| **How Java adds to it** | `panel.append(title)` | `attachShadow()` once, then `append(...)` on the shadow root, as in `shadow.append(label)` |
| **What to use it for in your own elements** | elements that other Java adds, such as a panel's title | elements that every copy is made from, such as a checkbox's square |
| **How Java looks inside it** | `panel.children()` | `accept.shadowRoot().children()` |
| **Can ordinary rules look inside it?** | yes, unless it's inside a shadow tree | no |
| **How CSS chooses an element in it** | an ordinary selector, such as `.panel text` | `::part()`, if the element has a part name |
| **Do elements in it inherit styles?** | yes | yes |
| **Do players see it?** | yes. But if that element has a shadow tree too, the shadow tree needs a slot | yes |

### Why parts are kept separate

**A shadow tree protects an element from rules that weren't meant for it.** Suppose the word on a button was in the
button's light tree. Then `.panel text` would choose that word too, and so would `text` on its own. A rule for your
titles would also change the words on every button, checkbox and dropdown, so you'd have to change them all back.

Instead, each element keeps its own parts safe, and gives a name to the ones you can change. **You only change a part
when you choose it with `::part()`, or when it inherits a style.**

### What other guides call them

You've already met **pseudo-element**, CSS's name for what `::part()` chooses. Other guides and tools may also say
**light DOM** for a light tree, and **shadow DOM** for a shadow tree. The element that a shadow tree belongs to is called its **host**. For example, the button is
the host of the shadow tree with the word *Accept* in it. In these pages, we always say **light tree** and **shadow
tree**.

---

## What you'll do

The steps are in three sections. Each section ends with something that works, so you can stop there and come back later:

1. [Style the checkbox's square](#style-the-checkboxs-square)
2. [Find and style a slider's parts](#find-and-style-a-sliders-parts)
3. [Choose exactly which parts change](#choose-exactly-which-parts-change)

After the steps, you can look up [every part of each element](../reference/selectors/parts.md), how to reach [parts inside
other parts](#parts-inside-other-parts), and how to [give your own element parts](#give-your-own-element-parts).

---

## What you need

- **[Introduction to CSS](../introduction/01-introduction-to-css.md), finished.** You'll use states, such as `:hover`
  and `:checked`, which [Lesson 8, States: style elements when they're hovered, pressed or disabled](08-states.md) explains in full.
- **A fresh copy of [the starter quest board](00-starter-quest-board.md),** open in the game.
- **`src/main/resources/assets/wolfquest/ui/styles/quest.css`,** open in your editor. **Put each new rule at the end of
  the file**, unless a step gives you another place. When a step asks you to guess, wait until you've guessed before you
  save. Save all your other changes straight away.
- **`QuestPage.java` and `WolfQuest.java`,** in `src/main/java/com/example/wolfquest/`. You'll only change them in step
  4.

---

## Style the checkbox's square

First, you'll see an ordinary rule miss the square. Then you'll choose it by its name, and give it a colour for when the
checkbox is ticked.

### 1. Try an ordinary rule

The checkbox's square is still CrystalGUI's dark grey, so it doesn't match the brown board. Let's give it the same
border and very dark brown background as the search box beside it. You know that takes `::part()`. But first, let's try an ordinary rule on your own board, so you'll recognise what happens if
you ever forget. The square's type is `element`. **This rule won't work**, and you'll fix it in the next step. Add it,
but don't save the file:

```css
checkbox element {
    border: 1px solid #5c4526;
    background: #1b140e;
}
```

This says ***"Find every element with the type element, anywhere inside a checkbox. Give it a brown border and a very
dark brown background."*** **Which of the checkbox's two trees does this selector look in, and which one is the square
in?** Make your guesses, then save.

**You should see:** nothing changes. That's right. The space looks in the checkbox's **light tree**, but the square is
in its **shadow tree**.

**If you don't:** if the checkbox or the row around it changed, check that the selector is `checkbox element`, with only
a space between the two words.

The starter's Java put the checkbox in the **light tree** of `options`, so `.options checkbox` would choose it:

```java
options.append(search, hide);
```

But the Java never runs `hide.append(...)`, so the checkbox's own light tree is empty. `Checkbox` used its shadow root
to add the square, so it's in the shadow tree.

### 2. Choose the square by its name

The square is the part called `mark`. In the rule you added, change the selector from `checkbox element` to
`checkbox::part(mark)`. Leave the rest as it is:

```css
checkbox::part(mark) {
    border: 1px solid #5c4526;
    background: #1b140e;
}
```

**Check that there are two colons, and no spaces.** States have one colon, as in `:hover`, but `::part()` has two. The
name in the brackets has to match the part's name exactly. Save the file, then tick and untick the checkbox.

**You should see:** the square is very dark brown, with a brown border. When you tick it, you still see the tick, but
the square stays dark brown. The words look the same as before. Here's the checkbox up close, first not ticked, then
ticked:

<img src="../../../images/css/core/11-parts/step-2.webp" alt="The checkbox up close, not ticked and ticked. Its square is very dark brown with a brown border both times, with a tick in the second" width="754">

**If you don't:** if the square hasn't changed, check both colons and the spelling of `mark`. If you misspell a part's
name, the log won't mention it, because that isn't an error. There's no part with that name, so the rule doesn't choose
anything.

You changed one part, and left the rest of the checkbox alone. But before this step, the square changed colour when you
ticked it or pointed at it, and now it doesn't. The built-in rules for that are `checkbox:checked::part(mark)` and
`checkbox:hover::part(mark)`. They both set `background`, so **your rule beats them**, even though they have more
points. It's the same reason the starter's gold `.accept` rule beats the built-in rule for disabled buttons, in [Lesson 5, Built-in styles: change how elements look by default](05-built-in-styles.md). The tick still appears because it comes from
`overlay`, which draws a picture in front of an element. Your rule doesn't set it, so the built-in one still works.

### 3. Change the square when it's ticked

Let's give the square its own colours for both states. **When players tick the checkbox, which element has the state
`:checked`: the checkbox or its square?** Make your guess, then add these two rules:

```css
checkbox:hover::part(mark) {
    border-color: #fff0a8;
}

checkbox:checked::part(mark) {
    border-color: yellowgreen;
    background: darkolivegreen;
}
```

It's **the checkbox**, so `:checked` goes straight after `checkbox`. The second rule says ***"Find every checkbox, but
only while it's ticked. Give its mark a yellow-green border and a dark olive green background."***

Both rules have a type, a state and a part, so they each have 12 points. They beat `checkbox::part(mark)`, which only
has 2. If players point at a ticked checkbox, both rules choose its square, and the lower one sets the border's colour.
**So the rule for `:checked` goes last.**

**You should see:** while the checkbox isn't ticked, the square's border turns pale gold when you point at the square or
its words. When you tick it, the square turns dark olive green, with a yellow-green border.

**If you don't:** check that each state is **before** `::part(mark)`, and that there are no spaces.

What happens if the state goes after the part? In the second rule, change the selector to
`checkbox::part(mark):checked`, and save. Tick the checkbox, and its square stays dark brown. Now the rule looks for a
mark that has `:checked`, but only the checkbox ever has that state:

| Selector | Which element needs the state |
|---|---|
| `checkbox:checked::part(mark)` | the checkbox |
| `checkbox::part(mark):checked` | the mark |

Here's the checkbox up close in all four cases: not ticked, with the mouse over it, ticked, and ticked with the state
after the part:

<img src="../../../images/css/core/11-parts/step-3.webp" alt="The checkbox up close four times. Not ticked, the square is dark brown. With the mouse over it, its border is pale gold. Ticked, it's dark olive green with a yellow-green border. With the state after the part, the ticked square stays dark brown" width="880">

**Change the selector back to `checkbox:checked::part(mark)`, and save again.**

The whole checkbox now matches your board, whether it's ticked or not.

---

## Find and style a slider's parts

You've seen the line that sets the name `mark`. But what if you need a part of another element? You'll add a slider,
then find the names of its parts yourself.

### 4. Add a slider

**This step is setup, so it's mostly Java.** A slider has more parts than a checkbox, so it's good for learning how to
find them. Players will use it to choose how many wolves are in their pack.

Make these four changes. First, in `QuestPage.java`, add this line below the `import` for `Checkbox`:

```java
import com.crystalgui.widget.control.Slider;
```

Second, find this line in the constructor:

```java
        append(heading, options, quests, status, note);
```

Replace it with these lines:

```java
        UIText packSize = new UIText("Wolves in your pack: 1");

        Slider wolves = new Slider();
        wolves.setRange(1, 10);
        wolves.setStep(1);
        wolves.attachListener(count -> packSize.setText("Wolves in your pack: " + Math.round(count)));

        UIElement pack = new UIElement();
        pack.addClass("pack");
        pack.append(packSize, wolves);

        append(heading, options, quests, status, pack, note);
```

- **`setRange(1, 10)`** lets players choose any number from 1 to 10. **`setStep(1)`** makes the slider move one whole
  number at a time.
- **`attachListener(...)`** runs its code each time the number changes, and puts the new number in the text. A slider's
  number has a decimal point, so **`Math.round(count)`** turns `3.0` into `3`.
- **`pack`** is a container for the text and the slider. The last line puts it between the status strip and the note.

Third, the new row needs a taller window. In `WolfQuest.java`, find this line:

```java
            .window(w -> w.size(800, 480))
```

Change `480` to `520`:

```java
            .window(w -> w.size(800, 520))
```

Fourth, add three rules to `quest.css`. They put the text and the slider in a row, make the text fill the empty space,
and make the slider narrower and shorter:

```css
.pack {
    flex-direction: row;
    align-items: center;
    gap: 12px;
}

.pack text {
    flex-grow: 1;
}

slider {
    width: 220px;
    height: 26px;
}
```

Save all three files, restart the game, and open **Wolf quest**. If you can't see *New quests arrive every morning.*,
drag the bottom edge of the window down until you can. CrystalGUI has remembered its old size. Then drag the slider's handle.

**You should see:** a new row with *Wolves in your pack: 1* on the left, and a slider on the right. The slider has a
round handle on a thick line. As you drag the handle to the right, the number goes up, and the line to the left of the
handle is a different colour:

<img src="../../../images/css/core/11-parts/step-4.webp" alt="The board with its new row under the status strip: Wolves in your pack: 1 on the left, and a slider on the right" width="636">

**If you don't:**

- **There's no new row:** check that the last `append(...)` in the constructor has `pack` in it, then restart the game.
- **The number doesn't change:** check the line that starts with `wolves.attachListener`.

### 5. Find the names of its parts

To style the handle, you need its name. **The names come from the element's Java class.** Open `Slider` as you do to
find its type: hold **Ctrl** (**⌘** on a Mac), and click `Slider` in `QuestPage.java`. Then look for names that end in
`_PART`:

```java
public static final String FILL_PART = "fill";
public static final String THUMB_PART = "thumb";
public static final String SPACER_PART = "spacer";
```

**The word in quotes is the part's name in CSS.** So the slider has parts called `fill`, `thumb` and `spacer`. Another
line gives each part its name. It's the one that uses `Attribute.PART`:

```java
part.set(Attribute.PART, partName);
```

`Slider` runs that line for each part it makes, and `partName` is the name from `FILL_PART`, `THUMB_PART` or
`SPACER_PART`. You can find the name of any part in this way:

1. Open the element's Java class.
2. Look for names that end in `_PART`. The name is in quotes.
3. If there aren't any, search for `Attribute.PART`. The second value in its brackets is the part's name. If it isn't in
   quotes, find the line that sets it.
4. If there isn't one, look in the class it extends. For example, `Tab` extends `Button`, so a tab also has a part
   called `label`.

Now you know the names, but which part is which? You can find out with a red outline, like [the test rule](03-selectors.md#1-test-any-selector) in the selectors lesson. Drag the handle to about
halfway, then add this rule:

```css
slider::part(fill) {
    outline: 2px solid red;
}
```

**Before you save, guess which one of the slider's three parts is `fill`.** Then save. Next, change `fill` to `thumb`,
and save. Then change `thumb` to `spacer`, and save again.

**You should see:** the red outline goes around a different part each time:

| Part | What the outline goes around |
|---|---|
| `fill` | the line to the left of the handle |
| `thumb` | the handle |
| `spacer` | the line to the right of the handle |

Here's the slider with each of the three outlines:

<img src="../../../images/css/core/11-parts/step-5.webp" alt="The slider row three times, each with a red outline: around the line left of the handle for fill, around the handle for thumb, and around the line right of the handle for spacer" width="880">

**If you don't:** if there's no red outline, check both colons and the part's name. If you can't see one of the lines,
move the handle closer to the middle.

**Delete the test rule, and save again.** You can now find any part of any element, and see exactly where it is. The
tables in [::part(): the parts of every element](../reference/selectors/parts.md) save you from looking in each class.

### 6. Make the slider gold

Now you can choose each part, let's make the slider look hot: a line that glows from red to gold, up to a golden handle.

```css
slider::part(fill) {
    background: linear-gradient(to right, #e0562b, gold);
    box-shadow: 0 0 12px #ff9d1c;
}

slider::part(spacer) {
    background: #1b140e;
}

slider::part(thumb) {
    border-color: #f4e9d8;
    background: #d9a93f;
    transition: all 0.15s ease-out;
}
```

Can you read all three as sentences? The first says ***"Find every slider. Fill its line from red to gold, and put an orange
glow around it."*** The last one says ***"Find every slider. Give its thumb a border in the board's
text colour, and a gold background."*** That's the board's cream, and the same gold as the **Accept** buttons.

The built-in styles still set the size, round corners and thickness of each part, because your rules don't mention them.

**You should see:** a glowing line on the left of the handle, hotter and hotter towards the gold, and a very dark brown one on
the right. The handle is gold, with a cream border:

<img src="../../../images/css/core/11-parts/step-6.webp" alt="The slider row. Left of the handle, the line glows and goes from red to gold. Right of it, the line is very dark brown. The handle is gold with a cream border" width="880">

**If you don't:** find the part with the wrong colour, then check its name in the rule. The table in step 5 shows which
name goes with which part.

### 7. Make the handle react to the mouse

The **Accept** buttons get lighter when players point at them, and darker when they press them. Let's make the slider's handle do
the same, and swell up as if it's glad to see you. **Where does each state go: after `slider`, or after `::part(thumb)`?** Think about what happens if you point
at the line, not the handle. Make your guess, then add these rules:

```css
slider:hover::part(thumb) {
    background: #f0c865;
    transform: scale(1.3);
}

slider:active::part(thumb) {
    background: #b8862b;
}
```

They go after **`slider`**. Look at this line in `Slider`, which it runs for each of its parts:

```java
part.setHitTest(false);
```

**`setHitTest(false)` makes the mouse ignore an element**, as if it weren't there. When you point at the handle or
either line, CrystalGUI counts that as pointing at the **slider**. So the slider gets the states, and its parts never
do.

Both rules have 12 points, so `:active` goes last, as it does for the starter's buttons. Point at the slider, then drag its
handle.

**You should see:** the handle grows and turns a lighter gold when you point anywhere on the slider, even at the line. It turns
darker while you drag it. When you let go and move the mouse away, it goes back to the first gold. Here's the slider up
close: as it is, with the mouse over its line, and while you drag its handle:

<img src="../../../images/css/core/11-parts/step-7.webp" alt="The slider row three times: the handle gold as it is, bigger and lighter gold with the mouse over the line, and darker gold while it's dragged" width="880">

**If you don't:** check that `:hover` and `:active` come straight after `slider`, and that the `:active` rule is below
the `:hover` one.

**Some parts do react to the mouse.** For example, the button that closes a `Tab` is a part that players can press on
its own. To change it when players point at that button, put the state **after** the part: `tab::part(close):hover`.
[Parts that can have their own states](../reference/selectors/parts.md#parts-that-can-have-their-own-states) lists the rest.

You've now styled every part of a slider, and you found their names yourself!

---

## Choose exactly which parts change

So far, your rules have changed the parts of every checkbox or slider. You can also choose only some of them. First,
let's see when you need `::part()` at all.

### 8. Move only the word

When players press **Accept**, the button gets darker. It would feel more like a real button if the word moved down a
little too. You want to move **only the word**, not the whole button:

```css
button:active::part(label) {
    transform: translate(0, 2px);
}
```

This says ***"Find every button, but only while it's being pressed. Move its label down 2 pixels."*** `transform` can
move an element, and `translate(0, 2px)` moves it `0` to the right and `2px` down. The [transform
entry](../reference/motion/transforms.md#transform) explains its other values.

The starter's `.accept` rule already sets the word's **colour**, without using `::part()`. **So why does moving the word need
`::part()`?** Make your guess, then save. Press and hold the left mouse button on an **Accept** button. **To see the
change without accepting the quest, move the mouse off the button before you let go.**

**You should see:** the word moves down a little while you hold the mouse button, but the button stays where it is. The
word moves back when you let go. Here's a pressed **Accept** button, enlarged so you can see the 2 pixels. On the left,
there's no rule. On the right, the word is lower:

<img src="../../../images/css/core/11-parts/step-8.webp" alt="A pressed Accept button, enlarged, twice. With the rule, the word sits 2 pixels lower inside the button" width="760">

**If you don't:** if the whole button moves, check that `::part(label)` is in the selector.

`color` is inherited, so the word gets it from the button. `transform` isn't. **If you put it on the button, the whole
button would move.** That's how you know when you need `::part()`:

| What you want to change on a part | Where to put it | An example |
|---|---|---|
| a property that's inherited, such as `color` or `font-style`, for the **whole** element | on the element | `.accept { color: #2b1d0c; }` |
| a property that's inherited, but only on **one** part | on the part | `checkbox::part(label) { color: gold; }` leaves its square's `color` alone |
| a property that isn't inherited, such as `background`, `border`, `width` or `transform` | on the part | `slider::part(thumb) { background: #d9a93f; }` |
| a property that the built-in styles already set on the part | on the part | `tooltip::part(label) { color: gold; }`. If you put `color` on the tooltip instead, its label would still use the built-in colour |

[Properties that are inherited](07-inheritance.md#which-properties-are-inherited) lists them all.
Any style set on the part itself beats one that it would inherit, as you saw in that lesson.

### 9. Choose which buttons' words change

The board has two **Accept** buttons, and `button::part(label)` chooses the words on both. Let's draw a line under the
word only in the quest that players are pointing at, so they can see which button belongs to it. These lines in
`QuestPage.java` put each button in its bottom row, and the bottom row in its panel:

```java
        bottom.append(item, words, accept);
        panel.append(title, details, bottom);
```

So you can start the selector with the panel, in the same way as with an ordinary element, and give the panel a state:

```css
.panel:hover button::part(label) {
    border-bottom: 2px solid currentcolor;
}
```

**Everything before `::part()` chooses the element, as in any other rule. Then `::part()` chooses a part of it.** So
this says ***"While the mouse is over a panel, find every button anywhere inside it. Draw a line along the bottom of its
label, in the same colour as the word."*** `border-bottom` is a border on only one side.

**How many points does this selector have?** Work it out, then save. Point at the details in *Find the lost wolf*.

**You should see:** a dark brown line under *Accept* in *Find the lost wolf*, but not in *Feed the wolves*. Move the
mouse to *Feed the wolves*, and the line moves with it:

<img src="../../../images/css/core/11-parts/step-9.webp" alt="The board with the mouse over Find the lost wolf. The word Accept in that panel is underlined, and the one in Feed the wolves isn't" width="636">

**If you don't:** check that there's no space in `.panel:hover`, and that there's one before `button`.

`.panel` and `:hover` are 10 points each. `button` and `::part(label)` are 1 each, so that's **22**. You can use types,
classes, ids, states, spaces and [&gt;](../reference/selectors/selectors.md#inside-another-element) before `::part()`. **After it, only use states.**

Your whole board now matches, right down to the parts inside its checkbox, slider and buttons!

---

## Find a part, and write its selector

You've used nearly every way to write `::part()` already. These are the ones to remember:

| You want | Write |
|---|---|
| one part of every button | `button::part(label)` |
| the same part, only in some of them | `.options checkbox::part(mark)` |
| the part while its **element** is in a state | `checkbox:checked::part(mark)` |
| the part while **the part itself** is in a state | `tab::part(close):hover` |

**After `::part()`, only write states.** `button::part(label) text` and `dropdown::part(menu)::part(items)` don't work, and
the game's log says why.

[::part(): the parts of every element](../reference/selectors/parts.md) lists the parts of every element, with an example
for each one, [every way to write the selector](../reference/selectors/parts.md#every-way-to-use-part) and
[which parts can have their own :hover](../reference/selectors/parts.md#parts-that-can-have-their-own-states).

---

## Parts inside other parts

Some parts have parts of their own, so there's a shadow tree inside another shadow tree. A `ScrollerView` has a
scrollbar, and that scrollbar has a handle:

```text
ScrollerView
└─ its shadow tree
   └─ v-scroller              a part of the ScrollerView, and also a Scroller
      └─ its shadow tree
         └─ thumb             a part of the Scroller
```

You can't put two `::part()`s in one selector. **Instead, start from the element that the part belongs to.** The handle
is a part of the `Scroller`, so use the scrollbar's type:

```css
scroller::part(thumb) {
    background: #d9a93f;
}
```

This makes the handle of **every** scrollbar in your app gold. A selector can't choose the one in only one
`ScrollerView` . For example, `#quests scroller::part(thumb)` doesn't work. The space only looks through light trees,
but the `Scroller` is in a shadow tree. **You can do it with a scoped stylesheet**, which only works in one part of your
app. [Lesson 12, Scoped styles: change only one part of your app](12-scoped-styles.md) explains how.

### A dropdown's list

The list that a dropdown opens is its part called `menu`. It's a `Menu`, and its options are `MenuItem`s in its light
tree. But the whole list is in the **dropdown's** shadow tree, with the options inside it:

```text
dropdown
└─ its shadow tree
   └─ menu                    the list
      └─ its light tree
         ├─ menuitem          an option
         └─ menuitem          another option
```

Here's an open dropdown, with its list and the list's options outlined and named:

<img src="../../../images/css/core/11-parts/dropdown-menu.webp" alt="An open dropdown, with the list it opens and its first option outlined and numbered" width="817">

**So your app's rules for `menuitem` can't choose these options.** At the moment, they don't get the built-in styles for
a `menuitem` either, such as its padding. You can still style them in two ways:

```css
dropdown::part(menu) {
    color: gold;                /* the options inherit this */
}

menuitem::part(label) {
    padding: 4px 12px;          /* space around the words in each option */
}

menuitem:checked::part(label) {
    font-weight: bold;          /* the option that players have chosen */
}
```

- **Styles that are inherited, such as `color`,** can go on the list, and its options inherit them.
- **For other styles,** use `menuitem::part(label)`. It chooses the words in every option of a dropdown, and also in
  every other menu in your app. A state can go before `::part(label)`, such as `:checked` or `:hover`.

To style the options themselves, such as their backgrounds, you need [a scoped stylesheet](12-scoped-styles.md).

---

## Give your own element parts

If you make an element of your own, it can have a shadow tree and parts too. Then ordinary rules can't change its parts
by accident, and you choose which ones can be styled.

For example, each quest's `words` is a container with two pieces of text, *Reward* and the item's name. This class
makes one element that has both of them in its shadow tree, and gives the item's name a part name. **You don't need to
add it to your board.** Here's the class:

```java
package com.example.wolfquest;

import com.crystalgui.ui.dom.Attribute;
import com.crystalgui.ui.dom.ShadowRoot;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.text.UIText;

public class Reward extends UIElement {

    public static final String ITEM_PART = "item";            // its name in CSS

    public Reward(String item) {
        addClass("reward");

        UIText name = new UIText(item);
        name.set(Attribute.PART, ITEM_PART);                  // gives it that name

        ShadowRoot shadow = attachShadow();                   // gives it a shadow tree
        shadow.append(new UIText("Reward"), name);            // puts both pieces of text in it
    }
}
```

- **`attachShadow()`** gives the element a shadow tree. Add your parts with `shadow.append(...)`, not with `append(...)`
  on its own, which would put them in the light tree. Only run `attachShadow()` once for each element, because running
  it again stops with an error.
- **`set(Attribute.PART, ...)`** gives one of them a name, so `::part()` can choose it. *Reward* doesn't have a name,
  so CSS can't choose it. It can still inherit styles, such as `color`.
- **`ITEM_PART`** keeps the name in one place, where people who use your class can find it.

You'd make one with `new Reward("Emeralds")`. This rule would then change only the item's name:

```css
.reward::part(item) {
    color: #7be08a;
}
```

**If your element also needs to hold other elements, add a slot** to its shadow tree, where they should appear. For
example, `shadow.append(new UIText("Reward"), name, new UISlot())` shows them after the item's name. Without a slot,
anything added to its light tree doesn't appear. `UISlot` is in the package `com.crystalgui.ui.dom`.

**If players shouldn't press or point at a part on its own,** use `setHitTest(false)` on it, as `Slider` does. Then your
element gets the states, such as `:hover`.

Here's that element, with its part outlined and named:

<img src="../../../images/css/core/11-parts/own-parts.webp" alt="Reward and Emeralds, from the Reward element. Emeralds is green, and outlined as its part called item" width="776">

---

## When a part doesn't change

Find what you see, then check what might be causing it:

| What you see | What to check |
|---|---|
| **The part doesn't change, and the game's log has a message with `Dropping the rule for` in it** | the two colons, and the brackets with one name in them. If there's a state, check its spelling too |
| **The part doesn't change, and there's no message** | the part's name, because the log doesn't mention one that doesn't exist. Then check for a space before `::part()`, and delete it. Make sure the element before `::part()` is the one that has the part |
| **A state never works** | where you put it. Most parts can't have states of their own, so it goes before `::part()`. [Parts that can have their own states](../reference/selectors/parts.md#parts-that-can-have-their-own-states) lists the ones that can |
| **The part's built-in colour for a state has gone** | your rule without the state. It beats the built-in rules with states, so write your own rule for each state, as in step 3 |
| **The part ignores a style you put on its element** | whether that property is inherited. If it is, look for a rule that sets it on the part itself. If not, use `::part()` |
| **A rule changes parts of too many elements** | what's before `::part()`. Add a class, or a container that only the right elements are inside. This doesn't work for [parts inside other parts](#parts-inside-other-parts) |

---

## Try it yourself

1. **What does each selector choose on your finished board?** One of them doesn't choose anything. Use what you know
   about the Java, and write down your answers before you check them:
   - `.bottom > button::part(label)`
   - `.options text`
   - `.options ::part(label)`
   - `slider:hover::part(fill)`
2. Underline the checkbox's words while the checkbox is ticked. Its square shouldn't have a line. **Would this work
   without `::part()`?** Decide before you write your rule.
3. Suppose you add these two lines to your Java, at the end of `QuestPage`'s constructor. **Which tree does each piece
   of text go into, and which one will players see?** You don't need to change your files for this one.

   ```java
   hide.append(new UIText("New"));
   options.append(new UIText("Saved"));
   ```

4. Make the slider's handle almost square, with corners of `4px`. While players drag it, make its border gold. **You
   only need one new rule, and one new line in another rule.**

<details>
<summary>Answer</summary>

**1.** Here's what they choose:

| Selector | What it chooses |
|---|---|
| `.bottom > button::part(label)` | the word *Accept* on both buttons. Each button is directly inside its bottom row |
| `.options text` | **nothing**. A space only looks through light trees, and there's no text in this one. The checkbox's words are in its shadow tree, and the search box draws its own text without using a `UIText` |
| `.options ::part(label)` | *Hide accepted quests*. The space means it looks at the parts of every element anywhere inside the options, and only the checkbox has one called `label` |
| `slider:hover::part(fill)` | the line to the left of the handle, while the mouse is anywhere over the slider |

**2.** `text-decoration-line` draws on all the text inside an element, so you could put it on the checkbox, and the words would still be
underlined. The square has no text, so it wouldn't have a line either. **So this would work with or without
`::part()`.** With it, the rule makes it clear that you only want to change the words:

```css
checkbox:checked::part(label) {
    text-decoration-line: underline;
}
```

**3.** Both of them go into a **light tree**. *New* goes into the checkbox's, and *Saved* goes into the one for
`options`. **Players only see *Saved*.** The checkbox has a shadow tree, but it doesn't have a slot to show *New*.
`options` doesn't have a shadow tree, so everything in its light tree appears.

**4.** Make `border-radius` the last line in your `slider::part(thumb)` rule:

```css
slider::part(thumb) {
    border-color: #f4e9d8;
    background: #d9a93f;
    border-radius: 4px;
}
```

Then put this rule at the end of `quest.css`:

```css
slider:active::part(thumb) {
    border-color: gold;
}
```

It has the same selector as the rule from step 7, but it only sets the border's colour. The background from step 7 still
works.

**You should see:** in part 2, *Hide accepted quests* is underlined while the checkbox is ticked, and not while it
isn't. In part 4, the handle is almost square, and its border turns gold while you drag it. Here's the board with the
answers:

<img src="../../../images/css/core/11-parts/try-it-answer.webp" alt="The board with the Try it yourself answers. The ticked checkbox's words are underlined, and the slider's handle is almost square while it's dragged" width="636">

**If you don't:** in part 2, check that `:checked` is before `::part(label)`. In part 4, check that `border-radius` is
in the `slider::part(thumb)` rule, and not in `slider`.

</details>

---

## The finished files

If your quest board looks different, compare your files with these. They're the [starter quest board](00-starter-quest-board.md) with this lesson's changes: `quest.css`, `QuestPage.java` and `WolfQuest.java`
have changed. The other files are the same as the starter's. The answers to *Try it yourself* aren't in them.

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

checkbox::part(mark) {
    border: 1px solid #5c4526;
    background: #1b140e;
}

checkbox:hover::part(mark) {
    border-color: #fff0a8;
}

checkbox:checked::part(mark) {
    border-color: yellowgreen;
    background: darkolivegreen;
}

.pack {
    flex-direction: row;
    align-items: center;
    gap: 12px;
}

.pack text {
    flex-grow: 1;
}

slider {
    width: 220px;
    height: 26px;
}

slider::part(fill) {
    background: linear-gradient(to right, #e0562b, gold);
    box-shadow: 0 0 12px #ff9d1c;
}

slider::part(spacer) {
    background: #1b140e;
}

slider::part(thumb) {
    border-color: #f4e9d8;
    background: #d9a93f;
    transition: all 0.15s ease-out;
}

slider:hover::part(thumb) {
    background: #f0c865;
    transform: scale(1.3);
}

slider:active::part(thumb) {
    background: #b8862b;
}

button:active::part(label) {
    transform: translate(0, 2px);
}

.panel:hover button::part(label) {
    border-bottom: 2px solid currentcolor;
}
```

</details>

<details>
<summary><code>src/main/java/com/example/wolfquest/QuestPage.java</code></summary>

```java
package com.example.wolfquest;

import com.crystalgraphics.mc.item.CgItemStack;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.control.Checkbox;
import com.crystalgui.widget.control.Slider;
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

        UIText packSize = new UIText("Wolves in your pack: 1");

        Slider wolves = new Slider();
        wolves.setRange(1, 10);
        wolves.setStep(1);
        wolves.attachListener(count -> packSize.setText("Wolves in your pack: " + Math.round(count)));

        UIElement pack = new UIElement();
        pack.addClass("pack");
        pack.append(packSize, wolves);

        append(heading, options, quests, status, pack, note);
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
            .window(w -> w.size(800, 520))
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

---

## You can now

- find the name of any part, then style it without changing the rest of its element
- tell an element's light tree from its shadow tree, so you know which selector to use
- choose exactly which parts change, and whether a state goes before or after a part
- give your own element a shadow tree and parts

---

## Next

Your stylesheet works on your whole app, so a rule for `slider` changes every slider in it. Next, [Lesson 12, Scoped styles: change only one part of your app](12-scoped-styles.md) shows how to
make a whole stylesheet change only one element and everything inside it. It starts fresh from
the starter quest board.
