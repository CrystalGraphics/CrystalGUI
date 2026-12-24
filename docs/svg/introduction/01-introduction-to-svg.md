---
title: Introduction to SVG
description: What an SVG is, how to read one, and what each bracket, quote and slash in it means. You don't need to know any HTML or XML.
sidebar_position: 1
kind: overview
---

# Introduction to SVG

The quest panel from [Introduction to CSS](../../css/introduction/01-introduction-to-css.md) rewards players with emeralds,
which are a picture Minecraft already has. But what if the wolves gave them something of your own, like a healing potion
in a bubbling bottle?

Then you'd have to draw it. **You won't need a paint program, because you're going to write it.** This is the potion
you'll have at the end of these nine pages:

<!-- remake: python tools/studio/studio.py take svg/introduction/09-animate-it -->

<p><img src="../../../images/svg/introduction/09-animate-it/finished.webp" alt="The quest panel with a healing potion as its reward. Bubbles rise through the pink and purple liquid, the liquid rocks from side to side, and a heart beats in the middle. When the pointer reaches the strip, the bottle glows and a gold sparkle appears" width="880"></p>

There's nothing to copy or type on this page. It's only for reading, so make yourself comfortable. By the end, you'll be
able to look at a drawing's text and know what picture it makes. **You don't need to have seen anything like it before.**

---

## What is an SVG?

Most pictures in Minecraft are **PNG** files. A PNG is like a mosaic: rows of tiny coloured squares, called pixels, and
the file says which colour each one is. From far away, you see a potion. Up close, you see squares.

**An SVG has no pixels in it. It has instructions for drawing the picture**, such as *"draw a purple circle here"*.
CrystalGUI follows them each time it needs the picture, at the size it needs. Here's the same potion as each kind of
file, first small, then enlarged:

<!-- remake: python tools/studio/studio.py take svg/introduction/01-introduction-to-svg -->

<p><img src="../../../images/svg/introduction/01-introduction-to-svg/png-or-svg.webp" alt="Two cards. In each, a small potion bottle is beside the same bottle, much bigger. The big PNG is made of large, blocky squares. The big SVG has smooth curves and sharp edges" width="880"></p>

Small, they look almost the same. Making the PNG bigger only makes its squares bigger. The SVG is drawn again at the new
size, so its edges stay sharp. That's what its name is about: SVG is short for *Scalable Vector Graphics*, and
*scalable* means you can make it any size.

There's a second difference, and it's the one these pages are about. **An SVG remembers its shapes.** To a PNG, the
heart in the bottle is only some pink pixels. To an SVG, it's still a heart. So you can recolour it, light it up or
make it beat, and leave the rest of the picture alone.

---

## Tell a friend what to draw

Imagine you're on the phone with a friend, and you want them to draw a purple circle. They can't see your hands, so you
can't point and say *"there"*. You need another way to say where.

Luckily, you both have a sheet of squared paper, **120 squares across and 120 squares down**. Now you can count squares:

> *"Draw a circle. Put its middle 60 squares across and 60 squares down. Make it 40 squares from its middle to its edge.
> Colour it purple."*

Your friend counts 60 squares from the left side of the paper, then 60 down from the top, and puts a dot there. That's
the circle's middle. Then they draw a circle round it that's 40 squares away from the dot, whichever way you measure:

<p><img src="../../../images/svg/introduction/01-introduction-to-svg/circle-map.webp" alt="A purple circle on squared paper numbered from 0 to 120. A dashed line runs from the left edge to the circle's middle, labelled 60 across, and another from the top edge, labelled 60 down. A white line from the middle to the edge of the circle is labelled 40" width="560"></p>

**You always count from the top-left corner of the paper.** The first number is how far *across*, and the second is how
far *down*. So a bigger second number is lower on the paper.

If you try to count the squares in that picture, you'll only find 12 across. That's because 120 thin lines would be a
mess, so our pictures only have a line at every tenth one. **Each square you can see is 10 squares wide and 10 squares
high:**

<p><img src="../../../images/svg/introduction/01-introduction-to-svg/paper.webp" alt="On the left, the whole sheet of paper, with one of its squares marked in gold. On the right, that square enlarged: it's made of 10 small squares across and 10 down" width="880"></p>

Use the numbers along the edges and you never have to count. The line with **60** on it is 60 squares from the edge.

That phone call is all an SVG is. The only new part is how you write it down.

---

## How an SVG is written

CrystalGUI can't listen to a phone call, and it can't guess what you meant. So an SVG has its own strict way to write
each sentence. Here's the whole phone call, as it is in the file:

```xml
<circle cx="60" cy="60" r="40" fill="purple"/>
```

It may look like a lot of punctuation, so let's take it apart. There are only three ideas in it.

### 1. A tag says what to draw

Everything between `<` and `>` is one **tag**. Think of the two brackets as the start and the end of one instruction.
The first word after `<` says what the instruction is about. Here, that word is `circle`.

So before you read anything else in a tag, read that first word. `<circle …>` is about a circle, `<rect …>` is about a
rectangle, and `<line …>` is about a line.

### 2. Attributes say where, how big and what colour

*"Draw a circle"* isn't enough for your friend. They'd ask where, how big and what colour. The rest of the tag answers
those questions, and each answer is called an **attribute**:

<p><img src="../../../images/svg/introduction/01-introduction-to-svg/anatomy.webp" alt="The circle's tag cut into its pieces. <circle: start a tag, about a circle. cx = 60: how far across the middle is. cy = 60: how far down. r = 40: from the middle to the edge. fill = purple: its colour. A slash and a bracket: the tag ends here" width="880"></p>

Every attribute is written in the same way: **a name, an equals sign, and an answer in quotes.** So `r="40"` is the
question *"how big?"* and its answer, *"40 squares from the middle to the edge"*.

| What you'd say | What you write | Where the name comes from |
|---|---|---|
| *Draw a circle.* | `<circle` | |
| *Put its middle 60 squares across…* | `cx="60"` | `c` is for *centre*, which is its middle, and `x` always means *across* |
| *…and 60 down.* | `cy="60"` | `c` is for *centre* again, and `y` always means *down* |
| *Make it 40 squares from its middle to its edge.* | `r="40"` | `r` is for *radius*, the proper name for that distance |
| *Colour it purple.* | `fill="purple"` | it's the colour that fills the shape in. You can use the colour names you know from CSS |

Each kind of shape has questions of its own. A circle needs a radius, but a rectangle needs a width and a height. You'll
get to know them one shape at a time.

### 3. One tag can go inside another

A circle needs some paper to be on. In the file, the paper is a tag too, called `svg`, and **the shapes go inside it**.

Think of a chest. You open it, put some items in, and close it again. `svg` works the same way, so it needs two tags: one
to open it, and one to close it.

```xml
<svg>
  <circle cx="60" cy="60" r="40" fill="purple"/>
</svg>
```

- **`<svg>` is the start tag.** It opens the chest.
- **`</svg>` is the end tag.** It closes the chest. It's the same word, with a slash in front, and the slash means *end*.
- **Whatever is between them is inside.** Here, that's one circle.

Now look at the circle again. It has one tag, not two, and its slash is at the *end*: `/>`. That's because a circle is
like an item, not a chest: you don't put anything inside it. So instead of opening it and closing it straight away, you
write one tag that does both. **`/>` means *"this tag is finished, and there's nothing inside it"*.**

| You write | It means |
|---|---|
| `<svg>` | start here. What comes next is inside, until… |
| `</svg>` | …here. That's the end of the `svg` |
| `<circle … />` | a whole circle, with nothing inside it |

You've done this before, in Java. When you wrote `panel.append(title, accept)`, you put two elements inside a panel. An
SVG puts circles inside a drawing, and shows it by where you write them:

<p><img src="../../../images/svg/introduction/01-introduction-to-svg/inside.webp" alt="Two diagrams side by side. On the left, a panel holds a title and an Accept button. On the right, an svg holds two circles in the same way" width="880"></p>

They even share a name: **the shapes in a drawing are elements**, just as your text and your button are.

The spaces before `<circle` don't do anything. They only make it easy for you to see what's inside what, just as you
indent the lines inside a CSS rule.

### The whole file

That's every piece, so here's a complete SVG. It's what your first file will look like in the next lesson:

```xml
<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 120 120">
  <circle cx="60" cy="60" r="40" fill="purple"/>
</svg>
```

You can read nearly all of it now. The only new part is that the `svg` tag has two attributes of its own:

- **`viewBox="0 0 120 120"` is the size of the paper.** It has four numbers in one pair of quotes, with a space between
  them. The first two say where the counting starts: 0 across and 0 down. The last two say how many squares wide and how
  many squares high the paper is.
- **`xmlns="http://www.w3.org/2000/svg"` says what kind of file this is.** It looks like a web address, but nothing is
  downloaded. It's more like the label on the front of an envelope: *"what's in here is an SVG"*. It's the same in every
  SVG in the world, so copy it exactly, and then you can forget about it.

The squares of the paper have no size of their own. If the picture is 240 pixels wide on the screen, each of its 120
squares is 2 pixels wide. If it's 1,200 pixels wide, each one is 10. Your numbers stay the same either way, and that's
why an SVG is sharp at every size.

Read out loud, the whole file says: ***"This is an SVG. The paper is 120 squares by 120. On it, draw a circle with its
middle at 60 across and 60 down, 40 from the middle to the edge, and colour it purple. That's the end of the drawing."***

This way of writing, with tags and attributes, is called **XML**. Many other kinds of files use it, and **HTML**, which
web pages are written in, is very close to it. You don't need to know either of them. You've just learned the part that
SVG uses.

### It's stricter than a friend

A friend on the phone would know what you meant if you forgot a word. CrystalGUI doesn't guess: if one bracket or quote
is missing, it can't tell where a tag ends, so it can't draw any of the picture. These are the mistakes to look out for:

| Mistake | What's wrong | Right |
|---|---|---|
| `r="40` | the second quote is missing | `r="40"` |
| `r=40` | both quotes are missing | `r="40"` |
| `<circle r="40">` | nothing says that the circle ends | `<circle r="40"/>` |
| `<svg> …` | the end tag is missing | `<svg> … </svg>` |
| `cx: 60;` <!-- wrong --> | that's how CSS does it | `cx="60"` |

The last one is easy to do when you've just been writing CSS. Both have a name and an answer, but they join them in
different ways:

| | You write |
|---|---|
| In a stylesheet | `color: purple;` with a colon in the middle and a semicolon at the end |
| In an SVG | `fill="purple"` with an equals sign in the middle and quotes round the answer |

If you do make one of these mistakes, nothing breaks for good. The picture disappears, and the game's log says which file
and which line it was reading when it noticed. The mistake is on that line, or on the one above it. Fix it, save again,
and the picture is back.

---

## Read one yourself

Now it's your turn to be the friend on the phone. This drawing has two shapes, and they both have their middle in the same
place. The second one is drawn on top of the first:

```xml
<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 120 120">
  <circle cx="60" cy="60" r="50" fill="white"/>
  <circle cx="60" cy="60" r="22" fill="gold"/>
</svg>
```

**What is it?** Read each tag slowly: what to draw, where, how big, what colour. Then have a guess before you open the
answer. If you have some paper, draw it.

<details>
<summary>Answer</summary>

<p><img src="../../../images/svg/introduction/01-introduction-to-svg/egg.webp" alt="A big white circle with a smaller gold circle in the middle of it, like a fried egg" width="430"></p>

A fried egg! The first tag says *"a big white circle in the middle of the paper"*, and the second says *"a smaller gold
circle in the same place"*.

Did you think of a flower, or an eye? Those are good guesses too. If you saw a small gold circle inside a big white one,
you read it perfectly.

</details>

**You've just read a whole SVG.** The potion at the top of this page has more lines in it, but every one of them is
made like these: a word that says what to draw, and attributes that say where, how big and what colour.

---

## What we'll make

We'll draw that potion together, one line at a time, starting from an empty sheet of paper. You'll see every change in
the game as soon as you save, and nobody expects you to be good at drawing. When it's finished, it becomes the reward on
your quest panel. Then your CSS lights it up and makes it move.

---

## Why you'd want it

An SVG is the better choice for some pictures, and a PNG for others:

| Use an SVG for | Use a PNG for |
|---|---|
| icons, symbols and simple drawings | pixel art, such as Minecraft's own items |
| a picture you need at several sizes | screenshots and photos, which have far too many colours to write down |
| a picture that has to change colour or move | |

You also don't have to write every SVG yourself. CrystalGUI comes with [185 icons](../../css/reference/images/icons.md), and you can download
more, or draw in a program that saves SVGs. It still
helps to be able to read them, because then you can change a colour or a size without opening anything but a text editor.

---

## Start here

This page is the first of nine. Read the others in order, because each lesson adds to the same drawing. **Your drawing
works at the end of every one, so you can take a break after any of them:**

| Page | Lesson | What you'll do |
|---|---|---|
| 2 | [Lesson 2: Draw your first circle](02-your-first-circle.md) | set up a drawing board in the game, draw one circle, and find out what each of its numbers does |
| 3 | [Lesson 3: Simple shapes: draw with circles, rectangles and lines](03-simple-shapes.md) | build a whole bottle, and choose which shape is in front |
| 4 | [Lesson 4: Paths: draw any shape with straight sides](04-straight-lines.md) | move a pen from corner to corner, and draw a sparkle |
| 5 | [Lesson 5: Curves: bend a line with a magnet](05-curves.md) | make a wave, and add a heart from a drawing program |
| 6 | [Lesson 6: Round lines: draw the glass and fill it](06-round-lines.md) | turn the purple ball into a real glass bottle with liquid in it |
| 7 | [Lesson 7: Colours and gradients: make the drawing glow](07-colours-and-gradients.md) | shade everything, and light the bottle from behind |
| 8 | [Lesson 8: Put the drawing on your page and style it with CSS](08-put-it-on-your-page.md) | make the potion your quest's reward, and wake it up when a player points at it |
| 9 | [Lesson 9: Animate the drawing](09-animate-it.md) | make the bubbles rise, the liquid rock and the heart beat |

You'll need the finished quest panel from *Introduction to CSS*. If you have it, let's get you some paper:
[Lesson 2: Draw your first circle](02-your-first-circle.md).
