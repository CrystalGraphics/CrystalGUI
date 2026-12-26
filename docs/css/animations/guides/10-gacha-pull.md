---
title: "A gacha pull: a comet, a shadow, a burst, stars and ten cards"
description: Build a gacha pull like the ones in fantasy games, with a comet that gives the secret away, a shadow that fills in, light that bursts, stars that slam in and cards that catch fire.
sidebar_position: 10
kind: task
---

# A gacha pull: a comet, a shadow, a burst, stars and ten cards

<!-- remake: python tools/studio/studio.py take css/animations/guides/10-gacha-pull -->
<!-- remake: python tools/studio/studio.py take css/animations/guides/10-gacha-pull-fair -->

You press a button, a light falls out of the sky, and you hold your breath. Is it going to be gold? That's a **gacha pull**. A *gacha* is a prize machine in a game, and it's named after the machines in Japan that sell toys in capsules: you never know which one you'll get. Each go at it is a *pull*.

Without its animation, it's a line of text. *You got: 1 sword*, and they press *OK*. What a waste! You'll make the five things that turn that line into a moment nobody forgets.

**Ours is based on the wish screen of *Genshin Impact*,** where a comet falls and its colour tells you how lucky you've been. The world, the spirits and all the pictures are our own. In this game, you call into the sky, and something answers. So here, a pull is a *call*:

<p><img src="../../../../images/css/animations/guides/10-gacha-pull/film.webp" alt="A clip of ten calls. A banner shows Hrímgarð, a horned spirit of ice, above the clouds. Call ×10 is pressed, and a comet falls: blue, then gold, with a rainbow round it. It breaks into ten lights that dive past, and everything goes white. A sword and a spear come, then the wolf Úlfa, out of a black shadow. Skip is pressed, and a huge shadow stands in golden light. It turns into Hrímgarð, and five stars slam in. At the end, ten tall cards glide in one after another, and light flames up from their ends" width="1000"></p>

**What the five have in common is a shape.** You wait, you get a hint, it bursts, and then it's quiet enough to look at what you've got. Take out any of the four, and it falls flat:

<p><img src="../../../../images/css/animations/guides/10-gacha-pull/shape.webp" alt="A drawing of excitement over time. The line rises slowly during the wait, faster during the hint, shoots up at the burst, and comes down gently during the rest. Under it: a comet falls, it turns gold, the shadow lights up, and the name and its stars" width="1000"></p>

| | What | Its part |
|---|---|---|
| 1 | [A comet that gives it away](#a-comet-that-gives-it-away) | the hint: its colour says how good it's going to be |
| 2 | [A shadow first](#a-shadow-first) | the wait: you know that it's there, and not what it is |
| 3 | [Two bursts](#two-bursts) | the burst |
| 4 | [Stars that slam in](#stars-that-slam-in) | the last hits, one after another |
| 5 | [Cards that catch fire](#cards-that-catch-fire) | the rest: everything you've got, for as long as you like |

> **This game gives its calls away.** The same tricks are used to sell people chances for real money, and there they do harm. If your game has prizes, let people win them by playing, and tell them what the chances are.

---

## What you need

- **[Lesson 5: Keyframes](../core/05-keyframes.md) and [Lesson 7: Numbers and gradients](../core/07-numbers-and-gradients.md).** [Lesson 6: Timing](../core/06-timing.md) helps with the stars and the cards.
- **A fresh copy of [this guide's mod](../../../../examples/css/animations/guides/10-gacha-pull/),** open in the game. Copy the whole folder to a new place, start the game from there, and open *The Bay Calls* from the launcher.
- **`src/main/resources/assets/mymod/ui/styles/calls.css`, open in your editor.** It's empty, and everything on this page goes in there, one rule after another.

**It works from start to end already.** Press *Call ×1*, and wait. A blue star hangs in the sky, a sword is there, and a press takes you back. Hardly anything moves, and nothing's exciting.

**The first call brings a sword, the second a wolf, and the third brings Hrímgarð himself.** Then it starts again. So three calls show you everything that you've made, and *Skip* takes you through quickly.

### Paintings with dials

How do you get a sky like that out of CSS? You don't. The sky, the comet and the bursts are **materials**: small programs that paint on the graphics card. They're in the mod, and they're finished. What they need is somebody who *plays* them.

Each one has **dials**. The comet has one for its colour, and it's called `_Gold`. At `0` the comet's blue, and at `1` it's gold. The rainbow has a dial, and so does the explosion:

<p><img src="../../../../images/css/animations/guides/10-gacha-pull/dials.webp" alt="The same comet six times. Blue. Halfway to gold. Gold. Gold with a small rainbow. With a large rainbow and a bigger star. And half gone in a white and yellow explosion" width="1000"></p>

`bay.css`, where all the looks are, connects each dial to a variable:

```css
.comet {
    background: material(mymod:comet, _Age var(--age, 0), _Gold var(--gold, 0), _Flare var(--flare, 0.8),
        _Ring var(--ring, 0), _Burst var(--burst, 0), _Violet var(--violet, 0));
}
```

Read it as *paint the comet, and set its dial `_Gold` to whatever `--gold` is*. The `0` after the comma is for when nobody has set it.

**So your whole job is to turn numbers.** You can do that already: it's what keyframes are for. And you never have to read the programs. If you'd like to write one some day, [material() in the reference](../../reference/images/image-values.md#material) starts from nothing.

**The Java says how far we are, with a class on the page:** `calling`, then `falling` and `plunging` if there are ten, then `revealing`, and `ended`. The prize on the stage gets `shown` when its shadow has lasted long enough, and `tier3`, `tier4` or `tier5` for its stars.

---

## A comet that gives it away

A star that hangs in the sky isn't a comet. It has to *arrive*:

```css
.calling .comet {
    animation: whip 0.55s cubic-bezier(0.12, 0.75, 0.2, 1) 0.3s backwards;
}

@keyframes whip {
    from {
        scale: 7;
        translate: 260px 420px;
    }
}
```

It starts seven times as large, down on the right. So it seems to come from behind you and to shoot past your shoulder. The curve is very fast at first, and then it has all the time in the world.

**You should see:** press *Call ×1*, and it whips past you and into the sky.

**If you don't:** if a blue star is there for a moment before it comes, look for `backwards`.

**It leaves things behind.** Its splinters and sparks need to know how long it's been there, in seconds. That's the dial `_Age`, so count for it. `--age` has to glide from `0` to `2.3`, and a variable only glides if you've said that it's a number:

```css
@property --age {
    syntax: "<number>";
    inherits: true;
    initial-value: 0;
}

.calling {
    animation: age 2.3s linear 0.3s forwards;
}

@keyframes age {
    from { --age: 0; }
    to { --age: 2.3; }
}
```

**`linear`** matters here. A clock doesn't speed up or slow down.

**Most of the other numbers on this page have their `@property` already, in `bay.css`,** because eleven more of them would only be typing. You'll write the ones that you'd miss the most.

**You should see:** bright splinters fly past you, and small embers trail behind the comet.

### It turns

Here's the best part of the whole page, and it's one number. The comet's blue for the first third of its way. That's the wait. Then it turns to its real colour:

```css
@property --gold {
    syntax: "<number>";
    inherits: true;
    initial-value: 0;
}

@keyframes turn-gold {
    0%, 33% { --gold: 0; }
    44% { --gold: calc(var(--best) * 0.75); }
    52%, 100% { --gold: var(--best); }
}
```

**`--best` comes from `bay.css`.** It's `1` if there's a 4-star or a 5-star in what you're about to get, and `0` if there isn't. So for a sword, `--gold` goes from `0` to `0`, and the comet stays blue. (For a 4-star, `bay.css` turns another dial that makes violet of the gold.)

While it turns, its star gets larger and a rainbow opens round it. Those are two more dials, `_Flare` and `_Ring`, so here are two more numbers:

```css
@keyframes flare {
    0% { --flare: 0.7; }
    33% { --flare: 0.95; }
    44% {
        --flare: 0.8;
        --ring: 0;
        animation-timing-function: cubic-bezier(0.1, 0.7, 0.4, 1);
    }
    52% {
        --flare: 0.86;
        --ring: calc(var(--best) * 0.77);
    }
    86% {
        --flare: 1.6;
        --ring: calc(var(--best) * 1.03);
        animation-timing-function: ease-in;
    }
    97%, 100% {
        --flare: 2;
        --ring: calc(var(--best) * 1.06);
    }
}
```

Look at the star, from `33%` to `44%`: it gets a bit *smaller*. It draws a breath. And then the rainbow snaps open in less than a fifth of a second.

Three animations run on the page now, all with the same clock. Change the rule from before, so that it names all three:

```css
.calling {
    animation:
        age 2.3s linear 0.3s forwards,
        turn-gold 2.3s linear 0.3s forwards,
        flare 2.3s linear 0.3s forwards;
}
```

<p><img src="../../../../images/css/animations/guides/10-gacha-pull/comets.webp" alt="A clip of three comets that fall at the same time. All three are blue at first. Then the first stays blue, the second turns violet and the third gold, and a rainbow opens round the last two" width="1000"></p>

**You should see:** call three times. The first comet stays blue. The second turns violet, and the third turns gold.

**If you don't:** if it changes its colour in one jump, `--gold` has no `@property`. If it never does, look for a comma between the three animations.

**That's the whole secret of a hint.** All three look the same at first, so everybody hopes. After two calls, people know what gold means. From then on, the best moment isn't seeing Hrímgarð. It's seeing the *gold*, and not knowing yet.

### The sky goes with it

The comet moves, and the world stands still. Let the horizon tip over, as if you'd turned your head to follow it, and put the comet's light on the clouds. At the end, it breaks:

```css
@keyframes lean {
    from {
        --tilt: -0.05;
        --sunk: 1;
    }
    to {
        --tilt: 0.125;
        --sunk: 0;
    }
}

@keyframes light-up {
    0% {
        --lit: 0;
        --glow: #8fd0ff;
    }
    33% {
        --lit: 0.25;
        --glow: #a9a8ff;
    }
    52% {
        --lit: 0.35;
        --glow: #ffb98f;
    }
    86%, 100% {
        --lit: 0.6;
        --glow: #ffb98f;
    }
}

@keyframes burst {
    0%, 86% {
        --burst: 0;
        animation-timing-function: ease-in;
    }
    97%, 100% { --burst: 1; }
}
```

- **`--tilt`** is how far the horizon leans, and **`--sunk`** is how far the clouds have dropped out of the picture. They rise while it leans.
- **`--lit`** is how strong the light on the clouds is, and **`--glow`** is its colour. A colour glides too, if its `@property` says that it's a `<color>`.
- **`--burst`** does nothing for `86%` of the time. Then it's over in a quarter of a second.

And here's the whole list, with those three at its end:

```css
.calling {
    animation:
        age 2.3s linear 0.3s forwards,
        turn-gold 2.3s linear 0.3s forwards,
        flare 2.3s linear 0.3s forwards,
        lean 2.3s cubic-bezier(0.15, 0.7, 0.3, 1) 0.3s forwards,
        light-up 2.3s linear 0.3s forwards,
        burst 2.3s linear 0.3s forwards;
}
```

`lean` is the only one with a curve. Your head doesn't turn like a clock.

**You should see:** the whole sky leans into it, the clouds catch the light, and it ends in a flash.

The flash stops rather suddenly, because the next thing is there at once. The mod has a white layer over everything. Let it fade away when the first prize comes:

```css
.revealing .white {
    animation: clear 0.42s ease-out;
}

@keyframes clear {
    from { opacity: 1; }
}
```

### Ten of them

For *Call ×10*, there are two more paintings: one where the comet splits up, and one where you dive through the clouds with all ten. Each has a dial that says how far it is. You know how this goes:

```css
.falling .fall {
    animation: split 1.75s linear forwards;
}

@keyframes split {
    0% {
        --split: 0;
        --white: 1;
        animation-timing-function: ease-in;
    }
    9% {
        --split: 0.03;
        --white: 0.92;
        animation-timing-function: ease-out;
    }
    27% {
        --split: 0.42;
        --white: 0;
        animation-timing-function: cubic-bezier(0.2, 0.7, 0.2, 1);
    }
    60% { --split: 1; }
    100% {
        --split: 1.12;
        --white: 0;
    }
}

.plunging .plunge {
    animation: dive 2.12s linear forwards;
}

@keyframes dive {
    from { --dive: 0; }
    to { --dive: 2.12; }
}

.plunging .floor {
    animation: sink 1.7s ease-in forwards;
}

@keyframes sink {
    to { translate: 0 210px; }
}
```

- **`--split`** pulls the ten lights apart. They're quick at first, and never quite stop: from `60%` on, they still drift a little, up to `1.12`.
- **`--white`** is what's left of the flash.
- **`--dive`** counts seconds again, and the painting knows who comes past when. **The best one comes last.** Below, the clouds sink out of the way.

<p><img src="../../../../images/css/animations/guides/10-gacha-pull/ten.webp" alt="Six moments after the flash. One golden light in white mist. Blue and violet ones come out of it. All ten fly side by side over the clouds. Blue lights dive straight down past us. A golden one comes from the top. It's huge, and the picture turns white" width="1000"></p>

**You should see:** press *Call ×10*. It breaks, ten lights fly beside each other, and then everything falls.

> **Change it:** call from the wolf's tab at the top. The best thing there is a 4-star, so the comet turns violet. And now let *every* comet turn gold: write `1` instead of `var(--best)`. It looks great, and after five calls it means nothing. A hint has to be true.

---

## A shadow first

The white fades, and there's the sword. It's too soon! Nobody has had a chance to guess. So show its shadow first.

You don't need a second picture for that. **`brightness(0)`** takes all the light out of the one you've got, and what's left is its outline in black:

```css
.figure {
    filter: brightness(0);
    animation: land 0.3s cubic-bezier(0.05, 0.75, 0.25, 1), breath 3s linear 0.3s;
}

@keyframes land {
    from { scale: 3.4; }
}

@keyframes breath {
    from { scale: 1; }
    to { scale: 1.035; }
}
```

- **`land`** drops it in: more than three times as large, and at its place in `0.3s`.
- **`breath`** starts when it's landed, and makes it grow by a tiny bit for as long as it's there. You hardly notice it, and you'd miss it. Nothing that's alive stands perfectly still.

**You should see:** a black sword lands, and it stays black.

A second later, the Java says `shown`. Give it its light back:

```css
.shown .figure {
    filter: brightness(1.05);
    transition: filter 0.09s linear 0.09s, translate 0.3s ease-out;
    animation: kick 0.45s cubic-bezier(0.1, 0.8, 0.2, 1) 0.1s;
}

@keyframes kick {
    from { scale: 1.1; }
}
```

- **`0.09s`** is five or six frames. It has to be quick, because a slow one looks like somebody turning up a lamp.
- **`kick`** makes it jump towards you by a tenth, and settle.
- **`translate`** is in the list because the picture follows your pointer a little, and that's in `bay.css`. Leave it out, and it follows in jerks.

<p><img src="../../../../images/css/animations/guides/10-gacha-pull/shadow.webp" alt="A clip of the wolf in front of a dark room. Her black shadow drops in from much larger, and stays for a second. Then she's there in all her violet colours, a bit larger, and settles" width="1000"></p>

**You should see:** call twice. *Something with ears...* It's a wolf!

**If you don't:** if it lands in full colour, look at `filter` in the first rule. If it stays black for good, the dot of `.shown` is missing.

**The better it is, the longer it stays a shadow.** The Java waits `1.1s` for a sword, `1.35s` for the wolf and `2.35s` for Hrímgarð. People feel that. When it takes too long, they start to grin.

> **Change it:** leave a trace of colour in the dark, with `filter: brightness(0) drop-shadow(0 0 3px var(--light, white))`. `--light` is blue, violet or gold, as good as the prize is, so now there's a rim of light that gives a bit more away.

---

## Two bursts

Behind the shadow, there's a dark hall. That's a painting as well, and it's the largest one here. It has two bursts in it, and each has a clock of its own: `_First` and `_Second` are the seconds since it went off.

<p><img src="../../../../images/css/animations/guides/10-gacha-pull/bursts.webp" alt="Six pictures of the room behind the wolf, without her. The first burst after 0.1 seconds: a violet flash. After 0.4: petals of ice close in from all sides. After 1.2: they're a tight ring, with light behind it. The second burst after 0.05 seconds: white spikes shoot out. After 0.3: they've gone past us, and the flower has sprung open. After 1.5: it's open and still" width="1000"></p>

The first goes off when the shadow lands, and the second when it turns into somebody. Before they've started, both are at `-1`, and that's *not yet*:

```css
@property --first {
    syntax: "<number>";
    inherits: true;
    initial-value: -1;
}

@property --second {
    syntax: "<number>";
    inherits: true;
    initial-value: -1;
}

.stage .backdrop {
    animation: first 6s linear 0.12s forwards;
}

@keyframes first {
    from { --first: 0; }
    to { --first: 6; }
}

.stage.shown {
    animation: second 3.1s linear forwards;
}

@keyframes second {
    from { --second: -0.1; }
    to { --second: 3; }
}
```

- **`0.12s`** is when the shadow's nearly down. It hits, and *that's* what makes the burst.
- **`second` runs on the whole stage,** and not only on the painting behind. There's another one in front of the picture, with spikes that fly out past you, and it reads the same clock.
- **It starts at `-0.1`.** In that tenth of a second, the painting in front goes white. Under it, the shadow gets its colours, and nobody sees how.

<p><img src="../../../../images/css/animations/guides/10-gacha-pull/tiers.webp" alt="A clip of three reveals at the same time. A sword in blue: shards fly out, then white paint splashes behind it. The wolf in violet: petals of ice close round her shadow, and spring open into a flower. Hrímgarð in gold: everything's black, then long rays of light stand behind his shadow, and fire bursts out when he's there" width="1000"></p>

**You should see:** three calls, three kinds of burst. Blue shards for the sword, a flower of ice for the wolf, and fire for Hrímgarð. It's the same painting each time. `bay.css` gives it other colours for each tier, and turns the flower and the fire on and off.

**If you don't:** if the room stays dark, look for `.stage .backdrop`. If the burst is there and doesn't move, `--first` has no `@property`.

### Make him wait

Hrímgarð is the rarest of them all. He gets something that nobody else does: at first, there's *nothing*. The room goes black for a third of a second. When it lifts, he's standing there:

```css
.tier5 .black {
    animation: lift 0.68s linear;
}

@keyframes lift {
    0%, 44% { opacity: 1; }
    78% { opacity: 0.62; }
    100% { opacity: 0; }
}

.tier5 .backdrop {
    animation-delay: 0.58s;
}

.tier5:not(.shown) .figure {
    animation-delay: 0.26s, 0.56s;
    animation-fill-mode: backwards;
}
```

The black is a layer over everything. The other two rules only make the burst and the shadow wait for it. **`:not(.shown)`** is there because the shadow's wait mustn't become the wait for his colours as well.

And when he's there, the ground shakes:

```css
.tier5.shown {
    animation: second 3.1s linear forwards, shake 0.13s linear 0.1s 4;
}

@keyframes shake {
    20% { translate: -5px 4px; }
    45% { translate: 4px -3px; }
    70% { translate: -2px 1px; }
}
```

**`second` is in there again.** This rule replaces the whole `animation` of `.stage.shown`, so whatever you still want has to be written down once more. **The `4`** is how often it shakes.

**You should see:** the third call. Black. Then a glow, two horns, and *boom*.

> **Change it:** a burst that's under water. Slow both clocks down: `12s` instead of `6s`, and `6.2s` instead of `3.1s`. Everything's the same, and it weighs a ton.

---

## Stars that slam in

The name's been there from the start, and gives everything away. It has to wait for `shown`. There's a dark patch under it too, so that you can read it on any picture:

```css
.name-plate, .name-veil {
    opacity: 0;
}

.shown .name-plate, .shown .name-veil {
    opacity: 1;
}

.shown .name-veil {
    transition: opacity 0.5s;
}

.shown .name-plate {
    animation: slide 0.45s ease-out 0.18s backwards;
}

@keyframes slide {
    from {
        translate: 26px 0;
        opacity: 0;
    }
}
```

**You should see:** first the picture, and then the name slides in beside it.

And now the stars. They don't fade in. They're *thrown* at the screen:

```css
.shown .star {
    animation: slam 0.32s cubic-bezier(0.5, 0, 0.9, 0.6) backwards;
    animation-delay: calc(0.62s + (sibling-index() - 1) * 0.09s);
}

@keyframes slam {
    from {
        scale: 4.5;
        opacity: 0;
    }
}
```

- **The curve is the trick.** Nearly everything on these pages starts fast and ends gently. This one gets faster and faster, and stops dead. That's how a stamp comes down.
- **`sibling-index()`** is a star's place in its row, from `1`. So the first comes after `0.62s`, the second `0.09s` later, and so on. The name's been read by then.

<p><img src="../../../../images/css/animations/guides/10-gacha-pull/stars.webp" alt="Four moments beside Hrímgarð's name. The name, and no stars. One star, and a second one that's huge and see-through. Three stars, and a fourth on its way. All five" width="1000"></p>

**You should see:** *tack, tack, tack.*

**If you don't:** if they all come at once, look at the brackets in `calc()`. If they're there first and *then* slam, `backwards` is missing.

For a 5-star, take your time. Each one's worth hearing:

```css
.tier5.shown .star {
    animation-delay: calc(0.7s + (sibling-index() - 1) * 0.17s);
}
```

**Everybody counts along.** After three, a sword would be done. *Four...* and *five!* For half a second, they're finding out again.

The snowflake beside the name has its own little entrance:

```css
.shown .name-plate .frost {
    animation: turn-in 0.3s ease-out 0.5s backwards;
}

@keyframes turn-in {
    from {
        scale: 1.7;
        opacity: 0;
    }
}
```

> **Change it:** turn the curve round, to `cubic-bezier(0.1, 0.4, 0.5, 1)`. The stars land like feathers now. It isn't wrong. It's a different game.

---

## Cards that catch fire

After the tenth, they're all there in a row, and that's where people sit back and look. Press *Call ×10*, and then *Skip* twice. They stand there like a shop window. Let them come in, one after another:

```css
.card {
    animation: glide-in 0.72s cubic-bezier(0.1, 0.62, 0.22, 1) backwards;
    animation-delay: var(--turn, 0s);
}

@keyframes glide-in {
    from { translate: 205px 0; }
}
```

**`--turn`** is each card's wait, and it comes from the Java (the `0s` is for a card that has none): `0.2s` for the first, and about a tenth of a second more for every next one. The best are first.

**You should see:** they glide in from the right, and each has nearly stopped when the next one sets off. But they come out of nowhere, in one piece.

So let them turn solid on the way, like a ghost that walks out of the fog:

```css
.card > .shape, .card > .frame, .card > .stars, .card > .new {
    animation: solid 0.21s linear backwards;
    animation-delay: calc(var(--turn, 0s) + 0.035s);
}

@keyframes solid {
    0% { opacity: 0; }
    30% { opacity: 0.16; }
    60% { opacity: 0.62; }
    100% { opacity: 1; }
}
```

**Why isn't it on `.card` itself?** Because two more things live in a card, and they mustn't fade with it. The first is a **seed**: a tiny gem of light, with two wisps that curl round it. For a blink, there's only the gem. Then the card appears round it.

```css
.seed {
    animation: sprout 0.3s linear;
    animation-delay: var(--turn, 0s);
}

@keyframes sprout {
    from {
        --grow: 0;
        opacity: 1;
    }
    to {
        --grow: 1;
        opacity: 1;
    }
}
```

`--grow` turns the seed's dial from a spark to nothing. **Its `opacity` is `1` in both stops,** and `0` in `bay.css`. So it can only be seen while the animation runs, and there's nothing to clean up.

**You should see:** a spark, and a card that grows solid around it, ten times.

The second thing is the light. It flames up from both ends of a card, and it's burning at full strength already. A fire doesn't start like that. It catches, flares up, and settles:

```css
@property --burn {
    syntax: "<number>";
    inherits: true;
    initial-value: 1;
}

.flame {
    animation: catch-fire 1.05s linear backwards;
    animation-delay: calc(var(--turn, 0s) + 0.2s);
}

@keyframes catch-fire {
    0% {
        --burn: 0;
        animation-timing-function: cubic-bezier(0.45, 0, 0.4, 1);
    }
    48% {
        --burn: 1.32;
        animation-timing-function: cubic-bezier(0.4, 0, 0.5, 1);
    }
    100% { --burn: 1; }
}
```

**It goes to `1.32` first,** a third more than it needs. And it catches while the card's still gliding, `0.2s` after it set off.

<p><img src="../../../../images/css/animations/guides/10-gacha-pull/card.webp" alt="Six moments of the golden card. A tiny gem and two wisps. A faint card round it, further to the left. The card's solid. Short flames at its ends. Tall flames, higher than at the end. And calm ones" width="1000"></p>

<p><img src="../../../../images/css/animations/guides/10-gacha-pull/cards.webp" alt="A clip of all ten cards. They glide in from the right, one after another. Each starts as a spark, turns solid, and light flames up from its two ends: gold, violet, violet, and seven times blue" width="1000"></p>

**You should see:** ten cards, and a wave of fire that runs through them from left to right.

**If you don't:** if the flames jump from nothing to full, and then to a bit less, `--burn` has no `@property`. It's the easiest line on this page to forget.

> **Change it:** save the best for last. In `CallsPage.java`, find `results()`, and let its first loop count up instead of down: `for (int stars = 3; stars <= 5; stars++)`. Which one's better? Ask somebody who hasn't seen either.

---

## Wait, it can do that?

The first time, all of this is wonderful. The twentieth time, it's twenty seconds in somebody's way. So there's *Skip*, from the first moment on. But press it during ten calls, and look closely: **it never skips a 5-star.**

```java
    /** Straight to the end, but never past a 5-star. */
    private void skip() {
        forget();
        for (int i = at + 1; i < drawn.length; i++) {
            if (drawn[i].stars == 5 || drawn.length == 1) {
                at = i - 1;
                stage.addClass("shown");
                reveal();
                return;
            }
        }
        finish();
    }
```

**`drawn`** is what they've won, and **`at`** is which one we're at. The loop looks through everything that's still to come. If there's a 5-star, it goes right to it, and otherwise to the end.

So somebody who's in a hurry presses *Skip*, expects their ten cards, and the room goes black. Nobody's ever been angry about that.

---

## What it costs

Full-screen paintings sound expensive, so it's fair to ask. This is about how long the graphics card worked on one frame, in a window of 1500 by 845 pixels, on a fast card (an RTX 4070 SUPER):

| What's on the screen | For each frame |
|---|---|
| the banner, in front of the sky | about `1ms` |
| the comet | about `1.5ms` |
| ten lights, and the dive | about `4ms` |
| a shadow, and both of its bursts | about `2ms` |
| all ten cards, on fire | about `8ms` |

At 60 frames in a second, each one has `16.7ms`, and a slower card needs several times as long.

**The little cards cost more than the whole sky.** The sky is one painting. But every shape that's cut out, every glow and every shadow with a blur is a picture of its own, and a card has several of them. With ten cards, that adds up. So if your players have older computers, that's the screen to try first.

---

## Use them in your own app

- **As big as the reason.** A comet for the first finished course: yes. A comet for each saved file: people will hate you by Tuesday.
- **Decide first, and then show it.** In `call(...)`, the Java knows all ten before anything moves. If the window's closed in the middle, nothing's lost.
- **The shadow, the stars and the name need no material.** Copy their rules, and use any picture with a see-through background.
- **Taking a painting with you** is copying files: the comet's are `materials/comet.yaml`, `shaders/ui/comet.shader` and `shaders/lib/tiers.glsl`. Write your mod's id for `mymod` inside them, and in your `material(...)`.
- **It isn't only for games.** A finished course, the last task of a week, a goal that somebody saved up for: they've earned it too.

All of it is in the [finished mod](../../../../examples/css/animations/guides/10-gacha-pull-finished/).

---

## Five more, from a summer fair

**None of these needs a material.** They're from a prize stand at a fair, where you spin a wheel, tear open a pack of stickers, and an album levels up. It's [a mod of its own](../../../../examples/css/animations/guides/10-gacha-pull-fair/), and it's finished: open *Summer Fair* from its launcher, and take from `fair.css` and `StandPage.java` what you like.

<p><img src="../../../../images/css/animations/guides/10-gacha-pull-fair/opening.webp" alt="A clip of a prize stand under a red and white awning. A wheel with eight prizes spins, slower and slower, while its pointer clicks over the pegs, and it stops at Sticker pack. A red pack appears. The pointer tears along its top, and golden light comes out. Three stickers fly out, face down. The first is a goose, the second is ice cream. The third is a golden crab: light turns behind it, confetti flies from both corners, the album's bar fills up and starts again, and its badge goes from 4 to 5" width="1000"></p>

### Turning light

Two sets of rays behind a prize, which turn against each other. **One set is a wheel. Two are light:** they get brighter and weaker where they cross.

<p><img src="../../../../images/css/animations/guides/10-gacha-pull-fair/rays.webp" alt="Four pictures of a golden crab. Hard rays in a square behind it. The same rays, fading towards the outside. Golden rays as well, between the white ones. And a clip's worth later: both have turned, against each other" width="1000"></p>

<details>
<summary>The code of the turning light</summary>

It's two elements behind the prize, `box("rays")` and `box("rays two")`.

```css
.rare .rays {
    display: flex;
    position: absolute;
    left: -145px;
    top: -128px;
    width: 400px;
    height: 400px;
    background: repeating-conic-gradient(#fff6c200 0deg 12deg, #ffffffb3 18deg 20deg, #fff6c200 26deg 40deg);
    mask: radial-gradient(circle, #000000 25%, #00000000 68%);
    animation: turn 24s linear infinite;
    pointer-events: none;
}

.rare .rays.two {
    background: repeating-conic-gradient(#ffc93c00 0deg 6deg, #ff9f1cb3 14deg 16deg, #ffc93c00 24deg 30deg);
    animation: turn 17s linear infinite reverse;
}

@keyframes turn {
    to {
        rotate: 360deg;
    }
}
```

- **`repeating-conic-gradient`** paints rays round a point. Read it as the degrees of a circle: nothing until `12deg`, white at `18deg` to `20deg`, and nothing again from `26deg`. At `40deg`, it starts from the beginning, so there are nine rays.
- **The `mask`** lets them fade towards the outside. Without it, light ends in a square.

</details>

### A wheel that slows down

It's decided before it starts to turn. The Java picks the prize, and works out where the wheel has to stop. **The curve is everything here:** the third wheel is fast at once, and then it crawls. *One more... no, one more...* That's where people hold their breath.

<p><img src="../../../../images/css/animations/guides/10-gacha-pull-fair/curves.webp" alt="A clip of three small wheels that start together, turn five times and stop at the same prize after five seconds. The first turns evenly and stops dead. The second slows down gently. The third starts very fast, and then crawls for the last two seconds, from one peg to the next" width="1000"></p>

<details>
<summary>The code of the wheel</summary>

```java
int prize = 4;                                                    // or whatever your game says
double middle = (prize + 0.5) / PRIZES.length;
turning.setVariable("--at", "" + (6 - middle + 0.035));
```

**`--at` is in whole turns.** Prize number `4` of eight has its middle a bit past half way round. So the wheel turns five times, and then the rest. The `0.035` is there so that it doesn't stop exactly in the middle. No real wheel does.

```css
@property --at {
    syntax: "<number>";
    inherits: true;
    initial-value: 0;
}

.turning {
    rotate: calc(var(--at, 0) * 360deg);
}

.spinning .turning {
    transition: --at 5s cubic-bezier(0.12, 0.7, 0.12, 1);
}

.hand {
    rotate: calc(max(0, mod(var(--at, 0) * 8, 1) * 4 - 3) * -26deg);
}
```

The last rule is the pointer that flaps over the pegs. There's a peg every eighth of a turn, so `--at` times `8` counts them, and **`mod(…, 1)`** is how far it is from one peg to the next. For the first three quarters of the way, `mod × 4 - 3` is below `0`, and `max` makes `0` of that: the pointer hangs down. In the last quarter, the peg pushes it aside, and then it snaps back. It's never out of step, because it reads the same number as the wheel.

**A press skips it,** with one line of Java. `getAnimations(true)` is every animation and transition on the element and inside it, and `finish()` puts each one at its end:

```java
turning.getAnimations(true).forEach(Animation::finish);
```

</details>

### A pack that tears

You aren't watching this one. You're doing it: it follows your pointer, stops when you stop, and closes when you let go. The golden light is the hint. For an ordinary pack, make it white.

<p><img src="../../../../images/css/animations/guides/10-gacha-pull-fair/tear.webp" alt="Four pictures of the red pack. Closed. Torn a third of the way: the strip tilts up at the left, and there's some golden light. Torn two thirds: more light. Nearly open: golden light along the whole top" width="620"></p>

<details>
<summary>The code of the pack</summary>

The Java follows the pointer along the top, and says how far it is in `--tear`, from `0` to `1`. The top of the pack is there twice, as `.strip` and as `.flap`.

```css
.strip {
    clip-path: inset(0 0 186px calc(var(--tear, 0) * 100%));
}

.flap {
    display: flex;
    clip-path: inset(0 calc(100% - var(--tear, 0) * 100%) 186px 0);
    transform-origin: calc(var(--tear, 0) * 100%) 34px;
    rotate: calc(var(--tear, 0) * 24deg);
}

.glow {
    display: flex;
    position: absolute;
    left: -30px;
    top: -86px;
    width: 220px;
    height: 125px;
    background: radial-gradient(ellipse at 50% 100%, #fff3b0, #ffc93ccc 35%, #ffc93c00 70%);
    mask: linear-gradient(90deg, #000000 calc(var(--tear, 0) * 100% - 15%), #00000000 calc(var(--tear, 0) * 100%));
}
```

- **`.strip`** is the part that's still closed. `inset` cuts from the top, the right, the bottom and the left, so more and more goes from its left. The `186px` is everything below the strip.
- **`.flap`** shows exactly the part that `.strip` doesn't, and tilts it. **`transform-origin`** is the point that it turns round. That's where the tear is, so it moves along with your pointer.
- **`.glow`** only comes out where the pack's open. It's a `mask` and not a cut, because light has no hard edge.

</details>

### A level-up

The bar has to fill up, *spill over*, and go on from the start. That's one animation, with a jump in the middle that nobody may see.

<p><img src="../../../../images/css/animations/guides/10-gacha-pull-fair/level.webp" alt="Five moments of the album's bar. 70 percent full, with a 4. Nearly full. Empty, with a big red badge that says 5. A bit full again. 30 percent full, and the badge is dark and small, with its 5" width="620"></p>

<details>
<summary>The code of the level-up</summary>

```css
.party .full {
    animation: level-up 1.8s ease-in-out forwards;
}

@keyframes level-up {
    45% {
        scale: 1 1;
        animation-timing-function: step-end;
    }

    50% {
        scale: 0 1;
        animation-timing-function: ease-out;
    }

    to {
        scale: 0.3 1;
    }
}

.party .badge {
    animation: pop 0.45s ease-out 0.82s;
}

@keyframes pop {
    40% {
        scale: 1.6;
        background: #f25f4c;
    }
}

.level {
    transition: opacity 0.01s 0.85s;
}
```

- **`step-end`** in a stop is about the way to the *next* one: stay here, and then jump. So it's full for a moment, and then it's empty. From `50%`, it grows to what was left over.
- **The bar's full at `45%` of `1.8s`,** which is `0.81s`. That's when the badge pops, so the bar seems to *make* it jump.
- **Both numbers lie on top of each other,** and the class `party` swaps which one can be seen. The `0.85s` is the wait, so it's swapped while the badge is growing.

</details>

### Confetti

60 pieces, and each one flies its own way. CSS can't do that alone, but the Java can give each piece animations of its own.

<p><img src="../../../../images/css/animations/guides/10-gacha-pull-fair/path.webp" alt="A drawing of one piece of confetti and its way. It starts in the lower left corner, rises steeply, hangs at the top, and falls. Dots mark where it is every tenth of its time: far apart at first, close together at the top, and far apart again on the way down" width="640"></p>

<details>
<summary>The code of the confetti</summary>

```java
    private void confetti() {
        for (int i = 0; i < 60; i++) {
            boolean left = i % 2 == 0;
            UIElement piece = box(left ? "piece left" : "piece right");
            piece.setVariable("--colour", COLOURS[i % COLOURS.length]);
            sky.append(piece);

            double across = (left ? 1 : -1) * (60 + random.nextDouble() * 430);
            EffectTiming time = EffectTiming.of(1900 + random.nextDouble() * 1100).fill(EffectTiming.Fill.FORWARDS);
            piece.animate(Arrays.asList(Keyframe.at(1).set("translate", across + "px 0")),
                    time.easing("cubic-bezier(0.1, 0.8, 0.4, 1)"));

            double up = 250 + random.nextDouble() * 240;
            piece.animate(Arrays.asList(
                    Keyframe.at(0.35).set("translate", "0 " + -up + "px").easing("ease-in").composite(Composite.ADD),
                    Keyframe.at(1).set("translate", "0 120px").composite(Composite.ADD)),
                    time.easing("ease-out"));

            piece.animate(Arrays.asList(Keyframe.at(1).set("rotate", "1 0.4 0.2 " + (720 + random.nextInt(900)) + "deg")), time)
                    .onFinish.connect(done -> piece.removeSelf());
        }
    }
```

- **Sideways and up are two animations,** because they're two different movements. Sideways, a piece only gets slower. Up, it slows down, hangs in the air at `0.35`, and comes down faster and faster.
- **`Composite.ADD`** adds the second one to the first. Both set `translate`, and usually the last one wins.
- **`rotate` with four values** turns it round a crooked line in space. So you see its front, its thin edge and its back, and it flickers.
- **`onFinish`** takes each piece away when it's done.
- **The element they're in needs `pointer-events: none`.** Otherwise nothing under it can be pressed.

</details>

---

## And six small ones

<p><img src="../../../../images/css/animations/guides/10-gacha-pull-fair/more.webp" alt="A clip of six more. A crate whose lid rattles and then flies off, with light under it. A grey card that's scratched away in stripes, with a star under it. A medal on a ribbon that swings into place. A red curtain that opens to both sides. Three cups that change places. A firework that rises and bursts into a ring of sparks" width="1000"></p>

<details>
<summary>The code of these six</summary>

Each one is its elements, written as this guide's Java makes them, and then its rules.

**crate**. It rattles, waits, rattles harder, and then the lid's gone.

```java
box("crate", box("inner-light"), box("crate-box"), box("lid"))
```

```css
.crate {
    width: 84px;
    height: 70px;
}

.crate-box, .lid, .inner-light {
    position: absolute;
    left: 0;
    width: 84px;
}

.crate-box {
    top: 18px;
    height: 52px;
    background: repeating-linear-gradient(#a86a3a 0 11px, #7a4a2c 11px 13px);
}

.lid {
    left: -4px;
    top: 6px;
    width: 92px;
    height: 13px;
    background: #7a4a2c;
    animation: rattle 3.6s linear infinite;
}

.inner-light {
    top: -34px;
    height: 56px;
    background: radial-gradient(ellipse at 50% 100%, #fff3b0, #ffc93c00 70%);
    animation: come-on 3.6s linear infinite;
}

@keyframes rattle {
    0%, 12%, 24%, 32%, 52% {
        rotate: 0deg;
        translate: 0 0;
        opacity: 1;
    }
    15%, 21% { rotate: -3deg; }
    18% { rotate: 3deg; }
    35%, 41%, 47% { rotate: -7deg; translate: 0 -4px; }
    38%, 44%, 50% { rotate: 7deg; translate: 0 -4px; }
    68%, 100% {
        rotate: 70deg;
        translate: 60px -70px;
        opacity: 0;
    }
}

@keyframes come-on {
    0%, 52% { opacity: 0; }
    62%, 95% { opacity: 1; }
    100% { opacity: 0; }
}
```

**scratch**. The grey is cut away in a zigzag, further and further down.

```java
box("scratch", box("under"), box("grey"))
```

```css
.scratch, .under, .grey {
    width: 96px;
    height: 64px;
    border-radius: 6px;
}

.under {
    background: #ffd23f;
}

.under::before {
    content: "";
    position: absolute;
    left: 26px;
    top: 10px;
    width: 44px;
    height: 44px;
    background: #f25f4c;
    clip-path: polygon(50% 0, 62% 35%, 100% 38%, 70% 60%, 80% 97%, 50% 75%, 20% 97%, 30% 60%, 0 38%, 38% 35%);
}

.grey {
    position: absolute;
    left: 0;
    top: 0;
    background: repeating-linear-gradient(115deg, #a9b0b5 0 4px, #9aa1a6 4px 8px);
    animation: scratch 3.6s ease-in-out infinite;
}

@keyframes scratch {
    0%, 12% { clip-path: polygon(0% 0%, 100% 0%, 100% 0%, 0% 0%, 0% 100%, 100% 100%, 100% 0%); }
    30% { clip-path: polygon(0% 34%, 100% 12%, 100% 12%, 0% 34%, 0% 100%, 100% 100%, 100% 12%); }
    45% { clip-path: polygon(0% 40%, 100% 62%, 100% 62%, 0% 40%, 0% 100%, 100% 100%, 100% 62%); }
    60%, 100% { clip-path: polygon(0% 100%, 100% 88%, 100% 88%, 0% 100%, 0% 100%, 100% 100%, 100% 88%); }
}
```

**medal**. It hangs on a point far above it, and swings less and less.

```java
box("medal", box("band"), box("gold"))
```

```css
.medal {
    width: 50px;
    height: 104px;
    align-items: center;
    transform-origin: center top;
    animation: hang 3.6s ease-in-out infinite;
}

.band {
    width: 24px;
    height: 60px;
    background: linear-gradient(90deg, #f25f4c 33%, #fffaf0 0 66%, #2aa198 0);
}

.gold {
    width: 46px;
    height: 46px;
    margin-top: -4px;
    border-radius: 50%;
    border: 4px solid #e8931e;
    background: radial-gradient(circle at 35% 30%, #fff3b8, #ffc93c 60%);
}

@keyframes hang {
    from { translate: 0 -130px; rotate: 34deg; }
    22% { translate: 0 0; rotate: -24deg; }
    38% { rotate: 15deg; }
    52% { rotate: -8deg; }
    65% { rotate: 3deg; }
    76%, 92% { translate: 0 0; rotate: 0deg; }
    to { translate: 0 -130px; rotate: 0deg; }
}
```

**curtain**. The folds get narrower as it's pulled aside, because it's squeezed and not moved.

```java
box("curtain", box("show"), box("cloth"), box("cloth right-cloth"))
```

```css
.curtain, .show {
    width: 140px;
    height: 90px;
}

.curtain {
    overflow: hidden;
}

.show {
    background: radial-gradient(circle at 50% 80%, #fff3b0 24px, #4a7fd4 60px);
}

.cloth {
    position: absolute;
    left: 0;
    top: 0;
    width: 71px;
    height: 90px;
    background: repeating-linear-gradient(90deg, #c9433a 0 7px, #f25f4c 7px 14px);
    transform-origin: left center;
    animation: open-up 3.6s ease-in-out infinite;
}

.right-cloth {
    left: 69px;
    transform-origin: right center;
}

@keyframes open-up {
    0%, 15% { scale: 1 1; }
    50%, 85% { scale: 0.16 1; }
    100% { scale: 1 1; }
}
```

**cups**. Two swap at a time. One goes behind the other, so it's smaller on the way.

```java
box("cups", box("cup"), box("cup"), box("cup"))
```

```css
.cups {
    width: 160px;
    height: 60px;
}

.cup {
    position: absolute;
    left: 0;
    top: 8px;
    width: 42px;
    height: 48px;
    background: linear-gradient(90deg, #f25f4c, #c9433a);
    clip-path: polygon(16% 0, 84% 0, 100% 100%, 0 100%);
    animation: swap-one 3.6s ease-in-out infinite;
}

.cup:nth-child(2) { left: 58px; animation-name: swap-two; }
.cup:nth-child(3) { left: 116px; animation-name: swap-three; }

@keyframes swap-one {
    0%, 10% { translate: 0 0; scale: 1; }
    20% { translate: 29px 6px; scale: 1.12; }
    30%, 70% { translate: 58px 0; scale: 1; }
    80% { translate: 29px -8px; scale: 0.88; }
    90%, 100% { translate: 0 0; scale: 1; }
}

@keyframes swap-two {
    0%, 10% { translate: 0 0; scale: 1; }
    20% { translate: -29px -8px; scale: 0.88; }
    30%, 40% { translate: -58px 0; scale: 1; }
    50% { translate: 0 6px; scale: 1.12; }
    60%, 70% { translate: 58px 0; scale: 1; }
    80% { translate: 29px 6px; scale: 1.12; }
    90%, 100% { translate: 0 0; scale: 1; }
}

@keyframes swap-three {
    0%, 40% { translate: 0 0; scale: 1; }
    50% { translate: -58px -8px; scale: 0.88; }
    60%, 90% { translate: -116px 0; scale: 1; }
    100% { translate: 0 0; scale: 1; }
}
```

**firework**. A rocket goes up, and twelve sparks fly out from where it stops.

```java
box("firework", box("rocket"), box("spark"), box("spark"), box("spark"), box("spark"), box("spark"), box("spark"),
        box("spark"), box("spark"), box("spark"), box("spark"), box("spark"), box("spark"))
```

```css
.firework {
    width: 130px;
    height: 120px;
}

.rocket, .spark {
    position: absolute;
    left: 63px;
    top: 48px;
    width: 4px;
    height: 12px;
    border-radius: 2px;
    background: #ffd23f;
}

.rocket {
    animation: up 3.6s ease-out infinite;
}

.spark {
    background: #f25f4c;
    rotate: calc((sibling-index() - 2) * 30deg);
    transform: translateY(0px);
    opacity: 0;
    animation: spark 3.6s ease-out infinite;
}

.spark:nth-child(odd) {
    background: #ffd23f;
}

@keyframes up {
    from { translate: 0 80px; opacity: 1; }
    30% { translate: 0 0; opacity: 1; }
    31%, 100% { translate: 0 0; opacity: 0; }
}

@keyframes spark {
    0%, 30% { transform: translateY(0px); opacity: 0; }
    31% { transform: translateY(-4px); opacity: 1; }
    60% { transform: translateY(-48px); opacity: 1; }
    80%, 100% { transform: translateY(-54px); opacity: 0; }
}
```

</details>

---

## If it looks wrong

| What you see | Why |
|---|---|
| **a comet, a burst or a flame doesn't move at all, or jumps** | its variable has no `@property`, or the name isn't the same in both places. A variable that isn't registered can't glide |
| **the sky's flat blue, and nothing's painted on it** | the game can't find the material. In a mod of your own, look for `mymod` inside the files that you copied |
| **the comet's gold, and there's only a sword** | `--best` is always `1`. It comes from the class `best3`, `best4` or `best5`, which `call(...)` puts on the page |
| **the shadow turns into somebody, and then into a shadow again** | an animation on `filter` has ended. Use a `transition` for the light, as here |
| **the ground doesn't shake, or the second burst is gone** | two rules set `animation` on the same element, and the last one wins. Write both into it |
| **the cards are all there, and then they glide in** | `backwards` is missing. Without it, a card isn't at its first stop while it waits |
| **it's over before anybody saw it** | there's no rest. Keep the cards on the screen until somebody presses, and never take them away by yourself |

---

## Next

**That was the last one!** You've made fifty small animations in ten little apps, and about seventy more are lying in the extras. Take one that you liked, and put it into something of your own today. It only has to be one.

[The animation pages](../README.md) have everything in one place, for when you want to look something up.
