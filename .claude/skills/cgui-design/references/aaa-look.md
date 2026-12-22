# The look: a modern AAA game

**Every game screen and HUD starts from here**, unless the user asks for another look. Think of GTA V and VI, modern Call of
Duty and the PS5's own menus. They all have quirks, but they share this: **sharp, confident and quiet, with the art doing
the showing and the UI doing the talking.** It should look like a studio shipped it.

**This look isn't settled yet.** The user hasn't approved a sample. They found a dark, Call of Duty-style raid menu too much like an
action game, and asked for something closer to GTA and *Dragon Ball: Sparking! Zero*. A sunset pause menu and a slanted
fighter select weren't what they had in mind either. So before a big design, **ask for a picture or two of screens they like**, and
follow those over anything below.

**It's not a phone game.** That's the easiest mistake to make here, because cute is the quickest way to give a design a
character. If a picture looks like it wants to be tapped, start again.

| Phone game | AAA |
|---|---|
| a drawn scene made of CSS shapes: a hive, a stall, a bee with a face | the real world, a real place or a real item, filling the screen |
| the UI pretends to be an object: a wooden sign, a scroll, a paper tag | the UI is type, space and thin lines on top of the picture |
| round, puffy buttons with a gradient, a bevel or a glow | a flat rectangle with corners of `0` to `4px`. The main one is solid, often white |
| bright colours everywhere, and each thing has its own | white, black and greys, with one accent that means *chosen* |
| a playful or handwritten font | one strong sans: heavy and condensed for the name, plain for the rest |
| badges, ribbons, stars, sparkles and an icon on everything | words and numbers, lined up. An icon only where it's quicker than the word |
| everything big and friendly | one thing enormous, and the rest small and sure of itself |
| jokes and mascots in the labels | short, plain words |

## How it's built

1. **The picture comes first, and it's real.** The game itself behind the page, a `SceneView`, a big `ItemView` or `EntityView`, or
   a proper screenshot. It fills the screen or a whole side of it. If you're drawing the subject out of CSS shapes, stop.
2. **Grade it so text can sit on it.** Darken and cool it with `filter`, then lay soft gradients under the text only. The subject
   stays clear, and nobody notices the gradient. A dark box behind each group is the clumsy way.
3. **One name, huge.** Heavy, condensed, four to seven times the size of the body text. Everything else has two or three small
   sizes, told apart by weight and by white at full or 70% strength. A middling size for everything is what makes a UI look
   amateur.
4. **One margin, one grid.** Every group hangs from the same left edge and the same outer margin, about 4 to 5% of the width.
   Leave a big part of the screen empty, so the art can be seen.
5. **Group with space and thin lines.** A 1px line at about 18% white does the work of a card. If there has to be a surface, it's flat,
   dark and see-through.
6. **What's chosen can't be missed.** A solid white fill, or a clean 3px outline with a gap round it, while the rest are dimmed. It's
   the brightest thing in its group, and it's the same everywhere.
7. **One accent**, taken from the subject, for *chosen*, *ready* or *new*. It covers less than 5% of the screen. Red only means *you can't* or
   *danger*.
8. **It moves fast and exactly.** 100 to 200 ms, straight to its place. No bounce, wobble or overshoot. The picture may
   crossfade more slowly when the choice changes.

The HUD is the same with less: no panels, small sharp type with a soft dark edge, thin flat bars, and nothing on screen that
isn't needed now.

## Where its character comes from

Not from decoration. **It comes from which picture, how it's lit, which font and which accent.** A frozen fortress, a neon
city and a farm can share this whole layout, and still never be mistaken for each other. Small, exact details from the
subject help too, if they're real: a map reference, a wear percentage, a serial number the game really has.

## Fonts

IBM Plex Sans is a good body font, but it doesn't have the width for a huge condensed title. Bring one with `@font-face`. A variable
font such as Roboto Flex or Archivo has every weight and width in one file, and both are under the SIL Open Font License.
**Say which weights and widths the file has, or you'll quietly get its regular weight:**

```css
@font-face {
    font-family: "Roboto Flex";
    src: url("mymod:ui/fonts/RobotoFlex.ttf");
    font-weight: 100 1000;
    font-stretch: 25% 151%;
}

.name {
    font-family: "Roboto Flex";
    font-size: 120px;
    line-height: 0.86;
    font-weight: 800;
    font-width: 40%;
    text-transform: uppercase;
}
```

The studio already has that file at that address. Capitals are for the one huge name. In small text they only slow people down.

## The backdrop

```css
.place {
    position: absolute; inset: 0;
    background: image("mymod:textures/ui/moon_gate.png") center / cover;
    filter: saturate(0.85) contrast(1.2) brightness(0.82);
}

.grade {
    position: absolute; inset: 0;
    background:
        linear-gradient(0deg, rgb(4 7 14 / 0.96), rgb(4 7 14 / 0) 50%),
        linear-gradient(90deg, rgb(4 7 14 / 0.88), rgb(4 7 14 / 0) 66%),
        rgb(12 30 84 / 0.3);
}
```

Over the live game, use `backdrop-filter` with the same gradients on top. Check the text over the brightest picture it'll ever
get.

## Before you show it

- **Put it beside a real one in your mind:** a Call of Duty lobby, GTA's pause menu, a PS5 game hub. What looks homemade?
- **Would an art director at that studio cut anything?** Cut it.
- **Is any part drawn, cute, puffy or shiny?** It belongs to the phone game.
- **Take the picture away.** Is the type and layout still good on plain black? If not, the art is hiding a weak layout.
