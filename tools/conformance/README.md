# How close is CrystalGUI to Chrome? Run the tests yourself

CrystalGUI reads the same CSS that you'd write for a website. So a rule should do the same thing here as it does in Chrome.
These tests check that. **We didn't write them:** they come from the people who make browsers, the group that sets the standard
for text, and a layout library that other engines are built on.

Each test asks a small question, such as *where does Chrome put this element?* We saved Chrome's answers, and this command
compares them with CrystalGUI's. [Today's scores](../../README.md#how-close-is-it-to-chrome) are in the project's README, and
[SCORES.md](SCORES.md) also has everything that was left out.

## Run them

You need [Git](https://git-scm.com/) and Java 25. You don't need Chrome.

```bash
git clone --recursive https://github.com/CrystalGraphics/CrystalGUI.git
cd CrystalGUI
./gradlew conformance
```

On Windows' Command Prompt, the last line is `gradlew conformance`.

The first time, it builds CrystalGUI and downloads Unicode's test files, about 20 MB. Then it prints a table with a line for each group of
tests: how many came out right, how many there are, and the percentage.

```text
CrystalGUI against Chrome

  Property names         764 of       764   100.0%
  Grid                   662 of       716    92.4%
  ...

Every failure, beside Chrome's answer:
  file:///.../build/conformance/index.html
```

**A low score isn't an error.** The command finishes normally, however many tests fail. If a group can't be run at all, its line says *not run*, and why.

## See what failed

Open the address on the last line in your browser. Pick a group, and you'll see every check that CrystalGUI fails. *What Chrome does* is on the
left, and *what CrystalGUI did* is on the right.

- **Click a test's name** to open the original online. The web platform tests run right there, so you can watch your own browser take them.
- **Search** for a property, such as `flex-wrap`, or for part of a test's name.
- ***What was left out, and why*** counts the checks that aren't part of the score.

## Run only some of them

One group:

```bash
./gradlew conformance --suite=grid
```

The groups are `names`, `reading`, `computed`, `movement`, `web_animations`, `grid`, `flexbox`, `css_flexbox`, `css_tables`, `block`, `float`, `grid_lanes`, `text`, `svg_pictures`, `svg_animations` and
`css_pictures`. The last is about 21,000 pictures, so it only runs when you name it.

The picture groups need a graphics card, and download web-platform-tests the first time (about 70 MB, 350 MB on disk).

Only the checks that mention something, in every group:

```bash
./gradlew conformance --only=flex-wrap
```

## Acid2

```
python tools/conformance/acid2.py
python tools/conformance/acid2.py --rhi vulkan
```

The best-known browser test, a face drawn from floats, tables, fixed backgrounds and broken CSS. This draws it and
counts the pixels that differ from Chrome's picture of the same page.

## Check Chrome's answers too

You don't have to believe that we wrote down what Chrome said. This asks your own copy of Chrome all the same questions, then compares
CrystalGUI with those answers:

```bash
./gradlew conformance --record
```

It needs Google Chrome and Python 3. The first time, it also downloads the tests themselves. Before the scores, it says how
many of your Chrome's answers are the same as ours.

For the picture groups it takes your Chrome's pictures too, and keeps them. From then on each picture group says how many
tests pass, how many match Chrome, and how many do both, and only the last counts in the table. A newer Chrome can answer a few of them differently, so it also says which version each of us asked.

## What the tests are, and who made them

### web-platform-tests, the browsers' own tests

[web-platform-tests](https://github.com/web-platform-tests/wpt) is the test suite that browser makers share, so that a page works the
same in all of them. It started in 2010, and it's
[looked after by](https://www.bocoup.com/blog/wpt-an-overview-and-history) Apple, Google, Microsoft, Mozilla, the W3C and others.

**Why it matters:** this is how browsers themselves are judged. Chrome, Edge, Firefox and Safari are
[scored on it in public](https://wpt.fyi), and every year their makers
[choose parts of it to get right together](https://wpt.fyi/interop-2026). Anybody can
[run the tests in their own browser](https://wpt.live).

| Tests | What they ask |
|---|---|
| **[Reading CSS](https://github.com/web-platform-tests/wpt/tree/master/css)** | *Is `color: #FEDCBA` a colour?* Values that are nearly right are in there too, and those have to be refused. The tests are in the `parsing` folder of each part of CSS, [such as colours](https://github.com/web-platform-tests/wpt/tree/master/css/css-color/parsing) |
| **[Computed values](https://github.com/web-platform-tests/wpt/tree/master/css)** | *In `40px` text, how much is `calc(10px - 0.5em)`?* Half of `40px` is `20px`, so it has to come to `-10px`. Reading a value only asks whether it's allowed, and this asks what it comes to. They're the files in the `parsing` folders with `computed` in their names, [such as the one for the space between letters](https://github.com/web-platform-tests/wpt/blob/master/css/css-text/parsing/letter-spacing-computed.html) |
| **[Movement](https://github.com/web-platform-tests/wpt/tree/master/css)** | *Something turns from 100 to 180 degrees. An eighth of the way through, is it at 110?* They're in the `animation` folders, [such as the one for turning and moving](https://github.com/web-platform-tests/wpt/tree/master/css/css-transforms/animation) |
| **[Web Animations API](https://github.com/web-platform-tests/wpt/tree/master/web-animations)** | *Pause an animation halfway, then run it backwards. Where is it, and what does it say it's doing?* They're written in JavaScript, so we rewrote them in Java |
| **[SVG pictures and animations](https://github.com/web-platform-tests/wpt/tree/master/svg)** | *Does this drawing look the same as it does in Chrome?* Nearly half of the pictures, and nearly all of the animations, are from [the W3C's own SVG test suite](https://www.w3.org/Graphics/SVG/Test/20110816/) of 2011. The W3C sets the SVG standard, and the group behind it published them to check that a program follows it |
| **[CSS pictures](https://github.com/web-platform-tests/wpt/tree/master/css)** | *Does this page look the same as the page it says it should, and as it does in Chrome?* About 21,000 of them, so they only run when you name them |
| **[The part of grid that's about subgrids](https://github.com/web-platform-tests/wpt/tree/master/css/css-grid/subgrid)** | *Do the insides of separate cards line up with each other?* |
| **[Flexbox](https://github.com/web-platform-tests/wpt/tree/master/css/css-flexbox)** | *Where does each card in a row or a column go, and how big is it?* |

### Unicode's tests for text

[Unicode](https://www.unicode.org) decides what every letter and emoji is on every computer, and it sets the rules for how text works.
It publishes [test files](https://www.unicode.org/Public/18.0.0/ucd/auxiliary/) for those rules.
[The biggest one](https://www.unicode.org/Public/18.0.0/ucd/BidiTest.txt) is about text that mixes left-to-right languages, such as
English, with right-to-left ones, such as Arabic.

They ask things like *can a line end here?* and *is this one character?* An emoji with a skin tone is stored as two, for example, but
the arrow keys have to step over it as one.

**Why it matters:** these are the rules' own tests, written by the people who write the rules. Chrome leaves most of this work to a library called
[ICU](https://github.com/unicode-org/icu), and ICU is
[tested with these same files](https://github.com/unicode-org/icu/tree/main/icu4c/source/test/testdata).

### Taffy's tests for layout

[Taffy](https://github.com/DioxusLabs/taffy) is a layout library. The Zed editor, the Bevy game engine and the Servo browser use it, and
CrystalGUI's own layout started from a Java version of it. Its tests are hundreds of small pages for
[flexbox](https://github.com/DioxusLabs/taffy/tree/main/test_fixtures/flex) and
[grid](https://github.com/DioxusLabs/taffy/tree/main/test_fixtures/grid), and each is about one detail, such as what happens when an
element is too wide for its row. It also has pages for stacked blocks, floats and
[masonry](https://github.com/DioxusLabs/taffy/tree/main/test_fixtures/grid_lanes), which are the `block`, `float` and `grid_lanes` groups.
The pages with stacked blocks are asked as flexbox columns, in Chrome and here.

**Why it matters:** the right answers aren't Taffy's, and they aren't ours. We open every page in Chrome and measure where it puts each
element. One element that's more than a pixel out, and the whole page counts as wrong.

### Chromium's own list of CSS properties

Chromium is the browser that Chrome is built on, and its source code has
[one file with every CSS property it knows](https://github.com/chromium/chromium/blob/main/third_party/blink/renderer/core/css/css_properties.json5).
We ask CrystalGUI about each one.

**Why it matters:** we can't leave anything out quietly. But this only shows that we accept a name, and not that everything about it works.
The other tests are for that. [This is what happens to each one](#what-happens-to-every-css-property).

## What happens to every CSS property

**Chromium's source lists 836 property names, and this is what happens to each one here:**

| How many | What happens | Why |
|---|---|---|
| **702** | they do something here | |
| **38** | they're accepted, but have nothing to do here | 15 are about web pages and browsers, such as the size of a page inside another page. 5 are for touch screens and phones, 5 are for printing, and 3 are for a Mac's text smoothing, very bright screens and reading text aloud. The last 10 are hints, or choices that CrystalGUI makes by itself |
| **24** | they're accepted, but do nothing yet | we haven't built what they need: text that runs from top to bottom, text that wraps around a shape, maths formulas, large first letters, and a few smaller things |
| **72** | they aren't for styling an element | 36 are Chromium's own, so no stylesheet can use them. The other 36 belong inside a rule such as `@font-face` or `@page` |

So a stylesheet can use 764 of them, and CrystalGUI accepts all 764.
[This page names each one that does nothing](https://github.com/CrystalGraphics/CrystalGUI-Docs/blob/main/css/reference/web-compatibility.md), and says what to use instead.

## How a score is counted

1. **The right answer is never ours.** It's Chrome's, or it's in the test's own file.
2. **A feature that CrystalGUI doesn't have is a failure.** Text that runs from top to bottom is an example.
3. **A check is left out only for a reason that's printed with the score:**
   - Chrome fails it too
   - it's about something that isn't CSS, such as a form's button
   - it's for printing
   - our test player can't ask it yet. Those are named *not played yet*, and they're still to do
   An extra of ours is the one exception to rule 1: a value CrystalGUI takes on purpose and the guide teaches, such as
   `max-lines: none`, counts as right where refusing it is all the test asks. Each is listed in the suite's `-ours.txt`, and
   the score says how many there are.
4. **A number can only be off by its rounding.** For movement, that's two decimal places, as in the tests' own comparison. A
   `font-weight` can be `0.25` off, because Chrome keeps weights in quarter steps: it says `889.75` where the sum comes to `890`.
5. **Everybody runs the same versions:** one commit of web-platform-tests, one of Taffy, Unicode 18, and Chrome 159's answers.

## How a picture is judged

A picture test names a second page, its *reference*, which has to look the same: it draws the answer some simpler way. Some name a
page that has to look different instead. CrystalGUI draws both and compares every pixel, allowing only the difference the test
itself writes down. Browsers are scored this way on [wpt.fyi](https://wpt.fyi).

Two wrong pictures can be the same picture, blank ones most of all. So a test that looks like its reference and not like
Chrome's picture of it fails too. Those are listed by name, in `pictures-css-not-chrome.txt` and its neighbours, so the score is
the same without Chrome. A test that names no reference can only be held against Chrome's picture, and is left out until
`--record` has taken one.

## If you're changing CrystalGUI

Each group has a list of the checks that fail today, such as `grid-failing.txt`, in `core/src/test/resources/conformance`. **A list can only
get shorter.** Say you've fixed something about `flex-wrap`:

1. Run `./gradlew conformance --only=flex-wrap`. Under a group's score, it lists what's *now right* and what's *no longer right*.
2. When nothing is *no longer right*, run the whole command.
3. Take the shorter lists, which also updates [the table of scores](SCORES.md):

   ```bash
   python tools/conformance/scores.py --accept
   ```

   It refuses a list that has gained a failure.
4. Commit the lists with your fix.

The same tests run with CrystalGUI's others, so a change that breaks one of these checks fails the build. To run one group that way:

```bash
./gradlew :core:test --tests "com.crystalgui.conformance.LayoutConformanceTest"
```

## What's in this folder

| File | What it does |
|---|---|
| `record.py`, with `listen.js`, `report.js` and `run.js` | plays web-platform-tests in Chrome, and writes down every question with Chrome's answer |
| `layout.py`, with `layout.js` | asks Chrome where it puts each element of the layout pages |
| `names.py` | writes down the property names in Chromium's source |
| `wpt.py`, `unicode.py` | download the tests, once for every copy of CrystalGUI on your computer |
| `unicode_tables.py` | makes CrystalGraphics' tables of characters from Unicode's files |
| `scores.py` | prints the table of scores, and takes the new lists |
| `SCORES.md` | today's scores, with everything that was left out |

The Java that plays the answers is in `core/src/test/java/com/crystalgui/conformance`, and starts at `Conformance`.
