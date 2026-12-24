---
title: "Animate the drawing"
description: Make bubbles rise, liquid rock and a heart beat, with CSS animations on the shapes in your drawing.
sidebar_position: 9
kind: lesson
---

# Animate the drawing

Your potion reacts when a player points at it. The rest of the time, it's as still as a photograph, and a real potion
never is. It fizzes, and it rocks from side to side. Yours has a heart in it, so it had better beat.

This is where you're going:

<!-- remake: python tools/studio/studio.py take svg/introduction/09-animate-it -->

<p><img src="../../../images/svg/introduction/09-animate-it/finished.webp" alt="The quest panel with a healing potion as its reward. Bubbles rise through the pink and purple liquid, the liquid rocks from side to side, and a heart beats in the middle. When the pointer reaches the strip, the bottle glows and a gold sparkle appears" width="880"></p>

**Get ready to:**

- move a shape without anybody touching it
- make three bubbles that look like they have nothing to do with each other
- bend one shape into another
- find out why a beating heart jumps out of its bottle, and stop it

You don't need to know anything about animations yet. This lesson has three parts, and your potion works at the end of
each one, so stop for a break whenever you like: [the bubbles](#the-bubbles), [the liquid](#the-liquid), and
[the heart](#the-heart).

---

## What you need

- **The quest panel with your potion in it.** If yours doesn't light up, start from
  [the last lesson's mod](../../../examples/svg/introduction/08-put-it-on-your-page/).
- **`potion.svg` and `quest.css`,** open in your editor. You won't need any Java today.

---

## The bubbles

### 1. Send the bubbles up

In the last lesson, the potion only changed when a player pointed at it, because a `transition` has to wait for something
to change. Bubbles don't wait for anybody. For that, CSS has an **animation**: a change that starts by itself, and can
repeat for ever.

**First, the bubbles need a name.** All three are in one group, so you only have to name the group. In `potion.svg`, add a
class to its start tag:

```xml
  <g class="bubbles" fill="#f3c9ff">
```

**Next, think like a film director.** You don't tell an actor how to move every muscle. You give them a script: *"Start
here. End up there."* They work out the rest. In CSS, a script like that is called **keyframes**. Add this at the end of
`quest.css`:

```css
@keyframes rise {
    from { cy: 98px; }
    to { cy: 72px; }
}
```

| Part | What it says |
|---|---|
| `@keyframes rise` | here's a script called *rise*. We made that name up |
| `from { … }` | what it looks like at the start |
| `to { … }` | what it looks like at the end |
| `cy: 98px` | the same `cy` that you've written since your first circle: how far down its middle is |

So the script says: *"Start 98 down, near the bottom of the bottle. End up 72 down, near the surface."* In CSS, a length
needs a unit, so it's `98px`. It still means 98 squares of your paper, not 98 pixels on the screen.

**Then give the script to the actors.** A script does nothing until somebody plays it. Add this rule below it:

```css
.bubbles circle {
    animation: rise 2s linear infinite;
}
```

`.bubbles circle` chooses every circle inside the group, so all three bubbles get the same script. The line inside it has
four parts:

| Part | What it says |
|---|---|
| `rise` | play the script called *rise* |
| `2s` | take 2 seconds from the start to the end |
| `linear` | move at the same speed all the way |
| `infinite` | when it's finished, start again, for ever |

Save both files, and watch the potion.

**You should see:** three bubbles that go up together, then jump back to the bottom and go up again.

<p><img src="../../../images/svg/introduction/09-animate-it/rise.webp" alt="Close to the potion. Three pale bubbles rise side by side through the liquid, then jump back to the bottom and rise again" width="430"></p>

**If you don't:**

- **Nothing moves:** check that `rise` is spelled the same after `@keyframes` and after `animation:`, and that you've saved
  `potion.svg` too.
- **The bubbles don't rise, or they start from different heights:** a `cy` in the script is missing its `px`.

Something in your drawing moves, and nobody's touching it! It isn't very bubbly yet, though, so let's work on it.

---

### 2. Let them appear and pop

A real bubble doesn't jump back to the bottom. It pops at the surface, and another one appears lower down. So ours should
fade in at the start and fade out at the end.

That means the script needs three moments, not two: the start, somewhere in between, and the end. `from` and `to` only give
you two. But you can also write moments as **percentages**: `0%` is the start, `100%` is the end, and `50%` would be
halfway. Replace your script with this one:

```css
@keyframes rise {
    0% { cy: 98px; opacity: 0; }
    30% { opacity: 1; }
    100% { cy: 72px; opacity: 0; }
}
```

- **`0%`, at the start:** the bubble is 98 down, and you can't see it.
- **`30%`, nearly a third of the way through:** it's completely solid. We didn't write a `cy` here, so it just keeps
  rising.
- **`100%`, at the end:** it has reached 72 down, and it has faded away.

You only changed the CSS, so you can leave the window open.

**You should see:** bubbles that fade in near the bottom, and fade out at the surface. They still go back to the start, but
you can't see it any more, because nobody can see them when it happens.

<p><img src="../../../images/svg/introduction/09-animate-it/fade.webp" alt="Close to the potion. Three pale bubbles fade in near the bottom, rise side by side, and fade out near the top" width="430"></p>

**If you don't:** if the bubbles don't move any more, check that every line of the script has both of its curly brackets,
and that there's one more `}` at the very end.

---

### 3. Stop them marching in line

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

`:nth-child(2)` chooses the second circle in the group, and `:nth-child(3)` chooses the third one. The first keeps the
script as it was.

`animation-delay` usually says how long to wait before starting. **A minus sign turns that round: start now, but as if
you'd been going for `0.7s` already.** The whole script takes 2 seconds. So when the first bubble is at the bottom, the
second is about a third of the way up, and the third is about two thirds of the way up.

**You should see:** bubbles that come up one after another, and never all at once.

| All together | With a delay each |
|:---:|:---:|
| <img src="../../../images/svg/introduction/09-animate-it/fade.webp" alt="Close to the potion. Three pale bubbles rise side by side" width="430"> | <img src="../../../images/svg/introduction/09-animate-it/fizz.webp" alt="The same three bubbles, now rising one after another, so there's always one on its way up" width="430"> |

**If you don't:**

- **They still rise together:** compare the two selectors with these. There's a space before `circle`, and none after it.
- **Two of them stand still for a moment, then join in:** the minus signs are missing, so they really are waiting.

Now it fizzes.

---

## The liquid

### 4. Tip the wave over

Pick up a glass of water and tilt it a little, and the surface goes up on one side and down on the other. Your liquid
already has a wave on top. It's higher on the left and lower on the right. If those two could swap, and swap back, it would
slosh.

Do you remember the magnet from [Lesson 5](05-curves.md)? This is the start of the liquid's path:

```text
M30 68 Q45 60 60 68 T90 68 …
```

`Q45 60` holds the magnet *above* the line, so the left side goes up. If it were `Q45 76`, the magnet would be the same
distance *below* it, and the left side would go down. And because `T` always flips the magnet to the other side, the right
side would go up by itself. **So you only have to change one number to turn the whole wave over.**

CSS can do that, because **a path's `d` is a property too**, just like `cy`. First, give the liquid a name in
`potion.svg`:

```xml
  <path class="liquid" d="M30 68 Q45 60 60 68 T90 68 A31 31 0 1 1 30 68" fill="url(#liquid)"/>
```

Then add a script and a rule at the end of `quest.css`:

```css
@keyframes slosh {
    to { d: path("M30 68 Q45 76 60 68 T90 68 A31 31 0 1 1 30 68"); }
}

.liquid {
    animation: slosh 1.5s infinite;
}
```

- **There's no `from`.** If you leave it out, the script starts from the way the shape already looks in your drawing.
- **`path("…")`** is how you write a path in CSS. Inside the quotes, it's a copy of the one in `potion.svg`, with `60`
  changed to `76`.

Save both files.

**You should see:** the wave tips over from left to right. Then it snaps back in an instant, and does it again.

<p><img src="../../../images/svg/introduction/09-animate-it/snap.webp" alt="Close to the potion. The wave on top of the liquid tips from one side to the other, then jumps back all at once" width="430"></p>

**If you don't:**

- **The liquid jumps from one shape to the other, with nothing in between:** both paths need the same letters in the same
  order. Only the numbers can be different.
- **Nothing moves:** check both quotes and both brackets in `path("…")`.

The first half is lovely. That snap at the end isn't. No liquid does that.

---

### 5. Let it rock back

The script only goes one way: from your drawing to the other wave. When it's finished, it starts again from the beginning,
and that's the snap. We need it to play *backwards* every second time. The word for that is `alternate`. Replace the
`.liquid` rule:

```css
.liquid {
    animation: slosh 1.5s ease-in-out infinite alternate;
}
```

- **`alternate`** plays the script forwards, then backwards, then forwards again.
- **`ease-in-out`** starts slowly and stops slowly. A swing does the same: it slows down before it comes back.

**You should see:** the surface rocks gently from side to side. The bottom of the liquid stays where it is, because that
part of both paths is the same.

<p><img src="../../../images/svg/introduction/09-animate-it/slosh.webp" alt="Close to the potion. The wave on top of the liquid rocks smoothly from side to side, while bubbles rise through it" width="430"></p>

**If you don't:** if it still snaps back, check the spelling of `alternate`, and that it's before the semicolon.

You've bent one drawing into another. You only drew the first one, and CSS drew everything between them.

---

## The heart

### 6. Make the heart beat

A heartbeat is one quick squeeze, then a rest. In a script, that's bigger for a moment, then back to normal for the rest of
the time. **This step goes wrong on purpose**, and it's worth seeing.

Name the heart in `potion.svg`:

```xml
  <path class="heart" d="M60 98 C46 90 44 78 52 77 C56 76 60 79 60 83 C60 79 64 76 68 77 C76 78 74 90 60 98 Z" fill="url(#heart)"/>
```

And add its script and its rule at the end of `quest.css`:

```css
@keyframes beat {
    0% { scale: 1; }
    15% { scale: 1.25; }
    45% { scale: 1; }
}

.heart {
    animation: beat 1.2s ease-out infinite;
}
```

**`scale` makes a shape bigger or smaller.** `1` is its own size, `2` would be twice as big, and `1.25` is a quarter
bigger. So the heart grows quickly, until `15%`. It's back to normal by `45%`. The script says nothing after that, so the
heart rests until the end.

Save both files.

**You should see:** the heart does beat. But it leaps down and to the right each time, out through the side of the bottle.

<p><img src="../../../images/svg/introduction/09-animate-it/heart-jumps.webp" alt="Close to the potion. At each beat, the heart leaps down and to the right, over the edge of the bottle, then comes back" width="430"></p>

**If you don't:** if the heart doesn't move at all, check that `beat` is spelled the same in both places.

**Why does it leap?** Think of a picture on a balloon. Blow the balloon up, and the picture gets bigger, but it also moves
away from the place where you're holding the balloon.

You're holding this one by the top-left corner of the paper, because that's where everything in a drawing is measured from.
When the heart gets a quarter bigger, it also gets a quarter *further from that corner*. Its middle is 60 across and about
87 down, so it jumps to 75 across and 109 down.

---

### 7. Hold it by the middle

So let's hold the balloon in the middle of the heart. Then it can only grow in place. Replace the `.heart` rule, and leave
its script as it is:

```css
.heart {
    transform-box: fill-box;
    transform-origin: center;
    animation: beat 1.2s ease-out infinite;
}
```

- **`transform-origin`** is the point you hold it by, the one that stays still. We want `center`, the middle. But the
  middle of what?
- **`transform-box: fill-box`** answers that: the middle of the *heart*, not of the whole paper.

You'll need these two lines whenever a shape grows, shrinks or turns on the spot, so it's worth remembering that they go
together.

**You should see:** a heart that beats in the middle of the bottle, and stays there.

<p><img src="../../../images/svg/introduction/09-animate-it/heart-beats.webp" alt="Close to the potion. The heart swells and shrinks back in the middle of the bottle, while bubbles rise and the liquid rocks" width="430"></p>

**If you don't:** if it still drops a little at each beat, `transform-box` is missing. Without it, `center` is the middle of
the paper, at 60 across and 60 down, and the heart is lower than that.

Now point at the strip. The glow, the sparkle and the white-hot surface from the last lesson still work, on top of
everything that moves.

Think about where you started. You'd never seen a tag before, and your first drawing was a purple dot. Now there's a
potion on your screen that glows, fizzes and has a heartbeat, and you can open its file and say what each line does.

---

## Your whole drawing

Your drawing and your stylesheet have both changed in a few places, so here they are, whole. If something doesn't work,
compare them with yours, one line at a time:

<details>
<summary>Everything in <code>potion.svg</code></summary>

```xml
<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 120 120">
  <!-- the paint pots -->
  <defs>
    <linearGradient id="liquid" x1="0" y1="0" x2="0" y2="1">
      <stop class="liquid-top" offset="0" stop-color="#ff7ac6"/>
      <stop class="liquid-bottom" offset="1" stop-color="#5b1fa8"/>
    </linearGradient>
    <linearGradient id="cork">
      <stop offset="0" stop-color="#e0a868"/>
      <stop offset="1" stop-color="#7a4a22"/>
    </linearGradient>
    <linearGradient id="heart" x1="0" y1="0" x2="0" y2="1">
      <stop offset="0" stop-color="#fff0f6"/>
      <stop offset="1" stop-color="#ff9ccf"/>
    </linearGradient>
    <radialGradient id="glow">
      <stop offset="0" stop-color="#c45cff"/>
      <stop offset="1" stop-color="#c45cff" stop-opacity="0"/>
    </radialGradient>
  </defs>

  <!-- the glow -->
  <circle class="glow" cx="60" cy="72" r="48" fill="url(#glow)"/>

  <!-- the cork -->
  <rect x="51" y="5" width="18" height="14" rx="3" fill="url(#cork)"/>

  <!-- the glass -->
  <path d="M48 24 V42 A36 36 0 1 0 72 42 V24" fill="#cfe8ff" fill-opacity="0.15" stroke="#cfe8ff" stroke-width="5"/>

  <!-- the lip -->
  <rect x="42" y="16" width="36" height="9" rx="4" fill="#e8f4ff"/>

  <!-- the liquid -->
  <path class="liquid" d="M30 68 Q45 60 60 68 T90 68 A31 31 0 1 1 30 68" fill="url(#liquid)"/>

  <!-- the bubbles -->
  <g class="bubbles" fill="#f3c9ff">
    <circle cx="42" cy="88" r="4"/>
    <circle cx="79" cy="92" r="3"/>
    <circle cx="72" cy="74" r="3.5"/>
  </g>

  <!-- the heart -->
  <path class="heart" d="M60 98 C46 90 44 78 52 77 C56 76 60 79 60 83 C60 79 64 76 68 77 C76 78 74 90 60 98 Z" fill="url(#heart)"/>

  <!-- the shine -->
  <line x1="36" y1="66" x2="33" y2="78" stroke="white" stroke-width="5" stroke-linecap="round"/>

  <!-- the sparkle -->
  <path class="sparkle" d="M98 20 L101 29 L110 32 L101 35 L98 44 L95 35 L86 32 L95 29 Z" fill="#ffd257"/>
</svg>
```

</details>

<details>
<summary>Everything in <code>quest.css</code></summary>

```css
/* The quest panel's styles */

.title {
    color: #ffd257;
    font-size: 28px;
    font-weight: bold;
}

.panel {
    width: 440px;
    padding: 20px;
    border: 2px solid #c9a15a;
    border-radius: 14px;
    margin: auto;
    gap: 12px;
    background: #2b2118;
    color: #f4e9d8;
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
    width: 96px;
    height: 96px;
    padding: 5px;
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

#accept {
    width: 112px;
    height: 40px;
    border: 1px solid #ffe08a;
    border-radius: 8px;
    background: #d9a93f;
    color: #2b1d0c;
    font-weight: bold;
    transition: background 0.2s ease-out;
}

#accept:hover {
    background: #f0c865;
}

#accept:active {
    background: #b8862b;
}

#accept:focus-visible {
    outline: 2px solid #f4e9d8;
    outline-offset: 2px;
}

.bottom:hover .item {
    border: 1px solid #ffe08a;
    background: #5a4430;
}

.glow {
    opacity: 0.35;
    transition: opacity 0.4s;
}

.sparkle {
    opacity: 0;
    transition: opacity 0.4s;
}

.bottom:hover .glow {
    opacity: 1;
}

.bottom:hover .sparkle {
    opacity: 1;
}

.bottom:hover .liquid-top {
    stop-color: #ffe3f4;
}

.liquid-top {
    transition: stop-color 0.4s;
}

@keyframes rise {
    0% { cy: 98px; opacity: 0; }
    30% { opacity: 1; }
    100% { cy: 72px; opacity: 0; }
}

.bubbles circle {
    animation: rise 2s linear infinite;
}

.bubbles circle:nth-child(2) {
    animation-delay: -0.7s;
}

.bubbles circle:nth-child(3) {
    animation-delay: -1.3s;
}

@keyframes slosh {
    to { d: path("M30 68 Q45 76 60 68 T90 68 A31 31 0 1 1 30 68"); }
}

.liquid {
    animation: slosh 1.5s ease-in-out infinite alternate;
}

@keyframes beat {
    0% { scale: 1; }
    15% { scale: 1.25; }
    45% { scale: 1; }
}

.heart {
    transform-box: fill-box;
    transform-origin: center;
    animation: beat 1.2s ease-out infinite;
}
```

</details>

---

## Try it yourself

The sparkle appears when a player points at the strip, then just sits there. **Make it twinkle.** It should grow from half
its size to a bit more than its full size, `1.2`, and turn by an eighth of a circle at the same time. Then it goes back
again, and so on for ever. It still has to fade in and out as before.

You know everything except how to turn a shape. That's `rotate`, and an eighth of a circle is `rotate: 45deg`. *Deg* is
short for *degrees*.

<details>
<summary>Hint</summary>

You need three things: a script with a `from` and a `to`, a rule that plays it, and the two lines from step 7 that hold a
shape by its middle. The word that plays a script forwards and then backwards was in step 5.

</details>

<details>
<summary>Answer</summary>

Replace your first `.sparkle` rule, the one that isn't about `:hover`:

```css
.sparkle {
    opacity: 0;
    transition: opacity 0.4s;
    transform-box: fill-box;
    transform-origin: center;
    animation: twinkle 0.75s ease-in-out infinite alternate;
}
```

Then add the script at the end of the file:

```css
@keyframes twinkle {
    from { scale: 0.5; }
    to { scale: 1.2; rotate: 45deg; }
}
```

The sparkle twinkles all the time, but its `opacity` is `0` until a player points at the strip, so nobody sees it before
then.

**You should see:** point at the strip, and the star grows and shrinks beside the bottle's neck, turning as it does.

**If you don't:** if the star swings across the bottle, the two `transform-` lines are missing.

<p><img src="../../../images/svg/introduction/09-animate-it/answer-twinkle.webp" alt="Close to the glowing potion with the pointer on the strip. The gold star beside its neck grows and shrinks as it turns" width="430"></p>

</details>

---

## The files

This is the whole mod as it should be now, without the change from *Try it yourself*:
[09-animate-it](../../../examples/svg/introduction/09-animate-it/).
If something doesn't move, compare your `potion.svg` and `quest.css` with these. The mod's [README](../../../examples/svg/introduction/09-animate-it/README.md) says how to run it, and what hasn't been tested.

| File | What it does | Since the last lesson |
|---|---|---|
| [potion.svg](../../../examples/svg/introduction/09-animate-it/src/main/resources/assets/wolfquest/textures/gui/potion.svg) | is your drawing | **changed** |
| [quest.css](../../../examples/svg/introduction/09-animate-it/src/main/resources/assets/wolfquest/ui/styles/quest.css) | is the quest panel's stylesheet | **changed** |
| [QuestPage.java](../../../examples/svg/introduction/09-animate-it/src/main/java/com/example/wolfquest/QuestPage.java) | makes the quest panel | the same |
| [grid.svg](../../../examples/svg/introduction/09-animate-it/src/main/resources/assets/wolfquest/textures/gui/grid.svg) | is the numbered grid behind it | the same |
| [drawing.css](../../../examples/svg/introduction/09-animate-it/src/main/resources/assets/wolfquest/ui/styles/drawing.css) | is the drawing board's stylesheet | the same |
| [DrawingBoard.java](../../../examples/svg/introduction/09-animate-it/src/main/java/com/example/wolfquest/DrawingBoard.java) | sets up the drawing board | the same |
| [WolfQuestPlugin.java](../../../examples/svg/introduction/09-animate-it/src/main/java/com/example/wolfquest/WolfQuestPlugin.java) | adds both apps to the launcher | the same |
| [WolfQuest.java](../../../examples/svg/introduction/09-animate-it/src/main/java/com/example/wolfquest/WolfQuest.java) | sets up the quest's app | the same |
| [com.crystalgui.CrystalGuiPlugin](../../../examples/svg/introduction/09-animate-it/src/main/resources/META-INF/services/com.crystalgui.CrystalGuiPlugin) | tells CrystalGUI to use `WolfQuestPlugin` | the same |
| [mods.toml](../../../examples/svg/introduction/09-animate-it/src/main/resources/META-INF/mods.toml) | tells Forge about the mod | the same |
| [pack.mcmeta](../../../examples/svg/introduction/09-animate-it/src/main/resources/pack.mcmeta) | lets Minecraft load the mod's `assets` folder | the same |

The files that set up the project are the same as in the last lesson:
[build.gradle.kts](../../../examples/svg/introduction/09-animate-it/build.gradle.kts),
[settings.gradle.kts](../../../examples/svg/introduction/09-animate-it/settings.gradle.kts),
[gradle.properties](../../../examples/svg/introduction/09-animate-it/gradle.properties),
[gradlew](../../../examples/svg/introduction/09-animate-it/gradlew),
[gradlew.bat](../../../examples/svg/introduction/09-animate-it/gradlew.bat),
[gradle-wrapper.jar](../../../examples/svg/introduction/09-animate-it/gradle/wrapper/gradle-wrapper.jar),
[gradle-wrapper.properties](../../../examples/svg/introduction/09-animate-it/gradle/wrapper/gradle-wrapper.properties),
[.gitignore](../../../examples/svg/introduction/09-animate-it/.gitignore).

The *Try it yourself* answer is in its own
[quest.css](../../../examples/svg/introduction/try-it-yourself/09-animate-it/src/main/resources/assets/wolfquest/ui/styles/quest.css),
outside the mod.

---

## You can now

- **write an animation from nothing**: a script, and a rule that plays it
- **start copies at different times** with a negative delay
- **bend a path into another one** by animating `d`
- **grow and turn a shape on the spot**, wherever it is in the drawing

---

## Next

That's the end of these lessons, and a good potion to show a friend.

What you make next is up to you. A chart? A map to click? A spinner? [The core ideas of SVG](../core/README.md) has 22 more lessons, and you can open
them in any order. Not sure? Then start with [SVG and CSS: who decides what](../core/01-svg-and-css.md). You'll give one button four different looks, and never
again wonder why a colour won't change.

**Want icons for your own app today?** [Tool icons: play, pause, search, copy and delete](../guides/01-tool-icons.md) is the first of five guides that each draw a set you can use.

**You can read other people's drawings now, too.** [CrystalGUI's icons](../../css/reference/images/icons.md) shows all 185 that come with it, and
[Learn from real drawings](../core/README.md#learn-from-real-drawings) picks seven whose files are worth opening.

When you want to know everything one shape or one property can do, look it up in the
[SVG reference](../README.md#look-something-up).
