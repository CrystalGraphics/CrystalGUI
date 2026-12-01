---
title: Use selectors to choose which elements your CSS changes
description: Use types, classes and ids to choose exactly the elements you want, and combine them when one name isn't enough.
sidebar_position: 4
kind: task
---

# Use selectors to choose which elements your CSS changes

A **selector** is the part of a CSS rule that says which elements the rule styles. It comes before the `{`. In
`.price { color: gold; }`, the selector is `.price`, so the rule styles every element with the class `price`.

Sometimes one class is enough. When you need to be more exact, you can combine classes, types and ids. For example, you
could choose only the text inside a shop, or only the offer that's the best value.

## What you need

- **A Minecraft mod that uses CrystalGUI.** [Add it to your mod](../../CGUI_SETUP.md#one-version) if you haven't yet.
  You only need the *One version* section. [The CSS home page](../README.md) says which version of CrystalGUI these
  pages need.
- **The basics of CSS.** You'll use rules, colours, sizes and rows. If any of those are new, start with
  [Introduction to CSS](../introduction/1-introduction-to-css.md).

## The whole example

This makes a small shop with two offers. Each rule in its stylesheet chooses elements in a different way.

Put the styles in `src/main/resources/assets/mymod/ui/styles/shop.css`:

```css
.shop {                         /* the element with the class shop */
    padding: 24px;
    gap: 12px;
    color: #f4e9d8;
    background: #2b2118;
}

#heading {                      /* the one element with the id heading */
    font-size: 28px;
}

.shop > text {                  /* text directly inside the shop */
    color: gold;
}

.offers {
    gap: 8px;
}

.offer {                        /* every offer */
    flex-direction: row;
    align-items: center;
    gap: 12px;
    padding: 10px;
    background: #3d2e20;
}

.offer.best {                   /* only an offer that also has the class best */
    border: 2px solid gold;
}

.offer .name {                  /* every name inside an offer */
    flex-grow: 1;
}

.name, .price {                 /* every name, and every price */
    font-weight: bold;
}
```

Put the page in `src/main/java/com/example/mymod/ShopPage.java`:

```java
package com.example.mymod;

import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.text.UIText;

public final class ShopPage extends UIElement {

    public ShopPage() {
        addClass("shop");

        UIText heading = new UIText("Blacksmith");
        heading.setId("heading");

        UIElement ironSword = offer("Iron sword", "6 emeralds");
        ironSword.addClass("best");        // this element now has two classes: offer and best

        UIElement offers = new UIElement();
        offers.addClass("offers");
        offers.append(ironSword, offer("Diamond sword", "24 emeralds"));

        append(heading, offers, new UIText("New offers every day."));
    }

    private static UIElement offer(String itemName, String itemPrice) {
        UIText name = new UIText(itemName);
        name.addClass("name");

        UIText price = new UIText(itemPrice);
        price.addClass("price");

        UIElement offer = new UIElement();
        offer.addClass("offer");
        offer.append(name, price, new Button("Buy"));
        return offer;
    }
}
```

The **Buy** buttons don't do anything, because this example is only about how the shop looks.

**Do you already have an app?** Show this page in it, and connect `shop.css`.
[Add a stylesheet and see changes live](add-a-stylesheet.md) explains how. If you don't have one yet, these files make
one:

<details>
<summary>The app that shows the page</summary>

Put the app in `src/main/java/com/example/mymod/MyApp.java`:

```java
package com.example.mymod;

import com.crystalgui.application.ApplicationKind;

public final class MyApp {

    public static final ApplicationKind APP = ApplicationKind.define("mymod:shop")
            .title("Shop")
            .window(w -> w.size(480, 320))
            .sheet("mymod:shop")        // assets/mymod/ui/styles/shop.css
            .routes(r -> r.page("main", app -> new ShopPage()))
            .start("main")
            .build();

    private MyApp() {
    }
}
```

List the app in `src/main/java/com/example/mymod/MyPlugin.java`:

```java
package com.example.mymod;

import com.crystalgui.CrystalGuiPlugin;

public final class MyPlugin implements CrystalGuiPlugin {

    @Override
    public void register(Registrar add) {
        add.application(MyApp.APP);
    }
}
```

Add this line to `src/main/resources/META-INF/services/com.crystalgui.CrystalGuiPlugin`. If your mod doesn't have that
file yet, make it. If it does, keep the lines that are already in it:

```text
com.example.mymod.MyPlugin
```

</details>

Start the game and open a world. Press **left Alt** to show CrystalGUI's desktop. On CrystalGUI's taskbar, press
**Start**, the button with a *C* and a gem on it. That opens the launcher, which lists the apps you can open. Choose
**Shop**.

**You should see:** a dark brown window. *Blacksmith* is gold, and bigger than the rest of the text. Below it are two
lighter brown rows, with the offer's name on the left, and its price and a **Buy** button on the right. The names and
prices are bold and cream. Only the *Iron sword* row has a gold border. Below the rows, *New offers every day.* is gold.

**If you don't:**

- **The window isn't dark brown, and nothing is gold:** look in the game's log for
  `StyleSheetRegistry: no stylesheet found for 'mymod:shop'`. If you find that message, check the CSS file's folders and
  name, then close the window and open it again. If you don't, check that the page has the class `shop`.
- **The names and prices are gold:** check for the `>` in `.shop > text`. Without it, the rule chooses all the text
  inside the shop, not only the text directly inside it.
- **No row has a gold border:** check that there's no space in `.offer.best`. With a space, it looks for an element with
  the class `best` **inside** an offer.
- **Only some of the rules work:** compare the classes and ids in the other rules with the Java. They have to match
  exactly, including capital letters.
- **The app isn't in the launcher:** check the file in `META-INF/services`. The file's name and the line you added have
  to match the ones above exactly. Then restart the game.

## How it works

### Choose by type, class or id

Here's how the shop's elements fit together. Each type is first, then its class or id:

```text
element .shop
├─ text #heading           Blacksmith
├─ element .offers
│  ├─ element .offer .best
│  │  ├─ text .name        Iron sword
│  │  ├─ text .price       6 emeralds
│  │  └─ button            Buy
│  └─ element .offer
│     ├─ text .name        Diamond sword
│     ├─ text .price       24 emeralds
│     └─ button            Buy
└─ text                    New offers every day.
```

Here's how to choose elements by their type, class or id, and how to choose them all:

| Selector | What it chooses | Use it for |
|---|---|---|
| `text` | every element of that **type**. CrystalGUI gives each kind of element its type, such as `button` for `Button` | changing one kind of element everywhere in your app |
| `.offer` | every element with that **class**. You add classes with `addClass(...)`, and an element can have more than one | elements that should look alike |
| `#heading` | the one element with that **id**. You set the id with `setId(...)` | one element that's different from all the others |
| `*` | every element | changing a property on every element |

**A class is usually the best choice.** You decide what it's called, so it can say what the element is for. You can also
use it on as many elements as you like.

- **Add each class separately,** such as `addClass("offer")`, then `addClass("best")`. `addClass("offer best")` makes
  one class with a space in its name, and CSS can't choose it.
- **Don't use the same id twice.** CSS styles every element with that id, but Java's `getElementById(...)` only finds
  one of them.
- **Some class names already have styles,** such as `row`, `column`, `label` and `spacer`. [Element types and built-in
  styles](../reference/element-types-and-built-in-styles.md#classes-that-already-have-styles) lists them all.

### Combine selectors

When one type, class or id chooses too many elements, use more than one in your selector. **What goes between them
changes what they mean:**

| You write | What goes between them | It chooses |
|---|---|---|
| `.offer.best` | nothing | an element that has **both** classes |
| `.offer .name` | a space | every `.name` **anywhere inside** an `.offer` |
| `.shop > text` | `>` | every `text` **directly inside** a `.shop` |
| `.name, .price` | a comma | every `.name`, **and** every `.price` |

**Read a selector with a space or `>` from right to left.** In `.shop > text`, start with every `text`, then keep only
the ones directly inside `.shop`. That leaves *Blacksmith* and *New offers every day.* The names and prices are inside
the shop too, but they're directly inside an `.offer`, so this rule doesn't choose them.

- **You can combine types, classes and ids.** `button.big` chooses a button with the class `big`. When you put a type
  with a class or id, **write the type first**. `.bigbutton` is one class called `bigbutton`.
- **You can combine more than two.** `.offers > .offer .price` chooses every price inside an offer that's directly
  inside `.offers`.
- **Each space or `>` is only about what's straight before and after it.** In `.shop > .offers .price`, `.offers`
  has to be directly inside `.shop`, but `.price` can be anywhere inside `.offers`.
- **In a list with commas, each selector works separately.** If CrystalGUI can't use one of them, it skips only that
  one, and the log has a message that starts with `Dropping the rule for`.

You can also add a **state**, such as `:hover`, so that a rule only counts some of the time. [Use states to style
elements when they're hovered, pressed or disabled](style-hovered-pressed-and-disabled-states.md) explains them.

If two rules set the same property on the same element, only one of them wins.
[Use the cascade to fix CSS rules that disagree](fix-conflicting-rules-with-the-cascade.md) explains which one.

### What a selector can't choose

- **The parts of an element.** CrystalGUI makes some elements, such as buttons and sliders, from smaller elements called
  **parts**. For example, the word *Buy* is a part of its button, so `.offer text` doesn't choose it.
  [Use ::part() to style the parts of an element, such as a slider's handle](style-element-parts-with-part.md) shows how
  to change it.
- **An element by its position,** such as the first or last offer. CrystalGUI can't do this at the moment. Instead, add
  a class to that element in Java, as `ShopPage` does with `best`.
- **An element by what's beside it,** or by leaving others out. CrystalGUI can't do this at the moment either. Use a
  class here too.

## Variations

Each variation starts from the example above.

### Find any element's type

[Element types and built-in styles](../reference/element-types-and-built-in-styles.md#elements-you-can-use) lists the
types of the elements you can use. To find any other type, look in the element's Java class:

1. Open the Java class in your editor. In IntelliJ, hold **Ctrl** (**⌘** on a Mac) and click its name in your code.
2. Look for a line like `NAME = Name.of("slider")`. The word in quotes is the type.
3. If there's no `NAME`, open the Java class after `extends`, and look there. A Java class with no `NAME` normally uses
   the type of the one it extends. `ShopPage` extends `UIElement`, so its type is `element`.

**If a Java class has its own `NAME`, its elements only have that one type.** `Dropdown` extends `Button`, but its
`NAME` is `dropdown`. A rule for `button` doesn't choose it. To style both, use `button, dropdown`.

### Make your own kind of element easy to choose

Suppose you make a Java class called `Offer`, and use it for every offer. **The simplest way to choose offers in CSS is
to call `addClass(...)` in that constructor.** Every `Offer` you make then has that CSS class:

```java
package com.example.mymod;

import com.crystalgui.ui.dom.UIElement;

public class Offer extends UIElement {

    public Offer() {
        addClass("offer");
    }
}
```

In CSS, `.offer` chooses them all. If other Java classes extend `Offer`, their elements get this CSS class too, because
their constructors always run this one.

**You can also give `Offer` a type of its own.** Pass the type to `super(...)`. Start it with your mod's id, so it isn't
the same as another element's type:

```java
package com.example.mymod;

import com.crystalgui.ui.dom.Name;
import com.crystalgui.ui.dom.UIElement;

public class Offer extends UIElement {

    public static final Name NAME = Name.of("mymod-offer");

    public Offer() {
        super(NAME);
        addClass("offer");        // it can still have a class too
    }
}
```

Now `mymod-offer` in CSS chooses every `Offer`. Use only lowercase letters, numbers, `-` and `_` in the type, and start
it with a letter.

> [!WARNING]
> **Use `Name.of(...)` with one part, not two.** `Name.of("mymod", "offer")` is valid Java, but CSS can't choose its type
> at the moment. Its full name is `mymod:offer`. In a selector, CrystalGUI thinks `:offer` is a state, so it skips the
> rule. The log has a message that starts with `Dropping the rule for 'mymod:offer'`. You can still choose that element
> by its class.

**A new type doesn't get the old type's default CSS rules,** which are called
[built-in styles](../reference/element-types-and-built-in-styles.md#what-built-in-styles-are). For example, if your Java
class extends `Button` and has its own type, the built-in rules for `button` don't choose it, so it loses its colours
and padding. To keep them, don't give it a type. Use `addClass(...)` instead.

### Change a class while the app is open

Adding or removing a class changes which rules choose an element, so it can change how the element looks while the app
is open. For example, players could mark the offers they like with a gold border.

In `src/main/java/com/example/mymod/ShopPage.java`, replace the `offer(...)` method with this one:

```java
    private static UIElement offer(String itemName, String itemPrice) {
        UIText name = new UIText(itemName);
        name.addClass("name");

        UIText price = new UIText(itemPrice);
        price.addClass("price");

        Button mark = new Button("Mark");

        UIElement offer = new UIElement();
        offer.addClass("offer");
        offer.append(name, price, mark);

        mark.onPressed.connect(() -> offer.toggleClass("best", !offer.hasClass("best")));
        return offer;
    }
```

Restart the game, then open **Shop** again. *Iron sword* already has a gold border, because the constructor gives it the
class `best`. Press **Mark** on *Diamond sword*, and it gets a gold border too. Press **Mark** again, and that border
disappears.

- **`toggleClass("best", true)`** adds the class, and **`toggleClass("best", false)`** removes it.
- **`hasClass("best")`** says whether the element already has the class.

For changes while players point at an element, press it or use the keyboard, you don't need any Java.
[Use states to style elements when they're hovered, pressed or disabled](style-hovered-pressed-and-disabled-states.md)
shows how to make them in CSS.

## Related guides

- [Use states to style elements when they're hovered, pressed or disabled](style-hovered-pressed-and-disabled-states.md)
  shows how to make a rule count only some of the time.
- [Use ::part() to style the parts of an element, such as a slider's handle](style-element-parts-with-part.md) also
  shows how to change a button's text.
- [Use the cascade to fix CSS rules that disagree](fix-conflicting-rules-with-the-cascade.md) explains which rule wins
  when two of them set the same property.
- [Use scoped styles to change only one part of your app](style-one-part-of-your-app-with-scoped-styles.md) shows how to
  stop a stylesheet from changing other elements.
- [When styles go wrong](when-it-goes-wrong.md) helps when a rule doesn't choose the element you expected.
