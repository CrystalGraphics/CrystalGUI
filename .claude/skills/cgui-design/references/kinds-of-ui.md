# The kinds of UI, and what each one needs

Read the part for yours. If it's two kinds, such as a shop in a window and on the HUD, the stricter part wins.

## The HUD: `Presentation.HUD`

The player is looking at a creeper, not at you. **They get a glance, so it has to work at the edge of their eye.**

- **It takes no input.** Nothing on it can be pointed at or pressed, so don't draw anything that looks like a button.
- **Shape and place before words.** A bar that's nearly empty is read faster than `3/20`. Keep each thing in one place for
  good.
- **Show it only while it matters.** Full stamina is not news.
- **Keep out of the middle**, where the crosshair is, and off Minecraft's own hotbar, hearts, chat and boss bar.
- **The world behind it is every colour.** Snow at noon, a cave, lava. Give text a dark edge or a backing of its own. Theme
  colours can't help: they don't know what's behind them.
- **Movement is an alarm here.** Save it for danger, and make a change quick: the fight is happening now.

## A game screen: `Presentation.SCREEN`

The game stops being the point, and this is it. **It's the place for a look of its own.**

- **Show a real place, then keep the UI off it.** An anvil screen can have the forge itself behind it, dark and out of focus. Never
  dress the panel up as an anvil. [`aaa-look.md`](aaa-look.md) has how.
- **Item slots are the game's.** Use `ItemSlot`, so shift-click, sorting mods and recipe viewers work, and keep the player's
  inventory where their hands expect it: at the bottom, 9 across, the hotbar last.
- **Pixel art needs whole pixels.** For a page drawn like vanilla's, use `.screen(s -> s.gameScale())`, so your units are
  the game's. Don't mix sprites of different pixel sizes.
- **Opened a hundred times a day?** Then it opens instantly, and the thing they came for is under the pointer. A grand
  entrance is for a boss chest.
- **Somebody plays in a small window**, so it has to fit there too.

## A shop, quest board, upgrade tree or anything with choices

- **Compare first, details second.** What differs between the choices (price, reward, time) goes in the same spot on each.
- **Can I have it?** That's the player's first question, so answer it before they point at anything.
- **One is chosen, and it's plain which.** Its details have one home, so the list doesn't jump about.
- **Order is a decision.** Cheapest first, newest first, nearest first. Not whatever order the server sent.
- **The good moment is getting it.** If something's going to be special, make it that.

## A window on the desktop: `Presentation.WINDOW`

- **It sits beside other windows**, so it follows the player's theme and doesn't shout.
- **They'll resize it.** Decide what grows (the list), what doesn't (the buttons), and what goes when it's narrow.
  `.compact`, `@media` and `@container` do this.
- **It has a title bar already.** Don't repeat its title as the first thing inside.

## A tool or an editor panel

Somebody will look at this for hours. **Being pleasant to ignore is the best thing it can be.**

- **Dense, quiet and lined up.** Small gaps, few boxes, one accent colour. Colour means *selected*, *changed* or *wrong*.
- **The work is the biggest thing on the screen.** Everything else is round the edge.
- **Follow the best tool for the job:** Blender and Unreal for scenes, graphs, materials, assets and time, and IntelliJ and VS
  Code for code, search, tabs and shortcuts. Being different here only slows people down. [`tool-look.md`](tool-look.md) has
  what to copy from each.
- **It lives in Crystal Dark and Crystal Light**, so theme variables only.
- **The memorable thing is usually how it behaves**: a value you can drag, a preview that's always live.

## A dialog or a tooltip

- **A dialog asks one question**, and its buttons are the answers: *"Delete"* and *"Keep it"*, not *"OK"* and *"Cancel"*. The
  dangerous one isn't the one Enter presses.
- **A tooltip says what the player can't see**, in a line or two. If they need it to use the UI, it isn't a tooltip.

## Something everybody sees: a boss bar, an announcement, a reward

- **It's allowed to be loud, once.** One movement, planned from start to finish, then it gets out of the way.
- **Impact, then the payoff.** The hit comes before the text that says what was hit.
- **Watch it ten times.** If you'd skip it by the third, make it shorter.
