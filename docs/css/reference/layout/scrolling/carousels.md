---
title: Carousels and scroll markers
description: Every value for adding dots, arrow buttons and a highlighted table of contents to things that scroll.
sidebar_position: 3
kind: reference
---

# Carousels and scroll markers

<!-- remake: python tools/studio/studio.py take css/reference/layout/scrolling/carousels -->

A **carousel** is a row of pictures or cards that you look through one at a time, like the screenshots on a mod's
download page. Under it is a dot for each one, and beside it an arrow each way. Here is one, with its arrows being
clicked:

<p><img src="../../../../../images/css/reference/layout/scrolling/carousels/carousel.webp" alt="A clip of a carousel of pet names. The right arrow is clicked three times, and each click slides the next coloured card in and moves the white dot along. Then the left arrow brings them back" width="880"></p>

<details>
<summary>The CSS in this picture</summary>

Leaving out the background and the captions:

```css
.hold { align-items: center; gap: 8px; }
.track {
    width: 270px; height: 140px;
    flex-direction: row; overflow: hidden; scroll-snap-type: x mandatory; scroll-behavior: smooth;
    scroll-duration: 0.3s;
}
.slide {
    width: 270px; height: 140px;
    flex-shrink: 0; scroll-snap-align: start; align-items: center; justify-content: center;
}
.track::scroll-marker-group {
    height: 22px;
    gap: 8px; align-items: center; justify-content: center;
}
.slide::scroll-marker {
    width: 12px; height: 12px;
    content: "";
}
.track { scroll-marker-group: after; }
.track::scroll-button(left) { content: "<"; }
.track::scroll-button(right) { content: ">"; }
.hold { width: 270px; }
.track::scroll-button(left) { left: 6px; }
.track::scroll-button(right) { right: 6px; }
.track::scroll-button(*) {
    position: absolute; top: 55px; z-index: 2;
    width: 30px; height: 30px;
    align-items: center; justify-content: center;
    line-height: 30px; text-align: center;
}
.track::scroll-button(*):disabled { opacity: 0.3; }
```

</details>

### Things you can make

Same carousel, different dots:

<p><img src="../../../../../images/css/reference/layout/scrolling/carousels/make.webp" alt="Four carousels. A wolf skin picker with round white dots. A screenshot of a sunset with a long gold bar for the current slide. A tutorial step with a pickaxe and green dots. A featured sword in a shop with pink square markers" width="880"></p>

- **A skin picker:** plain round dots, with the current one white.
- **Screenshots:** the current dot is wider, which is one extra line on `:target-current`.
- **A tutorial:** one step per slide, and the dots double as a progress indicator.
- **A featured item:** a marker is an ordinary element to style, so it doesn't have to be round.

<details>
<summary>The CSS for these</summary>

**A skin picker**

```css
.scene { flex-direction: column; gap: 12px; }
.t {
    width: 226px; height: 160px;
    flex-direction: row; overflow: hidden; scroll-snap-type: x mandatory; scroll-marker-group: after;
    border-radius: 20px; background: #1d2431;
}
.t::scroll-marker-group { gap: 9px; justify-content: center; }
.s {
    width: 226px; height: 160px;
    flex-shrink: 0; align-items: center; justify-content: center; scroll-snap-align: start;
}
.s text { font-size: 19px; }
.s .e { font-size: 84px; }
.s::scroll-marker {
    width: 14px; height: 14px;
    border-radius: 7px; background-color: #5b6b85;
    content: "";
}
.s::scroll-marker:target-current { background-color: #ffffff; }
```

**Screenshots**

```css
.scene { flex-direction: column; gap: 12px; }
.t {
    width: 226px; height: 160px;
    flex-direction: row; overflow: hidden; scroll-snap-type: x mandatory; scroll-marker-group: after;
    border-radius: 20px; background: #4a3f22;
}
.t::scroll-marker-group { gap: 9px; justify-content: center; }
.s {
    width: 226px; height: 160px;
    flex-shrink: 0; align-items: center; justify-content: center; scroll-snap-align: start;
}
.s text { font-size: 19px; }
.s .e { font-size: 84px; }
.s::scroll-marker {
    width: 14px; height: 14px;
    border-radius: 7px; background-color: #6b5a2e;
    content: "";
}
.s::scroll-marker:target-current { background-color: #f6c453; }
.s::scroll-marker:target-current { width: 42px; }
```

**A tutorial**

```css
.scene { flex-direction: column; gap: 12px; }
.t {
    width: 226px; height: 160px;
    flex-direction: row; overflow: hidden; scroll-snap-type: x mandatory; scroll-marker-group: after;
    border-radius: 20px; background: #2f4a3a;
}
.t::scroll-marker-group { gap: 9px; justify-content: center; }
.s {
    width: 226px; height: 160px;
    flex-shrink: 0; align-items: center; justify-content: center; scroll-snap-align: start;
}
.s text { font-size: 19px; }
.s .e { font-size: 84px; }
.s::scroll-marker {
    width: 14px; height: 14px;
    border-radius: 7px; background-color: #3f6b50;
    content: "";
}
.s::scroll-marker:target-current { background-color: #86efac; }
```

**A featured item**

```css
.scene { flex-direction: column; gap: 12px; }
.t {
    width: 226px; height: 160px;
    flex-direction: row; overflow: hidden; scroll-snap-type: x mandatory; scroll-marker-group: after;
    border-radius: 20px; background: #4a2b45;
}
.t::scroll-marker-group { gap: 9px; justify-content: center; }
.s {
    width: 226px; height: 160px;
    flex-shrink: 0; align-items: center; justify-content: center; scroll-snap-align: start;
}
.s text { font-size: 19px; }
.s .e { font-size: 84px; }
.s::scroll-marker {
    width: 14px; height: 14px;
    border-radius: 7px; background-color: #7a4a72;
    content: "";
}
.s::scroll-marker:target-current { background-color: #f472b6; }
.s::scroll-marker { border-radius: 4px; }
```

</details>

CSS makes the dots and the arrows for you. You write no Java for them: no click handlers, and nothing to keep in step.

The carousel itself is an element that scrolls sideways and [snaps](scroll-snapping.md#scroll-snap-type-and-scroll-snap-align)
to each element inside it. We'll call it the **track**, and each element inside it a **slide**:

```java
UIElement track = new UIElement();
track.addClass("track");
for (String name : List.of("Rex", "Luna", "Fang", "Moss")) {
    UIElement slide = new UIElement();
    slide.addClass("slide");
    slide.append(new UIText(name));
    track.append(slide);
}
```

```css
.track {
    flex-direction: row;
    width: 270px;
    height: 140px;
    overflow: hidden;
    scroll-snap-type: x mandatory;
    scroll-behavior: smooth;
    scroll-marker-group: after;
}

.slide {
    width: 270px;
    height: 140px;
    scroll-snap-align: start;
}

.slide::scroll-marker {
    content: "";
    width: 12px;
    height: 12px;
    border-radius: 6px;
    background-color: gray;
}

.slide::scroll-marker:target-current {
    background-color: white;
}
```

The dots are called **scroll markers**. Each slide asks for one with `::scroll-marker`, and the track gathers them
into one element, the **marker group**, because of `scroll-marker-group: after`.

| Name | What it does |
|---|---|
| [scroll-marker-group](#scroll-marker-group) | makes the marker group, before or after the track |
| [::scroll-marker](#scroll-marker) | the marker one slide gets |
| [:target-current](#target-current-target-before-and-target-after) | the marker for the slide you're on |
| [::scroll-button()](#scroll-button) | arrow buttons that scroll the track |
| [scroll-target-group](#scroll-target-group) | makes links you wrote yourself act as markers |

---

## scroll-marker-group

Makes one element to hold the markers of everything inside a scrolling element, and says which side of it to put it.

```css
.track {
    scroll-marker-group: after;
}

.track::scroll-marker-group {
    gap: 8px;
    justify-content: center;
}
```

`::scroll-marker-group` is that element. It lies **beside** the track, not inside it, so it stays put while the slides
move. It starts as a row.

<p><img src="../../../../../images/css/reference/layout/scrolling/carousels/marker-group.webp" alt="The pet carousel twice. With scroll-marker-group after, the row of dots is under the slides. With before, it's above them" width="880"></p>

<details>
<summary>The CSS in this picture</summary>

Leaving out the background and the captions:

```css
.hold { align-items: center; gap: 8px; }
.track {
    width: 270px; height: 140px;
    flex-direction: row; overflow: hidden; scroll-snap-type: x mandatory; scroll-behavior: smooth;
    scroll-duration: 0.3s;
}
.slide {
    width: 270px; height: 140px;
    flex-shrink: 0; scroll-snap-align: start; align-items: center; justify-content: center;
}
.track::scroll-marker-group {
    height: 22px;
    gap: 8px; align-items: center; justify-content: center;
}
.slide::scroll-marker {
    width: 12px; height: 12px;
    content: "";
}
.track { scroll-marker-group: after; }
.track::scroll-button(left) { content: "<"; }
.track::scroll-button(right) { content: ">"; }
.hold { width: 270px; }
.track::scroll-button(left) { left: 6px; }
.track::scroll-button(right) { right: 6px; }
.track::scroll-button(*) {
    position: absolute; top: 55px; z-index: 2;
    width: 30px; height: 30px;
    align-items: center; justify-content: center;
    line-height: 30px; text-align: center;
}
.track::scroll-button(*):disabled { opacity: 0.3; }
.track::scroll-button(*) { display: none; }
```

</details>

**Values**

| Value | What it does | Try |
|---|---|---|
| `none` | no marker group, and no markers | `scroll-marker-group: none` |
| `after` | puts the group after the track | `scroll-marker-group: after` |
| `before` | puts the group before the track | `scroll-marker-group: before` |
| `after tabs` or `after links` | the same as `after`. On the web these words tell screen readers what the markers are | `scroll-marker-group: after tabs` |

- **The group is laid out by whatever holds the track,** so in a column, `after` means under it. Put the track in an
  element of its own if you want the group to stay with it.
- **It only works on an element that scrolls,** one with [overflow](scrolling.md#overflow) other than
  `visible`.

**How it combines:** the dots only appear for elements that have a `::scroll-marker` with [content](../../selectors/pseudo-elements.md#content).

**Default:** `none` · **Inherited:** no · **Animates:** no

---

## ::scroll-marker

The marker for one element. Pressing it scrolls the track to that element.

```css
.slide::scroll-marker {
    content: "";
    width: 12px;
    height: 12px;
    background-color: gray;
}
```

**It needs [content](../../selectors/pseudo-elements.md#content), or there's no marker.** `""` is an empty one, which you
give a size and a colour. Text makes a labelled one.

Six looks for the same four markers:

<img src="../../../../../images/css/reference/layout/scrolling/carousels/markers.webp" alt="Six carousels, each on its third slide. Their markers are round dots, flat bars, dots whose current one is long, numbered circles, the pets' names, and dots coloured gold up to the current one" width="880">

<details>
<summary>The CSS in this picture</summary>

Leaving out the background and the captions:

```css
.hold { align-items: center; gap: 8px; }
.track {
    width: 270px; height: 140px;
    flex-direction: row; overflow: hidden; scroll-snap-type: x mandatory; scroll-behavior: smooth;
    scroll-duration: 0.3s;
}
.slide {
    width: 270px; height: 140px;
    flex-shrink: 0; scroll-snap-align: start; align-items: center; justify-content: center;
}
.track::scroll-marker-group {
    height: 22px;
    gap: 8px; align-items: center; justify-content: center;
}
.slide::scroll-marker {
    width: 12px; height: 12px;
    content: "";
}
.track { scroll-marker-group: after; }
.track { width: 270px; height: 90px; }
.slide { height: 90px; }
.track { scroll-initial-target: none; }
.s2 { scroll-initial-target: nearest; }
.bars .slide::scroll-marker { width: 34px; height: 5px; }
.grow .slide::scroll-marker:target-current { width: 36px; }
.nums .track { counter-reset: slide; }
.nums .slide { counter-increment: slide; }
.nums .slide::scroll-marker {
    width: 22px; height: 22px;
    text-align: center;
    content: counter(slide);
}
.names .s0::scroll-marker { content: "Rex"; }
.names .s1::scroll-marker { content: "Luna"; }
.names .s2::scroll-marker { content: "Fang"; }
.names .s3::scroll-marker { content: "Moss"; }
.names .slide::scroll-marker {
    width: 54px; height: 22px;
    text-align: center;
}
```

</details>

```css
/* The current one stretches */
.slide::scroll-marker:target-current {
    width: 36px;
}

/* Numbers */
.track {
    counter-reset: slide;
}

.slide {
    counter-increment: slide;
}

.slide::scroll-marker {
    content: counter(slide);
}
```

- **A marker takes the slide's rules, but sits in the group.** `.slide::scroll-marker` chooses by what the slide is,
  while the marker inherits its text colour and size from the group.
- **States go after it,** such as `::scroll-marker:hover`.
- **Pressing it brings the slide into view** at the place its [scroll-snap-align](scroll-snapping.md#scroll-snap-type-and-scroll-snap-align)
  says, or its start if it says none.
- **The Tab key stops once at a marker group,** on the current marker. The arrow keys, Home and End move between the
  markers and scroll to them. Tab reaches each button, and Space or Enter presses it.

---

## :target-current, :target-before and :target-after

Choose a marker by where you are. `:target-current` is the marker of the slide you've scrolled to, `:target-before`
every marker before it, and `:target-after` every marker after it.

```css
.slide::scroll-marker:target-before {
    background-color: gold;
}
```

In the last carousel above, that rule fills the dots you've passed, like a progress bar.

- **It follows every kind of scrolling:** the wheel, an arrow, a press on a marker or Java's `scrollTo`.
- **Exactly one marker in a group is current.**

---

## ::scroll-button()

An arrow button that scrolls the element it's written on. The word in the brackets says which way.

The clip at the top of the page shows the two of them, the right one pressed three times and the left one three times
back, each greyed out when there's nowhere further to go.

```css
.track::scroll-button(left) {
    content: "<";
}

.track::scroll-button(right) {
    content: ">";
}

.track::scroll-button(*) {
    width: 30px;
    height: 30px;
    line-height: 30px;
    text-align: center;
}

.track::scroll-button(*):disabled {
    opacity: 0.3;
}
```

**Like a marker, it needs `content`.** A press scrolls by a little less than one view, then snaps if the track snaps.
At the end of its way, the button is [:disabled](../../../core/06-style-hovered-pressed-and-disabled-states.md).

**Values**

| In the brackets | The button it chooses |
|---|---|
| `left` or `inline-start` | scrolls left |
| `right` or `inline-end` | scrolls right |
| `up` or `block-start` | scrolls up |
| `down` or `block-end` | scrolls down |
| `prev` | back along the way the track runs: left or up |
| `next` | on along the way the track runs: right or down |
| `*` | every button, to style them together |

**The buttons lie beside the track, before it,** as the marker group does. To put them on top of the slides, as in the
clip at the top, place them with [position](../positioning/position.md#position):

```css
.track::scroll-button(*) {
    position: absolute;
    top: 55px;
    z-index: 2;
}

.track::scroll-button(left) {
    left: 6px;
}

.track::scroll-button(right) {
    right: 6px;
}
```

---

## scroll-target-group

Turns links you add yourself into scroll markers, such as the list of contents beside a long guide. The link for the
part on screen is `:target-current`.

<p><img src="../../../../../images/css/reference/layout/scrolling/carousels/contents.webp" alt="A clip of a list of three pet kinds beside a long list. As the long list scrolls, the gold highlight moves down the contents. Then a click on the first entry scrolls the list back to the top" width="880"></p>

<details>
<summary>The CSS in this picture</summary>

Leaving out the background and the captions:

```css
.list {
    width: 200px; height: 190px;
    border: 2px solid #7f8da5;
}
.list { height: 230px; }
.section { flex-shrink: 0; }
.head {
    height: 34px;
    flex-shrink: 0; align-items: center; justify-content: center;
}
.b .head { position: sticky; top: 0; }
.contents { gap: 6px; padding: 8px; }
.contents { scroll-target-group: auto; }
.link { padding: 6px 12px; width: 120px; }
.list {
    height: 190px;
    scroll-behavior: smooth; scroll-duration: 0.3s;
}
.space { height: 60px; flex-shrink: 0; }
```

</details>

A link here is any element with an `href` of `#` and an element's id:

```java
UIText link = new UIText("Cats");
link.set(Attribute.HREF, "#cats");

UIElement section = new UIElement();
section.setId("cats");
```

```css
.contents {
    scroll-target-group: auto;
}

.contents text:target-current {
    color: gold;
}
```

**Values**

| Value | What it does | Try |
|---|---|---|
| `none` | links inside it are ordinary elements | `scroll-target-group: none` |
| `auto` | links inside it scroll to what they name, and take `:target-current` | `scroll-target-group: auto` |

**How it combines:** clicking a link scrolls its target into view, and the link is `:target-current` while that part is the one on screen. A link outside the group does neither.

**Default:** `none` · **Inherited:** no · **Animates:** no

