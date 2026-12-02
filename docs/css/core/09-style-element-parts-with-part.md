---
title: Use ::part() to style the parts of an element, such as a slider's handle
description: Learn what parts, light trees and shadow trees are, then find and style the parts of checkboxes, sliders and buttons.
sidebar_position: 9
kind: lesson
---

# Use ::part() to style the parts of an element, such as a slider's handle

Here's how you'd make the small quest panel from [Introduction to CSS](../introduction/1-introduction-to-css.md):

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
how it works, then use it on your quest board.** You'll change the checkbox's square, add a slider with a gold handle,
and make the word on a button move when players press it.

**Get ready to:**

- turn the word *Accept* gold, and find out why your first rule couldn't
- find the name of any part, so you can style it
- change a part when players point at its element, press it or tick it
- choose exactly which elements' parts you change

We'll start with the word *Accept*. You don't need to copy any code until step 1, where you'll go back to your quest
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

A space means *anywhere inside*, and `>` means *directly inside*. **Both of them look through light trees**, so this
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

The last row might surprise you. **An ordinary rule can't choose an element in a shadow tree, but that element can still
inherit.** The rule only chooses the two quests. They both pass their colour down to their titles, whichever tree each
title is in. In the same way, your quest board's `button` rule makes the word *Accept* dark brown.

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
| **On your board** | each panel's title, reward and button | each button's word, the switch's handle, and the checkbox's square and words |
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

CSS calls `::part()` a **pseudo-element**. Other guides and tools may say **light DOM** for a light tree, and **shadow
DOM** for a shadow tree. The element that a shadow tree belongs to is called its **host**. For example, the button is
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

- **The finished quest board from [the last lesson](08-make-and-use-themes-with-global-variables.md),** open in the
  game. If yours is different, copy [its finished
  files](08-make-and-use-themes-with-global-variables.md#the-finished-files), then restart the game. If you've already
  accepted a quest, close the board's window and open it again to start over.
- **`src/main/resources/assets/mymod/ui/styles/quests.css`,** open in your editor. **Put each new rule at the end of the
  file**, unless a step gives you another place. When a step asks you to guess, wait until you've guessed before you
  save. Save all your other changes straight away.
- **`QuestBoard.java` and `QuestBoardApp.java`,** in `src/main/java/com/example/mymod/`. You'll only change them in step
  4.

---

## Style the checkbox's square

First, you'll see an ordinary rule miss the square. Then you'll choose it by its name, and give it a colour for when the
checkbox is ticked.

### 1. Try an ordinary rule

Your theme made the checkbox's square brown, but it doesn't have a border. Let's give it one, and make it darker, like
the text box beside it. The new colours will come from your theme, so the square will also match in *Winter den*. You
know that takes `::part()`. But first, let's try an ordinary rule on your own board, so you'll recognise what happens if
you ever forget. The square's type is `element`. **This rule won't work**, and you'll fix it in the next step. Add it,
but don't save the file:

```css
checkbox element {
    border: 2px solid var(--border-base);
    background: var(--surface-recessed);
}
```

This says ***"Find every element with the type element, anywhere inside a checkbox. Give it a brown border and a very
dark brown background."*** **Which of the checkbox's two trees does this selector look in, and which one is the square
in?** Make your guesses, then save.

**You should see:** nothing changes. That's right. The space looks in the checkbox's **light tree**, but the square is
in its **shadow tree**.

**If you don't:** if the checkbox or the row around it changed, check that the selector is `checkbox element`, with only
a space between the two words.

Your Java put the checkbox in the **light tree** of `options`, so `.options checkbox` would choose it:

```java
options.append(name, hide);
```

But your Java never runs `hide.append(...)`, so the checkbox's own light tree is empty. `Checkbox` used its shadow root
to add the square, so it's in the shadow tree.

### 2. Choose the square by its name

The square is the part called `mark`. In the rule you added, change the selector from `checkbox element` to
`checkbox::part(mark)`. Leave the rest as it is:

```css
checkbox::part(mark) {
    border: 2px solid var(--border-base);
    background: var(--surface-recessed);
}
```

**Check that there are two colons, and no spaces.** States have one colon, as in `:hover`, but `::part()` has two. The
name in the brackets has to match the part's name exactly. Save the file, then tick and untick the checkbox.

**You should see:** the square is very dark brown, with a brown border. When you tick it, you still see the tick, but
the square stays dark brown. The words look the same as before.

**If you don't:** if the square hasn't changed, check both colons and the spelling of `mark`. If you misspell a part's
name, the log won't mention it, because that isn't an error. There's no part with that name, so the rule doesn't choose
anything.

You changed one part, and left the rest of the checkbox alone. But before this step, the square changed colour when you
ticked it or pointed at it, and now it doesn't. The built-in rules for that are `checkbox:checked::part(mark)` and
`checkbox:hover::part(mark)`. They both set `background`, so **your rule beats them**, even though they have more
points. You've seen this happen before, when you made your buttons gold. The tick still appears because it comes from
`overlay`, which draws a picture in front of an element. Your rule doesn't set it, so the built-in one still works.

### 3. Change the square when it's ticked

Let's give the square its own colours for both states. **When players tick the checkbox, which element has the state
`:checked`: the checkbox or its square?** Make your guess, then add these two rules:

```css
checkbox:hover::part(mark) {
    border-color: var(--accent-hover);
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
its words. When you tick it, the square turns the same dark green as an accepted quest, with a yellow-green border.

**If you don't:** check that each state is **before** `::part(mark)`, and that there are no spaces.

What happens if the state goes after the part? In the second rule, change the selector to
`checkbox::part(mark):checked`, and save. Tick the checkbox, and its square stays dark brown. Now the rule looks for a
mark that has `:checked`, but only the checkbox ever has that state:

| Selector | Which element needs the state |
|---|---|
| `checkbox:checked::part(mark)` | the checkbox |
| `checkbox::part(mark):checked` | the mark |

**Change the selector back to `checkbox:checked::part(mark)`, and save again.**

The whole checkbox now matches your board, whether it's ticked or not.

---

## Find and style a slider's parts

You've seen the line that sets the name `mark`. But what if you need a part of another element? You'll add a slider,
then find the names of its parts yourself.

### 4. Add a slider

**This step is setup, so it's mostly Java.** A slider has more parts than a checkbox, so it's good for learning how to
find them. Players will use it to choose how many wolves are in their pack.

Make these four changes. First, in `QuestBoard.java`, add this line below the `import` for `Checkbox`:

```java
import com.crystalgui.widget.control.Slider;
```

Second, find this line in the constructor:

```java
        append(top, quests, bar, options, new UIText("Come back tomorrow."));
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

        append(top, quests, bar, options, pack, new UIText("Come back tomorrow."));
```

- **`setRange(1, 10)`** lets players choose any number from 1 to 10. **`setStep(1)`** makes the slider move one whole
  number at a time.
- **`attachListener(...)`** runs its code each time the number changes, and puts the new number in the text. A slider's
  number has a decimal point, so **`Math.round(count)`** turns `3.0` into `3`.
- **`pack`** is a container for the text and the slider. The last line puts it between the options and *Come back
  tomorrow.*

Third, the new row needs a taller window. In `QuestBoardApp.java`, find this line:

```java
            .window(w -> w.size(560, 400))
```

Change `400` to `440`:

```java
            .window(w -> w.size(560, 440))
```

Fourth, add three rules to `quests.css`. They put the text and the slider in a row, make the text fill the empty space,
and make the slider narrower and shorter:

```css
.pack {
    flex-direction: row;
    align-items: center;
    gap: var(--quest-space);
    padding: 0 6px;
}

.pack text {
    flex-grow: 1;
}

slider {
    width: 220px;
    height: 26px;
}
```

Save all three files, restart the game, and open **Quest board**. If you can't see *Come back tomorrow.*, drag the
bottom edge of the window down until you can. CrystalGUI has remembered its old size. Then drag the slider's handle.

**You should see:** a new row with *Wolves in your pack: 1* on the left, and a slider on the right. The slider has a
round handle on a thick line. As you drag the handle to the right, the number goes up, and the line to the left of the
handle is a different colour.

**If you don't:**

- **There's no new row:** check that the last `append(...)` in the constructor has `pack` in it, then restart the game.
- **The number doesn't change:** check the line that starts with `wolves.attachListener`.

### 5. Find the names of its parts

To style the handle, you need its name. **The names come from the element's Java class.** Open `Slider` as you do to
find its type: hold **Ctrl** (**⌘** on a Mac), and click `Slider` in `QuestBoard.java`. Then look for names that end in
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

**If you don't:** if there's no red outline, check both colons and the part's name. If you can't see one of the lines,
move the handle closer to the middle.

**Delete the test rule, and save again.** You can now find any part of any element, and see exactly where it is. The
tables in [The parts of each element](#the-parts-of-each-element) save you from looking in each class.

### 6. Make the slider gold

Now you can choose each part, so let's give all three your board's colours. Most of them can come from your theme, or
from your own variables:

```css
slider::part(fill) {
    background: var(--quest-highlight);
}

slider::part(spacer) {
    background: var(--surface-recessed);
}

slider::part(thumb) {
    border-color: var(--quest-text);
    background: #d9a93f;
}
```

Can you read all three as sentences? The last one says ***"Find every slider. Give its thumb a border in the board's
text colour, and a gold background."*** In *Wolf den*, the text colour is cream. The gold is the same as your **Accept**
buttons'.

The built-in styles still set the size, round corners and thickness of each part, because your rules only set colours.

**You should see:** the line is bright gold on the left of the handle, and very dark brown on the right. The handle is
gold, with a cream border.

**If you don't:** find the part with the wrong colour, then check its name in the rule. The table in step 5 shows which
name goes with which part.

### 7. Make the handle react to the mouse

Your buttons get lighter when players point at them, and darker when they press them. Let's make the slider's handle do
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

Both rules have 12 points, so `:active` goes last, as it does for your buttons. Point at the slider, then drag its
handle.

**You should see:** the handle turns a lighter gold when you point anywhere on the slider, even at the line. It turns
darker while you drag it. When you let go and move the mouse away, it goes back to the first gold.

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
move an element, and `translate(0, 2px)` moves it `0` to the right and `2px` down. The [`transform`
entry](../reference/motion-and-transitions.md#transform) explains its other values.

Your `button` rule already sets the word's **colour**, without using `::part()`. **So why does moving the word need
`::part()`?** Make your guess, then save. Press and hold the left mouse button on an **Accept** button. **To see the
change without accepting the quest, move the mouse off the button before you let go.**

**You should see:** the word moves down a little while you hold the mouse button, but the button stays where it is. The
word moves back when you let go.

**If you don't:** if the whole button moves, check that `::part(label)` is in the selector.

`color` is inherited, so the word gets it from the button. `transform` isn't. **If you put it on the button, the whole
button would move.** That's how you know when you need `::part()`:

| What you want to change on a part | Where to put it | An example |
|---|---|---|
| a property that's inherited, such as `color` or `font-style`, for the **whole** element | on the element | `button { color: #2b1d0c; }` |
| a property that's inherited, but only on **one** part | on the part | `checkbox::part(label) { color: gold; }` leaves its square's `color` alone |
| a property that isn't inherited, such as `background`, `border`, `width` or `transform` | on the part | `slider::part(thumb) { background: #d9a93f; }` |
| a property that the built-in styles already set on the part | on the part | `tooltip::part(label) { color: gold; }`. If you put `color` on the tooltip instead, its label would still use the built-in colour |

[Properties that are inherited](05-pass-styles-down-with-inheritance.md#properties-that-are-inherited) lists them all.
Any style set on the part itself beats one that it would inherit, as you saw in that lesson.

### 9. Choose only the new quest's button

Your quest board has two **Accept** buttons, and `button::part(label)` chooses the words on both. Let's draw a line
under the word in the new quest only, so it stands out. The new quest's panel has the class `new`, and this line in
`QuestBoard.java` puts each button inside its panel:

```java
panel.append(title, reward, accept);
```

So you can start the selector with the panel, in the same way as with an ordinary element:

```css
.panel.new button::part(label) {
    border-bottom: 2px solid currentcolor;
}
```

**Everything before `::part()` chooses the element, as in any other rule. Then `::part()` chooses a part of it.** So
this says ***"Find every button anywhere inside a new panel. Draw a line along the bottom of its label, in the same
colour as the word."*** `border-bottom` is a border on only one side.

**How many points does this selector have?** Work it out, then save.

**You should see:** a dark brown line under *Accept* in *Find the lost wolf*, but not in *Feed the wolves*.

**If you don't:** check that there's no space in `.panel.new`, and that there's one before `button`.

`.panel` and `.new` are 10 points each. `button` and `::part(label)` are 1 each, so that's **22**. You can use types,
classes, ids, states, spaces and `>` before `::part()`. **After it, only use states.**

Your whole board now matches, right down to the parts inside its checkbox, slider and buttons!

---

## Every way to use ::part()

You don't have to read the rest of these sections now. They're here for when you need to look something up. These
examples use your board, where these lines decide which elements are inside which:

```java
panel.append(title, reward, accept);                                          // each quest's panel
options.append(name, hide);                                                   // the text box and the checkbox
append(top, quests, bar, options, pack, new UIText("Come back tomorrow."));
```

| How you use it | Example | What it chooses | Points |
|---|---|---|---|
| after a type | `button::part(label)` | the word on every button | 2 |
| after a class | `.new::part(label)` | the part called `label` in every element with the class `new`. On your board, nothing with that class has one | 11 |
| after an id | `#hide::part(mark)` | the part called `mark` in the element with the id `hide`. Your checkbox would need `hide.setId("hide")` | 101 |
| after several names | `button.big::part(label)` | the word on every button with the class `big` | 12 |
| on its own, or after `*` | `::part(label)` or `*::part(label)` | the part called `label` in **any** element. On your board, that's the words on both buttons and the checkbox | 1 |
| after a container and a space | `.options checkbox::part(mark)` | the square of any checkbox anywhere inside the options | 12 |
| after a container and `>` | `.panel > button::part(label)` | the word on any button directly inside a panel | 12 |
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
| `.panel > button::part(label):last-child` | a part's order in its tree is private, so nothing that counts the order can follow `::part()`, and neither can `:has()`. The log says `':last-child' can't follow '::part()'` | put the order on the element instead. `.panel > button:last-child::part(label)` chooses the word on a button that's last in its panel |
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
app. [Use scoped styles to change only one element and its
contents](10-style-one-element-and-its-contents-with-scoped-styles.md) explains how.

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
stylesheet](10-style-one-element-and-its-contents-with-scoped-styles.md).

---

## Give your own element parts

If you make an element of your own, it can have a shadow tree and parts too. Then ordinary rules can't change its parts
by accident, and you choose which ones can be styled.

For example, each reward on your board is a container with two pieces of text. This class makes one element that has
both of them as parts. **You don't need to add it to your board.** Here's the class:

```java
package com.example.mymod;

import com.crystalgui.ui.dom.Attribute;
import com.crystalgui.ui.dom.ShadowRoot;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.text.UIText;

public class Reward extends UIElement {

    public static final String AMOUNT_PART = "amount";        // its name in CSS

    public Reward(String emeralds) {
        addClass("reward");

        UIText amount = new UIText(emeralds);
        amount.set(Attribute.PART, AMOUNT_PART);              // gives it that name

        ShadowRoot shadow = attachShadow();                   // gives it a shadow tree
        shadow.append(amount, new UIText("emeralds"));        // puts both pieces of text in it
    }
}
```

- **`attachShadow()`** gives the element a shadow tree. Add your parts with `shadow.append(...)`, not with `append(...)`
  on its own, which would put them in the light tree. Only run `attachShadow()` once for each element, because running
  it again stops with an error.
- **`set(Attribute.PART, ...)`** gives one of them a name, so `::part()` can choose it. *emeralds* doesn't have a name,
  so CSS can't choose it. It can still inherit styles, such as `color`.
- **`AMOUNT_PART`** keeps the name in one place, where people who use your class can find it.

You'd make one with `new Reward("10")`. This rule would then change only its number:

```css
.reward::part(amount) {
    color: gold;
}
```

**If your element also needs to hold other elements, add a slot** to its shadow tree, where they should appear. For
example, `shadow.append(amount, new UISlot())` shows them after the number. Without a slot, anything added to its light
tree doesn't appear. `UISlot` is in the package `com.crystalgui.ui.dom`.

**If players shouldn't press or point at a part on its own,** use `setHitTest(false)` on it, as `Slider` does. Then your
element gets the states, such as `:hover`.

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
   - `.panel > button::part(label)`
   - `.options text`
   - `.options ::part(label)`
   - `slider:hover::part(fill)`
2. Underline the checkbox's words while the checkbox is ticked. Its square shouldn't have a line. **Would this work
   without `::part()`?** Decide before you write your rule.
3. Suppose you add these two lines to your Java, at the end of `QuestBoard`'s constructor. **Which tree does each piece
   of text go into, and which one will players see?** You don't need to change your files for this one.

   ```java
   hide.append(new UIText("New"));
   options.append(new UIText("Saved"));
   ```

4. Make the slider's handle almost square, with corners of `4px`. While players drag it, make its border use
   `--quest-highlight`, which is gold in *Wolf den*. **You only need one new rule, and one new line in another rule.**

<details>
<summary>Answer</summary>

**1.** Here's what they choose:

| Selector | What it chooses |
|---|---|
| `.panel > button::part(label)` | the word *Accept* on both buttons. Each button is directly inside its panel |
| `.options text` | **nothing**. A space only looks through light trees, and there's no text in this one. The checkbox's words are in its shadow tree, and a text box draws its own text without using a `UIText` |
| `.options ::part(label)` | *Hide accepted quests*. The space means it looks at the parts of every element anywhere inside the options, and only the checkbox has one called `label` |
| `slider:hover::part(fill)` | the line to the left of the handle, while the mouse is anywhere over the slider |

**2.** `text-decoration-line` is inherited, so you could put it on the checkbox, and the words would still be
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
    border-color: var(--quest-text);
    background: #d9a93f;
    border-radius: 4px;
}
```

Then put this rule at the end of `quests.css`:

```css
slider:active::part(thumb) {
    border-color: var(--quest-highlight);
}
```

It has the same selector as the rule from step 7, but it only sets the border's colour. The background from step 7 still
works.

**You should see:** in part 2, *Hide accepted quests* is underlined while the checkbox is ticked, and not while it
isn't. In part 4, the handle is almost square, and its border turns gold while you drag it.

**If you don't:** in part 2, check that `:checked` is before `::part(label)`. In part 4, check that `border-radius` is
in the `slider::part(thumb)` rule, and not in `slider`.

Before you start the next lesson, delete both new rules and the `border-radius` line. Then your board will match the
finished files below.

</details>

---

## The finished files

If your quest board looks different, compare your files with these. This lesson changed `quests.css`,
`QuestBoard.java` and `QuestBoardApp.java`. The other files are the same as in the last lesson.

<details>
<summary><code>src/main/resources/assets/mymod/ui/styles/quests.css</code></summary>

```css
:root,
.panel {
    --quest-text: var(--fg);
    --quest-highlight: var(--accent);
    --quest-space: 12px;
}

.board {
    padding: 24px;
    gap: var(--quest-space);
    background: var(--surface-panel);
    color: var(--quest-highlight);
    text-shadow: 1px 1px 0px black;
}

#quests {
    gap: 8px;
}

.panel {
    --quest-title: var(--quest-highlight);
    flex-direction: row;
    align-items: center;
    gap: var(--quest-space);
    padding: 10px;
    background: var(--surface-raised);
    color: var(--quest-text);
}

.title {
    flex-grow: 1;
}

.reward {
    flex-direction: row;
    align-items: center;
    gap: 6px;
}

.title {
    font-weight: bold;
}

#heading {
    font-size: 32px;
}

.panel.new {
    --quest-highlight: var(--den-new-quest, skyblue);
    border: 2px solid var(--quest-highlight);
    border-left-width: 8px;
}

text.new {
    background: darkgreen;
}

.panel > text {
    text-decoration-line: underline;
}

.reward * {
    font-size: 16px;
}

.panel.new > .reward {
    color: var(--quest-highlight);
}

#heading,
.title {
    text-shadow: 2px 2px 0px black;
}

.panel:hover {
    background: var(--hover-bg);
}

.panel.accepted {
    --quest-highlight: yellowgreen;
    background: darkolivegreen;
    border-color: var(--quest-highlight);
    font-style: italic;
    color: #d5e8b0;
}

button {
    padding-left: 16px;
    padding-right: 16px;
    background: #d9a93f;
    color: #2b1d0c;
    font-style: normal;
}

button:hover {
    background: #f0c865;
}

button:active {
    background: #b8862b;
}

button:disabled {
    background: #4a3d2a;
    color: #b8a88f;
}

.panel .title {
    color: var(--quest-title);
}

.panel {
    border: 2px solid var(--border-base);
}

.bar {
    height: 10px;
    border: 1px solid currentcolor;
    background: var(--surface-recessed);
}

.progress {
    width: var(--quest-done, 0%);
    height: 100%;
    background: var(--quest-highlight);
    transition: width 0.5s ease-out;
}

.panel:hover .title {
    color: var(--accent-hover);
}

.options {
    flex-direction: row;
    align-items: center;
    gap: var(--quest-space);
    padding: 6px;
}

.name {
    flex-grow: 1;
}

textfield {
    border: 1px solid var(--border-base);
    background: var(--surface-recessed);
    color: var(--quest-highlight);
}

textfield:blank {
    color: var(--quest-text);
}

textfield:focus {
    border-color: var(--quest-highlight);
}

textfield:invalid {
    border-color: tomato;
    color: tomato;
}

checkbox:checked {
    color: lightgreen;
}

checkbox:hover {
    color: var(--accent-hover);
}

checkbox:checked:hover {
    color: #d0ffd0;
}

.board:has(checkbox:checked) .panel.accepted {
    display: none;
}

.board :focus-visible {
    outline: 2px solid var(--quest-text);
    outline-offset: 2px;
}

.options:focus-within {
    background: var(--surface-raised);
}

.top {
    flex-direction: row;
    align-items: center;
    justify-content: space-between;
}

checkbox::part(mark) {
    border: 2px solid var(--border-base);
    background: var(--surface-recessed);
}

checkbox:hover::part(mark) {
    border-color: var(--accent-hover);
}

checkbox:checked::part(mark) {
    border-color: yellowgreen;
    background: darkolivegreen;
}

.pack {
    flex-direction: row;
    align-items: center;
    gap: var(--quest-space);
    padding: 0 6px;
}

.pack text {
    flex-grow: 1;
}

slider {
    width: 220px;
    height: 26px;
}

slider::part(fill) {
    background: var(--quest-highlight);
}

slider::part(spacer) {
    background: var(--surface-recessed);
}

slider::part(thumb) {
    border-color: var(--quest-text);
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

.panel.new button::part(label) {
    border-bottom: 2px solid currentcolor;
}
```

</details>

<details>
<summary><code>src/main/resources/assets/mymod/ui/themes/wolf-den.css</code></summary>

```css
/*
 * @theme   Wolf den
 * @id      mymod:wolf-den
 * @kind    dark
 * @extends crystalgui:crystal-dark
 */

theme {
    --fg: #f4e9d8;
    --surface-raised: #3d2e20;
    --surface-panel: #2b2118;
    --surface-recessed: #1b140e;
    --hover-bg: #4a3827;
    --border-base: #5c4526;
    --accent: gold;
    --accent-hover: #fff0a8;
    --window-glass-tint: #2b2118e6;
    --tooltip-bg: var(--surface-panel);
    --tooltip-border: var(--border-base);
    --den-new-quest: skyblue;
}
```

</details>

<details>
<summary><code>src/main/resources/assets/mymod/ui/themes/winter-den.css</code></summary>

```css
/*
 * @theme   Winter den
 * @id      mymod:winter-den
 * @kind    dark
 * @extends mymod:wolf-den
 */

theme {
    --fg: #e6f3fb;
    --surface-raised: #213446;
    --surface-panel: #16222e;
    --surface-recessed: #0d151d;
    --hover-bg: #2b4359;
    --border-base: #3a5a75;
    --accent: lightskyblue;
    --accent-hover: white;
    --window-glass-tint: #16222ee6;
    --den-new-quest: orange;
}
```

</details>

<details>
<summary><code>src/main/java/com/example/mymod/QuestBoard.java</code></summary>

```java
package com.example.mymod;

import com.crystalgui.application.AppContext;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.control.Checkbox;
import com.crystalgui.widget.control.Slider;
import com.crystalgui.widget.control.Switch;
import com.crystalgui.widget.control.TextField;
import com.crystalgui.widget.overlay.Tooltip;
import com.crystalgui.widget.text.UIText;

public final class QuestBoard extends UIElement {

    private final UIElement progress = new UIElement();
    private int accepted = 0;

    public QuestBoard(AppContext app) {
        addClass("board");

        UIText heading = new UIText("Wolf quests");
        heading.setId("heading");

        Switch winter = new Switch();
        winter.onCheckedChanged.connect(on -> app.setTheme(on ? "mymod:winter-den" : "mymod:wolf-den"));
        Tooltip.attach(winter, "Winter colours");

        UIElement top = new UIElement();
        top.addClass("top");
        top.append(heading, winter);

        UIText feedAmount = amount("10");
        feedAmount.addClass("new");           // this quest isn't new, but its reward is
        UIElement feedPanel = questPanel("Feed the wolves", feedAmount);

        UIElement findPanel = questPanel("Find the lost wolf", amount("5"));
        findPanel.addClass("new");            // this whole quest is new

        UIElement quests = new UIElement();
        quests.setId("quests");
        quests.append(feedPanel, findPanel);

        progress.addClass("progress");

        UIElement bar = new UIElement();
        bar.addClass("bar");
        bar.append(progress);

        TextField name = new TextField();
        name.addClass("name");
        name.setPlaceholder("Name your wolf");
        name.setPlaceholderShownUnfocused(true);
        name.setPattern("[A-Za-z ]*");
        name.attachListener(wolf -> heading.setText(wolf.isEmpty() ? "Wolf quests" : wolf + "'s quests"));

        Checkbox hide = new Checkbox("Hide accepted quests");

        UIElement options = new UIElement();
        options.addClass("options");
        options.append(name, hide);

        UIText packSize = new UIText("Wolves in your pack: 1");

        Slider wolves = new Slider();
        wolves.setRange(1, 10);
        wolves.setStep(1);
        wolves.attachListener(count -> packSize.setText("Wolves in your pack: " + Math.round(count)));

        UIElement pack = new UIElement();
        pack.addClass("pack");
        pack.append(packSize, wolves);

        append(top, quests, bar, options, pack, new UIText("Come back tomorrow."));
    }

    // The number of emeralds in a quest's reward
    private static UIText amount(String emeralds) {
        UIText amount = new UIText(emeralds);
        amount.addClass("amount");
        return amount;
    }

    // One quest's panel: its title, its reward and an Accept button
    private UIElement questPanel(String quest, UIText amount) {
        UIText title = new UIText(quest);
        title.addClass("title");

        UIElement reward = new UIElement();
        reward.addClass("reward");
        reward.append(amount, new UIText("emeralds"));

        UIElement panel = new QuestPanel();
        Button accept = new Button("Accept");
        accept.onPressed.connect(() -> {
            panel.addClass("accepted");
            accept.setEnabled(false);
            accepted++;
            progress.setVariable("--quest-done", accepted * 50 + "%");
        });
        panel.append(title, reward, accept);
        return panel;
    }
}
```

</details>

<details>
<summary><code>src/main/java/com/example/mymod/QuestPanel.java</code></summary>

```java
package com.example.mymod;

import com.crystalgui.ui.dom.UIElement;

public class QuestPanel extends UIElement {

    public QuestPanel() {
        addClass("panel");
    }
}
```

</details>

<details>
<summary><code>src/main/java/com/example/mymod/QuestBoardApp.java</code></summary>

```java
package com.example.mymod;

import com.crystalgui.application.ApplicationKind;

public final class QuestBoardApp {

    public static final ApplicationKind APP = ApplicationKind.define("mymod:quest_board")
            .title("Quest board")
            .window(w -> w.size(560, 440))
            .theme("mymod:wolf-den")
            .sheet("mymod:quests")        // assets/mymod/ui/styles/quests.css
            .routes(r -> r.page("main", app -> new QuestBoard(app)))
            .start("main")
            .build();

    private QuestBoardApp() {
    }
}
```

</details>

<details>
<summary><code>src/main/java/com/example/mymod/QuestBoardClient.java</code></summary>

```java
package com.example.mymod;

import com.crystalgraphics.lifecycle.CgLifecycleListener;
import com.crystalgui.style.theme.ThemeRegistry;

public final class QuestBoardClient implements CgLifecycleListener {

    @Override
    public void onPreInit() {
        ThemeRegistry.registerTheme("mymod:wolf-den");
        ThemeRegistry.registerTheme("mymod:winter-den");
    }
}
```

</details>

<details>
<summary><code>src/main/java/com/example/mymod/QuestBoardPlugin.java</code></summary>

```java
package com.example.mymod;

import com.crystalgui.CrystalGuiPlugin;

public final class QuestBoardPlugin implements CrystalGuiPlugin {

    @Override
    public void register(Registrar add) {
        add.application(QuestBoardApp.APP);
    }
}
```

</details>

<details>
<summary><code>src/main/resources/META-INF/crystalgraphics/listeners</code></summary>

```text
client com.example.mymod.QuestBoardClient
```

</details>

<details>
<summary><code>src/main/resources/META-INF/services/com.crystalgui.CrystalGuiPlugin</code></summary>

```text
com.example.mymod.QuestBoardPlugin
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

Your stylesheet works on your whole app, so a rule for `slider` changes every slider in it. Next, [Use scoped styles
to change only one element and its contents](10-style-one-element-and-its-contents-with-scoped-styles.md) shows how to
make a whole stylesheet change only one element and everything inside it.
