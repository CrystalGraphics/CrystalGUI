---
title: "Filters: join small steps into an effect"
description: Turn anybody into a flickering blue hologram, with one filter that works on any picture and any panel.
sidebar_position: 16
kind: lesson
---

# Filters: join small steps into an effect

<!-- remake: python tools/studio/studio.py take svg/core/15-filters -->

You've drawn pictures, moved them, cut them and faded them. But the picture itself always stayed the same. Now we'll change every dot of it, without opening the file.

Juno's calling from a train. She isn't here. So she shouldn't look as if she were:

<p><img src="../../../images/svg/core/15-filters/finished.webp" alt="A clip of a window called Call. A projector on the floor shines a light upwards, and a person with short black hair stands in it as a glowing blue hologram, with a faint second outline to one side. The picture flickers now and then. Beside it, a card with the name Juno and two buttons is made of the same blue light" width="660"></p>

There's no blue picture of Juno anywhere in this mod. There's an ordinary portrait, and **a recipe with six small steps**.

**Get ready to:**

- take the colour out of a picture, and put your own in
- make copies of it, and stack them
- give it a glow
- use the same effect on an ordinary panel

---

## Where you'd use it

One photo, and six different filters. None of them needs another picture:

<p><img src="../../../images/svg/core/15-filters/uses.webp" alt="The same photo of a red bridge between cherry trees, six times. In two colours, dark blue and orange. With its red and its blue pulled apart, as after a hit. Wavy and blue, as if under water. Bright green, as through night vision goggles. Brown and grainy, like an old film. And pale and icy" width="866"></p>

---

## A line of workers

Think of a line of people at a long table. The first gets a photo, does *one* thing to it, and passes it on. The next does one more thing. **Nobody knows about the whole effect. Each of them does one small job.**

That's a **filter**. This is what gets passed along in ours:

<p><img src="../../../images/svg/core/15-filters/line.webp" alt="Six small pictures of Juno with arrows between them. In her own colours, then in greys, then in blue, then a fainter copy that's moved to the left, then the copy behind the blue one, then the same with a soft blue glow round it" width="880"></p>

---

## What you need

- **[Lesson 14, Masks: fade part of a picture](14-masks.md)** helps, because a filter is used in the same way. You don't need its code.
- **A fresh copy of [this lesson's mod](../../../examples/svg/core/15-filters/),** open in the game. Copy the whole folder to a new place, such as `wolfquest-call`, start the game from there, and open *Call* from the launcher.
- **Two of its files open in your editor:**
  - `src/main/resources/assets/wolfquest/textures/gui/projector.svg`, the drawing
  - `src/main/resources/assets/wolfquest/ui/styles/call.css`, the stylesheet

There's no Java in this lesson.

### What's in the mod

*Call* has a projector with Juno on it, and a card beside her:

<p><img src="../../../images/svg/core/15-filters/start.webp" alt="The Call window. Juno stands above a projector in ordinary colours: black hair, a pink top and gold earrings. The card beside her is dark grey" width="600"></p>

She's an `image` in the drawing, in front of the light:

```xml
  <image id="caller" href="wolfquest:textures/gui/juno.svg" x="34" y="22" width="112" height="128"/>
```

---

## Change its colours

### 1. Take the colour out

Our filter starts with one step. Put this in the `defs`, under the gradient that's there:

```xml
    <filter id="hologram" color-interpolation-filters="sRGB">
      <feColorMatrix type="saturate" values="0"/>
    </filter>
```

- **`<filter>`** is the table, and it has a name.
- **`feColorMatrix`** is the first worker. All of them start with `fe`, for *filter effect*. This one changes colours.
- **`type="saturate"`** is about how strong the colours are. With `0`, there's nothing left of them but light and dark.
- **`color-interpolation-filters="sRGB"`** has it count colours as your screen does. Write it on every filter that changes colours, and forget about it.

Then hand it Juno's picture:

```xml
  <image id="caller" href="wolfquest:textures/gui/juno.svg" x="34" y="22" width="112" height="128" filter="url(#hologram)"/>
```

**You should see:** Juno in black and white. That's a whole filter already.

<p><img src="../../../images/svg/core/15-filters/step-1.webp" alt="Juno is in shades of grey now. The projector and its light are still blue" width="600"></p>

**If you don't:** if nothing changed, the names don't match. The log says which `id` it couldn't find.

**Try `0.5`, then `3`,** before you put it back to `0`.

---

### 2. Put blue in

Now she's only light and dark, so we can decide what *dark* and *light* are. Dark should be a deep blue, and light should be nearly white, like ice. Add the second step under the first:

```xml
      <feComponentTransfer>
        <feFuncR type="table" tableValues="0.02 0.45"/>
        <feFuncG type="table" tableValues="0.12 1"/>
        <feFuncB type="table" tableValues="0.35 1"/>
      </feComponentTransfer>
```

Every colour is made of red, green and blue, each from `0`, for none, to `1`, for all of it. This step has a line for each. `tableValues` is what to use *for the darkest*, and then *for the lightest*:

| | For dark | For light |
|---|---|---|
| **red** | 0.02 | 0.45 |
| **green** | 0.12 | 1 |
| **blue** | 0.35 | 1 |

So black turns into a little green and some blue, which is navy. White turns into all the green, all the blue and half the red: bright cyan. Everything between them is mixed.

**You should see:** Juno in blue light.

<p><img src="../../../images/svg/core/15-filters/step-2.webp" alt="Juno is in shades of blue, from navy hair to a pale cyan face" width="600"></p>

**If you don't:** if she's grey still, the step has to be *inside* the `<filter>`, after the first one.

**This is a good place to stop for today.** You've made what designers call a *duotone*, the two-colour photos that you see on posters and album covers. Other numbers give you other colours.

---

## Work with copies

### 3. Make a ghost

A projection shakes a bit, and you see its edge twice. So we want a second Juno, fainter, a little to the left. Add two more steps at the end:

```xml
      <feOffset dx="-8"/>
      <feComponentTransfer>
        <feFuncA type="linear" slope="0.4"/>
      </feComponentTransfer>
```

- **`feOffset`** moves the picture. `dx` is how far across, so `-8` is 8 to the left.
- **`feFuncA`** is about how *solid* it is. A `slope` of `0.4` leaves 40 percent of that.

**You should see:** a faint Juno, too far to the left. **But where's the other one?**

<p><img src="../../../images/svg/core/15-filters/step-3.webp" alt="There's only one Juno, faint and see-through, a little to the left of where she was" width="600"></p>

She's gone, because each worker passes on *one* picture. The one before was moved and faded, and nobody kept a copy. **What you see is whatever the last step made.**

**If you don't:** if she isn't faint, check that it's `feFuncA`, with an `A`.

---

### 4. Keep both, and stack them

If somebody should keep a picture for later, it needs a name. A step can give one to what it made, with **`result`**. And a last step puts named pictures on top of each other. Change your filter to this:

```xml
    <filter id="hologram" color-interpolation-filters="sRGB">
      <feColorMatrix type="saturate" values="0"/>
      <feComponentTransfer result="blue">
        <feFuncR type="table" tableValues="0.02 0.45"/>
        <feFuncG type="table" tableValues="0.12 1"/>
        <feFuncB type="table" tableValues="0.35 1"/>
      </feComponentTransfer>
      <feOffset dx="-8"/>
      <feComponentTransfer result="ghost">
        <feFuncA type="linear" slope="0.4"/>
      </feComponentTransfer>
      <feMerge>
        <feMergeNode in="ghost"/>
        <feMergeNode in="blue"/>
      </feMerge>
    </filter>
```

Three things are new:

- **`result="blue"`** calls the blue picture `blue`.
- **`result="ghost"`** calls the faint one `ghost`.
- **`feMerge`** makes a stack. The first one is at the back, so the ghost goes behind.

**You should see:** a solid Juno, with a faint edge on her left.

<p><img src="../../../images/svg/core/15-filters/step-4.webp" alt="Juno in solid blue again, with a fainter copy of her showing on her left side" width="600"></p>

**If you don't:** if one of them is missing, look at the names. When a step asks for a name that nobody has, the log tells you which step and which name.

Read the filter aloud, from the top: *take the colour out. Make it blue, and call that blue. Move it to the left and fade it, and call that ghost. Stack the ghost and the blue.* That's all a filter ever is.

---

### 5. Make her glow

Light shines past its edges. A glow is a *blurred copy at the back*. You know how to do both halves of that. Add this step before the `feMerge`:

```xml
      <feGaussianBlur in="blue" stdDeviation="9" result="glow"/>
```

**`in="blue"`** says what to start from. Without it, the step would take what came just before it, which is the ghost. **`stdDeviation`** is how much to blur. Then put it at the back of the stack:

```xml
      <feMerge>
        <feMergeNode in="glow"/>
        <feMergeNode in="ghost"/>
        <feMergeNode in="blue"/>
      </feMerge>
```

**You should see:** Juno shines. **Look closely at her shoulders, though.**

<p><img src="../../../images/svg/core/15-filters/step-5.webp" alt="Juno has a soft glow round her now, but it's cut off in a straight line on the left, on the right and at the bottom" width="420"></p>

**If you don't:** if she's all blurry, `glow` is last in the stack. It should be first.

---

### 6. Give it more room

The glow stops in a straight line. A filter only works in a rectangle round the picture, a little bigger than the picture itself. Ours needs more. Change the first line of the filter:

```xml
    <filter id="hologram" color-interpolation-filters="sRGB" x="-0.3" y="-0.3" width="1.6" height="1.6">
```

They're parts of the picture, like the hexagon's corners in lesson 13. It starts `0.3` of its width to the left of it, and it's `1.6` times as wide. So there are three tenths of room on every side.

**You should see:** a glow that fades out softly all round.

<p><img src="../../../images/svg/core/15-filters/step-6.webp" alt="Juno's glow fades out softly on every side" width="420"></p>

**If you don't:** if she's cut in half, there's a minus missing.

You've built an effect out of six steps, and you can say what each one does.

---

## Use it anywhere

### 7. Turn the card into light

The filter isn't about Juno. It takes *whatever it's given*. In `call.css`, give it the card, with its name, its words and its buttons:

```css
.card {
    gap: 6px;
    padding: 18px 22px;
    border-radius: 8px;
    background: #232c44;
    filter: url(#hologram);
}
```

**You should see:** the whole card turns to light, buttons and all. And they still work.

<p><img src="../../../images/svg/core/15-filters/step-7.webp" alt="The card beside Juno is blue and glowing too, with a faint second edge on its left" width="600"></p>

**If you don't:** the drawing with the filter has to be on the same page. Here it is, because Juno uses it.

Try another picture, too. There's a `kofi.svg` in the mod: change `juno` to `kofi` in the `image`.

<p><img src="../../../images/svg/core/15-filters/others.webp" alt="The same filter on four other pictures: a man with glasses, a potion, a photo of a bridge, and a button that says Launch. All four are blue holograms" width="880"></p>

---

### 8. Let it flicker

One last touch, and it's only CSS. A bad connection drops out now and then. At the end of `call.css`:

```css
#caller {
    animation: flicker 3s linear infinite;
}

@keyframes flicker {
    0%, 60%, 68%, 74%, 100% {
        opacity: 1;
        translate: 0 0;
    }

    64% {
        opacity: 0.45;
        translate: 3px 0;
    }

    71% {
        opacity: 0.7;
        translate: -2px 0;
    }
}
```

It does nothing for most of the three seconds. Then, at `64%` and at `71%`, she's fainter for a moment, and jumps to the side.

**You should see:** a quiet hologram that flickers twice every three seconds.

<p><img src="../../../images/svg/core/15-filters/finished.webp" alt="Juno's hologram flickers twice, then stands still again" width="620"></p>

**If you don't:** if she flickers all the time, check the percentages in the first line. They're the moments when all is well.

That's a scene from a science fiction film, and it's one drawing with a recipe in it.

---

## Do you need a filter?

Filters can do nearly anything. So first look if CSS has a word for it, because that's shorter:

| For | CSS has |
|---|---|
| **a shadow or a glow** | [filter: drop-shadow(…)](../../css/reference/images/filters.md#filter) |
| **blur, grey, brighter, or another hue** | `blur()`, `grayscale()`, `brightness()` and `hue-rotate()`, on the same page |
| **an outline round a picture** | [stroke](../../css/reference/images/effects.md#stroke) |
| **two colours, copies, waves, light on a surface** | nothing. That's when you want a filter |

There are 17 kinds of step, and [Filters](../reference/filters.md) shows what each one does.

---

## Try it yourself

**Make a second ghost, on the other side.** It should be just as faint, 8 to the right.

You need three things: what it starts from, a name, and a place in the stack.

<details>
<summary>Show the answer</summary>

After the first ghost, start again from `blue`:

```xml
      <feOffset in="blue" dx="8"/>
      <feComponentTransfer result="ghost2">
        <feFuncA type="linear" slope="0.4"/>
      </feComponentTransfer>
```

And in the stack:

```xml
      <feMerge>
        <feMergeNode in="glow"/>
        <feMergeNode in="ghost"/>
        <feMergeNode in="ghost2"/>
        <feMergeNode in="blue"/>
      </feMerge>
```

<p><img src="../../../images/svg/core/15-filters/answer.webp" alt="Juno has a faint copy on her left and another one on her right" width="600"></p>

Without `in="blue"`, it would start from the first ghost, and move that one back to where Juno is.

</details>

---

## The finished files

These are the files you changed. The rest are the same as in the mod you started with. You can also open them all in
[the finished mod](../../../examples/svg/core/15-filters-finished/).

<details>
<summary><code>src/main/resources/assets/wolfquest/textures/gui/projector.svg</code></summary>

```xml
<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 180 200">
  <defs>
    <linearGradient id="beam" x1="0" y1="1" x2="0" y2="0">
      <stop offset="0" stop-color="#4fd8ff" stop-opacity="0.45"/>
      <stop offset="1" stop-color="#4fd8ff" stop-opacity="0"/>
    </linearGradient>
    <filter id="hologram" color-interpolation-filters="sRGB" x="-0.3" y="-0.3" width="1.6" height="1.6">
      <feColorMatrix type="saturate" values="0"/>
      <feComponentTransfer result="blue">
        <feFuncR type="table" tableValues="0.02 0.45"/>
        <feFuncG type="table" tableValues="0.12 1"/>
        <feFuncB type="table" tableValues="0.35 1"/>
      </feComponentTransfer>
      <feOffset dx="-8"/>
      <feComponentTransfer result="ghost">
        <feFuncA type="linear" slope="0.4"/>
      </feComponentTransfer>
      <feGaussianBlur in="blue" stdDeviation="9" result="glow"/>
      <feMerge>
        <feMergeNode in="glow"/>
        <feMergeNode in="ghost"/>
        <feMergeNode in="blue"/>
      </feMerge>
    </filter>
  </defs>

  <!-- the projector -->
  <ellipse cx="90" cy="176" rx="52" ry="13" fill="#1a2233" stroke="#33415f" stroke-width="2"/>
  <ellipse cx="90" cy="173" rx="38" ry="8" fill="#4fd8ff"/>
  <path d="M52 173 L22 30 H158 L128 173 Z" fill="url(#beam)"/>

  <!-- whoever is calling -->
  <image id="caller" href="wolfquest:textures/gui/juno.svg" x="34" y="22" width="112" height="128" filter="url(#hologram)"/>
</svg>
```

</details>

<details>
<summary><code>src/main/resources/assets/wolfquest/ui/styles/call.css</code></summary>

```css
/* Somebody's calling */

.page {
    width: 100%;
    height: 100%;
    flex-direction: row;
    align-items: center;
    justify-content: center;
    gap: 28px;
    background: radial-gradient(#1a2440, #070a14);
    color: #b9c4dc;
}

.stage-light {
    width: 342px;
    height: 380px;
}

.card {
    gap: 6px;
    padding: 18px 22px;
    border-radius: 8px;
    background: #232c44;
    filter: url(#hologram);
}

.name {
    color: white;
    font-size: 32px;
    font-weight: bold;
}

.buttons {
    flex-direction: row;
    gap: 10px;
    margin-top: 10px;
}

#caller {
    animation: flicker 3s linear infinite;
}

@keyframes flicker {
    0%, 60%, 68%, 74%, 100% {
        opacity: 1;
        translate: 0 0;
    }

    64% {
        opacity: 0.45;
        translate: 3px 0;
    }

    71% {
        opacity: 0.7;
        translate: -2px 0;
    }
}
```

</details>

---

## You can now

- read any filter from top to bottom, and say what it does
- give a picture two colours of your own
- name what a step made, and use it again later
- put a filter on a drawing, or on any panel

---

## Next

Your steps all started from a picture. There's one kind of step that starts from *nothing*, and makes a surface: stone, cloud or paper. [Lesson 16, Noise and light: make a flat drawing look real](16-noise-and-light.md) tears a sheet of
paper that nobody drew.
