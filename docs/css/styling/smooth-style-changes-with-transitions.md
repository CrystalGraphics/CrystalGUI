---
title: Use transitions to make style changes smooth
description: Open and close a menu smoothly, with different times each way, delays, and changes that happen one after another.
sidebar_position: 10
kind: task
---

# Use transitions to make style changes smooth

A **transition** makes an element's style change little by little, instead of all at once. Without one, a menu that
changes from narrow to wide jumps straight to its new width. With one, players can watch it open.

Use a transition when you want players to see where a change came from, or to make it feel less sudden. Keep it short if
players will see it often, so they aren't waiting for it. For changes that players need to see straight away, such as an
error message, you may not want one at all.

In CSS, you add one with a property called **`transition`**. [Bring the quest panel to
life](../introduction/8-bring-the-quest-panel-to-life.md#2-make-the-change-smooth) uses it to make a button's colour
change smoothly, and this guide starts from there. You'll make several properties change at their own speeds, start some
changes later than others, and make a menu close faster than it opens.

## What you need

- **A Minecraft mod that uses CrystalGUI.** [Add it to your mod](../../CGUI_SETUP.md#one-version) if you haven't yet.
  You only need the *One version* section. [The CSS home page](../README.md) says which version of CrystalGUI these
  pages need.
- **The basics of CSS.** You'll use classes, rows, states and a transition, and choose elements inside other elements.
  If any of those are new, [Introduction to CSS](../introduction/1-introduction-to-css.md) covers them.
- **Icons.** The example uses three that come with CrystalGUI. [Add icons](icons.md) explains how they work.

## The whole example

This makes a *Home* window. On its left, there's a menu with three choices. At first, it only shows their icons. When
players point at the menu, it gets wider, then the choices' names fade in. When they stop, it quickly closes. The
choices don't open anything. **Do you already have an app with a page that fills its window?** Use that app instead. Use
the CSS below as a guide, and change its classes to match your own elements.

Put the styles in `src/main/resources/assets/mymod/ui/styles/home.css`:

```css
.home {
    width: 100%;
    height: 100%;
    flex-direction: row;
    gap: 24px;
    color: #f4e9d8;
    background: #24352b;
}

.menu {
    width: 56px;
    height: 100%;
    padding: 8px;
    gap: 8px;
    overflow: hidden;                                      /* cuts off the names while it's narrow */
    background: #16211a;
    transition: width 0.2s ease-in;                        /* for closing */
}

.menu:hover {
    width: 170px;
    transition: width 0.5s ease-out;                       /* for opening */
}

.choice {
    flex-direction: row;
    align-items: center;
    gap: 12px;
    padding: 8px;
    border-radius: 8px;
    color: #f4e9d8;                                        /* a starting value */
    background: #16211a;                                   /* a starting value */
    transition: background 0.2s, color 0.2s;               /* two changes at once */
}

.choice:hover {
    color: #ffd257;
    background: #35503f;
}

.icon {
    width: 24px;
    height: 24px;
}

.map .icon {
    overlay: icon("crystalgui:crosshair");
}

.bag .icon {
    overlay: icon("crystalgui:package");
}

.quests .icon {
    overlay: icon("crystalgui:file-text");
}

.name {
    white-space: nowrap;                                   /* keeps each name on one line */
    opacity: 0;
    transition: opacity 0.1s;                              /* for closing */
}

.menu:hover .name {
    opacity: 1;
    transition: opacity 0.3s 0.2s;                         /* for opening: waits 0.2 seconds, then takes 0.3 */
}
```

Put the page in `src/main/java/com/example/mymod/HomePage.java`:

```java
package com.example.mymod;

import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.text.UIText;

public final class HomePage extends UIElement {

    public HomePage() {
        addClass("home");

        UIElement menu = new UIElement();
        menu.addClass("menu");
        menu.append(makeChoice("Map", "map"), makeChoice("Bag", "bag"), makeChoice("Quests", "quests"));

        append(menu, new UIText("Welcome back!"));
    }

    private static UIElement makeChoice(String text, String choiceClass) {
        UIElement icon = new UIElement();        // CSS gives it an icon
        icon.addClass("icon");

        UIText name = new UIText(text);
        name.addClass("name");

        UIElement choice = new UIElement();
        choice.addClass("choice");
        choice.addClass(choiceClass);            // map, bag or quests
        choice.append(icon, name);
        return choice;
    }
}
```

Put the app in `src/main/java/com/example/mymod/HomeApp.java`:

```java
package com.example.mymod;

import com.crystalgui.application.ApplicationKind;

public final class HomeApp {

    public static final ApplicationKind APP = ApplicationKind.define("mymod:home")
            .title("Home")
            .window(w -> w.size(420, 320))
            .sheet("mymod:home")        // assets/mymod/ui/styles/home.css
            .routes(r -> r.page("main", app -> new HomePage()))
            .start("main")
            .build();

    private HomeApp() {
    }
}
```

List the app in `src/main/java/com/example/mymod/HomePlugin.java`:

```java
package com.example.mymod;

import com.crystalgui.CrystalGuiPlugin;

public final class HomePlugin implements CrystalGuiPlugin {

    @Override
    public void register(Registrar add) {
        add.application(HomeApp.APP);
    }
}
```

Add this line to `src/main/resources/META-INF/services/com.crystalgui.CrystalGuiPlugin`, so CrystalGUI can find
`HomePlugin`. If your mod doesn't have that file yet, make it. If it does, keep the lines that are already in it:

```text
com.example.mymod.HomePlugin
```

Start the game from your project, and open a world. Press **left Alt** to show CrystalGUI's desktop. On CrystalGUI's
taskbar, press **Start**, the button with a *C* and a gem on it. That opens the launcher, which lists the apps you can
open. Then choose **Home**.

**You should see:** a narrow, dark menu with three icons, and *Welcome back!* beside it. Point at the menu. It gets
wider over half a second, quickly at first, then more slowly. *Welcome back!* moves to the right as it opens. The names
*Map*, *Bag* and *Quests* start to appear a moment after the menu starts opening. The choice you're pointing at smoothly
gets a green background, and its icon and name turn gold. Move the mouse off the menu. The names quickly fade away, and
the menu closes in less than half the time.

**If you don't:**

- **Nothing has colours, and the menu isn't beside the text:** look in the game's log for
  `StyleSheetRegistry: no stylesheet found for 'mymod:home'`. If that message is there, check the CSS file's folders and
  name, then close the window and open it again.
- **The menu opens smoothly, but closes all at once:** check that `.menu` has its own `transition`, as well as
  `.menu:hover`.
- **The menu jumps to its new width:** check that both widths use `px`, and that `width` is spelled correctly in both
  transitions. CrystalGUI doesn't check that name, so the log won't mention a mistake in it.
- **The log says `Expected a duration like '200ms' or '0.3s'`:** check that each time has `s` straight after its number.
  For a time below 1, also check that there's a `0` before the decimal point.
- **The app isn't in the launcher:** check the file in `META-INF/services`. The file's name and the line you added have
  to match the ones above exactly. Then restart the game.

## How it works

### Each transition item has up to four parts

A `transition` is made of one or more **transition items**. Each one says how one property changes. Its parts go in this
order, with a space between each one. Here they are in `opacity 0.3s 0.2s ease-out`:

| Part | In the example | What it does | If you leave it out |
|---|---|---|---|
| **Property** | `opacity` | chooses what changes gradually | you have to write it |
| **Time** | `0.3s` | sets how long the change takes | you have to write it |
| **Delay** | `0.2s` | sets how long to wait before the change starts | there's no wait |
| **Easing** | `ease-out` | chooses when the change speeds up or slows down | it's `ease`, which speeds up quickly, then slows down gently |

**The first time is always how long the change takes, and the second is always the delay.** Times can be in seconds,
such as `0.2s`, or in milliseconds, such as `200ms`. They're the same length, because there are 1,000 milliseconds in a
second.

### Put a comma between transition items

The `.choice` rule has two: `background 0.2s` and `color 0.2s`. Each one has its own time, so you could make the
background change more slowly than the text. The icon and the name get their colour from the choice, so they change
smoothly with it. You don't need to give them transitions of their own.

You can also write `all` instead of a property, as in `all 0.2s`. That includes every property that can change smoothly.
It's often clearer to name each property, because then you won't accidentally add a transition to a property you change
later.

### Opening and closing can be different

When a style changes, CrystalGUI uses the `transition` from the style it's **changing to**:

| What players do | The menu changes to | So it uses | What happens |
|---|---|---|---|
| point at the menu | the `.menu:hover` style | `width 0.5s ease-out` | it opens in half a second, quickly at first, then more slowly |
| stop pointing at it | the `.menu` style | `width 0.2s ease-in` | it closes in a fifth of a second, slowly at first, then more quickly |

The names do the same. When the menu opens, they wait `0.2s`, so most of it is open before they fade in. When it closes,
they use the transition in `.name`, which has no delay, so they fade out straight away.

> [!WARNING]
> **If only `.menu:hover` had a transition, the menu would close all at once.** When players stop pointing at it, that
> rule doesn't count any more, so there'd be no transition left.

If players change their mind partway, CrystalGUI doesn't start again from the beginning. If they stop pointing at the
menu while it's half open, it closes from there.

### Both values have to be the same kind

A transition needs to work out the values in between. It can do that from `56px` to `170px`, but not from `56px` to
`50%` or `auto`. **If it can't, the property changes all at once, partway through the transition.** For example, if you
write `width: auto` in `.menu:hover`, the menu stays narrow at first, then jumps open.

Some properties can't change smoothly at all, such as `flex-direction`. To find out, open the property from the [CSS
home page](../README.md), then look for *Animates*. Its entry also says which values can change smoothly.

> [!WARNING]
> **Give the property a starting value, in a rule for the element that changes.** If nothing has set the property on
> that element before, its first change happens all at once. That's why `.name` sets `opacity: 0`.
>
> **A value that's inherited doesn't count.** Each choice would inherit the same colour from the page, but `.choice`
> still sets its own `color`. At the moment, without it, the text would change towards white when the mouse moves away,
> then jump to the inherited colour. With dark text, that looks like a flash.

### Changing a size moves the elements beside it

As the menu's `width` changes, CrystalGUI works out the layout again and again until the change is finished. That's why
*Welcome back!* moves as the menu opens. It also takes more work than changing `opacity` or
`transform`, which don't affect the layout. If an element doesn't need to push other elements, change its
[`transform`](../reference/motion-and-transitions.md#transform) instead. [Use opacity and transforms to fade, move, turn
and scale elements](fade-move-and-turn-with-opacity-and-transforms.md) shows how.

## Variations

Each variation starts from the example above, so undo each one before you try the next. If you already have a rule with
the same selector, add the new lines to it, and replace any that set the same property. Otherwise, put the new rule at
the end of `home.css`. Saving that file changes the open window straight away. If you change any Java, restart the game.

### Make the names appear one after another

Give each name a slightly longer delay than the one before:

```css
.menu:hover .bag .name {
    transition: opacity 0.3s 0.3s;
}

.menu:hover .quests .name {
    transition: opacity 0.3s 0.4s;
}
```

*Map* still waits `0.2s`, *Bag* waits `0.3s` and *Quests* waits `0.4s`, so they appear from top to bottom. These rules
are more specific than `.menu:hover .name`, so their transitions win. They only count while players point at the menu,
so the names still all fade out together.

### Make it bounce

An easing can make a change go past its final value, then come back. For that, you need
[`cubic-bezier()`](../reference/motion-and-transitions.md#transition):

```css
.menu:hover {
    transition: width 0.5s cubic-bezier(0.34, 1.56, 0.64, 1);
}
```

The menu opens wider than `170px`, then comes back to `170px`. The second number is above `1`, and that's what makes it
go too far. To make it go further, use a bigger number, such as `2`.

### Wait before opening

If players only move the mouse across the menu, it starts to open. To stop that, make it wait:

```css
.menu:hover {
    transition: width 0.5s 0.3s ease-out;
}

.menu:hover .name {
    transition: opacity 0.3s 0.5s;
}
```

Now players have to point at the menu for `0.3s` before it starts to open. If they move away sooner, it stays closed.
The names wait longer too, so they still appear while the menu is opening.

### Fade out an element, then close up its space

An element with `opacity: 0` is invisible, but it still takes up space. `display: none` removes that space. Normally,
the element would disappear all at once, so there'd be nothing left to fade. **If you add `display` to the transition,
CrystalGUI waits until the end to remove the element.**

Let's hide *Welcome back!* this way. In `HomePage.java`, add this import:

```java
import com.crystalgui.widget.control.Button;
```

Then replace `append(menu, new UIText("Welcome back!"));` with these lines:

```java
        UIText welcome = new UIText("Welcome back!");
        welcome.addClass("welcome");

        Button hide = new Button("Hide or show");
        hide.onPressed.connect(() -> welcome.toggleClass("gone", !welcome.hasClass("gone")));

        UIElement right = new UIElement();
        right.addClass("right");
        right.append(welcome, hide);

        append(menu, right);
```

Add these rules to the end of `home.css`:

```css
.right {
    padding: 24px 0;
    gap: 12px;
}

.welcome {
    display: flex;
    opacity: 1;
    transition: opacity 0.4s, display 0.4s;
}

.welcome.gone {
    display: none;
    opacity: 0;
}
```

Press **Hide or show**. *Welcome back!* fades out, and then the button moves up into its space. Press the button again.
This time, its space comes back straight away, and *Welcome back!* fades in. `flex` is the normal `display` for an
element, so `display: flex` gives the property a starting value without changing anything.

### Turn off a transition

To make a change happen all at once, use `transition: none`:

```css
.choice {
    transition: none;
}
```

The menu still opens smoothly, but the choices change colour straight away. This is useful when another rule has already
given an element a transition, such as one of CrystalGUI's own.

## Related guides

- [The `transition` entry](../reference/motion-and-transitions.md#transition) explains every value, and has clips that
  compare them.
- [Use opacity and transforms to fade, move, turn and scale
  elements](fade-move-and-turn-with-opacity-and-transforms.md) shows changes that don't move other elements.
- [Use states to style elements when they're hovered, pressed or
  disabled](../core/06-style-hovered-pressed-and-disabled-states.md) has every state that can start a change.
- [Use overlays and masks to draw over elements or cut them into
  shapes](draw-and-cut-shapes-with-overlays-and-masks.md) shows how to uncover an element smoothly.
- [Use the cascade to fix CSS rules that disagree](../core/04-fix-conflicting-rules-with-the-cascade.md) explains why a
  running transition beats every other style.
