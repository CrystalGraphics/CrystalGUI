---
title: "CSS: decide how everything looks"
description: What CSS is for, where to start learning it, and every property from A to Z.
sidebar_position: 1
kind: overview
---

# CSS: decide how everything looks

<!-- remake: python tools/studio/studio.py take css/README -->

Your Java says **what's in your app**: a photo, a name, a price, a button. **CSS** says **what it looks like**: the colours, the
sizes, where each one goes and how it moves. You write it in a file of its own, called a **stylesheet**, as a list of instructions.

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

## Every property, A to Z

Know its name? Go straight to it. Three groups have pages of their own: names with `block` or `inline` in them, such as
`margin-block-start`, are in [Logical properties](reference/logical-properties.md). The ones that only style drawings, such as
`stroke-dasharray`, are in [the SVG reference](../svg/reference/fill-and-stroke.md). And what a website uses that does nothing here is in
[Stylesheets written for a browser](reference/web-compatibility.md).

<!-- properties: made by tools/docs/css_properties.py -->

**A** · [accent-color](reference/values/colours.md#accent-color) · [align-content](reference/layout/basics/flexbox.md#align-content) · [align-items](reference/layout/basics/flexbox.md#align-items) · [align-self](reference/layout/basics/flexbox.md#align-self) · [all](reference/values/inherit-initial-unset-revert.md#all) · [anchor-name](reference/layout/positioning/anchor-positioning.md#anchor-name) · [anchor-scope](reference/layout/positioning/anchor-positioning.md#anchor-scope) · [animation](reference/motion/animations.md#animation) · [animation-composition](reference/motion/animations.md#animation-composition) · [animation-delay](reference/motion/animations.md#animation-delay) · [animation-delay-end](reference/motion/animations.md#animation-delay-end) · [animation-direction](reference/motion/animations.md#animation-direction) · [animation-duration](reference/motion/animations.md#animation-duration) · [animation-fill-mode](reference/motion/animations.md#animation-fill-mode) · [animation-iteration-count](reference/motion/animations.md#animation-iteration-count) · [animation-name](reference/motion/animations.md#animation-name) · [animation-play-state](reference/motion/animations.md#animation-play-state) · [animation-range](reference/motion/animations.md#animation-range) · [animation-range-end](reference/motion/scroll-driven-animations.md#animation-range-start-and-animation-range-end) · [animation-range-start](reference/motion/scroll-driven-animations.md#animation-range-start-and-animation-range-end) · [animation-timeline](reference/motion/animations.md#animation-timeline) · [animation-timing-function](reference/motion/animations.md#animation-timing-function) · [animation-trigger](reference/motion/animations.md#animation-trigger) · [aspect-ratio](reference/layout/basics/size.md#aspect-ratio)

**B** · [backdrop-filter](reference/images/filters.md#backdrop-filter) · [backface-visibility](reference/motion/transforms.md#backface-visibility) · [background](reference/images/backgrounds.md#background) · [background-attachment](reference/images/backgrounds.md#background-attachment) · [background-blend-mode](reference/images/blend-modes.md#background-blend-mode) · [background-clip](reference/images/backgrounds.md#background-clip) · [background-color](reference/images/backgrounds.md#background-color) · [background-image](reference/images/backgrounds.md#background-image) · [background-origin](reference/images/backgrounds.md#background-origin) · [background-position](reference/images/backgrounds.md#background-position) · [background-position-x](reference/shorthands.md#background-position-x) · [background-position-y](reference/shorthands.md#background-position-y) · [background-repeat](reference/images/backgrounds.md#background-repeat) · [background-size](reference/images/backgrounds.md#background-size) · [background-tint](reference/images/backgrounds.md#background-tint) · bevel ([pictures](reference/images/effects-2.md#bevel), [text](reference/text/effects-2.md#bevel)) · [border](reference/borders/borders-and-corners.md#border) · [border-bottom](reference/borders/borders-and-corners.md#border-bottom) · [border-bottom-color](reference/borders/borders-and-corners.md#border-bottom-color) · [border-bottom-left-radius](reference/borders/borders-and-corners.md#border-bottom-left-radius) · [border-bottom-radius](reference/borders/borders-and-corners.md#border-bottom-radius) · [border-bottom-right-radius](reference/borders/borders-and-corners.md#border-bottom-right-radius) · [border-bottom-style](reference/borders/borders-and-corners.md#border-bottom-style) · [border-bottom-width](reference/borders/borders-and-corners.md#border-bottom-width) · [border-collapse](reference/layout/flow/tables.md#border-collapse) · [border-color](reference/borders/borders-and-corners.md#border-color) · [border-image](reference/borders/border-images.md#border-image) · [border-image-outset](reference/borders/border-images.md#border-image-outset) · [border-image-repeat](reference/borders/border-images.md#border-image-repeat) · [border-image-slice](reference/borders/border-images.md#border-image-slice) · [border-image-source](reference/borders/border-images.md#border-image-source) · [border-image-width](reference/borders/border-images.md#border-image-width) · [border-left](reference/borders/borders-and-corners.md#border-left) · [border-left-color](reference/borders/borders-and-corners.md#border-left-color) · [border-left-radius](reference/borders/borders-and-corners.md#border-left-radius) · [border-left-style](reference/borders/borders-and-corners.md#border-left-style) · [border-left-width](reference/borders/borders-and-corners.md#border-left-width) · [border-radius](reference/borders/borders-and-corners.md#border-radius) · [border-right](reference/borders/borders-and-corners.md#border-right) · [border-right-color](reference/borders/borders-and-corners.md#border-right-color) · [border-right-radius](reference/borders/borders-and-corners.md#border-right-radius) · [border-right-style](reference/borders/borders-and-corners.md#border-right-style) · [border-right-width](reference/borders/borders-and-corners.md#border-right-width) · [border-shape](reference/borders/corner-shapes.md#border-shape) · [border-spacing](reference/layout/flow/tables.md#border-spacing) · [border-style](reference/borders/borders-and-corners.md#border-style) · [border-top](reference/borders/borders-and-corners.md#border-top) · [border-top-color](reference/borders/borders-and-corners.md#border-top-color) · [border-top-left-radius](reference/borders/borders-and-corners.md#border-top-left-radius) · [border-top-radius](reference/borders/borders-and-corners.md#border-top-radius) · [border-top-right-radius](reference/borders/borders-and-corners.md#border-top-right-radius) · [border-top-style](reference/borders/borders-and-corners.md#border-top-style) · [border-top-width](reference/borders/borders-and-corners.md#border-top-width) · [border-width](reference/borders/borders-and-corners.md#border-width) · [bottom](reference/layout/positioning/position.md#bottom) · [box-shadow](reference/borders/box-shadow.md#box-shadow) · [box-sizing](reference/layout/basics/size.md#box-sizing) · [break-after](reference/layout/flow/columns.md#break-before-and-break-after) · [break-before](reference/layout/flow/columns.md#break-before-and-break-after) · [break-inside](reference/layout/flow/columns.md#break-inside)

**C** · [caption-side](reference/layout/flow/tables.md#caption-side) · [caret](reference/text/text-boxes.md#caret) · [caret-animation](reference/text/text-boxes.md#caret-animation) · [caret-color](reference/text/text-boxes.md#caret-color) · [caret-shape](reference/text/text-boxes.md#caret-shape) · [caret-width](reference/text/text-boxes.md#caret-width) · [clear](reference/layout/flow/inline-and-floats.md#clear) · [clip-path](reference/images/masks-and-clipping.md#clip-path) · [color](reference/text/effects.md#color) · [color-scheme](reference/values/colours.md#color-scheme) · [column-count](reference/layout/flow/columns.md#column-count) · [column-fill](reference/layout/flow/columns.md#column-fill) · [column-gap](reference/layout/basics/flexbox.md#column-gap) · [column-rule](reference/layout/basics/gap-rules.md#column-rule) · [column-rule-break](reference/layout/basics/gap-rules.md#column-rule-break) · [column-rule-color](reference/layout/basics/gap-rules.md#column-rule-color) · [column-rule-inset](reference/layout/basics/gap-rules.md#column-rule-inset) · [column-rule-inset-cap](reference/layout/basics/gap-rules.md#column-rule-inset-cap) · [column-rule-inset-cap-end](reference/layout/basics/gap-rules.md#column-rule-inset-cap-end) · [column-rule-inset-cap-start](reference/layout/basics/gap-rules.md#column-rule-inset-cap-start) · [column-rule-inset-end](reference/layout/basics/gap-rules.md#column-rule-inset-end) · [column-rule-inset-junction](reference/layout/basics/gap-rules.md#column-rule-inset-junction) · [column-rule-inset-junction-end](reference/layout/basics/gap-rules.md#column-rule-inset-junction-end) · [column-rule-inset-junction-start](reference/layout/basics/gap-rules.md#column-rule-inset-junction-start) · [column-rule-inset-start](reference/layout/basics/gap-rules.md#column-rule-inset-start) · [column-rule-style](reference/layout/basics/gap-rules.md#column-rule-style) · [column-rule-visibility-items](reference/layout/basics/gap-rules.md#column-rule-visibility-items) · [column-rule-width](reference/layout/basics/gap-rules.md#column-rule-width) · [column-span](reference/layout/flow/columns.md#column-span) · [column-width](reference/layout/flow/columns.md#column-width) · [columns](reference/layout/flow/columns.md#columns-1) · [contain](reference/layout/scrolling/scrolling.md#contain) · [container](reference/at-rules/media-and-container-queries.md#container-1) · [container-name](reference/at-rules/media-and-container-queries.md#container-name) · [container-type](reference/at-rules/media-and-container-queries.md#container-type) · [content](reference/selectors/pseudo-elements.md#content) · [content-visibility](reference/layout/basics/display-and-visibility.md#content-visibility) · [corner](reference/borders/corner-shapes.md#corner) · [corner-block-end](reference/borders/corner-shapes.md#corner-block-end) · [corner-block-end-shape](reference/borders/corner-shapes.md#corner-block-end-shape) · [corner-block-start](reference/borders/corner-shapes.md#corner-block-start) · [corner-block-start-shape](reference/borders/corner-shapes.md#corner-block-start-shape) · [corner-bottom](reference/borders/corner-shapes.md#corner-bottom) · [corner-bottom-left](reference/borders/corner-shapes.md#corner-bottom-left) · [corner-bottom-left-shape](reference/borders/corner-shapes.md#corner-bottom-left-shape) · [corner-bottom-right](reference/borders/corner-shapes.md#corner-bottom-right) · [corner-bottom-right-shape](reference/borders/corner-shapes.md#corner-bottom-right-shape) · [corner-bottom-shape](reference/borders/corner-shapes.md#corner-bottom-shape) · [corner-end-end](reference/borders/corner-shapes.md#corner-end-end) · [corner-end-end-shape](reference/borders/corner-shapes.md#corner-end-end-shape) · [corner-end-start](reference/borders/corner-shapes.md#corner-end-start) · [corner-end-start-shape](reference/borders/corner-shapes.md#corner-end-start-shape) · [corner-inline-end](reference/borders/corner-shapes.md#corner-inline-end) · [corner-inline-end-shape](reference/borders/corner-shapes.md#corner-inline-end-shape) · [corner-inline-start](reference/borders/corner-shapes.md#corner-inline-start) · [corner-inline-start-shape](reference/borders/corner-shapes.md#corner-inline-start-shape) · [corner-left](reference/borders/corner-shapes.md#corner-left) · [corner-left-shape](reference/borders/corner-shapes.md#corner-left-shape) · [corner-right](reference/borders/corner-shapes.md#corner-right) · [corner-right-shape](reference/borders/corner-shapes.md#corner-right-shape) · [corner-shape](reference/borders/corner-shapes.md#corner-shape) · [corner-start-end](reference/borders/corner-shapes.md#corner-start-end) · [corner-start-end-shape](reference/borders/corner-shapes.md#corner-start-end-shape) · [corner-start-start](reference/borders/corner-shapes.md#corner-start-start) · [corner-start-start-shape](reference/borders/corner-shapes.md#corner-start-start-shape) · [corner-top](reference/borders/corner-shapes.md#corner-top) · [corner-top-left](reference/borders/corner-shapes.md#corner-top-left) · [corner-top-left-shape](reference/borders/corner-shapes.md#corner-top-left-shape) · [corner-top-right](reference/borders/corner-shapes.md#corner-top-right) · [corner-top-right-shape](reference/borders/corner-shapes.md#corner-top-right-shape) · [corner-top-shape](reference/borders/corner-shapes.md#corner-top-shape) · [counter-increment](reference/selectors/counters-and-quotes.md#counter-increment) · [counter-reset](reference/selectors/counters-and-quotes.md#counter-reset) · [counter-set](reference/selectors/counters-and-quotes.md#counter-set) · [cursor](reference/values/cursors.md#cursor) · [cycle-period](reference/images/backgrounds.md#cycle-period)

**D** · [direction](reference/logical-properties.md#direction) · [display](reference/layout/basics/display-and-visibility.md#display)

**E** · [empty-cells](reference/layout/flow/tables.md#empty-cells)

**F** · [field-sizing](reference/text/text-boxes.md#field-sizing) · [fill](reference/text/effects.md#fill-2) · [fill-blend-mode](reference/text/effects.md#fill-blend-mode) · [fill-break](reference/text/effects.md#fill-break) · [fill-color](reference/text/effects.md#fill-color) · fill-image ([pictures](reference/images/effects.md#fill-image), [text](reference/text/effects.md#fill-image)) · [fill-opacity](reference/text/effects.md#fill-opacity) · [filter](reference/images/filters.md#filter) · [fit-tolerance](reference/layout/basics/grid-lanes.md#fit-tolerance) · [flex](reference/layout/basics/flexbox.md#flex) · [flex-basis](reference/layout/basics/flexbox.md#flex-basis) · [flex-direction](reference/layout/basics/flexbox.md#flex-direction) · [flex-flow](reference/shorthands.md#flex-flow) · [flex-grow](reference/layout/basics/flexbox.md#flex-grow) · [flex-shrink](reference/layout/basics/flexbox.md#flex-shrink) · [flex-wrap](reference/layout/basics/flexbox.md#flex-wrap) · [float](reference/layout/flow/inline-and-floats.md#float) · [font](reference/text/fonts.md#font) · [font-family](reference/text/fonts.md#font-family) · [font-feature-settings](reference/text/font-variants.md#font-feature-settings) · [font-kerning](reference/text/font-variants.md#font-kerning) · [font-language-override](reference/text/font-variants.md#font-language-override) · [font-optical-sizing](reference/text/font-variants.md#font-optical-sizing) · [font-palette](reference/text/emoji.md#font-palette) · [font-size](reference/text/fonts.md#font-size) · [font-size-adjust](reference/text/font-variants.md#font-size-adjust) · [font-style](reference/text/fonts.md#font-style) · [font-synthesis](reference/text/font-variants.md#font-synthesis) · [font-synthesis-position](reference/text/font-variants.md#font-synthesis-position) · [font-synthesis-small-caps](reference/text/font-variants.md#font-synthesis-small-caps) · [font-synthesis-style](reference/text/font-variants.md#font-synthesis-style) · [font-synthesis-weight](reference/text/font-variants.md#font-synthesis-weight) · [font-variant](reference/text/font-variants.md#font-variant) · [font-variant-alternates](reference/text/font-variants.md#font-variant-alternates) · [font-variant-caps](reference/text/font-variants.md#font-variant-caps) · [font-variant-east-asian](reference/text/font-variants.md#font-variant-east-asian) · [font-variant-emoji](reference/text/emoji.md#font-variant-emoji) · [font-variant-ligatures](reference/text/font-variants.md#font-variant-ligatures) · [font-variant-numeric](reference/text/font-variants.md#font-variant-numeric) · [font-variant-position](reference/text/font-variants.md#font-variant-position) · [font-variation-settings](reference/text/font-variants.md#font-variation-settings) · [font-weight](reference/text/fonts.md#font-weight) · [font-width](reference/text/font-variants.md#font-width)

**G** · [gap](reference/layout/basics/flexbox.md#gap) · [grid](reference/layout/basics/grid.md#grid-template-and-grid) · [grid-area](reference/shorthands.md#grid-area) · [grid-auto-columns](reference/layout/basics/grid.md#grid-auto-columns) · [grid-auto-flow](reference/layout/basics/grid.md#grid-auto-flow) · [grid-auto-rows](reference/layout/basics/grid.md#grid-auto-rows) · [grid-column](reference/layout/basics/grid.md#grid-column) · [grid-column-end](reference/layout/basics/grid.md#grid-column-end) · [grid-column-gap](reference/layout/basics/flexbox.md#grid-column-gap) · [grid-column-start](reference/layout/basics/grid.md#grid-column-start) · [grid-gap](reference/layout/basics/flexbox.md#grid-gap) · [grid-lanes](reference/layout/basics/grid-lanes.md#grid-lanes) · [grid-lanes-direction](reference/layout/basics/grid-lanes.md#grid-lanes-direction) · [grid-lanes-pack](reference/layout/basics/grid-lanes.md#grid-lanes-pack) · [grid-row](reference/layout/basics/grid.md#grid-row) · [grid-row-end](reference/layout/basics/grid.md#grid-row-end) · [grid-row-gap](reference/layout/basics/flexbox.md#grid-row-gap) · [grid-row-start](reference/layout/basics/grid.md#grid-row-start) · [grid-template](reference/layout/basics/grid.md#grid-template-and-grid) · [grid-template-areas](reference/layout/basics/grid.md#grid-template-areas) · [grid-template-columns](reference/layout/basics/grid.md#grid-template-columns) · [grid-template-rows](reference/layout/basics/grid.md#grid-template-rows)

**H** · [hanging-punctuation](reference/text/chinese-and-japanese.md#hanging-punctuation) · [height](reference/layout/basics/size.md#height) · [hyphenate-character](reference/text/lines-and-wrapping.md#hyphenate-character) · [hyphenate-limit-chars](reference/text/lines-and-wrapping.md#hyphenate-limit-chars) · [hyphens](reference/text/lines-and-wrapping.md#hyphens)

**I** · [image-animation](reference/images/image-values.md#image-animation) · [image-rendering](reference/images/image-values.md#image-rendering) · [inset](reference/layout/positioning/position.md#inset) · [interactivity](reference/player-interaction.md#interactivity) · [interest-delay](reference/motion/tooltips.md#interest-delay) · [interest-delay-end](reference/motion/tooltips.md#interest-delay-end) · [interest-delay-start](reference/motion/tooltips.md#interest-delay-start) · [interpolate-size](reference/motion/transitions.md#interpolate-size) · [isolation](reference/layout/positioning/stacking.md#isolation)

**J** · [justify-content](reference/layout/basics/flexbox.md#justify-content) · [justify-items](reference/layout/basics/grid.md#justify-items) · [justify-self](reference/layout/basics/grid.md#justify-self)

**L** · [left](reference/layout/positioning/position.md#left) · [letter-spacing](reference/text/lines-and-wrapping.md#letter-spacing) · light-altitude ([pictures](reference/images/effects-2.md#light-altitude), [text](reference/text/effects-2.md#light-altitude)) · light-angle ([pictures](reference/images/effects-2.md#light-angle), [text](reference/text/effects-2.md#light-angle)) · [line-break](reference/text/chinese-and-japanese.md#line-break) · [line-clamp](reference/text/lines-and-wrapping.md#line-clamp) · [line-height](reference/text/lines-and-wrapping.md#line-height) · [list-style](reference/layout/flow/lists.md#list-style) · [list-style-position](reference/layout/flow/lists.md#list-style-position) · [list-style-type](reference/layout/flow/lists.md#list-style-type)

**M** · [margin](reference/layout/basics/spacing.md#margin) · [margin-block](reference/layout/basics/spacing.md#margin-block) · [margin-bottom](reference/layout/basics/spacing.md#margin-bottom) · [margin-inline](reference/layout/basics/spacing.md#margin-inline) · [margin-left](reference/layout/basics/spacing.md#margin-left) · [margin-right](reference/layout/basics/spacing.md#margin-right) · [margin-top](reference/layout/basics/spacing.md#margin-top) · [mask](reference/images/masks-and-clipping.md#mask) · [mask-border](reference/images/masks-and-clipping.md#mask-border) · [mask-border-mode](reference/images/masks-and-clipping.md#mask-border-mode) · [mask-border-outset](reference/images/masks-and-clipping.md#mask-border-outset) · [mask-border-repeat](reference/images/masks-and-clipping.md#mask-border-repeat) · [mask-border-slice](reference/images/masks-and-clipping.md#mask-border-slice) · [mask-border-source](reference/images/masks-and-clipping.md#mask-border-source) · [mask-border-width](reference/images/masks-and-clipping.md#mask-border-width) · [mask-clip](reference/images/masks-and-clipping.md#mask-clip) · [mask-composite](reference/images/masks-and-clipping.md#mask-composite) · [mask-image](reference/images/masks-and-clipping.md#mask-image) · [mask-mode](reference/images/masks-and-clipping.md#mask-mode) · [mask-offset](reference/images/masks-and-clipping.md#mask-offset) · [mask-origin](reference/images/masks-and-clipping.md#mask-origin) · [mask-position](reference/images/masks-and-clipping.md#mask-position) · [mask-repeat](reference/images/masks-and-clipping.md#mask-repeat) · [mask-size](reference/images/masks-and-clipping.md#mask-size) · [max-content-sizing](reference/layout/basics/size.md#max-content-sizing) · [max-height](reference/layout/basics/size.md#max-height) · [max-lines](reference/text/lines-and-wrapping.md#max-lines) · [max-width](reference/layout/basics/size.md#max-width) · [min-height](reference/layout/basics/size.md#min-height) · [min-width](reference/layout/basics/size.md#min-width) · [mix-blend-mode](reference/images/blend-modes.md#mix-blend-mode)

**O** · [object-fit](reference/images/backgrounds.md#object-fit) · [object-position](reference/images/backgrounds.md#object-position) · [offset](reference/motion/motion-paths.md#offset) · [offset-anchor](reference/motion/motion-paths.md#offset-anchor) · [offset-distance](reference/motion/motion-paths.md#offset-distance) · [offset-path](reference/motion/motion-paths.md#offset-path) · [offset-position](reference/motion/motion-paths.md#offset-position) · [offset-rotate](reference/motion/motion-paths.md#offset-rotate) · [opacity](reference/images/filters.md#opacity) · [order](reference/layout/basics/flexbox.md#order) · [outline](reference/borders/outlines.md#outline) · [outline-color](reference/borders/outlines.md#outline-color) · [outline-image](reference/borders/outline-images.md#outline-image) · [outline-image-repeat](reference/borders/outline-images.md#outline-image-repeat) · [outline-image-slice](reference/borders/outline-images.md#outline-image-slice) · [outline-image-source](reference/borders/outline-images.md#outline-image-source) · [outline-image-width](reference/borders/outline-images.md#outline-image-width) · [outline-offset](reference/borders/outlines.md#outline-offset) · [outline-style](reference/borders/outlines.md#outline-style) · [outline-width](reference/borders/outlines.md#outline-width) · [overflow](reference/layout/scrolling/scrolling.md#overflow) · [overflow-anchor](reference/layout/scrolling/scrolling.md#overflow-anchor) · [overflow-clip-margin](reference/layout/scrolling/scrolling.md#overflow-clip-margin) · [overflow-wrap](reference/text/lines-and-wrapping.md#overflow-wrap) · [overflow-x](reference/layout/scrolling/scrolling.md#overflow-x) · [overflow-y](reference/layout/scrolling/scrolling.md#overflow-y) · [overlay](reference/images/overlays.md#overlay) · [overlay-origin](reference/images/overlays.md#overlay-origin) · [overlay-position](reference/images/overlays.md#overlay-position) · [overlay-size](reference/images/overlays.md#overlay-size) · [overlay-tint](reference/images/overlays.md#overlay-tint) · [overscroll-behavior](reference/layout/scrolling/scrolling.md#overscroll-behavior) · [overscroll-behavior-x](reference/layout/scrolling/scrolling.md#overscroll-behavior-x) · [overscroll-behavior-y](reference/layout/scrolling/scrolling.md#overscroll-behavior-y)

**P** · [padding](reference/layout/basics/spacing.md#padding) · [padding-block](reference/layout/basics/spacing.md#padding-block) · [padding-bottom](reference/layout/basics/spacing.md#padding-bottom) · [padding-inline](reference/layout/basics/spacing.md#padding-inline) · [padding-left](reference/layout/basics/spacing.md#padding-left) · [padding-right](reference/layout/basics/spacing.md#padding-right) · [padding-top](reference/layout/basics/spacing.md#padding-top) · [page-break-after](reference/layout/flow/columns.md#page-break-after) · [page-break-before](reference/layout/flow/columns.md#page-break-before) · [page-break-inside](reference/layout/flow/columns.md#page-break-inside) · paint-order ([pictures](reference/images/effects.md#paint-order), [text](reference/text/effects.md#paint-order)) · [perspective](reference/motion/transforms.md#perspective) · [perspective-origin](reference/motion/transforms.md#perspective-origin) · [picture-shadow](reference/images/effects.md#picture-shadow) · [place-content](reference/shorthands.md#place-content) · [place-items](reference/shorthands.md#place-items) · [place-self](reference/shorthands.md#place-self) · [pointer-events](reference/player-interaction.md#pointer-events) · [position](reference/layout/positioning/position.md#position-1) · [position-anchor](reference/layout/positioning/anchor-positioning.md#position-anchor) · [position-area](reference/layout/positioning/anchor-positioning.md#position-area) · [position-scheme](reference/layout/positioning/position.md#position-scheme) · [position-try](reference/layout/positioning/anchor-positioning.md#position-try-1) · [position-try-fallbacks](reference/layout/positioning/anchor-positioning.md#position-try-fallbacks) · [position-try-order](reference/layout/positioning/anchor-positioning.md#position-try-order) · [position-visibility](reference/layout/positioning/anchor-positioning.md#position-visibility)

**Q** · [quotes](reference/selectors/counters-and-quotes.md#quotes)

**R** · [reading-flow](reference/player-interaction.md#reading-flow) · [reading-order](reference/player-interaction.md#reading-order) · [resize](reference/player-interaction.md#resize) · [right](reference/layout/positioning/position.md#right) · [rotate](reference/motion/transforms.md#translate-rotate-scale) · [row-gap](reference/layout/basics/flexbox.md#row-gap) · [row-rule](reference/layout/basics/gap-rules.md#row-rule) · [row-rule-break](reference/layout/basics/gap-rules.md#row-rule-break) · [row-rule-color](reference/layout/basics/gap-rules.md#row-rule-color) · [row-rule-inset](reference/layout/basics/gap-rules.md#row-rule-inset) · [row-rule-inset-cap](reference/layout/basics/gap-rules.md#row-rule-inset-cap) · [row-rule-inset-cap-end](reference/layout/basics/gap-rules.md#row-rule-inset-cap-end) · [row-rule-inset-cap-start](reference/layout/basics/gap-rules.md#row-rule-inset-cap-start) · [row-rule-inset-end](reference/layout/basics/gap-rules.md#row-rule-inset-end) · [row-rule-inset-junction](reference/layout/basics/gap-rules.md#row-rule-inset-junction) · [row-rule-inset-junction-end](reference/layout/basics/gap-rules.md#row-rule-inset-junction-end) · [row-rule-inset-junction-start](reference/layout/basics/gap-rules.md#row-rule-inset-junction-start) · [row-rule-inset-start](reference/layout/basics/gap-rules.md#row-rule-inset-start) · [row-rule-style](reference/layout/basics/gap-rules.md#row-rule-style) · [row-rule-visibility-items](reference/layout/basics/gap-rules.md#row-rule-visibility-items) · [row-rule-width](reference/layout/basics/gap-rules.md#row-rule-width) · [rule](reference/layout/basics/gap-rules.md#rule) · [rule-break](reference/layout/basics/gap-rules.md#rule-break) · [rule-color](reference/layout/basics/gap-rules.md#rule-color) · [rule-inset](reference/layout/basics/gap-rules.md#rule-inset) · [rule-inset-cap](reference/layout/basics/gap-rules.md#rule-inset-cap) · [rule-inset-end](reference/layout/basics/gap-rules.md#rule-inset-end) · [rule-inset-junction](reference/layout/basics/gap-rules.md#rule-inset-junction) · [rule-inset-start](reference/layout/basics/gap-rules.md#rule-inset-start) · [rule-overlap](reference/layout/basics/gap-rules.md#rule-overlap) · [rule-style](reference/layout/basics/gap-rules.md#rule-style) · [rule-visibility-items](reference/layout/basics/gap-rules.md#rule-visibility-items) · [rule-width](reference/layout/basics/gap-rules.md#rule-width)

**S** · satin ([pictures](reference/images/effects-2.md#satin), [text](reference/text/effects-2.md#satin)) · [scale](reference/motion/transforms.md#translate-rotate-scale) · [scroll-behavior](reference/layout/scrolling/scrolling.md#scroll-behavior) · [scroll-duration](reference/layout/scrolling/scrolling.md#scroll-duration) · [scroll-initial-target](reference/layout/scrolling/scrolling.md#scroll-initial-target) · [scroll-margin](reference/layout/scrolling/scroll-snapping.md#scroll-margin) · [scroll-margin-bottom](reference/layout/scrolling/scroll-snapping.md#scroll-margin-bottom) · [scroll-margin-left](reference/layout/scrolling/scroll-snapping.md#scroll-margin-left) · [scroll-margin-right](reference/layout/scrolling/scroll-snapping.md#scroll-margin-right) · [scroll-margin-top](reference/layout/scrolling/scroll-snapping.md#scroll-margin-top) · [scroll-marker-group](reference/layout/scrolling/carousels.md#scroll-marker-group) · [scroll-padding](reference/layout/scrolling/scroll-snapping.md#scroll-padding) · [scroll-padding-bottom](reference/layout/scrolling/scroll-snapping.md#scroll-padding-bottom) · [scroll-padding-left](reference/layout/scrolling/scroll-snapping.md#scroll-padding-left) · [scroll-padding-right](reference/layout/scrolling/scroll-snapping.md#scroll-padding-right) · [scroll-padding-top](reference/layout/scrolling/scroll-snapping.md#scroll-padding-top) · [scroll-snap-align](reference/layout/scrolling/scroll-snapping.md#scroll-snap-type-and-scroll-snap-align) · [scroll-snap-stop](reference/layout/scrolling/scroll-snapping.md#scroll-snap-stop) · [scroll-snap-type](reference/layout/scrolling/scroll-snapping.md#scroll-snap-type-and-scroll-snap-align) · [scroll-target-group](reference/layout/scrolling/carousels.md#scroll-target-group) · [scroll-timeline](reference/motion/scroll-driven-animations.md#scroll-timeline) · [scroll-timeline-axis](reference/motion/scroll-driven-animations.md#scroll-timeline-axis) · [scroll-timeline-name](reference/motion/scroll-driven-animations.md#scroll-timeline-name) · [scrollbar-color](reference/layout/scrolling/scrolling.md#scrollbar-color) · [scrollbar-gutter](reference/layout/scrolling/scrolling.md#scrollbar-gutter) · [scrollbar-width](reference/layout/scrolling/scrolling.md#scrollbar-width) · [selection-color](reference/text/text-boxes.md#selection-color) · stroke ([3D](reference/borders/borders-and-corners.md#stroke), [pictures](reference/images/effects.md#stroke), [text](reference/text/effects.md#stroke)) · stroke-align ([pictures](reference/images/effects.md#stroke-align), [text](reference/text/effects.md#stroke-align)) · stroke-blend-mode ([pictures](reference/images/effects.md#stroke-blend-mode), [text](reference/text/effects.md#stroke-blend-mode)) · [stroke-break](reference/text/effects.md#stroke-break) · stroke-color ([pictures](reference/images/effects.md#stroke-color), [text](reference/text/effects.md#stroke-color)) · stroke-image ([pictures](reference/images/effects.md#stroke-image), [text](reference/text/effects.md#stroke-image)) · [stroke-linejoin](reference/text/effects.md#stroke-linejoin) · stroke-opacity ([pictures](reference/images/effects.md#stroke-opacity), [text](reference/text/effects.md#stroke-opacity)) · stroke-width ([3D](reference/borders/borders-and-corners.md#stroke-width), [pictures](reference/images/effects.md#stroke-width), [text](reference/text/effects.md#stroke-width))

**T** · [tab-size](reference/text/lines-and-wrapping.md#tab-size) · [table-layout](reference/layout/flow/tables.md#table-layout) · [text-align](reference/text/lines-and-wrapping.md#text-align) · [text-align-last](reference/text/lines-and-wrapping.md#text-align-last) · [text-autospace](reference/text/chinese-and-japanese.md#text-autospace) · [text-box](reference/text/line-boxes.md#text-box) · [text-box-edge](reference/text/line-boxes.md#text-box-edge) · [text-box-trim](reference/text/line-boxes.md#text-box-trim) · [text-decoration](reference/shorthands.md#text-decoration) · [text-decoration-color](reference/text/lines-and-wrapping.md#text-decoration-color) · [text-decoration-inset](reference/text/lines-and-wrapping.md#text-decoration-inset) · [text-decoration-line](reference/text/lines-and-wrapping.md#text-decoration-line) · [text-decoration-skip-ink](reference/text/lines-and-wrapping.md#text-decoration-skip-ink) · [text-decoration-style](reference/text/lines-and-wrapping.md#text-decoration-style) · [text-decoration-thickness](reference/text/lines-and-wrapping.md#text-decoration-thickness) · [text-emphasis](reference/text/chinese-and-japanese.md#text-emphasis) · [text-emphasis-color](reference/text/chinese-and-japanese.md#text-emphasis-color) · [text-emphasis-position](reference/text/chinese-and-japanese.md#text-emphasis-position) · [text-emphasis-style](reference/text/chinese-and-japanese.md#text-emphasis-style) · [text-indent](reference/text/lines-and-wrapping.md#text-indent) · [text-justify](reference/text/lines-and-wrapping.md#text-justify) · [text-offset](reference/text/lines-and-wrapping.md#text-offset) · [text-overflow](reference/text/lines-and-wrapping.md#text-overflow) · [text-raster](reference/text/fonts.md#text-raster) · [text-shadow](reference/text/effects.md#text-shadow) · [text-spacing](reference/text/chinese-and-japanese.md#text-spacing) · [text-spacing-trim](reference/text/chinese-and-japanese.md#text-spacing-trim) · [text-transform](reference/text/fonts.md#text-transform) · [text-underline-offset](reference/text/lines-and-wrapping.md#text-underline-offset) · [text-underline-position](reference/text/lines-and-wrapping.md#text-underline-position) · [text-wrap](reference/text/lines-and-wrapping.md#text-wrap) · [text-wrap-mode](reference/shorthands.md#text-wrap-mode) · [text-wrap-style](reference/text/lines-and-wrapping.md#text-wrap-style) · [timeline-scope](reference/motion/scroll-driven-animations.md#timeline-scope) · [timeline-trigger](reference/motion/scroll-driven-animations.md#timeline-trigger) · [timeline-trigger-activation-range](reference/motion/scroll-driven-animations.md#timeline-trigger-activation-range) · [timeline-trigger-activation-range-end](reference/motion/scroll-driven-animations.md#timeline-trigger-activation-range-end) · [timeline-trigger-activation-range-start](reference/motion/scroll-driven-animations.md#timeline-trigger-activation-range-start) · [timeline-trigger-active-range](reference/motion/scroll-driven-animations.md#timeline-trigger-active-range) · [timeline-trigger-active-range-end](reference/motion/scroll-driven-animations.md#timeline-trigger-active-range-end) · [timeline-trigger-active-range-start](reference/motion/scroll-driven-animations.md#timeline-trigger-active-range-start) · [timeline-trigger-name](reference/motion/scroll-driven-animations.md#timeline-trigger-name) · [timeline-trigger-source](reference/motion/scroll-driven-animations.md#timeline-trigger-source) · [tooltip-delay](reference/motion/tooltips.md#tooltip-delay) · [top](reference/layout/positioning/position.md#top) · [transform](reference/motion/transforms.md#transform) · [transform-box](reference/motion/transforms.md#transform-box) · [transform-origin](reference/motion/transforms.md#transform-origin) · [transform-origin-z](reference/motion/transforms.md#transform-origin-z) · [transform-style](reference/motion/transforms.md#transform-style) · [transition](reference/motion/transitions.md#transition) · [transition-behavior](reference/motion/transitions.md#transition-behavior) · [transition-delay](reference/motion/transitions.md#transition-property-transition-duration-transition-timing-function-and-transition-delay) · [transition-duration](reference/motion/transitions.md#transition-property-transition-duration-transition-timing-function-and-transition-delay) · [transition-property](reference/motion/transitions.md#transition-property-transition-duration-transition-timing-function-and-transition-delay) · [transition-timing-function](reference/motion/transitions.md#transition-property-transition-duration-transition-timing-function-and-transition-delay) · [translate](reference/motion/transforms.md#translate-rotate-scale) · [trigger-scope](reference/motion/scroll-driven-animations.md#trigger-scope)

**U** · [user-select](reference/text/text-boxes.md#user-select)

**V** · [vertical-align](reference/text/line-boxes.md#vertical-align) · [view-timeline](reference/motion/scroll-driven-animations.md#view-timeline) · [view-timeline-axis](reference/motion/scroll-driven-animations.md#view-timeline-axis) · [view-timeline-inset](reference/motion/scroll-driven-animations.md#view-timeline-inset) · [view-timeline-name](reference/motion/scroll-driven-animations.md#view-timeline-name) · [view-transition-class](reference/motion/view-transitions.md#view-transition-class) · [view-transition-group](reference/motion/view-transitions.md#view-transition-group) · [view-transition-name](reference/motion/view-transitions.md#view-transition-name) · [view-transition-scope](reference/motion/view-transitions.md#view-transition-scope) · [visibility](reference/layout/basics/display-and-visibility.md#visibility)

**W** · [white-space](reference/text/lines-and-wrapping.md#white-space) · [white-space-collapse](reference/text/lines-and-wrapping.md#white-space-collapse) · [width](reference/layout/basics/size.md#width) · [will-change](reference/motion/transforms.md#will-change) · [word-break](reference/text/lines-and-wrapping.md#word-break) · [word-spacing](reference/text/lines-and-wrapping.md#word-spacing) · [word-wrap](reference/text/lines-and-wrapping.md#word-wrap)

**Z** · [z-index](reference/layout/positioning/stacking.md#z-index) · [zoom](reference/layout/basics/size.md#zoom)

**-webkit-** · [-webkit-border-horizontal-spacing](reference/layout/flow/tables.md#-webkit-border-horizontal-spacing) · [-webkit-border-vertical-spacing](reference/layout/flow/tables.md#-webkit-border-vertical-spacing) · [-webkit-box-direction](reference/text/lines-and-wrapping.md#-webkit-line-clamp--webkit-box-orient-and--webkit-box-direction) · [-webkit-box-orient](reference/text/lines-and-wrapping.md#-webkit-line-clamp--webkit-box-orient-and--webkit-box-direction) · [-webkit-box-reflect](reference/images/filters.md#-webkit-box-reflect) · [-webkit-line-clamp](reference/text/lines-and-wrapping.md#-webkit-line-clamp--webkit-box-orient-and--webkit-box-direction) · [-webkit-text-security](reference/text/text-boxes.md#-webkit-text-security)

<!-- /properties -->
