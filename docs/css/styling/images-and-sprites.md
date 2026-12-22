---
title: Use images and Minecraft's sprites
description: Use your own pictures or Minecraft's as backgrounds, buttons and frames, and make pictures that fit any size.
sidebar_position: 4
kind: task
---

# Use images and Minecraft's sprites

An **image** can be a picture from a file, such as a scroll, a button or a frame. CSS can draw one behind an element's
text, so the element looks like that picture. The picture can be your own, or one that's already in Minecraft. Pictures
that are made for UIs, such as buttons, are often called **sprites**. Minecraft keeps some of its sprites together in
one file, so CSS can also use only part of a picture.

Use pictures when colours and gradients can't give you the look you want, or when you want your UI to look like it
belongs in Minecraft. Buttons and frames can be lots of different sizes, so there's also a way to stretch a picture
without stretching its corners.

In CSS, you can use three functions in a property called **`background`**:

- **`image(...)`** draws a whole picture, or only part of one.
- **`sprite(...)`** stretches a picture without stretching its corners.
- **`asset(...)`** draws a picture that already has a name. It can keep the corners the same too.

---

## What you need

- **A Minecraft mod that uses CrystalGUI.** [Add it to your mod](../../CGUI_SETUP.md#one-version) if you haven't yet.
  You only need the *One version* section. [The CSS home page](../README.md) says which version of CrystalGUI these
  pages need.
- **The basics of CSS.** You'll use classes, ids, padding, hex colours and states. If any of those are new,
  [Introduction to CSS](../introduction/01-introduction-to-css.md) covers them.

You don't need to draw anything. The example uses Minecraft's pictures, and some that come with CrystalGUI.

---

## The whole example

This makes a *Treasure map* window. It uses pictures in three different ways: a whole picture, part of a picture, and a
picture whose corners don't stretch. The **Dig** button is only there to be styled, so pressing it doesn't dig anything
up. **Do you already have an app with a page that fills its window?** Use that app instead. Use the CSS below as a
guide, and change its classes and id to match your own elements.

Put the styles in `src/main/resources/assets/mymod/ui/styles/treasure-map.css`:

```css
.map {
    width: 100%;
    height: 100%;
    padding: 36px;
    gap: 14px;
    align-items: center;
    color: #3b2a17;
    background: image("minecraft:textures/map/map_background.png") #2b2118;
    background-size: 100% 100%;      /* a whole picture, in front of brown */
}

.map .title {
    font-size: 28px;
}

.treasure {
    width: 72px;
    height: 72px;
    padding: 4px;
    background: image("minecraft:textures/gui/container/inventory.png", "7 83 18 18", "256 256");
    background-size: 100% 100%;    /* part of one */
}

#dig {
    width: 160px;
    height: 40px;
    padding: 4px 4px 8px;
    border-radius: 0;
    color: #222222;
    background: asset("crystalgui:ore", "button");               /* its corners don't stretch */
}

#dig:hover {
    background: asset("crystalgui:ore", "button-pressed");       /* a second picture */
}

#dig:active {
    background-tint: #cccccc;                                    /* makes the picture darker */
}
```

Put the page in `src/main/java/com/example/mymod/TreasureMapPage.java`:

```java
package com.example.mymod;

import com.crystalgraphics.mc.item.CgItemStack;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.game.ItemView;
import com.crystalgui.widget.text.UIText;

public final class TreasureMapPage extends UIElement {

    public TreasureMapPage() {
        addClass("map");        // the page that looks like a map

        UIText title = new UIText("Treasure map");
        title.addClass("title");

        ItemView treasure = new ItemView(CgItemStack.of("minecraft:gold_ingot", 5));    // shows 5 gold ingots
        treasure.addClass("treasure");

        Button dig = new Button("Dig");
        dig.setId("dig");

        append(title, new UIText("Look under the old oak tree."), treasure, dig);
    }
}
```

Put the app in `src/main/java/com/example/mymod/TreasureMapApp.java`:

```java
package com.example.mymod;

import com.crystalgui.application.ApplicationKind;

public final class TreasureMapApp {

    public static final ApplicationKind APP = ApplicationKind.define("mymod:treasure_map")
            .title("Treasure map")
            .window(w -> w.size(420, 360))
            .sheet("mymod:treasure-map")        // assets/mymod/ui/styles/treasure-map.css
            .routes(r -> r.page("main", app -> new TreasureMapPage()))
            .start("main")
            .build();

    private TreasureMapApp() {
    }
}
```

List the app in `src/main/java/com/example/mymod/TreasureMapPlugin.java`:

```java
package com.example.mymod;

import com.crystalgui.CrystalGuiPlugin;

public final class TreasureMapPlugin implements CrystalGuiPlugin {

    @Override
    public void register(Registrar add) {
        add.application(TreasureMapApp.APP);
    }
}
```

Add this line to `src/main/resources/META-INF/services/com.crystalgui.CrystalGuiPlugin`, so CrystalGUI can find
`TreasureMapPlugin`. If your mod doesn't have that file yet, make it. If it does, keep the lines that are already in it:

```text
com.example.mymod.TreasureMapPlugin
```

Start the game from your project, and open a world. Press **left Alt** to show CrystalGUI's desktop. On CrystalGUI's
taskbar, press **Start**, the button with a *C* and a gem on it. That opens the launcher, which lists the apps you can
open. Then choose **Treasure map**.

**You should see:** a window filled with the old paper that Minecraft uses for its maps. Its edges are torn, and dark
brown shows through the gaps in them. Below the dark brown text, five gold ingots are in an item slot like the ones in
your inventory, but bigger. The **Dig** button is light grey, with a thin black edge and a dark grey strip along its
bottom. When you point at the button, its middle gets darker, but its light edges don't. While you press it, all of it
is darker, except for the black edge. A resource pack can change Minecraft's map and item slot, so yours might look
different.

**If you don't:**

- **There's no map, item slot or grey button:** look in the game's log for
  `StyleSheetRegistry: no stylesheet found for 'mymod:treasure-map'`. If that message is there, check the CSS file's
  folders and name, then close the window and open it again. If it isn't, check that the page has the class `map`.
- **There's a purple and black checkerboard:** CrystalGUI can't find that picture. Compare its path with the one above.
- **There's no picture on the Dig button:** look in the game's log for a message that starts with `[sprite] asset(`. It
  says which name CrystalGUI can't find.
- **The app isn't in the launcher:** check the file in `META-INF/services`. The file's name and the line you added have
  to match the ones above exactly. Then restart the game.

---

## How it works

### The map is a whole picture

`image(...)` draws a picture from a file. The path has two parts, with a colon between them. For
`minecraft:textures/map/map_background.png`, CrystalGUI looks for `assets/minecraft/textures/map/map_background.png`.
Minecraft has that file, so the example doesn't need one of its own.

The picture is `64` pixels wide and tall, but it stretches to fill the whole page. This page is wider than it's tall, so
each of the picture's pixels becomes a wide rectangle instead of a square. **CrystalGUI doesn't blur them**, so the map
keeps Minecraft's pixel art look. For a photo or a drawing, which looks blocky this way, add
[image-rendering: smooth](../reference/images/image-values.md#image-rendering).

`#2b2118` comes after the picture, so it's the colour **behind** the picture. The gaps in the map's edges are
see-through, so the dark brown shows through them. [Add backgrounds and
gradients](backgrounds-and-gradients.md#the-first-gradient-is-in-front) has more about which part goes in front.

### The slot is part of a picture

Minecraft draws its whole inventory screen with one file, `inventory.png`. We only want one of its item slots, so the
second part of `image(...)` chooses an area:

| Number in `"7 83 18 18"` | What it means |
|---|---|
| `7` | the area starts `7` pixels from the left of the picture |
| `83` | it starts `83` pixels from the top |
| the first `18` | it's `18` pixels wide |
| the second `18` | it's `18` pixels tall |

To find the numbers for another picture, open it in an image editor and point at the top-left corner of the part you
want. Most editors show how many pixels across and down you are.

The third part, `"256 256"`, is the size of the picture that those numbers are for. **It lets players use a resource
pack with a bigger version of the picture.** If that version is `512` by `512`, CrystalGUI doubles all four numbers, so
it still finds the same slot. Without `"256 256"`, it would use the numbers as they are, and choose the wrong part of
the bigger picture.

The slot is `18` pixels wide and the element is `72px` wide, so each pixel in the picture is exactly `4px` wide. Every
pixel ends up the same size, so the slot looks even. The slot's edges are one pixel thick, so they're `4px` thick here.
The `4px` of padding keeps the gold ingots off those edges.

### The button's corners don't stretch

If you stretched a small picture of a button to `160px` wide, its thin edges would stretch too. `asset(...)` can draw a
picture that has been cut into nine pieces:

```text
┌────────┬────────────────┬────────┐
│ corner │   top side     │ corner │
├────────┼────────────────┼────────┤
│  left  │                │ right  │
│  side  │     middle     │  side  │
├────────┼────────────────┼────────┤
│ corner │  bottom side   │ corner │
└────────┴────────────────┴────────┘
```

**The four corners always stay the same size.** The top and bottom sides only stretch across, the left and right sides
only stretch up and down, and the middle stretches both ways. So if you change the button's `width` to `240px`, its
black edge is still `2px` thick.

`asset("crystalgui:ore", "button")` uses a **sprite sheet**, a file that gives names to lots of pictures.
`crystalgui:ore` is the sheet that comes with CrystalGUI, and `button` is the name of one of its pictures. The sheet
also says where each picture is, and how to cut it up. It makes each pixel in the button's corners and sides `2px` wide.
You can use its pictures without using Ore, CrystalGUI's Minecraft look. The
[asset()](../reference/images/image-values.md#asset) entry says where to find the other names.

CrystalGUI gives buttons round corners, and they'd cut off the corners of this picture. `border-radius: 0` makes them
square again. `padding: 4px 4px 8px` keeps the word *Dig* above the dark strip along the bottom.

### The states use another picture and a tint

When players point at the button, `#dig:hover` replaces its picture with another one from the same sprite sheet, which
has a darker middle. When they press the button, `#dig:active` adds a **tint**. A tint changes a picture's colours as if
you were looking at it through coloured glass. A grey tint makes the picture darker, so you don't need to draw a third
one.

> [!WARNING]
> **Keep `#dig:active` below `#dig:hover`.** `background` also sets the tint back to white, which doesn't change the
> picture. If `#dig:active` were above `#dig:hover`, the `background` in `#dig:hover` would remove the tint while the
> mouse is over the button. Pressing the button with the mouse wouldn't make it any darker.

### Minecraft's pictures can change

Resource packs can replace any of Minecraft's pictures. That's often what you want, because your UI then matches the
rest of the player's game. **Some pictures also have different paths in different Minecraft versions:**

| Pictures | Minecraft 1.7.10 to 1.12.2 | Minecraft 1.13.2 to 1.20.1 | Minecraft 1.20.2 or newer |
|---|---|---|---|
| the paper for maps | `textures/map/map_background.png` | `textures/map/map_background.png` | `textures/map/map_background.png` |
| the chest screen | `textures/gui/container/generic_54.png` | `textures/gui/container/generic_54.png` | `textures/gui/container/generic_54.png` |
| the inventory screen | `textures/gui/container/inventory.png` | `textures/gui/container/inventory.png` | `textures/gui/container/inventory.png` |
| blocks, such as dirt | `textures/blocks/dirt.png` | `textures/block/dirt.png` | `textures/block/dirt.png` |
| items, such as a diamond | `textures/items/diamond.png` | `textures/item/diamond.png` | `textures/item/diamond.png` |
| buttons | part of `textures/gui/widgets.png` | part of `textures/gui/widgets.png` | `textures/gui/sprites/widget/button.png` |

To use one of these, put `minecraft:` in front of its path, as in `image("minecraft:textures/block/dirt.png")`. Where it
says *part of*, you also need to choose an area, as the example does for the item slot.

The paper for maps and the chest screen look exactly the same in every version CrystalGUI supports. So does the item
slot in this example, although other parts of `inventory.png` have changed. Before you use any other Minecraft picture,
check it in each version your mod supports. **To find its path,** open that version's Minecraft jar as a ZIP file, then
look in `assets/minecraft/textures`. Minecraft's own launcher keeps these jars in `.minecraft/versions`, in a folder for
each version.

---

## Variations

Each variation starts from the example above, so undo each one before you try the next. If you already have a rule with
the same selector, add the new lines to it, and replace any that set the same property. Otherwise, put the new rule at
the end of `treasure-map.css`. Saving that file changes the open window straight away. If you change any Java, restart
the game. The last two variations use items and entities that Minecraft draws, instead of pictures from files.

### Use a picture of your own

Save your picture as a PNG file in your mod, such as `src/main/resources/assets/mymod/textures/gui/scroll.png`. Only use
lowercase letters, numbers, `_` and `-` in its name, because newer Minecraft versions don't allow capital letters or
spaces there. Then use its path:

```css
.map {
    background: image("mymod:textures/gui/scroll.png");
    background-size: 100% 100%;
}
```

[background-size](../reference/images/backgrounds.md#background-size) is what stretches the picture here: `100% 100%`
makes it as wide and as tall as the element. To keep the picture's shape, write `cover` instead, which fills the element
and cuts off what doesn't fit, or `contain`, which shows the whole picture as big as it fits. With `contain`, also add
`background-repeat: no-repeat`, or more copies fill the space left over.

If your picture looks blocky, add `image-rendering: smooth;` to the rule, as
[image-rendering](../reference/images/image-values.md#image-rendering) explains.

### Make a stretchy button or frame

`sprite(...)` cuts up one of your own pictures in the same way as Ore's button. Imagine a wooden frame that's `16`
pixels wide and tall, and each of its sides is `4` pixels thick. If you save it as
`src/main/resources/assets/mymod/textures/gui/frame.png`, you can use it like this:

```css
#dig {
    background: sprite("mymod:textures/gui/frame.png", "0 0 16 16", "4 4 4 4");
}
```

`"0 0 16 16"` is the area to use, as it was for the item slot. Here, that's the whole picture. `"4 4 4 4"` is how thick
the left, top, right and bottom sides are, in the picture's pixels. Each pixel in the corners is `1px`, so each corner
is `4px` wide and tall. To repeat the sides and the middle instead of stretching them, add `"round"` to the end:
`sprite("mymod:textures/gui/frame.png", "0 0 16 16", "4 4 4 4", "round")`.

The `#dig:hover` rule still uses Ore's picture, so pointing at the button would replace your frame. Delete that rule, or
use a picture of your own in it.

### Give your pictures names

If you'd need the same `sprite(...)` in lots of rules, put it in a sprite sheet. Then you only write its numbers once.
This one uses the wooden frame from the last variation, and Minecraft's paper for maps. Put it in
`src/main/resources/assets/mymod/ui/sprites/wood.json`:

```json
{
  "elements": {
    "frame": {
      "texture": "mymod:textures/gui/frame.png",
      "sprite": [0, 0, 16, 16],
      "border": [4, 4, 4, 4],
      "borderScale": 3
    },
    "map": { "texture": "minecraft:textures/map/map_background.png" }
  }
}
```

`mymod:wood` is the sheet's name, and `frame` and `map` are the names of its pictures. `border` is how thick the frame's
sides are, in the same order as in `sprite(...)`. `"borderScale": 3` makes each pixel in the corners and sides `3px`
wide, so all four sides are `12px` thick. The map has no `border`, so the whole picture stretches. Use the names like
this, and delete the `#dig:hover` rule again:

```css
#dig {
    background: asset("mymod:wood", "frame");
}
```

If you change the frame in the sheet, it changes in every rule that uses its name. To see the change, hold **F3** and
press **T** while there are no menus or windows open. The [asset()](../reference/images/image-values.md#asset)
entry has everything you can put in a sheet.

> [!WARNING]
> **To use part of a Minecraft picture, use `image(...)` instead of a sheet.** At the moment, a sheet can't say what
> size of picture its numbers are for. If a resource pack has a bigger version of the picture, the sheet uses the
> wrong part of it.

### Repeat a picture

Sometimes you want lots of copies of a small picture, such as a wall of dirt blocks, instead of one stretched copy. A
sprite sheet can repeat one. Put this in `src/main/resources/assets/mymod/ui/sprites/ground.json`. It works in Minecraft
1.13.2 and newer. In older versions, use `blocks` instead of `block`:

```json
{
  "elements": {
    "dirt": { "texture": "minecraft:textures/block/dirt.png", "repeat": "repeat" }
  }
}
```

Then use it as the background:

```css
.map {
    color: #ffffff;
    background: asset("mymod:ground", "dirt");
}
```

The dirt picture is `16` pixels wide and tall, and each of its pixels is `1px`, so each copy is `16px` wide and tall. If
a resource pack has a bigger dirt picture, the copies are bigger too. The copies fill the whole page, and the last ones
are cut off where they don't fit.

### Show several items in turn

An `ItemView` can show more than one item. In `TreasureMapPage.java`, add this import:

```java
import com.crystalgraphics.mc.item.CgIngredient;
```

Then replace the line that starts with `ItemView treasure` with this one. It's for Minecraft 1.13.2 and newer:

```java
        ItemView treasure = new ItemView(CgIngredient.tag("#minecraft:planks"));
```

The slot now shows every kind of planks, one at a time. `#minecraft:planks` is an **item tag**, a list of items that
Minecraft or a mod has put together. Each item is shown for one second. To change that, set `cycle-period` to a number
of seconds, without a unit:

```css
.treasure {
    cycle-period: 3s;
}
```

### Show the player

An `EntityView` shows the player, a mob or any other entity, drawn by Minecraft. In `TreasureMapPage.java`, add this
import:

```java
import com.crystalgui.widget.game.EntityView;
```

Then replace the line that starts with `append(title` with these lines. They show the player instead of the tip and the
item slot:

```java
        EntityView player = new EntityView();        // the player
        player.addClass("player");

        append(title, player, dig);
```

It's only `49px` wide and `70px` tall until you choose a size. In `treasure-map.css`, add this rule:

```css
.player {
    width: 90px;
    height: 130px;
}
```

The player is in the middle of that space, and nine tenths as tall as it. Minecraft's inventory puts the player in a
slightly different position. To copy that, add `object-fit: none`, and change the size back to `width: 49px` and
`height: 70px`. The [object-fit](../reference/images/backgrounds.md#object-fit) entry explains the difference.

---

## Related guides

- [Image values](../reference/images/image-values.md) explains every part of `image()`, `sprite()` and
  `asset()`.
- [Add backgrounds and gradients](backgrounds-and-gradients.md) shows how to put a gradient in front of a picture, so
  text is easier to read.
- [Add icons](icons.md) shows how to use icons that stay sharp at any size.
- [Use overlays, masks and clip-path to draw over elements or cut them into
  shapes](draw-and-cut-shapes-with-overlays-masks-and-clip-path.md) shows how to keep a picture's shape.
- [Add borders, round corners and outlines](add-borders-corners-and-outlines.md) shows how to use a picture as an
  outline.
- [Stylesheets: add them to your app and split them up](../core/01-stylesheets.md#ore-an-optional-stylesheet) shows how to give your whole app Ore's Minecraft look.
