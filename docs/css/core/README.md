---
title: The core ideas of CSS
description: What each core idea of CSS is for, which one fixes the problem you have now, and where to start.
sidebar_position: 0
kind: overview
---

# The core ideas of CSS

<!-- remake: python tools/studio/studio.py take css/core/README -->

In the [Introduction](../introduction/01-introduction-to-css.md) you made one panel look good. Then you make a second, and a
tenth, and new questions turn up. *Why is this one still grey? Do I really have to change that gold in nine places? How do
I put a badge on it?* Each of those is one idea, and each idea has a lesson here.

Here's one shop offer meeting four of them:

<p><img src="../../../images/css/core/README/build-up.webp" alt="One shop offer, a healing potion, in four steps. First a plain dark card with a grey button. Then its border, price and button are all the same green. Then a red NEW badge is pinned to its corner. Last, a pointer is over it, and the card is lit up, bigger and glowing green" width="880"></p>

<details>
<summary>The CSS in this picture</summary>

The last one, which has everything the other three have:

```css
.offer {
    width: 180px; height: 168px;
    align-items: center; justify-content: center; gap: 5px;
    border-radius: 20px; background: #1d2431;
}
.icon { font-size: 58px; }
.name { font-size: 18px; font-weight: bold; }
.cost { font-size: 18px; }
.buy {
    padding: 4px 26px;
    border-radius: 14px; background: var(--shop);
}
.offer { --shop: #6fdc8c; border: 3px solid var(--shop); }
.cost { color: var(--shop); }
.buy text { color: #1d2431; font-weight: bold; }
.offer::after {
    position: absolute; top: -14px; right: -20px;
    padding: 3px 12px;
    border-radius: 13px; background: #e05252; color: white;
    font-size: 16px; font-weight: bold;
    content: "NEW";
}
.offer:hover {
    background: #2c4a3c; box-shadow: 0 0 22px var(--shop);
    transform: scale(1.06);
}
```

</details>

---

## Why you'd want it

Find what's bothering you, and go straight there:

| What you're thinking | Open |
|---|---|
| *I changed my CSS and nothing happened* | [2. Mistakes](02-find-and-fix-mistakes.md) |
| *I want to change only this one, not all of them* | [3. Selectors](03-selectors.md) |
| *Every other row should be darker* | [4. Order, contents and attributes](04-select-by-order-contents-and-attributes.md) |
| *I never wrote that. Where does this grey come from?* | [5. Built-in styles](05-built-in-styles.md) |
| *My rule is right there, and something else is winning* | [6. The cascade](06-cascade.md) |
| *Why won't this text take its panel's colour?* | [7. Inheritance](07-inheritance.md) |
| *It should light up when players point at it* | [8. States](08-states.md) |
| *My file is a mess. The button's rules are all over it* | [9. Nesting](09-nesting.md) |
| *I want a little red badge on the corner* | [10. ::before and ::after](10-before-and-after.md) |
| *How do I change the slider's handle?* | [11. Parts](11-parts.md) |
| *I styled my tip, and the whole page changed* | [12. Scoped styles](12-scoped-styles.md) |
| *I have to change this gold in nine places* | [13. Variables](13-variables.md) |
| *I've typed these same four lines again* | [14. Mixins and functions](14-mixins-and-functions.md) |
| *My page is brown and its title bar is still blue* | [15. Themes](15-themes.md) |
| *The name doesn't fit on the button* | [16. Sizes that adapt](16-sizes-that-adapt.md) |
| *It falls apart when the window's small* | [17. Media and container queries](17-media-and-container-queries.md) |
| *Nobody notices when something happens* | [18. Animations](18-animations.md) |
| *It looks nothing like a medieval game* | [19. Fonts](19-fonts.md) |

---

## Start here

**Finish the [Introduction](../introduction/01-introduction-to-css.md) first.** These lessons use everything it teaches.

Each lesson starts from a small mod that you copy, and leaves nothing behind that another one needs, so you can open them in any
order. About half of them share one, [the starter quest board](00-starter-quest-board.md), so get that first. The others, such as the
leaderboard and the ability bar, come with a mod of their own.

**If you'd rather be told: 1, 2, 3, 6 and 8.** Those five will carry you through most of a mod's UI. Come back for the others
when you catch yourself thinking one of the lines above.

---

## Get set up

Two short ones that make all the others easier.

<table>
<tr>
<td width="50%" valign="top"><b><a href="01-stylesheets.md">1. Stylesheets</a></b><br>Get your CSS onto your app, see changes without restarting the game, and share one file between apps.<br><br><a href="01-stylesheets.md"><img src="../../../images/css/core/01-stylesheets/make.webp" alt="Examples from lesson 1, Stylesheets"></a></td>
<td width="50%" valign="top"><b><a href="02-find-and-fix-mistakes.md">2. Mistakes</a></b><br>CSS never stops for a mistake. Find out what it skipped, and why.<br><br><a href="02-find-and-fix-mistakes.md"><img src="../../../images/css/core/02-find-and-fix-mistakes/make.webp" alt="Examples from lesson 2, Mistakes"></a></td>
</tr>
</table>

---

## Choose elements

Every rule starts by saying which elements it's for.

<table>
<tr>
<td width="50%" valign="top"><b><a href="03-selectors.md">3. Selectors</a></b><br>By kind, by class, by id, and by what they're inside.<br><br><a href="03-selectors.md"><img src="../../../images/css/core/03-selectors/make.webp" alt="Examples from lesson 3, Selectors"></a></td>
<td width="50%" valign="top"><b><a href="04-select-by-order-contents-and-attributes.md">4. Order, contents and attributes</a></b><br>You'll build a leaderboard whose medals follow the scores.<br><br><a href="04-select-by-order-contents-and-attributes.md"><img src="../../../images/css/core/04-select-by-order-contents-and-attributes/make.webp" alt="Examples from lesson 4, Order, contents and attributes"></a></td>
</tr>
</table>

---

## Decide which style wins

Two rules want the same thing. These three say who gets it.

<table>
<tr>
<td width="50%" valign="top"><b><a href="05-built-in-styles.md">5. Built-in styles</a></b><br>Why a button already looks like a button, and how to make it look like yours.<br><br><a href="05-built-in-styles.md"><img src="../../../images/css/core/05-built-in-styles/make.webp" alt="Examples from lesson 5, Built-in styles"></a></td>
<td width="50%" valign="top"><b><a href="06-cascade.md">6. The cascade</a></b><br>Which rule wins when two disagree, and how to make it the one you wanted.<br><br><a href="06-cascade.md"><img src="../../../images/css/core/06-cascade/make.webp" alt="Examples from lesson 6, The cascade"></a></td>
</tr>
<tr>
<td width="50%" valign="top"><b><a href="07-inheritance.md">7. Inheritance</a></b><br>Set a colour once on a panel, and every word in it picks it up.<br><br><a href="07-inheritance.md"><img src="../../../images/css/core/07-inheritance/make.webp" alt="Examples from lesson 7, Inheritance"></a></td>
</tr>
</table>

---

## Style states and pieces

For when an element isn't always the same, or isn't all one thing.

<table>
<tr>
<td width="50%" valign="top"><b><a href="08-states.md">8. States</a></b><br>Pointed at, pressed, ticked, empty, switched off.<br><br><a href="08-states.md"><img src="../../../images/css/core/08-states/make.webp" alt="Examples from lesson 8, States"></a></td>
<td width="50%" valign="top"><b><a href="09-nesting.md">9. Nesting</a></b><br>Everything about one element in one rule. You'll build an ability bar that jumps, glows and explains itself.<br><br><a href="09-nesting.md"><img src="../../../images/css/core/09-nesting/make.webp" alt="Examples from lesson 9, Nesting"></a></td>
</tr>
<tr>
<td width="50%" valign="top"><b><a href="10-before-and-after.md">10. ::before and ::after</a></b><br>Pieces that aren't in your Java. You'll fill a shop with ribbons, badges and a speech bubble.<br><br><a href="10-before-and-after.md"><img src="../../../images/css/core/10-before-and-after/make.webp" alt="Examples from lesson 10, ::before and ::after"></a></td>
<td width="50%" valign="top"><b><a href="11-parts.md">11. Parts</a></b><br>A slider's handle, a checkbox's square, a dropdown's list.<br><br><a href="11-parts.md"><img src="../../../images/css/core/11-parts/make.webp" alt="Examples from lesson 11, Parts"></a></td>
</tr>
<tr>
<td width="50%" valign="top"><b><a href="12-scoped-styles.md">12. Scoped styles</a></b><br>Rules that stay inside one panel and can't leak out.<br><br><a href="12-scoped-styles.md"><img src="../../../images/css/core/12-scoped-styles/make.webp" alt="Examples from lesson 12, Scoped styles"></a></td>
</tr>
</table>

---

## Reuse your styles

Write it once, then change it once.

<table>
<tr>
<td width="50%" valign="top"><b><a href="13-variables.md">13. Variables</a></b><br>Give a colour or a size a name.<br><br><a href="13-variables.md"><img src="../../../images/css/core/13-variables/make.webp" alt="Examples from lesson 13, Variables"></a></td>
<td width="50%" valign="top"><b><a href="14-mixins-and-functions.md">14. Mixins and functions</a></b><br>Give a whole look a name. You'll dress a collection of loot cards, one line each.<br><br><a href="14-mixins-and-functions.md"><img src="../../../images/css/core/14-mixins-and-functions/make.webp" alt="Examples from lesson 14, Mixins and functions"></a></td>
</tr>
<tr>
<td width="50%" valign="top"><b><a href="15-themes.md">15. Themes</a></b><br>Recolour the whole app, its window included, and let players switch.<br><br><a href="15-themes.md"><img src="../../../images/css/core/15-themes/make.webp" alt="Examples from lesson 15, Themes"></a></td>
</tr>
</table>

---

## Adapt, move and finish

The last touches, and the ones players notice.

<table>
<tr>
<td width="50%" valign="top"><b><a href="16-sizes-that-adapt.md">16. Sizes that adapt</a></b><br>You'll build a title screen that's right in every window.<br><br><a href="16-sizes-that-adapt.md"><img src="../../../images/css/core/16-sizes-that-adapt/make.webp" alt="Examples from lesson 16, Sizes that adapt"></a></td>
<td width="50%" valign="top"><b><a href="17-media-and-container-queries.md">17. Media and container queries</a></b><br>You'll build one card that rearranges itself wherever you put it.<br><br><a href="17-media-and-container-queries.md"><img src="../../../images/css/core/17-media-and-container-queries/make.webp" alt="Examples from lesson 17, Media and container queries"></a></td>
</tr>
<tr>
<td width="50%" valign="top"><b><a href="18-animations.md">18. Animations</a></b><br>You'll give a card a travelling neon edge, and take seven more animated examples for your own mod. <a href="../animations/README.md">15 more lessons</a> cover everything else that moves.<br><br><a href="18-animations.md"><img src="../../../images/css/core/18-animations/finished.webp" alt="The card from lesson 18, Animations, with neon light travelling round its edge"></a></td>
<td width="50%" valign="top"><b><a href="19-fonts.md">19. Fonts</a></b><br>You'll give four games four titles nobody could mix up.<br><br><a href="19-fonts.md"><img src="../../../images/css/core/19-fonts/make.webp" alt="Examples from lesson 19, Fonts"></a></td>
</tr>
</table>

---

## When you only need to look something up

The lessons teach an idea from the start. To check how something is written, go to its reference page instead:
[selectors](../reference/selectors/selectors.md), [states](../reference/selectors/states.md),
[parts](../reference/selectors/parts.md), [rules that start with @](../reference/at-rules/README.md),
[units](../reference/values/units.md), [colours](../reference/values/colours.md),
[theme variables](../reference/values/theme-variables.md) and [layout](../reference/layout/README.md).
