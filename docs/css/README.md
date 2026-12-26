---
title: "CSS: decide how everything looks"
description: What CSS is for, where to start learning it, and a map of everything in it.
sidebar_position: 1
kind: overview
---

# CSS: decide how everything looks

<!-- remake: python tools/studio/studio.py take css/README -->

Your Java says **what's in your app**: a photo, a name, a price, a button. **CSS** says **what it looks like**: the colours, the
sizes, where each one goes and how it moves. You write it in a file of its own, called a **stylesheet**, as a list of instructions.

**Looking for something?** [The map of CSS](MAP.md) has all of it on one page, sorted by what it's for, then
[every property from A to Z](MAP.md#every-property-a-to-z).

Here's a card for a place to stay. All six are made by the same Java, which only ever adds the same five elements:

```java
stay.append(photo, name, where, price, book);
```

<p><img src="../../images/css/README/looks.webp" alt="The same card six times. With no CSS it's four lines of plain text and a grey button. As a travel app, it's a white card with a photo of a cottage on top and a blue button. As a magazine, the photo fills it, with the name in big white letters over it. As a game, the photo is cut at an angle on a black screen. As a work tool, it's a dark grey panel with a row for each line. As a poster, it's yellow with a thick black border and huge letters" width="880"></p>

Nobody touched the Java between those. Each one is a different stylesheet, and that's all.

<details>
<summary>The CSS in this picture</summary>

`stay` is the card. `frame` is the element behind it, which is `280px` wide and `230px` high in every one. The words on a button are made by
the button itself, so [::part(label)](core/11-parts.md) chooses them.

**A travel app:**

```css
.frame { background: #dfe8f2; }
.stay {
    display: grid; grid-template: "photo photo" 112px "name price" auto "where book" auto / 1fr auto;
    width: 236px; padding-bottom: 12px;
    overflow: hidden; border-radius: 16px; background: white;
    box-shadow: 0 10px 24px #1b2a4430;
}
.photo {
    grid-area: photo;
    margin-bottom: 10px;
    background: url(mymod:textures/gui/cottage.png) center / cover;
}
.name {
    grid-area: name;
    margin-left: 14px;
    color: #14213d; font-size: 17px; font-weight: bold;
}
.where {
    grid-area: where;
    margin-left: 14px;
    align-self: center;
    color: #64748b; font-size: 13px;
}
.price {
    grid-area: price;
    margin-right: 14px;
    place-self: center end;
    white-space: nowrap; color: #14213d; font-size: 13px;
}
.book {
    grid-area: book;
    margin: 6px 14px 0 0; padding: 5px 16px;
    justify-self: end;
    border: none; border-radius: 99px; background: #1668e3;
}
.book::part(label) {
    color: white; font-size: 13px; font-weight: bold;
}
```

**A magazine:**

```css
.stay {
    position: relative; align-items: center; justify-content: end;
    width: 100%; height: 100%; padding-bottom: 14px;
}
.photo {
    position: absolute; inset: 0;
    background: linear-gradient(to bottom, #0000 25%, #0b1220f0 88%), url(mymod:textures/gui/cottage.png) center / cover;
}
.stay text {
    z-index: 1;
    color: white; font-family: "Georgia", serif;
}
.name {
    width: 200px;
    font-size: 34px; line-height: 1; text-align: center;
}
.where {
    order: -1;
    font-size: 14px; font-style: italic;
}
.price { margin-top: 8px; font-size: 13px; }
.book {
    z-index: 1;
    padding: 0;
    border: none; background: none;
}
.book::part(label) {
    color: white; font-family: "Georgia", serif; font-size: 13px;
    text-decoration: underline; text-underline-offset: 3px;
}
```

**A game:**

```css
.stay {
    position: relative; justify-content: end; align-items: start; gap: 2px;
    width: 100%; height: 100%; padding: 16px;
    background: #0d1014;
}
.photo {
    position: absolute; inset: 0 0 0 92px;
    background: url(mymod:textures/gui/cottage.png) 60% center / cover;
    clip-path: polygon(34% 0, 100% 0, 100% 100%, 0 100%);
}
.stay text { z-index: 1; }
.name {
    width: 170px;
    color: white; font-size: 31px; font-weight: bold; line-height: 0.95;
    letter-spacing: -0.5px; text-transform: uppercase;
}
.where {
    order: -1;
    color: #ff9ccf; font-size: 13px; font-weight: bold;
}
.price {
    margin: 4px 0 8px;
    color: #c5ccd6; font-size: 13px;
}
.book {
    z-index: 1;
    padding: 6px 26px;
    border: none; border-radius: 0; background: white;
}
.book::part(label) {
    color: #0d1014; font-size: 14px; font-weight: bold;
}
```

**A work tool:**

```css
.frame { background: #1e1f22; }
.stay {
    display: grid; grid-template-columns: 62px 1fr; gap: 1px;
    width: 244px; border: 1px solid #43454a; background: #43454a;
}
.stay > * { background-color: #2b2d30; }
.photo {
    grid-column: 1 / -1;
    height: 74px;
    background: url(mymod:textures/gui/cottage.png) center 40% / cover;
}
.stay > text {
    grid-column: 1 / -1;
    padding: 5px 8px;
    color: #dfe1e5; font-family: monospace; font-size: 12px;
}
.stay::before {
    grid-column: 1 / -1;
    padding: 5px 8px;
    color: #868a91; font-size: 12px;
    background: #2b2d30;
    content: "Selected place";
}
.book {
    grid-column: 1 / -1;
    padding: 4px;
    border: none; border-radius: 0; background-color: #3574f0;
}
.book::part(label) { color: white; font-size: 12px; }
```

**A poster:**

```css
.frame { background: #f4efe2; }
.stay {
    position: relative; align-items: start; justify-content: end;
    width: 236px; height: 192px; padding: 10px 12px;
    border: 4px solid #111111; background: #ffcf24;
    box-shadow: 8px 8px 0 #111111;
}
.photo {
    position: absolute; inset: 0;
    background: url(mymod:textures/gui/cottage.png) center / cover;
    filter: grayscale(1) contrast(1.6); mix-blend-mode: multiply; opacity: 0.55;
}
.stay text { z-index: 1; color: #111111; }
.name {
    font-size: 40px; font-weight: bold; line-height: 0.88;
    letter-spacing: -1.5px;
}
.where {
    margin-top: 6px;
    font-size: 14px; font-weight: bold;
}
.price { font-size: 14px; }
.book {
    position: absolute; right: 10px; bottom: 10px; z-index: 2;
    padding: 6px 14px;
    border: none; border-radius: 0; background: #111111;
}
.book::part(label) {
    color: #ffcf24; font-size: 14px; font-weight: bold;
}
```

</details>

---

## Why you'd want it

- **You see it as you write it.** Save your stylesheet, and the open window changes. The game keeps running.
- **Change it in one place.** Give your gold a name once, and one line turns every button, border and title blue.
- **It answers people.** A button can light up, sink and settle without any Java.
- **It fits.** The same page can be a wide window, a narrow one or a whole screen.
- **It's the web's CSS.** Nearly everything you know from websites works here, and so does nearly everything you'll find about it.

**CSS isn't for everything.** What a button *does* is your Java's job. And for a picture made of shapes, such as an icon, a dial or
a map to click, [SVG](../svg/README.md) is a better tool.

---

## Start here

**New to CSS?** The guide in [css/introduction/](introduction/README.md) takes you from the window on the left to the one
on the right, in nine short pages:

<p><a href="introduction/01-introduction-to-css.md"><img src="../../images/css/introduction/01-introduction-to-css/before-css.webp" alt="At the start: a quest as plain white text down the left of a window, with a grey button" width="48.9%"></a>
<a href="introduction/01-introduction-to-css.md"><img src="../../images/css/introduction/01-introduction-to-css/after-css.webp" alt="At the end: the same quest as a brown panel with a gold border, a gold title, a framed reward and a gold button" width="48.9%"></a></p>

The Java is the same in both, and you [copy it once](introduction/02-put-the-quest-panel-on-the-screen.md) at the start. Everything after
that is CSS, a little at a time, and you see the window change after each one.

First you learn to [write a rule](introduction/03-write-your-first-rules.md): choose some words, and turn them gold. Then you
[mix your own colours](introduction/04-choose-colours-and-sizes.md), make the title big and bold, and
[give everything some room](introduction/05-make-room-around-elements.md), until the text is a panel in the middle of its window. The reward and
its button go [side by side](introduction/06-arrange-elements-in-rows-and-columns.md).

By then you have enough rules for two of them to disagree, so you find out
[which one wins](introduction/07-make-your-rules-work-together.md). After that, the button
[answers the mouse and the keyboard](introduction/08-bring-the-quest-panel-to-life.md). On
[the last page](introduction/09-finish-the-quest-panel.md) you finish the panel, then give it three completely different looks.

You don't need to know anything about CSS or websites, only enough Java to add a class to your mod. If you don't have a mod that uses
CrystalGUI yet, [the setup guide](../CGUI_SETUP.md) comes first. All of these pages are for its newest version.

---

## You know CSS already?

Then you can start writing. These are the four differences that catch people out:

| On the web | Here |
|---|---|
| you write the elements in HTML | you make them in Java, with `append(...)`. Each kind of element has [a name for CSS](reference/element-types.md), such as `button` |
| a flexbox starts as a row | it starts as a [column](reference/layout/basics/flexbox.md#flex-direction), and every element is a flexbox unless you say otherwise |
| `width` leaves out the padding and border | it [includes them](reference/layout/basics/size.md#box-sizing), as if you'd written `box-sizing: border-box` |
| a browser has printing, touch screens and videos | CrystalGUI doesn't. [One page](reference/web-compatibility.md) says what happens to a stylesheet you've copied from a website |

For everything else, keep [the map of CSS](MAP.md) open: it has every property, selector, function and unit that works here.

---

## Then learn the ideas, one at a time

**[css/core/](core/README.md) teaches you the full CSS specification that CrystalGUI supports, which is practically all of Chrome's.** Its 19
lessons go from selectors, the cascade and inheritance to nesting, variables, mixins and functions, themes, container queries, your own
fonts and animations. Each lesson takes one idea and teaches all of it: every way to write it, how it works with the others, and what to do
when it goes wrong. You learn it by building something you'd want to keep, such as a leaderboard, a shop or an ability bar.

This is what you make in **one** of them:

<p><a href="core/18-animations.md#build-the-neon-edge"><img src="../../images/css/core/18-animations/finished.webp" alt="A clip of a card called Moon Gate. Cyan, violet and pink light travels round its edge and glows behind it" width="59.3%"></a>
<a href="core/18-animations.md#jeb_"><img src="../../images/css/core/18-animations/jeb.webp" alt="A clip of a sheep called jeb_ in a card. Its wool changes from one colour to the next, and blocks in the colours of wool turn slowly round the card's edge" width="38.5%"></a></p>

<p><a href="core/18-animations.md#a-menu-with-items"><img src="../../images/css/core/18-animations/shortcuts.webp" alt="A clip of five dark rows marching in one after another, each with a Minecraft item. The one for quests is gold" width="45.0%"></a>
<a href="core/18-animations.md#notifications-with-items"><img src="../../images/css/core/18-animations/toasts.webp" alt="A clip of three dark notifications sliding in, with a bed, a bone and an emerald" width="52.8%"></a></p>

<p><a href="core/18-animations.md#an-xp-bar"><img src="../../images/css/core/18-animations/xp.webp" alt="A clip of a green XP bar that fills in gulps, then flashes as its number goes from 29 to 30" width="58.4%"></a>
<a href="core/18-animations.md#notifications"><img src="../../images/css/core/18-animations/notifications.webp" alt="A clip of three white notifications sliding in over a garden. The last one gives a short shake" width="39.4%"></a></p>

They're all from [Lesson 18: Animations](core/18-animations.md), with the code for each one there to take.

The other lessons are what gets you there. They start with choosing: [which elements a rule is for](core/03-selectors.md), and even
[every other row, or only the winner's](core/04-select-by-order-contents-and-attributes.md). Then come the lessons for when CSS doesn't do what
you expected: [why nothing happened](core/02-find-and-fix-mistakes.md), [why another rule is winning](core/06-cascade.md), and
[why some text takes its panel's colour](core/07-inheritance.md).

After that, you make things: [a badge on a corner](core/10-before-and-after.md), [a slider's handle](core/11-parts.md) in your own colours, and
[a whole app that changes its theme](core/15-themes.md). The same page can fit
[a big window and a tiny one](core/17-media-and-container-queries.md), too.

**You can open them in any order** once you've finished css/introduction/. [css/core/](core/README.md) lists all 19 by what you'd be thinking when you need them, such as *"I have to
change this gold in nine places"*.

---

## Then make it move

An animation shows people what has just happened. Both of these lists do exactly the same, but only on the right can you *see* it:

<p><a href="animations/README.md"><img src="../../images/css/animations/README/today.webp" alt="A clip of two lists called Today, side by side. A task is ticked in both. On the left everything jumps. On the right a line is drawn through it, it slides away, the others close up, and a ring fills from 3 to 4" width="866"></a></p>

**[css/animations/](animations/README.md) teaches you everything that can move in CrystalGUI: all of Chrome's animations, and what the web leaves
to libraries.** Its 15 lessons start with a change that glides instead of jumping. They go on to springs, keyframes, things that move as
people scroll, and one page that turns into another. Then they hand you the controls in Java, where you can pause, rewind and steer any
animation, or let somebody drag it by hand. After the lessons, ten guides put it all to work in things you'd really build, from buttons and
loading screens to this:

<p><a href="animations/guides/10-gacha-pull.md"><img src="../../images/css/animations/guides/10-gacha-pull/film.webp" alt="A clip of ten calls. A gold comet falls and breaks into ten lights, a huge shadow stands in golden light and turns into Hrímgarð, a horned spirit of ice, five stars slam in, and ten tall cards glide in with light flaming from their ends" width="98.4%"></a></p>

That's [a gacha pull](animations/guides/10-gacha-pull.md), and the guide builds it with you, from the comet to the last card. So do the guides to
[cards](animations/guides/06-cards.md) that you can deal, fan out and pick up, and to [backgrounds](animations/guides/08-backgrounds.md), where
the sun goes down over Lisbon and its windows light up:

<p><a href="animations/guides/06-cards.md"><img src="../../images/css/animations/guides/06-cards/opening.webp" alt="A clip of a green card table. Five cards with night birds are dealt into a hand, one flies to the middle and leans towards the pointer, then a row of cards is flicked through" width="44.8%"></a>
<a href="animations/guides/08-backgrounds.md"><img src="../../images/css/animations/guides/08-backgrounds/opening.webp" alt="A clip of a weather app. The sun goes down over Lisbon and its windows light up, then it rains in Bergen and snows in Sapporo" width="53.0%"></a></p>

**Each lesson stands on its own,** so open the one you need once you've finished css/introduction/. [css/animations/](animations/README.md) lists them
all, with a clip of each, and helps you find one by what's bothering you, such as *"it's gone before it could fade"*.

---

## Look something up

**[css/reference/](reference) covers everything you can write in CSS here: every property, every value, every selector and every rule.** Its 81
pages show you what each one does in pictures, with the CSS that made them, what else you can write, and how it works with the others.

**Jump to:** [Filters and glass](#filters-and-glass) · [Text](#text) · [Pictures and backgrounds](#pictures-and-backgrounds) ·
[Borders and shadows](#borders-and-shadows) · [Colours and files](#colours-and-files) · [Cursors](#cursors) ·
[Everything else](#everything-else)

### Filters and glass

**A filter changes an element and everything in it.** One line blurs a whole card, with its picture and its words:

<p><a href="reference/images/filters.md#blur-softens-the-element"><img src="../../images/css/reference/images/filters/filter-blur.webp" alt="One card with a picture of a rotunda and the word Rotunda, four times. The card, its picture and its word are sharp with blur(0), and blurrier with 1px, 2px and 4px" width="98.4%"></a></p>

A filter can also be a shader of your own, such as one that makes the card ripple like water:

<p><a href="reference/images/filters.md#a-material-as-a-filter"><img src="../../images/css/reference/images/filters/filter-material-ripple.webp" alt="A clip of three cards waving from side to side, with their pictures and words. The first barely moves, and the third has deep waves" width="98.4%"></a></p>

**A backdrop filter changes what's behind an element instead,** which is how you make glass. Seven kinds are ready to use:

<p><a href="reference/images/filters.md#backdrop-filter"><img src="../../images/css/reference/images/filters/backdrop-filter-presets.webp" alt="Seven glass cards in front of a rotunda: Default, Clear, Frosted, Liquid, Acrylic, Mica and Prism. Some blur what is behind them, some darken it, and some bend it at their edges" width="98.4%"></a></p>

And this is that same ripple as glass. The card stays still, and the world behind it moves:

<p><a href="reference/images/filters.md#a-material-as-the-glass"><img src="../../images/css/reference/images/filters/backdrop-filter-material-ripple.webp" alt="A clip of three cards with thin white borders, in front of a rotunda. Behind each card the pillars wave from side to side: barely, clearly, then deeply" width="98.4%"></a></p>

**All about filters:** [every filter, for elements and for glass](reference/images/filters.md) · [a guide to frosted glass](styling/frosted-glass.md)

### Text

Your words can burn, crackle with lightning or glow. A browser's CSS has nothing like it, and here it's one line:

<p><a href="reference/text/effects.md"><img src="../../images/css/reference/text/effects/default-shadow-materials.webp" alt="A clip of the word Wolf three times: burning, struck by blue lightning, and in a pink and cyan aura" width="98.4%"></a></p>

They can also be neon, ice, or look as if they're cut from gold:

<p><a href="reference/text/gradients.md"><img src="../../images/css/reference/text/gradients/overview.webp" alt="The word Wolf in gold, neon pink, ice blue and the stripes of a retro sunset" width="46.8%"></a>
<a href="reference/text/effects-2.md"><img src="../../images/css/reference/text/effects-2/overview.webp" alt="The word Wolf six times: carved gold, soft ruby, blue with a gold rim, cut emerald, raised white and glowing blue" width="51.0%"></a></p>

**All the pages about text:** [fonts](reference/text/fonts.md) · [font variants](reference/text/font-variants.md) · [lines and wrapping](reference/text/lines-and-wrapping.md) · [effects](reference/text/effects.md) · [effects, part 2](reference/text/effects-2.md) · [gradients](reference/text/gradients.md) · [emoji](reference/text/emoji.md) · [text boxes](reference/text/text-boxes.md) · [line boxes](reference/text/line-boxes.md) · [Chinese and Japanese](reference/text/chinese-and-japanese.md)

### Pictures and backgrounds

An outline follows the shape of a picture, even while it moves:

<p><a href="reference/images/effects.md"><img src="../../images/css/reference/images/effects/cat-strokes.webp" alt="A clip of three flying nyan cats. The first has a thin white outline. The second has white, red and gold outlines, from the inside out. The third has a thick red outline inside its edge" width="98.4%"></a></p>

And pictures take the same effects as words. It's the same cat, and only the CSS is different:

<p><a href="reference/images/effects.md"><img src="../../images/css/reference/images/effects/cat-materials.webp" alt="A clip of Nyan Cat three times: with a rainbow outline that moves, in a crackling cyan aura, and with a neon glow" width="98.4%"></a></p>

**All the pages about pictures:** [backgrounds](reference/images/backgrounds.md) · [effects](reference/images/effects.md) · [effects, part 2](reference/images/effects-2.md) · [gradients](reference/images/gradients.md) · [masks and clipping](reference/images/masks-and-clipping.md) · [blend modes](reference/images/blend-modes.md) · [icons](reference/images/icons.md) · [image values](reference/images/image-values.md) · [overlays](reference/images/overlays.md)

### Borders and shadows

A border can be a gradient or a picture, and it follows the corners however round they are:

<p><a href="reference/borders/border-images.md"><img src="../../images/css/reference/borders/border-images/radius-gradient.webp" alt="Three cards with borders that blend from red through gold and green to blue. The first has square corners, the second round ones, and the third is a pill" width="98.4%"></a></p>

A shadow can be sharp, soft, or so soft that it shows all the way round:

<p><a href="reference/borders/box-shadow.md"><img src="../../images/css/reference/borders/box-shadow/blur.webp" alt="Three cards with black shadows below them. The first shadow has a sharp edge, the second is soft, and the third is much softer and reaches further" width="98.4%"></a></p>

**All the pages about borders and shadows:** [borders and corners](reference/borders/borders-and-corners.md) · [corner shapes](reference/borders/corner-shapes.md) · [border images](reference/borders/border-images.md) · [outlines](reference/borders/outlines.md) · [outline images](reference/borders/outline-images.md) · [box shadows](reference/borders/box-shadow.md)

### Colours and files

What you can write after the colon, such as every way to mix a colour, and every kind of file you can load:

<p><a href="reference/values/colours.md"><img src="../../images/css/reference/values/colours/overview.webp" alt="Eight colours, each with the CSS that writes it" width="28.7%"></a>
<a href="reference/values/url.md"><img src="../../images/css/reference/values/url/overview.webp" alt="Four pictures with the url() that loads each: a treasure map, a potion icon, and two of Nyan Cat from a website" width="49.5%"></a></p>

**All the pages about values:** [colours](reference/values/colours.md) · [units](reference/values/units.md) · [url()](reference/values/url.md) · [theme variables](reference/values/theme-variables.md) · [@property](reference/values/registered-variables.md) · [inherit, initial and unset](reference/values/inherit-initial-unset-revert.md) · [shorthands](reference/shorthands.md) · [block and inline names](reference/logical-properties.md)

### Cursors

The cursor tells people what they can do before they click. It can be a hand, a text line, an open hand for dragging, or a sign that says no:

<p><a href="reference/values/cursors.md"><img src="../../images/css/reference/values/cursors/cursor.webp" alt="A clip of the mouse crossing four things. It becomes a pointing hand over a button, a text line over a text box, an open hand over something to drag, and a crossed circle over something locked" width="98.4%"></a></p>

It can also be any picture of yours, and it can move. This one's a paw, a bone, claws and a wagging tail:

<p><a href="reference/values/cursors.md#a-set-of-your-own"><img src="../../images/css/reference/values/cursors/set.webp" alt="A clip of the mouse crossing four panels. It becomes a paw over Pet, a bone over Treat, three claw marks over Scratch, and a wagging tail over Play" width="98.4%"></a></p>

**The page about cursors:** [every cursor there is, and how to make your own](reference/values/cursors.md)

### Everything else

- **[Layout](reference/layout/README.md), where everything goes:** [flexbox](reference/layout/basics/flexbox.md) · [grid](reference/layout/basics/grid.md) · [grid lanes](reference/layout/basics/grid-lanes.md) · [size](reference/layout/basics/size.md) · [spacing](reference/layout/basics/spacing.md) · [gap rules](reference/layout/basics/gap-rules.md) · [display](reference/layout/basics/display-and-visibility.md) · [position](reference/layout/positioning/position.md) · [anchors](reference/layout/positioning/anchor-positioning.md) · [stacking](reference/layout/positioning/stacking.md) · [scrolling](reference/layout/scrolling/scrolling.md) · [scroll snapping](reference/layout/scrolling/scroll-snapping.md) · [carousels](reference/layout/scrolling/carousels.md) · [columns](reference/layout/flow/columns.md) · [tables](reference/layout/flow/tables.md) · [lists](reference/layout/flow/lists.md) · [paragraphs and floats](reference/layout/flow/inline-and-floats.md)
- **Selectors, which elements a rule is for:** [selectors](reference/selectors/selectors.md) · [states](reference/selectors/states.md) · [parts](reference/selectors/parts.md) · [::before and ::after](reference/selectors/pseudo-elements.md) · [attributes](reference/selectors/attributes-and-slots.md) · [counters and quotes](reference/selectors/counters-and-quotes.md) · [element types](reference/element-types.md) · [what the pointer can do](reference/player-interaction.md)
- **[Rules that start with @](reference/at-rules/README.md):** [@media and @container](reference/at-rules/media-and-container-queries.md) · [nesting](reference/at-rules/nesting.md) · [@layer](reference/at-rules/layers.md) · [@scope](reference/at-rules/scope.md) · [@mixin and @function](reference/at-rules/functions-and-mixins.md) · [@import](reference/at-rules/import.md) · [@supports](reference/at-rules/supports.md) · [@navigation](reference/at-rules/navigation-queries.md) · [@counter-style](reference/at-rules/counter-styles.md)
- **Motion, which has [its own guides](#then-make-it-move) too:** [transitions](reference/motion/transitions.md) · [transforms](reference/motion/transforms.md) · [animations](reference/motion/animations.md) · [scroll-driven](reference/motion/scroll-driven-animations.md) · [view transitions](reference/motion/view-transitions.md) · [motion paths](reference/motion/motion-paths.md) · [Web Animations API](reference/motion/web-animations-api.md) · [animated values](reference/motion/animated-values-and-timers.md) · [tooltips](reference/motion/tooltips.md)
- **Short guides to one look, in [css/styling/](styling):** [frosted glass](styling/frosted-glass.md) · [icons](styling/icons.md) · [backgrounds and gradients](styling/backgrounds-and-gradients.md) · [borders, corners and outlines](styling/add-borders-corners-and-outlines.md) · [pictures and sprites](styling/images-and-sprites.md) · [overlays, masks and shapes](styling/draw-and-cut-shapes-with-overlays-masks-and-clip-path.md)

---

## The map of CSS

**[The map](MAP.md) is all the CSS you can write here, on one page:** more than 600 properties, and every selector, rule, function and unit. Every
property opens its own entry. Start from what you want to do:

| Part | What's in it |
|---|---|
| [Choose elements](MAP.md#choose-elements) | types, classes, order, `:hover`, `:has()`, `::before` and the pieces of a control |
| [Rules that start with @](MAP.md#rules-that-start-with-) | `@media`, `@container`, `@layer`, `@keyframes`, `@font-face` and `@mixin` |
| [Values](MAP.md#values) | units, sums, colours, files and variables |
| [Layout](MAP.md#layout) | flexbox, grid, sizes, spacing, places and scrolling |
| [Text](MAP.md#text) | fonts, wrapping, outlines, glows and emoji |
| [Pictures and effects](MAP.md#pictures-and-effects) | backgrounds, gradients, filters, glass, masks and your own shaders |
| [Borders and shadows](MAP.md#borders-and-shadows) | borders, corners of every shape, outlines and shadows |
| [Movement](MAP.md#movement) | transitions, transforms, animations and scrolling |
| [Pointer, colours and the rest](MAP.md#pointer-colours-and-the-rest) | cursors, clicks, light and dark, and counters |
| [Sides named by the way text runs](MAP.md#sides-named-by-the-way-text-runs) | `margin-inline`, `border-block` and the others like them |
| [Drawings](MAP.md#drawings) | what only changes an SVG |
| **[Every property, A to Z](MAP.md#every-property-a-to-z)** | for when you know its name |
