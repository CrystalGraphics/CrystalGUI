---
title: "Stylesheets written for a browser: what's accepted, renamed or ignored"
description: What CrystalGUI does with each part of a stylesheet copied from the web.
sidebar_position: 90
kind: reference
---

# Stylesheets written for a browser: what's accepted, renamed or ignored

You find a button you like on a website, copy its CSS into your mod's stylesheet, and some of it works and some of it
doesn't. This page tells you why, line by line.

CrystalGUI reads the same CSS as a web browser, such as Chrome. But a browser also has things a game's UI doesn't, such
as printing, touch screens and videos, and old CSS spells some properties differently. Say this is what you copied:

```css
/* Wrong on purpose: CrystalGUI refuses the last line */
.buy {
    background: gold;
    -webkit-border-radius: 8px;
    touch-action: manipulation;
    width: calc-size(auto, size);
}
```

Each of those four lines ends up differently:

| The line | What CrystalGUI does | So |
|---|---|---|
| `background: gold` | **uses it** | the button is gold. Most CSS is like this |
| `-webkit-border-radius: 8px` | **renames it.** This is an old spelling of [border-radius](borders/borders-and-corners.md#border-radius) | the corners are round. See [other spellings](#other-spellings) |
| `touch-action: manipulation` | **accepts it, and does nothing** | nothing changes, and nothing is wrong. See [properties that do nothing](#properties-that-are-accepted-and-do-nothing) |
| `width: calc-size(auto, size)` | **refuses it** | the line is skipped, the game's log has a message about it, and the rest of the rule still works. See [what CrystalGUI refuses](#what-crystalgui-refuses) | <!-- wrong -->

**You don't have to clean a copied stylesheet up first.** A line that does nothing, or is refused, never stops the other
lines from working. If something doesn't look like it did on the website, look for its name on this page.

---

## Properties that are accepted and do nothing

CrystalGUI knows each of these names and reads its value, so there's no message in the log. Nothing on the screen
changes. You can delete the line or leave it.

| Property | Why it does nothing |
|---|---|
| <a id="-webkit-font-smoothing"></a>`-webkit-font-smoothing` | it chooses how macOS smooths text. [text-raster](text/fonts.md#text-raster) is the setting here |
| <a id="-webkit-locale"></a>`-webkit-locale` | it's an old way for Chrome to choose a font by language |
| <a id="-webkit-rtl-ordering"></a>`-webkit-rtl-ordering` | it orders the controls of a right-to-left web form |
| <a id="-webkit-tap-highlight-color"></a>`-webkit-tap-highlight-color` | it colours the flash a finger makes on a touch screen |
| <a id="-webkit-text-decorations-in-effect"></a>`-webkit-text-decorations-in-effect` | a browser works this value out for itself. [text-decoration-line](text/lines-and-wrapping.md#text-decoration-line) is what draws a line |
| <a id="-webkit-user-drag"></a>`-webkit-user-drag` | it chooses what a browser's own drag and drop can pick up |
| <a id="-webkit-user-modify"></a>`-webkit-user-modify` | it makes part of a web page editable. Use a `TextField` where players type |
| <a id="animation-navigation-behavior"></a>`animation-navigation-behavior` | it carries an animation from one web page to the next |
| <a id="app-region"></a>`app-region` | it makes part of a web app drag its window. CrystalGUI's windows have their own title bars |
| <a id="appearance"></a>`appearance` | it turns off a browser's native look. CrystalGUI's widgets are drawn with CSS already, so your rules restyle them |
| <a id="baseline-source"></a>`baseline-source` | CrystalGUI always chooses the baseline itself |
| <a id="block-ellipsis"></a>`block-ellipsis` | [line-clamp](text/lines-and-wrapping.md#line-clamp) already ends cut text with an ellipsis |
| <a id="box-decoration-break"></a>`box-decoration-break` | a background that covers several lines is always cut into one piece for each line |
| <a id="buffered-rendering"></a>`buffered-rendering` | it is a hint about SVG speed, which browsers ignore too |
| <a id="color-rendering"></a>`color-rendering` | it is a hint about SVG speed, which browsers ignore too |
| <a id="column-height"></a>`column-height` | [columns](layout/flow/columns.md) are balanced, or as tall as their container |
| <a id="column-wrap"></a>`column-wrap` | [columns](layout/flow/columns.md) never start a second row |
| <a id="contain-intrinsic-block-size"></a>`contain-intrinsic-block-size` | CrystalGUI measures contents as they are, so it never needs an estimated size |
| <a id="contain-intrinsic-height"></a>`contain-intrinsic-height` | CrystalGUI measures contents as they are, so it never needs an estimated size |
| <a id="contain-intrinsic-inline-size"></a>`contain-intrinsic-inline-size` | CrystalGUI measures contents as they are, so it never needs an estimated size |
| <a id="contain-intrinsic-size"></a>`contain-intrinsic-size` | CrystalGUI measures contents as they are, so it never needs an estimated size |
| <a id="contain-intrinsic-width"></a>`contain-intrinsic-width` | CrystalGUI measures contents as they are, so it never needs an estimated size |
| <a id="continue"></a>`continue` | [line-clamp](text/lines-and-wrapping.md#line-clamp) does this job on its own |
| <a id="dynamic-range-limit"></a>`dynamic-range-limit` | it limits how bright an HDR picture can get on a web page |
| <a id="flex-line-count"></a>`flex-line-count` | a flexbox decides how many lines it needs itself |
| <a id="forced-color-adjust"></a>`forced-color-adjust` | it opts out of a system's high-contrast colours. Players choose a theme here |
| <a id="frame-sizing"></a>`frame-sizing` | it sizes an embedded web page |
| <a id="image-orientation"></a>`image-orientation` | it turns a photo the way up its file says it was taken |
| <a id="initial-letter"></a>`initial-letter` | CrystalGUI doesn't draw drop capitals |
| <a id="interpolate-size"></a>`interpolate-size` | it lets a browser animate a size to or from `auto` |
| <a id="link-parameters"></a>`link-parameters` | it passes values into a linked web file |
| <a id="list-style-image"></a>`list-style-image` | it puts a picture in front of each list item instead of a bullet. For a picture there, give [::before](selectors/pseudo-elements.md) a background |
| <a id="margin-trim"></a>`margin-trim` | margins stay as you wrote them. Set the first or last margin to `0` yourself |
| <a id="math-depth"></a>`math-depth` | CrystalGUI doesn't lay out mathematical formulas |
| <a id="math-shift"></a>`math-shift` | CrystalGUI doesn't lay out mathematical formulas |
| <a id="math-style"></a>`math-style` | CrystalGUI doesn't lay out mathematical formulas |
| <a id="object-view-box"></a>`object-view-box` | choose part of a picture with [image()](images/image-values.md#image) instead |
| <a id="orphans"></a>`orphans` | CrystalGUI doesn't split anything into printed pages |
| <a id="overscroll-container-type"></a>`overscroll-container-type` | it is an experiment in browsers |
| <a id="page"></a>`page` | CrystalGUI doesn't split anything into printed pages |
| <a id="print-color-adjust"></a>`print-color-adjust` | CrystalGUI doesn't split anything into printed pages |
| <a id="ruby-align"></a>`ruby-align` | CrystalGUI doesn't draw ruby, the small reading aid above Japanese or Chinese text |
| <a id="ruby-overhang"></a>`ruby-overhang` | CrystalGUI doesn't draw ruby, the small reading aid above Japanese or Chinese text |
| <a id="ruby-position"></a>`ruby-position` | CrystalGUI doesn't draw ruby, the small reading aid above Japanese or Chinese text |
| <a id="scroll-axis-lock"></a>`scroll-axis-lock` | it keeps a slanted swipe on a touch screen to one direction. The mouse wheel scrolls one direction at a time here |
| <a id="shape-image-threshold"></a>`shape-image-threshold` | text wraps round the rectangle of a floated element, never round a shape |
| <a id="shape-margin"></a>`shape-margin` | text wraps round the rectangle of a floated element, never round a shape |
| <a id="shape-outside"></a>`shape-outside` | text wraps round the rectangle of a floated element, never round a shape |
| <a id="speak"></a>`speak` | CrystalGUI has no screen reader that speaks the UI |
| <a id="text-combine-upright"></a>`text-combine-upright` | CrystalGUI only lays text out in lines from left to right |
| <a id="text-decoration-skip-spaces"></a>`text-decoration-skip-spaces` | it keeps an underline off the spaces at the ends of a line |
| <a id="text-fit"></a>`text-fit` | CrystalGUI doesn't resize text to fit its element. Set [font-size](text/fonts.md#font-size) |
| <a id="text-orientation"></a>`text-orientation` | CrystalGUI only lays text out in lines from left to right |
| <a id="text-rendering"></a>`text-rendering` | [text-raster](text/fonts.md#text-raster) is the setting for how letters are drawn here |
| <a id="text-size-adjust"></a>`text-size-adjust` | it stops a phone's browser from enlarging text. Minecraft's GUI scale sets the size here |
| <a id="touch-action"></a>`touch-action` | it chooses what a finger does on a touch screen |
| <a id="transition-behavior"></a>`transition-behavior` | it lets a browser transition properties that can only jump from one value to another |
| <a id="view-transition-group"></a>`view-transition-group` | it nests the moving parts of a browser's [view transition](motion/view-transitions.md) inside each other |
| <a id="view-transition-scope"></a>`view-transition-scope` | it limits a browser's [view transition](motion/view-transitions.md) to one part of the page |
| <a id="widows"></a>`widows` | CrystalGUI doesn't split anything into printed pages |
| <a id="window-drag"></a>`window-drag` | CrystalGUI's windows have their own title bars |
| <a id="writing-mode"></a>`writing-mode` | CrystalGUI only lays text out in lines from left to right |

---

## Selectors that never match

A browser has states and pseudo-elements for things CrystalGUI doesn't have. **CrystalGUI reads these selectors, and they
never choose anything,** so the rest of your stylesheet loads as usual.

It also means a list keeps working. In `.buy:hover, .buy:visited`, the first selector still works, and only the second
does nothing.

---

### States that never match

Every state CrystalGUI does have is in
[Lesson 6: Use states to style elements when they're hovered, pressed or disabled](../core/06-style-hovered-pressed-and-disabled-states.md).

| State | Why it never matches |
|---|---|
| `:visited` | CrystalGUI keeps no history of links |
| `:target-within` | it asks about the address of a web page |
| `:user-valid` | it asks whether a web form's answer is allowed |
| `:user-invalid` | it asks whether a web form's answer is allowed |
| `:in-range` | it asks whether a number in a web form is between its limits |
| `:out-of-range` | it asks whether a number in a web form is between its limits |
| `:autofill` | nothing fills in text boxes for players |
| `:-webkit-autofill` | nothing fills in text boxes for players |
| `:-webkit-drag` | it asks about a browser's own drag and drop |
| `:fullscreen` | no element takes over the screen as a web page's video can |
| `:-webkit-full-screen` | no element takes over the screen as a web page's video can |
| `:-webkit-full-screen-ancestor` | no element takes over the screen as a web page's video can |
| `:-webkit-full-page-media` | it asks about a video or sound that a web page is playing |
| `:picture-in-picture` | it asks about a video or sound that a web page is playing |
| `:xr-overlay` | it's for virtual reality in a browser |
| `:window-inactive` | it asks whether a browser's window is behind another program |
| `:current` | it asks which subtitle is showing |
| `:past` | it asks which subtitles have been and gone |
| `:future` | it asks which subtitles are still to come |
| `:playing` | it asks about a video or sound that a web page is playing |
| `:paused` | it asks about a video or sound that a web page is playing |
| `:muted` | it asks about a video or sound that a web page is playing |
| `:seeking` | it asks about a video or sound that a web page is playing |
| `:stalled` | it asks about a video or sound that a web page is playing |
| `:buffering` | it asks about a video or sound that a web page is playing |
| `:volume-locked` | it asks about a video or sound that a web page is playing |
| `:active-option` | it's for a browser's own dropdown |
| `:animated-image` | it asks whether an element is an animated picture |
| `:corner-present` | it's for the parts of a browser's own scrollbar |
| `:decrement` | it's for the parts of a browser's own scrollbar |
| `:increment` | it's for the parts of a browser's own scrollbar |
| `:double-button` | it's for the parts of a browser's own scrollbar |
| `:single-button` | it's for the parts of a browser's own scrollbar |
| `:no-button` | it's for the parts of a browser's own scrollbar |
| `:horizontal` | it's for the parts of a browser's own scrollbar |
| `:vertical` | it's for the parts of a browser's own scrollbar |
| `:start` | it's for the parts of a browser's own scrollbar |
| `:end` | it's for the parts of a browser's own scrollbar |
| `:granted` | it asks whether a web page was given a permission, such as the camera |
| `:interest-source` | it's an experiment in browsers |
| `:interest-target` | it's an experiment in browsers |
| `:navigation-source` | it's an experiment in browsers |
| `:overscroll-closed` | it's an experiment in browsers |
| `:overscroll-open` | it's an experiment in browsers |
| `:tool-form-active` | it's an experiment in browsers |
| `:tool-submit-active` | it's an experiment in browsers |
| `:filtered` | it's an experiment in browsers |
| `:link-to` | it asks where a web page's link goes |
| `:unbounded` | it's an experiment in browsers |
| `:skeleton` | it's an experiment in browsers |
| `:host-context()` | use `:host` with a class that your Java puts on the element |

---

### Pseudo-elements that never match

The ones that do work are in [Pseudo-elements](selectors/pseudo-elements.md).

| Pseudo-element | Why it never matches, or what to write instead |
|---|---|
| `::-webkit-resizer` | style the handle that [resize](player-interaction.md#resize) draws instead |
| `::-webkit-scrollbar` | [scrollbar-color](layout/scrolling/scrolling.md#scrollbar-color) and [scrollbar-width](layout/scrolling/scrolling.md#scrollbar-width) colour and size a scrollbar |
| `::-webkit-scrollbar-button` | it's for the parts of a browser's own scrollbar |
| `::-webkit-scrollbar-corner` | it's for the parts of a browser's own scrollbar |
| `::-webkit-scrollbar-thumb` | [scrollbar-color](layout/scrolling/scrolling.md#scrollbar-color)'s first colour is the thumb's |
| `::-webkit-scrollbar-track` | [scrollbar-color](layout/scrolling/scrolling.md#scrollbar-color)'s second colour is the track's |
| `::-webkit-scrollbar-track-piece` | it's for the parts of a browser's own scrollbar |
| `::checkmark` | `checkbox::part(mark)` is a checkbox's tick, as [::part()](../core/07-style-element-parts-with-part.md) explains |
| `::column` | a column of [columns](layout/flow/columns.md) isn't something you can style on its own |
| `::cue` | it's a video's subtitles |
| `::details-content` | it's part of a web element that opens and closes |
| `::expand-icon` | it's part of a web element that opens and closes |
| `::file-selector-button` | it's the button of a web form's file chooser |
| `::first-letter` | CrystalGUI can't style one letter from CSS. Give the letter its own `UIText` |
| `::first-line` | CrystalGUI can't style only the first line of a paragraph |
| `::grammar-error` | nothing checks grammar as players type |
| `::interest-button` | it's an experiment in browsers |
| `::permission-icon` | it's part of a browser's permission button |
| `::picker-icon` | `dropdown::part(dropdown-gutter)` is a dropdown's arrow, as [::part()](../core/07-style-element-parts-with-part.md) explains |
| `::search-text` | it's what a browser's Find in page found |
| `::spelling-error` | nothing checks spelling as players type |
| `::target-text` | it's the words a web address points at |
| `::select-listbox` | `dropdown::part(menu)` is a dropdown's list, as [::part()](../core/07-style-element-parts-with-part.md) explains |
| `::picker()` | it's the popup of a browser's own dropdown |
| `::view-transition-group-children()` | [view transitions](motion/view-transitions.md) don't nest their groups |
| `::view-transition-image-pair()` | a [view transition](motion/view-transitions.md) doesn't make this wrapper |

---

## Other spellings

Old stylesheets write some properties with `-webkit-` or `-epub-` in front, or with a name CSS has since changed.
**CrystalGUI reads each name on the left as the property on the right,** so the line works and you don't have to change
it. When you write CSS of your own, use the name on the right.

| If the stylesheet says | CrystalGUI reads it as |
|---|---|
| `-epub-caption-side` | [caption-side](layout/flow/tables.md#caption-side) |
| `-epub-text-combine` | [text-combine-upright](#properties-that-are-accepted-and-do-nothing) |
| `-epub-text-emphasis` | [text-emphasis](text/chinese-and-japanese.md#text-emphasis) |
| `-epub-text-emphasis-color` | [text-emphasis-color](text/chinese-and-japanese.md#text-emphasis-color) |
| `-epub-text-emphasis-style` | [text-emphasis-style](text/chinese-and-japanese.md#text-emphasis-style) |
| `-epub-text-orientation` | [text-orientation](#properties-that-are-accepted-and-do-nothing) |
| `-epub-text-transform` | [text-transform](text/fonts.md#text-transform) |
| `-epub-word-break` | [word-break](text/lines-and-wrapping.md#word-break) |
| `-epub-writing-mode` | [writing-mode](#properties-that-are-accepted-and-do-nothing) |
| `-webkit-align-content` | [align-content](layout/basics/flexbox.md#align-content) |
| `-webkit-align-items` | [align-items](layout/basics/flexbox.md#align-items) |
| `-webkit-align-self` | [align-self](layout/basics/flexbox.md#align-self) |
| `-webkit-animation` | [animation](motion/animations.md#animation) |
| `-webkit-animation-delay` | [animation-delay](motion/animations.md#animation-delay) |
| `-webkit-animation-direction` | [animation-direction](motion/animations.md#animation-direction) |
| `-webkit-animation-duration` | [animation-duration](motion/animations.md#animation-duration) |
| `-webkit-animation-fill-mode` | [animation-fill-mode](motion/animations.md#animation-fill-mode) |
| `-webkit-animation-iteration-count` | [animation-iteration-count](motion/animations.md#animation-iteration-count) |
| `-webkit-animation-name` | [animation-name](motion/animations.md#animation-name) |
| `-webkit-animation-play-state` | [animation-play-state](motion/animations.md#animation-play-state) |
| `-webkit-animation-timing-function` | [animation-timing-function](motion/animations.md#animation-timing-function) |
| `-webkit-app-region` | [app-region](#properties-that-are-accepted-and-do-nothing) |
| `-webkit-appearance` | [appearance](#properties-that-are-accepted-and-do-nothing) |
| `-webkit-backface-visibility` | [backface-visibility](motion/transforms.md#backface-visibility) |
| `-webkit-background-clip` | [background-clip](images/backgrounds.md#background-clip) |
| `-webkit-background-origin` | [background-origin](images/backgrounds.md#background-origin) |
| `-webkit-background-size` | [background-size](images/backgrounds.md#background-size) |
| `-webkit-border-after` | [border-block-end](logical-properties.md) |
| `-webkit-border-after-color` | [border-block-end-color](logical-properties.md) |
| `-webkit-border-after-style` | [border-block-end-style](logical-properties.md) |
| `-webkit-border-after-width` | [border-block-end-width](logical-properties.md) |
| `-webkit-border-before` | [border-block-start](logical-properties.md) |
| `-webkit-border-before-color` | [border-block-start-color](logical-properties.md) |
| `-webkit-border-before-style` | [border-block-start-style](logical-properties.md) |
| `-webkit-border-before-width` | [border-block-start-width](logical-properties.md) |
| `-webkit-border-bottom-left-radius` | [border-bottom-left-radius](borders/borders-and-corners.md) |
| `-webkit-border-bottom-right-radius` | [border-bottom-right-radius](borders/borders-and-corners.md) |
| `-webkit-border-end` | [border-inline-end](logical-properties.md) |
| `-webkit-border-end-color` | [border-inline-end-color](logical-properties.md) |
| `-webkit-border-end-style` | [border-inline-end-style](logical-properties.md) |
| `-webkit-border-end-width` | [border-inline-end-width](logical-properties.md) |
| `-webkit-border-image` | [border-image](borders/border-images.md#border-image) |
| `-webkit-border-radius` | [border-radius](borders/borders-and-corners.md#border-radius) |
| `-webkit-border-start` | [border-inline-start](logical-properties.md) |
| `-webkit-border-start-color` | [border-inline-start-color](logical-properties.md) |
| `-webkit-border-start-style` | [border-inline-start-style](logical-properties.md) |
| `-webkit-border-start-width` | [border-inline-start-width](logical-properties.md) |
| `-webkit-border-top-left-radius` | [border-top-left-radius](borders/borders-and-corners.md#border-top-left-radius) |
| `-webkit-border-top-right-radius` | [border-top-right-radius](borders/borders-and-corners.md) |
| `-webkit-box-align` | [align-items](layout/basics/flexbox.md#align-items) |
| `-webkit-box-decoration-break` | [box-decoration-break](#properties-that-are-accepted-and-do-nothing) |
| `-webkit-box-flex` | [flex-grow](layout/basics/flexbox.md#flex-grow) |
| `-webkit-box-ordinal-group` | [order](layout/basics/flexbox.md) |
| `-webkit-box-pack` | [justify-content](layout/basics/flexbox.md#justify-content) |
| `-webkit-box-shadow` | [box-shadow](borders/box-shadow.md#box-shadow) |
| `-webkit-box-sizing` | [box-sizing](layout/basics/size.md#box-sizing) |
| `-webkit-clip-path` | [clip-path](images/masks-and-clipping.md#clip-path) |
| `-webkit-column-break-after` | [break-after](layout/flow/columns.md) |
| `-webkit-column-break-before` | [break-before](layout/flow/columns.md) |
| `-webkit-column-break-inside` | [break-inside](layout/flow/columns.md) |
| `-webkit-column-count` | [column-count](layout/flow/columns.md) |
| `-webkit-column-gap` | [column-gap](layout/basics/flexbox.md#gap) |
| `-webkit-column-rule` | [column-rule](layout/basics/gap-rules.md#rule) |
| `-webkit-column-rule-color` | [column-rule-color](layout/basics/gap-rules.md#column-rule-color) |
| `-webkit-column-rule-style` | [column-rule-style](layout/basics/gap-rules.md#column-rule-style) |
| `-webkit-column-rule-width` | [column-rule-width](layout/basics/gap-rules.md#column-rule-width) |
| `-webkit-column-span` | [column-span](layout/flow/columns.md#column-span) |
| `-webkit-column-width` | [column-width](layout/flow/columns.md) |
| `-webkit-columns` | [columns](layout/flow/columns.md) |
| `-webkit-filter` | [filter](images/filters.md#filter) |
| `-webkit-flex` | [flex](layout/basics/flexbox.md#flex) |
| `-webkit-flex-basis` | [flex-basis](layout/basics/flexbox.md#flex-basis) |
| `-webkit-flex-direction` | [flex-direction](layout/basics/flexbox.md#flex-direction) |
| `-webkit-flex-flow` | [flex-flow](shorthands.md) |
| `-webkit-flex-grow` | [flex-grow](layout/basics/flexbox.md#flex-grow) |
| `-webkit-flex-shrink` | [flex-shrink](layout/basics/flexbox.md#flex-shrink) |
| `-webkit-flex-wrap` | [flex-wrap](layout/basics/flexbox.md#flex-wrap) |
| `-webkit-font-feature-settings` | [font-feature-settings](text/font-variants.md#font-feature-settings) |
| `-webkit-hyphenate-character` | [hyphenate-character](text/lines-and-wrapping.md#hyphenate-character) |
| `-webkit-justify-content` | [justify-content](layout/basics/flexbox.md#justify-content) |
| `-webkit-line-break` | [line-break](text/chinese-and-japanese.md#line-break) |
| `-webkit-logical-height` | [block-size](logical-properties.md) |
| `-webkit-logical-width` | [inline-size](logical-properties.md) |
| `-webkit-margin-after` | [margin-block-end](logical-properties.md) |
| `-webkit-margin-before` | [margin-block-start](logical-properties.md) |
| `-webkit-margin-end` | [margin-inline-end](logical-properties.md) |
| `-webkit-margin-start` | [margin-inline-start](logical-properties.md) |
| `-webkit-mask` | [mask](images/masks-and-clipping.md#mask) |
| `-webkit-mask-box-image` | [mask-border](images/masks-and-clipping.md#mask-border) |
| `-webkit-mask-box-image-outset` | [mask-border-outset](images/masks-and-clipping.md) |
| `-webkit-mask-box-image-repeat` | [mask-border-repeat](images/masks-and-clipping.md) |
| `-webkit-mask-box-image-slice` | [mask-border-slice](images/masks-and-clipping.md) |
| `-webkit-mask-box-image-source` | [mask-border-source](images/masks-and-clipping.md) |
| `-webkit-mask-box-image-width` | [mask-border-width](images/masks-and-clipping.md) |
| `-webkit-mask-clip` | [mask-clip](images/masks-and-clipping.md#mask-clip) |
| `-webkit-mask-composite` | [mask-composite](images/masks-and-clipping.md#mask-composite) |
| `-webkit-mask-image` | [mask-image](images/masks-and-clipping.md#mask-image) |
| `-webkit-mask-origin` | [mask-origin](images/masks-and-clipping.md#mask-origin) |
| `-webkit-mask-position` | [mask-position](images/masks-and-clipping.md#mask-position) |
| <a id="-webkit-mask-position-x"></a>`-webkit-mask-position-x` | [mask-position](images/masks-and-clipping.md#mask-position)'s first value, across |
| <a id="-webkit-mask-position-y"></a>`-webkit-mask-position-y` | [mask-position](images/masks-and-clipping.md#mask-position)'s second value, down |
| `-webkit-mask-repeat` | [mask-repeat](images/masks-and-clipping.md#mask-repeat) |
| `-webkit-mask-size` | [mask-size](images/masks-and-clipping.md#mask-size) |
| `-webkit-max-logical-height` | [max-block-size](logical-properties.md) |
| `-webkit-max-logical-width` | [max-inline-size](logical-properties.md) |
| `-webkit-min-logical-height` | [min-block-size](logical-properties.md) |
| `-webkit-min-logical-width` | [min-inline-size](logical-properties.md) |
| `-webkit-opacity` | [opacity](images/filters.md#opacity) |
| `-webkit-order` | [order](layout/basics/flexbox.md) |
| `-webkit-padding-after` | [padding-block-end](logical-properties.md) |
| `-webkit-padding-before` | [padding-block-start](logical-properties.md) |
| `-webkit-padding-end` | [padding-inline-end](logical-properties.md) |
| `-webkit-padding-start` | [padding-inline-start](logical-properties.md) |
| `-webkit-perspective` | [perspective](motion/transforms.md#perspective) |
| `-webkit-perspective-origin` | [perspective-origin](motion/transforms.md#perspective-origin) |
| <a id="-webkit-perspective-origin-x"></a>`-webkit-perspective-origin-x` | [perspective-origin](motion/transforms.md#perspective-origin)'s first value, across |
| <a id="-webkit-perspective-origin-y"></a>`-webkit-perspective-origin-y` | [perspective-origin](motion/transforms.md#perspective-origin)'s second value, down |
| `-webkit-print-color-adjust` | [print-color-adjust](#properties-that-are-accepted-and-do-nothing) |
| `-webkit-ruby-position` | [ruby-position](#properties-that-are-accepted-and-do-nothing) |
| `-webkit-shape-image-threshold` | [shape-image-threshold](#properties-that-are-accepted-and-do-nothing) |
| `-webkit-shape-margin` | [shape-margin](#properties-that-are-accepted-and-do-nothing) |
| `-webkit-shape-outside` | [shape-outside](#properties-that-are-accepted-and-do-nothing) |
| `-webkit-text-combine` | [text-combine-upright](#properties-that-are-accepted-and-do-nothing) |
| `-webkit-text-emphasis` | [text-emphasis](text/chinese-and-japanese.md#text-emphasis) |
| `-webkit-text-emphasis-color` | [text-emphasis-color](text/chinese-and-japanese.md#text-emphasis-color) |
| `-webkit-text-emphasis-position` | [text-emphasis-position](text/chinese-and-japanese.md#text-emphasis-position) |
| `-webkit-text-emphasis-style` | [text-emphasis-style](text/chinese-and-japanese.md#text-emphasis-style) |
| `-webkit-text-fill-color` | [fill-color](text/effects.md#fill-color) |
| `-webkit-text-orientation` | [text-orientation](#properties-that-are-accepted-and-do-nothing) |
| `-webkit-text-size-adjust` | [text-size-adjust](#properties-that-are-accepted-and-do-nothing) |
| `-webkit-text-stroke` | [stroke](text/effects.md#stroke) |
| `-webkit-text-stroke-color` | [stroke-color](text/effects.md#stroke-color) |
| `-webkit-text-stroke-width` | [stroke-width](text/effects.md#stroke-width) |
| `-webkit-transform` | [transform](motion/transforms.md#transform) |
| `-webkit-transform-origin` | [transform-origin](motion/transforms.md#transform-origin) |
| `-webkit-transform-origin-x` | [transform-origin](motion/transforms.md#transform-origin)'s first value |
| `-webkit-transform-origin-y` | [transform-origin](motion/transforms.md#transform-origin)'s second value |
| `-webkit-transform-origin-z` | [transform-origin](motion/transforms.md#transform-origin)'s third value |
| `-webkit-transform-style` | [transform-style](motion/transforms.md#transform-style) |
| `-webkit-transition` | [transition](motion/transitions.md#transition) |
| `-webkit-transition-delay` | [transition-delay](motion/transitions.md) |
| `-webkit-transition-duration` | [transition-duration](motion/transitions.md) |
| `-webkit-transition-property` | [transition-property](motion/transitions.md) |
| `-webkit-transition-timing-function` | [transition-timing-function](motion/transitions.md) |
| `-webkit-user-select` | [user-select](text/text-boxes.md#user-select) |
| `-webkit-writing-mode` | [writing-mode](#properties-that-are-accepted-and-do-nothing) |
| `clip` | [clip-path](images/masks-and-clipping.md#clip-path) |
| `grid-column-gap` | [column-gap](layout/basics/flexbox.md#gap) |
| `grid-gap` | [gap](layout/basics/flexbox.md#gap) |
| `grid-row-gap` | [row-gap](layout/basics/flexbox.md#gap) |
| `word-wrap` | [overflow-wrap](text/lines-and-wrapping.md#overflow-wrap) |

A few old names also have old values, and those are renamed too. `-webkit-box-pack: justify` is read as
`justify-content: space-between`, `-webkit-column-break-after: always` as `break-after: column`, and `clip: auto` as
`clip-path: none`.

---

## At-rules that do nothing

An at-rule is a rule that starts with `@`, such as `@media`. Most of them work. These three come with web stylesheets and
change nothing:

| At-rule | What it's for on the web | What CrystalGUI does |
|---|---|---|
| `@page` | margins and sizes for printing | reads it, and does nothing |
| `@view-transition` | animating from one web page to the next | reads it, and does nothing. [View transitions](motion/view-transitions.md) start from Java here |
| `@namespace` | choosing elements from another kind of document, such as SVG inside HTML | skips it, with a message in the game's log. The rest of the stylesheet loads |

---

## What CrystalGUI refuses

These are real CSS in a browser, and CrystalGUI doesn't have them. **It skips the line they're on and keeps the rest of
the rule.** The game's log has a message that ends with `does not take — skipping declaration`, or names the value it
couldn't use. They're listed here so you know it isn't a typing mistake of yours.

| You wrote | What it does in a browser | What to write here |
|---|---|---|
| `anchor()` | places an edge against another element's edge | [position-area](layout/positioning/anchor-positioning.md#position-area) |
| `anchor-size()` | sizes an element from another element's size | a size of its own |
| `env()` | reads a value from the device, such as the space a phone's camera takes | the value itself |
| `random()` | picks a random number | pick it in Java, and set it as a [CSS variable](../core/09-reuse-colours-and-sizes-with-variables.md) |
| `progress()` | says how far a value is between two others | work it out with [calc()](values/units.md#sums-calc-min-max-and-clamp) |
| `calc-size()` | does sums with a size such as `auto` | `auto`, or a length |
| `element()` | uses another element as a picture | a picture file, with [url()](values/url.md) |
| `device-cmyk()` | writes a colour as printer inks | the colour in [any other way](values/colours.md) |
| `attr()` with a type | uses an element's attribute as a length or a colour | a [CSS variable](../core/09-reuse-colours-and-sizes-with-variables.md) set from Java. `attr()` on its own works in [content](selectors/pseudo-elements.md#content) |
| `display: contents` | takes an element away but keeps what's inside it | put those elements in the container itself, in Java | <!-- wrong -->
| `white-space: pre-line` | keeps line breaks and joins spaces | [white-space](text/lines-and-wrapping.md#white-space): `pre-wrap`, which keeps both | <!-- wrong -->
| `@supports font-tech()` | asks whether a kind of font file works | nothing. The condition is false, so the rules inside aren't used |

**Used in:** no guides at the moment
