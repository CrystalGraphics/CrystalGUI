---
title: Use ::part() to style the parts of an element, such as a slider's handle
description: Learn what parts, light trees and shadow trees are, then find and style the parts of checkboxes, sliders and buttons.
sidebar_position: 7
kind: lesson
---

# Use ::part() to style the parts of an element, such as a slider's handle

<!-- remake: python tools/studio/studio.py take css/core/07-style-element-parts-with-part -->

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
how it works, then use it on the [starter quest board](00-get-the-starter-quest-board.md).** You'll change the
checkbox's square, add a slider with a gold handle, and make the word on a button move when players press it.

Here's the board at the end of this lesson. The checkbox's square is dark brown, the slider is gold, and the mouse is
over *Find the lost wolf*, so its *Accept* is underlined:

<img src="../../../images/css/core/07-style-element-parts-with-part/finished.webp" alt="The board at the end of the lesson. The checkbox is ticked, the slider's line and handle are gold, and the mouse is over Find the lost wolf, so the word Accept in that panel is underlined" width="636">

**Get ready to:**

- turn the word *Accept* gold, and find out why your first rule couldn't
- find the name of any part, so you can style it
- change a part when players point at its element, press it or tick it
- choose exactly which elements' parts you change

We'll start with the word *Accept*. You don't need to copy any code until step 1, where you'll go back to the quest
board.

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

<img src="../../../images/css/core/07-style-element-parts-with-part/accept-gold.webp" alt="A small panel with Feed the wolves and an Accept button, twice. With text and gold, Feed the wolves is gold but Accept isn't. With button::part(label) and gold, Accept is gold but Feed the wolves isn't" width="880">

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

<img src="../../../images/css/core/07-style-element-parts-with-part/parts-map.webp" alt="A button, a checkbox and a slider, with six numbered outlines: the button's label, the checkbox's mark and label, and the slider's fill, thumb and spacer" width="880">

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

<img src="../../../images/css/core/07-style-element-parts-with-part/same-text.webp" alt="Two lines that both say Feed the wolves, twice. With no rule, both are white. With .quest text, only the top one, in the light tree, is gold" width="880">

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

After the steps, you can look up [every part of each element](#the-parts-of-each-element), how to reach [parts inside
other parts](#parts-inside-other-parts), and how to [give your own element parts](#give-your-own-element-parts).

---

## What you need

- **[Introduction to CSS](../introduction/01-introduction-to-css.md), finished.** You'll use states, such as `:hover`
  and `:checked`, which [Lesson 6: Use states to style elements when they're hovered, pressed or disabled](06-style-hovered-pressed-and-disabled-states.md) explains in full.
- **A fresh copy of [the starter quest board](00-get-the-starter-quest-board.md),** open in the game.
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

<img src="../../../images/css/core/07-style-element-parts-with-part/step-2.webp" alt="The checkbox up close, not ticked and ticked. Its square is very dark brown with a brown border both times, with a tick in the second" width="754">

**If you don't:** if the square hasn't changed, check both colons and the spelling of `mark`. If you misspell a part's
name, the log won't mention it, because that isn't an error. There's no part with that name, so the rule doesn't choose
anything.

You changed one part, and left the rest of the checkbox alone. But before this step, the square changed colour when you
ticked it or pointed at it, and now it doesn't. The built-in rules for that are `checkbox:checked::part(mark)` and
`checkbox:hover::part(mark)`. They both set `background`, so **your rule beats them**, even though they have more
points. It's the same reason the starter's gold `.accept` rule beats the built-in rule for disabled buttons, in [Lesson 3: Use your own rules to change CrystalGUI's built-in styles](03-change-the-built-in-styles.md). The tick still appears because it comes from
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

<img src="../../../images/css/core/07-style-element-parts-with-part/step-3.webp" alt="The checkbox up close four times. Not ticked, the square is dark brown. With the mouse over it, its border is pale gold. Ticked, it's dark olive green with a yellow-green border. With the state after the part, the ticked square stays dark brown" width="880">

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

<img src="../../../images/css/core/07-style-element-parts-with-part/step-4.webp" alt="The board with its new row under the status strip: Wolves in your pack: 1 on the left, and a slider on the right" width="636">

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

Now you know the names, but which part is which? You can find out with a red outline, like [the test
rule](02-choose-elements-with-selectors.md#1-test-any-selector) in the selectors lesson. Drag the handle to about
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

<img src="../../../images/css/core/07-style-element-parts-with-part/step-5.webp" alt="The slider row three times, each with a red outline: around the line left of the handle for fill, around the handle for thumb, and around the line right of the handle for spacer" width="880">

**If you don't:** if there's no red outline, check both colons and the part's name. If you can't see one of the lines,
move the handle closer to the middle.

**Delete the test rule, and save again.** You can now find any part of any element, and see exactly where it is. The
tables in [The parts of each element](#the-parts-of-each-element) save you from looking in each class.

### 6. Make the slider gold

Now you can choose each part, so let's give all three colours that are already on your board:

```css
slider::part(fill) {
    background: gold;
}

slider::part(spacer) {
    background: #1b140e;
}

slider::part(thumb) {
    border-color: #f4e9d8;
    background: #d9a93f;
}
```

Can you read all three as sentences? The last one says ***"Find every slider. Give its thumb a border in the board's
text colour, and a gold background."*** That's the board's cream, and the same gold as the **Accept** buttons.

The built-in styles still set the size, round corners and thickness of each part, because your rules only set colours.

**You should see:** the line is bright gold on the left of the handle, and very dark brown on the right. The handle is
gold, with a cream border:

<img src="../../../images/css/core/07-style-element-parts-with-part/step-6.webp" alt="The slider row with a bright gold line left of the handle, a very dark brown line right of it, and a gold handle with a cream border" width="880">

**If you don't:** find the part with the wrong colour, then check its name in the rule. The table in step 5 shows which
name goes with which part.

### 7. Make the handle react to the mouse

The **Accept** buttons get lighter when players point at them, and darker when they press them. Let's make the slider's handle do
the same. **Where does each state go: after `slider`, or after `::part(thumb)`?** Think about what happens if you point
at the line, not the handle. Make your guess, then add these rules:

```css
slider:hover::part(thumb) {
    background: #f0c865;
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

**You should see:** the handle turns a lighter gold when you point anywhere on the slider, even at the line. It turns
darker while you drag it. When you let go and move the mouse away, it goes back to the first gold. Here's the slider up
close: as it is, with the mouse over its line, and while you drag its handle:

<img src="../../../images/css/core/07-style-element-parts-with-part/step-7.webp" alt="The slider row three times: the handle gold as it is, lighter gold with the mouse over the line, and darker gold while it's dragged" width="880">

**If you don't:** check that `:hover` and `:active` come straight after `slider`, and that the `:active` rule is below
the `:hover` one.

**Some parts do react to the mouse.** For example, the button that closes a `Tab` is a part that players can press on
its own. To change it when players point at that button, put the state **after** the part: `tab::part(close):hover`.
[Parts that can have their own states](#parts-that-can-have-their-own-states) lists the rest.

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

<img src="../../../images/css/core/07-style-element-parts-with-part/step-8.webp" alt="A pressed Accept button, enlarged, twice. With the rule, the word sits 2 pixels lower inside the button" width="760">

**If you don't:** if the whole button moves, check that `::part(label)` is in the selector.

`color` is inherited, so the word gets it from the button. `transform` isn't. **If you put it on the button, the whole
button would move.** That's how you know when you need `::part()`:

| What you want to change on a part | Where to put it | An example |
|---|---|---|
| a property that's inherited, such as `color` or `font-style`, for the **whole** element | on the element | `.accept { color: #2b1d0c; }` |
| a property that's inherited, but only on **one** part | on the part | `checkbox::part(label) { color: gold; }` leaves its square's `color` alone |
| a property that isn't inherited, such as `background`, `border`, `width` or `transform` | on the part | `slider::part(thumb) { background: #d9a93f; }` |
| a property that the built-in styles already set on the part | on the part | `tooltip::part(label) { color: gold; }`. If you put `color` on the tooltip instead, its label would still use the built-in colour |

[Properties that are inherited](05-pass-styles-down-with-inheritance.md#properties-that-are-inherited) lists them all.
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

<img src="../../../images/css/core/07-style-element-parts-with-part/step-9.webp" alt="The board with the mouse over Find the lost wolf. The word Accept in that panel is underlined, and the one in Feed the wolves isn't" width="636">

**If you don't:** check that there's no space in `.panel:hover`, and that there's one before `button`.

`.panel` and `:hover` are 10 points each. `button` and `::part(label)` are 1 each, so that's **22**. You can use types,
classes, ids, states, spaces and [&gt;](../reference/selectors/selectors.md#inside-another-element) before `::part()`. **After it, only use states.**

Your whole board now matches, right down to the parts inside its checkbox, slider and buttons!

---

## Every way to use ::part()

You don't have to read the rest of these sections now. They're here for when you need to look something up. These
examples use your board, where these lines decide which elements are inside which:

```java
panel.append(title, details, bottom);                  // each quest's panel
bottom.append(item, words, accept);                    // its bottom row, with its button
options.append(search, hide);                          // the search box and the checkbox
append(heading, options, quests, status, pack, note);  // the whole board, with the slider's row
```

| How you use it | Example | What it chooses | Points |
|---|---|---|---|
| after a type | `button::part(label)` | the word on every button | 2 |
| after a class | `.accept::part(label)` | the part called `label` in every element with the class `accept`. On your board, that's the words on both **Accept** buttons | 11 |
| after an id | `#hide::part(mark)` | the part called `mark` in the element with the id `hide`. Your checkbox would need `hide.setId("hide")` | 101 |
| after several names | `button.big::part(label)` | the word on every button with the class `big` | 12 |
| on its own, or after `*` | `::part(label)` or `*::part(label)` | the part called `label` in **any** element. On your board, that's the words on both buttons and the checkbox | 1 |
| after a container and a space | `.options checkbox::part(mark)` | the square of any checkbox anywhere inside the options | 12 |
| after a container and `>` | `.bottom > button::part(label)` | the word on any button directly inside a bottom row | 12 |
| on its own, after a container and a space | `#quests ::part(label)` | the part called `label` in any element anywhere inside `#quests`. On your board, that's the words on both buttons, but not the checkbox's | 101 |
| after a state | `checkbox:checked::part(mark)` | the square of a checkbox, while the **checkbox** is ticked | 12 |
| with a state on a container | `.panel:hover button::part(label)` | the word on a button, while the mouse is anywhere over its **panel** | 22 |
| before a state | `tab::part(close):hover` | a tab's close button, while the mouse is over **that part** | 12 |
| with a state on both sides | `tab:checked::part(close):hover` | the close button of the open tab, while the mouse is over **that part** | 22 |
| in a comma list | `button::part(label), checkbox::part(label)` | the words on every button, and also on every checkbox. Count each selector separately | 2 each |

**These don't work:**

| Selector | Why it doesn't work | What to do instead |
|---|---|---|
| `button ::part(label)` | with a space, it looks for parts of elements **inside** the button, not the button's own parts | delete the space |
| `checkbox:part(mark)` | `::part()` needs two colons. The log has a message with `Dropping the rule for` in it | add the second colon |
| `checkbox::part()` | it needs a name. The log has a message with `Dropping the rule for` in it | put one name in the brackets |
| `button::part(label) text` | after a part, a selector can only have its states, classes and ids, with no space, `>`, `+` or `~`. CrystalGUI skips it, and the log says `nothing can be chosen from a pseudo-element` | choose a part with its own name, if there is one |
| `.bottom > button::part(label):last-child` | a part's order in its tree is private, so nothing that counts the order can follow `::part()`, and neither can [:has()](../reference/selectors/selectors.md#has). The log says `':last-child' can't follow '::part()'` | put the order on the element instead. `.bottom > button:last-child::part(label)` chooses the word on a button that's last in its bottom row |
| `.options::part(mark)` | the container doesn't have that part. The checkbox does | put the element before `::part()`, as in `.options checkbox::part(mark)` |
| `dropdown::part(menu)::part(items)` | a selector can only have one `::part()`. CrystalGUI skips it, and the log says `it can only have one pseudo-element` | see [Parts inside other parts](#parts-inside-other-parts) |

---

## The parts of each element

These are the parts you can style in [the elements you can use](../reference/element-types.md#elements-you-can-use).
Elements that aren't in these tables don't have parts of their own, so use ordinary rules, or the rows for any elements
inside them. **Only write rules for parts you want to change.** The built-in styles set all the others.

To find a part that isn't listed here, such as in another mod's element, follow
[step 5](#5-find-the-names-of-its-parts).

### Buttons, checkboxes and other controls

Here are these controls, with each part outlined and its name beside it. Parts that only appear when your Java asks
for them, such as a button's icons, aren't in the picture. Nor is a switch's spacer, which you can't see:

<img src="../../../images/css/core/07-style-element-parts-with-part/parts-controls.webp" alt="A button, a checkbox, a switch, a slider, a dropdown and a search field, with twelve numbered outlines naming each part" width="880">

| Element | Part | What it is | Try | What it does |
|---|---|---|---|---|
| `Button` | `label` | the words | `button::part(label) { text-decoration-line: underline; }` | underlines the words |
| `Button` | `pre-icon` | the icon before the words, if your Java uses `setPreIcon(...)` | `button::part(pre-icon) { width: 16px; height: 16px; }` | makes the icon `16px` wide and tall |
| `Button` | `post-icon` | the icon after the words, if your Java uses `setPostIcon(...)` | `button::part(post-icon) { margin-left: 8px; }` | leaves `8px` between the words and the icon |
| `Button` | `underlay` | an element behind the words, if your Java uses `setUnderlay(...)`. For example, it could show a download's progress | `button::part(underlay) { background: #d9a93f80; }` | makes it a see-through gold |
| `Button` | `dropdown-gutter` | a small mark that shows the button opens a menu, if your Java uses `setDropdownMark(true)` | `button::part(dropdown-gutter) { opacity: 0.5; }` | makes the mark fainter |
| `Checkbox` | `mark` | the square that players tick | `checkbox::part(mark) { border-radius: 50%; }` | makes the square a circle |
| `Checkbox` | `label` | the words beside the square | `checkbox:checked::part(label) { text-decoration-line: line-through; }` | crosses the words out when it's ticked |
| `Switch` | `knob` | the handle that moves from side to side | `switch::part(knob) { border-radius: 4px; }` | makes the round handle almost square |
| `Switch` | `spacer` | the empty space that pushes the handle across. It grows when the switch is turned on | `switch::part(spacer) { transition: flex-grow 0.5s ease-out; }` | makes the handle take half a second to move |
| `Slider` | `fill` | the line to the left of the handle | `slider::part(fill) { background: gold; }` | makes it gold |
| `Slider` | `spacer` | the line to the right of the handle | `slider::part(spacer) { height: 4px; }` | makes it thinner |
| `Slider` | `thumb` | the handle | `slider::part(thumb) { border-radius: 4px; }` | makes the round handle almost square |
| `Dropdown` | `label` | the words on its button | `dropdown::part(label) { color: gold; }` | makes the words gold |
| `Dropdown` | `post-icon` | the arrow | `dropdown::part(post-icon) { color: gold; }` | makes the arrow gold |
| `Dropdown` | `menu` | the list that it opens | `dropdown::part(menu) { background: #2b2118; }` | makes the list dark brown |
| `SearchField` | `icon` | the search icon | `searchfield::part(icon) { opacity: 0.5; }` | makes the icon fainter |
| `SearchField` | `field` | the text box that players type in | `searchfield::part(field) { color: gold; }` | makes what players type gold |
| `SearchField` | `clear` | the button that clears the text | `searchfield::part(clear):hover { opacity: 0.5; }` | makes the button fainter when players point at it |
| `SearchField` | `options` | the container for anything your Java adds with `addOption(...)` | `searchfield::part(options) { margin-left: 8px; }` | leaves `8px` of space before them |

- **To make a slider's handle a different size,** change its margins and the slider's padding too. Each of them has to
  be half of the handle's width, and the margins are negative. Otherwise, the middle of the handle doesn't line up with
  the end of the line. For a `24px` handle:

```css
slider {
    padding-left: 12px;
    padding-right: 12px;
}

slider::part(thumb) {
    width: 24px;
    height: 24px;
    margin-left: -12px;
    margin-right: -12px;
}
```

- **An `ActionButton` has the type `button`.** Its icon isn't a part, because it draws the icon on the button itself.

### Tabs, menus and tooltips

Here's a tab, with its part outlined and its name beside it. Menus and tooltips only appear when they open, so their
parts aren't in the picture:

<img src="../../../images/css/core/07-style-element-parts-with-part/parts-tabs.webp" alt="A tab named Quests, with its label outlined and numbered" width="840">

| Element | Part | What it is | Try | What it does |
|---|---|---|---|---|
| `Tab` | `label` | its name | `tab:checked::part(label) { color: gold; }` | makes the name of the open tab gold |
| `Tab` | `pre-icon` | the icon before its name, if your Java uses `setPreIcon(...)` | `tab::part(pre-icon) { width: 16px; height: 16px; }` | makes the icon `16px` wide and tall |
| `Tab` | `close` | the button that closes it, if your Java uses `setClosable(true)` | `tab::part(close):hover { color: tomato; }` | makes the cross bright red when players point at it |
| `Menu` | `items` | the container for its options | `menu::part(items) { padding: 8px; }` | leaves `8px` of space around all the options |
| `Menu` | `scroller` | the container that scrolls when a menu is too tall | `menu::part(scroller) { max-height: 200px; }` | makes the menu scroll when its options are taller than `200px` |
| `MenuItem` | `label` | its words | `menuitem::part(label) { font-size: 18px; }` | makes the words `18px` |
| `MenuItem` | `pre-icon` | its icon or tick | `menuitem::part(pre-icon) { opacity: 0.5; }` | makes its icon or tick fainter |
| `MenuItem` | `post-icon` | the arrow or keyboard shortcut after its words, if it has one | `menuitem::part(post-icon) { color: gold; }` | makes it gold |
| `Tooltip` | `label` | its main text | `tooltip::part(label) { color: gold; }` | makes the text gold |
| `Tooltip` | `shortcut` | the keyboard shortcut beside its text, if your Java uses `setShortcut(...)` | `tooltip::part(shortcut) { color: #b8a88f; }` | makes the shortcut light brown |
| `Tooltip` | `heading` | the container for its main text and shortcut | `tooltip::part(heading) { gap: 24px; }` | leaves `24px` between them |
| `Tooltip` | `description` | the extra text below, if your Java uses `setDescription(...)` | `tooltip::part(description) { max-width: 240px; }` | starts a new line when the text is `240px` wide |
| `ItemTooltip` | `picture` | the tooltip that Minecraft draws. **Its type is `tooltip`** | `tooltip::part(picture) { opacity: 0.8; }` | makes it slightly see-through |
| `ItemTooltip` | `lines` | the container for the lines of text that CrystalGUI adds or draws. **Its type is `tooltip`** | `tooltip::part(lines) { gap: 4px; }` | leaves `4px` between the lines |

### Progress, charts and messages

Here are a progress bar and a radar chart, with the parts you can see outlined and named. A radar chart's web and fill
are elements you can't see, so they aren't in the picture:

<img src="../../../images/css/core/07-style-element-parts-with-part/parts-progress.webp" alt="A progress bar with its fill outlined, and a radar chart with one of its points and one of its names outlined" width="880">

| Element | Part | What it is | Try | What it does |
|---|---|---|---|---|
| `ProgressBar` | `fill` | the coloured bar that shows how much is done | `progressbar::part(fill) { background: gold; }` | makes it gold |
| `RadarChart` | `web` | an element you can't see. **Its height sets how thick the chart's lines are** | `radarchart::part(web) { height: 4px; }` | makes the lines `4px` thick |
| `RadarChart` | `fill` | another element you can't see. **Only how see-through its background is makes a difference.** Your Java chooses the colours | `radarchart::part(fill) { background-color: #ffffff40; }` | makes the coloured area more see-through |
| `RadarChart` | `point` | the dot on each line | `radarchart::part(point) { width: 14px; height: 14px; }` | makes the dots bigger |
| `RadarChart` | `axis-label` | the name at the end of each line | `radarchart::part(axis-label) { color: gold; }` | makes the names gold |
| `EmptyState` | `lines` | the container for the whole message | `emptystate::part(lines) { gap: 12px; }` | leaves `12px` between its lines |
| `EmptyState` | `heading` | the message's first line | `emptystate::part(heading) { font-weight: bold; }` | makes the first line bold |
| `EmptyState` | `line` | each of its other lines | `emptystate::part(line) { color: #b8a88f; }` | makes them light brown |
| `EmptyState` | `chord` | the keyboard shortcut in a line, if it has one | `emptystate::part(chord) { color: gold; }` | makes the shortcut gold |
| `SymbolIcon` | `completion-mark-static`, `completion-mark-final` | the small marks that show a piece of code is `static` or `final` | `symbolicon::part(completion-mark-static) { opacity: 0.5; }` | makes the `static` mark fainter |

### Minecraft items, entities and 3D views

Here's an item view, with its parts outlined and their names beside them. The other parts only appear in a game, or
when your Java asks for them:

<img src="../../../images/css/core/07-style-element-parts-with-part/parts-items.webp" alt="An item view showing 10 emeralds, with its icon and its overlay outlined" width="880">

| Element | Part | What it is | Try | What it does |
|---|---|---|---|---|
| `ItemView`, `ItemSlot` | `icon` | the item, and the parts in front of it | `itemview::part(icon) { opacity: 0.5; }` | makes the item and its numbers see-through |
| `ItemView`, `ItemSlot` | `overlay` | what Minecraft draws in front of the item: its count, durability bar and cooldown | `itemview::part(overlay) { opacity: 0.5; }` | makes them see-through |
| `ItemView`, `ItemSlot` | `amount` | the number that replaces the count when it's too big for one stack, such as `12.5k` | `itemslot::part(amount) { color: gold; }` | makes that number gold in an item slot |
| `ItemView`, `ItemSlot` | `chance` | the chance of getting the item, such as `25%`, if your Java sets it | `itemview::part(chance) { color: tomato; }` | makes the chance bright red |
| `ItemSlot` | `highlight` | an element in front of the item. You can only see it when players point at the slot | `itemslot:hover::part(highlight) { background: #ffd70080; }` | makes it a see-through gold |
| `ItemSlot` | `empty` | the picture in an empty slot, such as an outline of a helmet, if it has one | `itemslot::part(empty) { opacity: 0.5; }` | makes the picture fainter |
| `EntityView` | `name` | the entity's name, if your Java uses `showName().set(true)` | `entityview::part(name) { color: gold; }` | makes the name gold |
| `LabelView` | `text` | the text. **Players never see this part in Minecraft**, because Minecraft draws the text itself | `labelview::part(text) { color: gold; }` | makes the text gold anywhere else that your app runs |
| `SceneView` | `hover` | an element you can't see. **Its outline is used for whatever players point at**, such as a block | `sceneview::part(hover) { outline: 2px solid gold; }` | makes that outline gold |
| `SceneView` | `selection` | works in the same way, for what players have selected | `sceneview::part(selection) { outline: 3px solid gold; }` | makes that outline gold, and `3px` thick |
| `SceneView` | `preview`, `removal` | work in the same way, but **only for the outline's colour**. `preview` is for what a tool will add, and `removal` is for what it will remove | `sceneview::part(preview) { outline: 2px solid gold; }` | makes the outline of what will be added gold |
| `SceneView` | `marquee` | the rectangle that a tool can show while players drag across the view | `sceneview::part(marquee) { background-color: #ffd70040; }` | fills it with a see-through gold |
| `SceneView` | `camera` | an element you can't see. **Its `transition` sets how the view moves**, such as when your Java moves it to show a whole scene | `sceneview::part(camera) { transition: all 1s ease-out; }` | makes the view take one second to move |
| `SceneView` | `cycle` | an element you can't see. **The time in its `transition`** sets how long each block is shown, when one position shows several blocks in turn | `sceneview::part(cycle) { transition: all 2s linear; }` | shows each block for 2 seconds |

### Scrolling and dragging

`ListView`, `TreeView`, `TableView`, `TextEditor` and `ConfiguratorPanel` all extend `ScrollerView`, so they have its
parts too. Use each element's own type, such as `listview::part(corner)`. Each scrollbar is an element of its own,
called a `Scroller`. Its type is `scroller`.

Here's a scroller view with more text than fits, with its scrollbar and the scrollbar's thumb outlined and named:

<img src="../../../images/css/core/07-style-element-parts-with-part/parts-scrolling.webp" alt="A scroller view with a list of quests that doesn't fit, with its scrollbar and the scrollbar's thumb outlined" width="880">

| Element | Part | What it is | Try | What it does |
|---|---|---|---|---|
| `ScrollerView` | `v-scroller` | the scrollbar on the right | `scrollerview::part(v-scroller) { width: 8px; }` | makes it `8px` wide |
| `ScrollerView` | `h-scroller` | the scrollbar along the bottom | `scrollerview::part(h-scroller) { height: 8px; }` | makes it `8px` tall |
| `ScrollerView` | `corner` | the square where the two scrollbars meet | `scrollerview::part(corner) { background: #1b140e; }` | makes it very dark brown |
| `Scroller` | `thumb` | the handle that players drag | `scroller::part(thumb) { background: #d9a93f; }` | makes it gold |
| `Scroller` | `track` | the line it moves along | `scroller::part(track) { background: #1b140e; }` | makes the line very dark brown |
| `Scroller` | `head`, `tail` | the buttons at each end. They're hidden until your CSS shows them. `head` scrolls up or left, and `tail` scrolls down or right | `scroller::part(head), scroller::part(tail) { display: flex; }` | shows both buttons |
| `Scroller` in a `TextEditor` | `error-stripe-error`, `error-stripe-warning`, `error-stripe-information` | the marks on its scrollbar that show where each error, warning or note is | `scroller::part(error-stripe-error) { background: tomato; }` | makes the marks for errors bright red |
| `DragGhost` | `label` | the words that follow the mouse while players drag | `dragghost::part(label) { color: gold; }` | makes the words gold |
| `DragGhost` | `pre-icon` | the icon before those words, if it has one | `dragghost::part(pre-icon) { opacity: 0.5; }` | makes the icon fainter |

### Parts that can have their own states

Players can point at these parts on their own, so each one can have its own `:hover` and `:active`. **To use a state
like that, put it after the part:**

| Element | Parts | An example |
|---|---|---|
| `Tab` | `close` | `tab::part(close):hover` |
| `SearchField` | `field`, `clear` and `options` | `searchfield::part(clear):active` |
| `RadarChart` | `point` | `radarchart::part(point):hover` |
| `Dropdown` | `menu` | `dropdown::part(menu):hover` |
| `Menu` | `scroller` and `items` | `menu::part(items):hover` |
| `ScrollerView`, and the elements that extend it | `v-scroller`, `h-scroller` and `corner` | `scrollerview::part(v-scroller):hover` |
| `Scroller` | `head`, `track`, `thumb`, `tail`, and a text editor's marks | `scroller::part(thumb):active` |

- **Two of them can have other states.** A search field's `field` is a text box, so it has the same states as one, such
  as `searchfield::part(field):focus`. A dropdown's `menu` has `:open` and `:popover-open` while the list is
  open, so you can use `dropdown::part(menu):open`.
- **Players can't point at the other parts on their own.** To change them when players point at their element or press
  it, put the state before `::part()`, as in step 7.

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
app. [Lesson 8: Use scoped styles to change only one element and its contents](08-style-one-element-and-its-contents-with-scoped-styles.md) explains how.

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

<img src="../../../images/css/core/07-style-element-parts-with-part/dropdown-menu.webp" alt="An open dropdown, with the list it opens and its first option outlined and numbered" width="817">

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

To style the options themselves, such as their backgrounds, you need [a scoped
stylesheet](08-style-one-element-and-its-contents-with-scoped-styles.md).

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

<img src="../../../images/css/core/07-style-element-parts-with-part/own-parts.webp" alt="Reward and Emeralds, from the Reward element. Emeralds is green, and outlined as its part called item" width="776">

---

## When a part doesn't change

Find what you see, then check what might be causing it:

| What you see | What to check |
|---|---|
| **The part doesn't change, and the game's log has a message with `Dropping the rule for` in it** | the two colons, and the brackets with one name in them. If there's a state, check its spelling too |
| **The part doesn't change, and there's no message** | the part's name, because the log doesn't mention one that doesn't exist. Then check for a space before `::part()`, and delete it. Make sure the element before `::part()` is the one that has the part |
| **A state never works** | where you put it. Most parts can't have states of their own, so it goes before `::part()`. [Parts that can have their own states](#parts-that-can-have-their-own-states) lists the ones that can |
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

<img src="../../../images/css/core/07-style-element-parts-with-part/try-it-answer.webp" alt="The board with the Try it yourself answers. The ticked checkbox's words are underlined, and the slider's handle is almost square while it's dragged" width="636">

**If you don't:** in part 2, check that `:checked` is before `::part(label)`. In part 4, check that `border-radius` is
in the `slider::part(thumb)` rule, and not in `slider`.

</details>

---

## The finished files

If your quest board looks different, compare your files with these. They're the [starter quest
board](00-get-the-starter-quest-board.md) with this lesson's changes: `quest.css`, `QuestPage.java` and `WolfQuest.java`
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
    background: gold;
}

slider::part(spacer) {
    background: #1b140e;
}

slider::part(thumb) {
    border-color: #f4e9d8;
    background: #d9a93f;
}

slider:hover::part(thumb) {
    background: #f0c865;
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

Your stylesheet works on your whole app, so a rule for `slider` changes every slider in it. Next, [Lesson 8: Use scoped styles to change only one element and its contents](08-style-one-element-and-its-contents-with-scoped-styles.md) shows how to
make a whole stylesheet change only one element and everything inside it. Like every core page, it starts fresh from
the starter quest board.
