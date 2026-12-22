---
title: "Animate the drawing"
description: Make bubbles rise, liquid rock and a heart beat, with CSS animations on the shapes in your drawing.
sidebar_position: 6
kind: lesson
---

# Animate the drawing

Your potion reacts when a player points at it. The rest of the time, it's as still as a photograph, and a real potion
never is. It fizzes, and it rocks from side to side. Yours has a heart in it, so it had better beat.

This is where you're going:

<!-- remake: python tools/studio/studio.py take css/svg/introduction/06-animate-it -->

<p><img src="../../../../images/css/svg/introduction/06-animate-it/finished.webp" alt="The quest panel with a healing potion as its reward. Bubbles rise through the pink and purple liquid, the liquid rocks from side to side, and a heart beats in the middle. When the pointer reaches the strip, the bottle glows and a gold sparkle appears" width="880"></p>

**Get ready to:**

- move a shape without anybody touching it
- make three bubbles that look like they have nothing to do with each other
- bend one shape into another
- find out why a beating heart jumps out of its bottle, and stop it

---

## What you need

- **The quest panel with your potion in it.** If yours doesn't light up, start from
  [the last lesson's mod](../../../../examples/css/svg/introduction/05-put-it-on-your-page/).
- **`potion.svg` and `quest.css`,** open in your editor. You won't need any Java today.

---

## 1. Send the bubbles up

In the last lesson, the potion only changed when a player pointed at it, because a `transition` has to wait for something
to change. Bubbles don't wait for anybody. For that, CSS has an **animation**: a change that starts by itself, and can
repeat for ever.

First, the shapes that will move need names. We'll use three in this lesson, so add them all to `potion.svg` now. The
first is for the group that holds the bubbles:

```xml
  <g class="bubbles" fill="#f3c9ff">
```

The other two are for the liquid and the heart:

```xml
  <path class="liquid" d="M30 68 Q45 60 60 68 T90 68 A31 31 0 1 1 30 68 Z" fill="url(#liquid)"/>
```

```xml
  <path class="heart" d="M60 98 C46 90 44 78 52 77 C56 76 60 79 60 83 C60 79 64 76 68 77 C76 78 74 90 60 98 Z" fill="url(#heart)"/>
```

Now think about what one bubble does. It appears near the bottom, floats up, and pops at the surface. You don't have to
describe every moment of that, only the important ones, and CSS fills in the rest. Those moments are called **keyframes**.
Add this at the end of `quest.css`:

```css
.bubbles circle {
    animation: rise 2s linear infinite;
}

@keyframes rise {
    0% { cy: 98px; opacity: 0; }
    30% { opacity: 1; }
    100% { cy: 72px; opacity: 0; }
}
```

Start with the second part. `@keyframes rise` is a small script called `rise`, a name we made up. The percentages are
times: `0%` is the start, and `100%` is the end.

- **At the start,** the bubble is `98` down, near the bottom, and you can't see it.
- **Nearly a third of the way through,** it's completely solid.
- **At the end,** it has reached the surface, `72` down, and has faded away.

`cy` is the same `cy` that you've written since your first circle. In CSS it needs a unit, so it's `98px`. It's still
counted in squares of your paper, not in the screen's pixels.

The first rule gives the script to the actors. `.bubbles circle` means every circle inside the group, so this one rule
reaches all three. `rise` is the script, `2s` is how long it takes, `linear` means at a steady speed, and `infinite`
means again and again.

Save both files, then close the window and open it again, so that it gets the three new names.

**You should see:** three bubbles that rise together, fade out at the surface, and start again from the bottom.

<p><img src="../../../../images/css/svg/introduction/06-animate-it/rise.webp" alt="Close to the potion. Three pale bubbles rise through the liquid side by side, fade out near the top, and start again at the bottom" width="430"></p>

**If you don't:**

- **Nothing moves:** close the window and open it again. If it's still not moving, check that `rise` is spelled the same
  after `animation:` and after `@keyframes`.
- **The bubbles fade, but don't rise:** each `cy` needs its `px`.

From here on, you only change `quest.css`, so you can leave the window open and save.

---

## 2. Stop them marching in line

That isn't fizz. It's three soldiers in a lift. They have the same script and they started at the same moment, so they'll
do the same thing for ever.

They don't need three scripts. **They need to be at different places in the same one.** Add this at the end of
`quest.css`:

```css
.bubbles circle:nth-child(2) {
    animation-delay: -0.7s;
}

.bubbles circle:nth-child(3) {
    animation-delay: -1.3s;
}
```

`:nth-child(2)` chooses the second circle in the group, and `:nth-child(3)` the third. `animation-delay` usually says how
long to wait before starting. **A minus sign turns that round: start now, but as if you'd been going for `0.7s`
already.** So while the first bubble is at the bottom, the second is about a third of the way up, and the third is
two-thirds of the way up.

**You should see:** bubbles that come up one after another, and never all at once.

| All together | With a delay each |
|:---:|:---:|
| <img src="../../../../images/css/svg/introduction/06-animate-it/rise.webp" alt="Close to the potion. Three pale bubbles rise through the liquid side by side, fade out near the top, and start again at the bottom" width="430"> | <img src="../../../../images/css/svg/introduction/06-animate-it/fizz.webp" alt="The same three bubbles, now rising one after another, so there's always one on its way up" width="430"> |

**If you don't:**

- **They still rise together:** compare the two selectors with these. There's a space before `circle`, and none after it.
- **Two of them stand still for a moment, then join in:** the minus signs are missing, so they really are waiting.

---

## 3. Rock the liquid

Pick up a glass of water and tilt it a little, and the surface goes up on one side and down on the other. Your liquid
already has a wave on top. It dips where the second half of the curve is, and rises in the first. If the two could swap,
and swap back, it would slosh.

Look at the start of its path, which you wrote in [Lesson 3](03-paths.md):

```text
M30 68 Q45 60 60 68 T90 68 ...
```

`Q45 60` is the magnet that pulls the curve up. If it were `Q45 76`, it would pull *down* by the same amount, and the other
half of the wave would go up instead, because `T` always mirrors it.

CSS can do that. **The whole outline of a path is a property, called `d`,** just like `cy`. Add this at the end of
`quest.css`:

```css
.liquid {
    animation: slosh 1.5s ease-in-out infinite alternate;
}

@keyframes slosh {
    to { d: path("M30 68 Q45 76 60 68 T90 68 A31 31 0 1 1 30 68 Z"); }
}
```

In CSS, the outline goes inside `path("…")`. Apart from that, it's what's in your file, with one number changed.

There are a few more new words here:

- **`to`** is another way to write `100%`. There's no `0%` this time, so the script starts from the outline in your file.
- **`alternate`** plays the script forwards, then backwards, then forwards again. Without it, the wave would snap back
  each time.
- **`ease-in-out`** starts slowly and ends slowly, as anything heavy does when it changes direction.

**You should see:** the surface rocks from side to side. The bottom of the liquid stays where it is, because that part of
the outline is the same in both.

<p><img src="../../../../images/css/svg/introduction/06-animate-it/slosh.webp" alt="Close to the potion. The wave on top of the liquid rocks from side to side, while bubbles rise through it" width="430"></p>

**If you don't:**

- **The liquid jumps from one shape to the other:** the two outlines need the same letters in the same order. Only the
  numbers can be different. Compare yours with the one in `potion.svg`.
- **Nothing moves:** check the quotes and both brackets in `path("…")`.

You've bent one drawing into another. You only drew the first one, and CSS drew everything between them.

---

## 4. Make the heart beat

A heartbeat is one quick squeeze, then a rest. In a script, that's bigger for a moment, then back to normal for the rest
of the time. **This step goes wrong on purpose**, and it's worth seeing. Add this at the end of `quest.css`:

```css
.heart {
    animation: beat 1.2s ease-out infinite;
}

@keyframes beat {
    0% { scale: 1; }
    15% { scale: 1.25; }
    45% { scale: 1; }
}
```

`scale` makes a shape bigger or smaller. `1` is its own size, and `1.25` is a quarter bigger. It gets there by `15%`, and
it's back by `45%`. There's nothing after that, so it rests until the end.

**You should see:** the heart does beat, but it leaps down and to the right each time, out through the side of the bottle.

<p><img src="../../../../images/css/svg/introduction/06-animate-it/heart-jumps.webp" alt="Close to the potion. At each beat, the heart leaps down and to the right, over the edge of the bottle, then comes back" width="430"></p>

**If you don't:** if the heart doesn't move at all, check that `beat` is spelled the same in both places.

**Why does it leap?** Look at the numbered paper again. Everything in the drawing is measured from its top-left corner,
and so is `scale`. A quarter bigger means a quarter *further from the corner*, too. The middle of the heart is 60 across
and about 87 down, so it moves to 75 across and 109 down.

It's like a picture on a balloon. Blow the balloon up, and everything on it moves away from the point you hold it by.
We're holding this one by the corner of the paper.

---

## 5. Hold it by the middle

So let's hold it by the middle of the heart. Replace the `.heart` rule, and leave its keyframes as they are:

```css
.heart {
    transform-box: fill-box;
    transform-origin: center;
    animation: beat 1.2s ease-out infinite;
}
```

- **`transform-origin`** is the point that stays still. `center` is the middle, but the middle of what?
- **`transform-box: fill-box`** answers that: of the heart itself, not of the whole paper.

You'll need this pair whenever a shape grows, shrinks or turns on the spot, so it's worth remembering.

**You should see:** a heart that beats in the middle of the bottle, and stays there.

<p><img src="../../../../images/css/svg/introduction/06-animate-it/heart-beats.webp" alt="Close to the potion. The heart swells and shrinks back in the middle of the bottle, while bubbles rise and the liquid rocks" width="430"></p>

**If you don't:** if it still drops a little at each beat, `transform-box` is missing. Without it, `center` is the middle of
the paper, at 60 across and 60 down, and the heart is lower than that.

Now point at the strip. The glow, the sparkle and the white-hot surface from the last lesson still work, on top of
everything that moves.

Six lessons ago, this was `<circle cx="60" cy="60" r="40" fill="purple"/>`. Every shape in it is one you wrote, and you
know what each number does.

---

## Try it yourself

The sparkle appears when a player points at the strip, then just sits there. **Make it twinkle:** it should grow from half
its size to a bit more than its full size while it turns by an eighth of a circle, which is `45deg`, then go back again.
`rotate` turns a shape in the same way that `scale` resizes it. It still has to fade in and out as before.

<details>
<summary>Hint</summary>

You need three things: a script, a rule that uses it, and the pair of properties from step 5. The word that plays a
script forwards and backwards was in step 3.

</details>

<details>
<summary>Answer</summary>

Replace your first `.sparkle` rule, the one that isn't about `:hover`, and add the keyframes at the end of the file:

```css
.sparkle {
    opacity: 0;
    transition: opacity 0.4s;
    transform-box: fill-box;
    transform-origin: center;
    animation: twinkle 0.75s ease-in-out infinite alternate;
}
```

```css
@keyframes twinkle {
    from { scale: 0.5; }
    to { scale: 1.2; rotate: 45deg; }
}
```

`from` is another way to write `0%`. The sparkle twinkles all the time, but its `opacity` is `0` until a player points at
the strip, so nobody sees it before then.

**You should see:** point at the strip, and the star grows and shrinks beside the bottle's neck, turning as it does.

**If you don't:** if the star swings across the bottle, the two `transform-` lines are missing.

<p><img src="../../../../images/css/svg/introduction/06-animate-it/answer-twinkle.webp" alt="Close to the glowing potion with the pointer on the strip. The gold star beside its neck grows and shrinks as it turns" width="430"></p>

</details>

---

## The files

This is the whole mod as it should be now, without the change from *Try it yourself*:
[06-animate-it](../../../../examples/css/svg/introduction/06-animate-it/).
If something doesn't move, compare your `potion.svg` and `quest.css` with these. The mod's [README](../../../../examples/css/svg/introduction/06-animate-it/README.md) says how to run it, and what hasn't been tested.

| File | What it does | Since the last lesson |
|---|---|---|
| [potion.svg](../../../../examples/css/svg/introduction/06-animate-it/src/main/resources/assets/wolfquest/textures/gui/potion.svg) | is your drawing | **changed** |
| [quest.css](../../../../examples/css/svg/introduction/06-animate-it/src/main/resources/assets/wolfquest/ui/styles/quest.css) | is the quest panel's stylesheet | **changed** |
| [grid.svg](../../../../examples/css/svg/introduction/06-animate-it/src/main/resources/assets/wolfquest/textures/gui/grid.svg) | is the numbered grid behind it | the same |
| [drawing.css](../../../../examples/css/svg/introduction/06-animate-it/src/main/resources/assets/wolfquest/ui/styles/drawing.css) | is the drawing board's stylesheet | the same |
| [DrawingBoard.java](../../../../examples/css/svg/introduction/06-animate-it/src/main/java/com/example/wolfquest/DrawingBoard.java) | sets up the drawing board | the same |
| [QuestPage.java](../../../../examples/css/svg/introduction/06-animate-it/src/main/java/com/example/wolfquest/QuestPage.java) | makes the quest panel | the same |
| [WolfQuest.java](../../../../examples/css/svg/introduction/06-animate-it/src/main/java/com/example/wolfquest/WolfQuest.java) | sets up the quest's app | the same |
| [WolfQuestPlugin.java](../../../../examples/css/svg/introduction/06-animate-it/src/main/java/com/example/wolfquest/WolfQuestPlugin.java) | adds both apps to the launcher | the same |
| [com.crystalgui.CrystalGuiPlugin](../../../../examples/css/svg/introduction/06-animate-it/src/main/resources/META-INF/services/com.crystalgui.CrystalGuiPlugin) | tells CrystalGUI to use `WolfQuestPlugin` | the same |
| [mods.toml](../../../../examples/css/svg/introduction/06-animate-it/src/main/resources/META-INF/mods.toml) | tells Forge about the mod | the same |
| [pack.mcmeta](../../../../examples/css/svg/introduction/06-animate-it/src/main/resources/pack.mcmeta) | lets Minecraft load the mod's `assets` folder | the same |

The files that set up the project are the same as in the last lesson:
[build.gradle.kts](../../../../examples/css/svg/introduction/06-animate-it/build.gradle.kts),
[settings.gradle.kts](../../../../examples/css/svg/introduction/06-animate-it/settings.gradle.kts),
[gradle.properties](../../../../examples/css/svg/introduction/06-animate-it/gradle.properties),
[gradlew](../../../../examples/css/svg/introduction/06-animate-it/gradlew),
[gradlew.bat](../../../../examples/css/svg/introduction/06-animate-it/gradlew.bat),
[gradle-wrapper.jar](../../../../examples/css/svg/introduction/06-animate-it/gradle/wrapper/gradle-wrapper.jar),
[gradle-wrapper.properties](../../../../examples/css/svg/introduction/06-animate-it/gradle/wrapper/gradle-wrapper.properties),
[.gitignore](../../../../examples/css/svg/introduction/06-animate-it/.gitignore).

The *Try it yourself* answer is in its own
[quest.css](../../../../examples/css/svg/introduction/try-it-yourself/06-animate-it/src/main/resources/assets/wolfquest/ui/styles/quest.css),
outside the mod.

---

## You can now

- **animate any shape** in a drawing, with keyframes
- **start copies at different times** with a negative delay
- **bend a path into another one** by animating `d`
- **grow and turn a shape on the spot**, wherever it is in the drawing

---

## Next

That's the end of these lessons, and a good potion to show a friend. To make something that a game can use straight away,
try [Draw a progress ring](../guides/draw-a-progress-ring.md), where your Java decides how full the ring is.

When you want to know everything one shape or one property can do, look it up in the
[SVG reference](../README.md#look-something-up). It has everything these lessons left out, such as
[masks](../reference/clipping-and-masks.md), [filters](../reference/filters.md) and
[text on a curve](../reference/text.md).
