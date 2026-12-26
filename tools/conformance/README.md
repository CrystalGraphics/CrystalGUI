# How close is CrystalGUI to Chrome? Run the tests yourself

CrystalGUI reads the same CSS that you'd write for a website. So a rule should do the same thing here as it does in Chrome.
These tests check that. **We didn't write them:** they come from the people who make browsers, the group that sets the standard
for text, and a layout library that other engines are built on.

Each test asks a small question, such as *where does Chrome put this element?* We saved Chrome's answers, and this command
compares them with CrystalGUI's.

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

The groups are `names`, `reading`, `movement`, `grid`, `flexbox`, `text`, `svg_pictures`, `svg_animations` and
`css_pictures`. The last is about 21,000 pictures, so it only runs when you name it.

The picture groups need a graphics card, and download web-platform-tests the first time (about 70 MB, 350 MB on disk).

Only the checks that mention something, in every group:

```bash
./gradlew conformance --only=flex-wrap
```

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

## What each group is

| Group | What it asks | Who made it |
|---|---|---|
| **Property names** | is every CSS property in Chrome's own source code known here? | [Chromium's list](https://github.com/chromium/chromium/blob/main/third_party/blink/renderer/core/css/css_properties.json5). Knowing a name doesn't mean that everything about the property works. The other groups test that |
| **Reading CSS** | is a value taken or refused, as Chrome does? | [web-platform-tests](https://github.com/web-platform-tests/wpt), the tests that browser makers share |
| **Movement** | partway through an animation or a transition, is the value the same? | web-platform-tests |
| **Grid**, **Flexbox** | is every element where Chrome puts it, to within a pixel? | [Taffy](https://github.com/DioxusLabs/taffy), a layout library. The grid tests also have web-platform-tests' pages about subgrids |
| **SVG pictures**, **SVG animations**, **CSS pictures** | drawn by CrystalGUI, does the test's page look like the page it says it should? | web-platform-tests, among them the W3C's SVG suite |
| **Text** | which way does each letter run, where can a line break, and what's one character, or one word? | [Unicode](https://www.unicode.org/reports/tr41/), which sets the standard for text on every computer. The answers are in its files, so Chrome isn't asked |

## How a score is counted

1. **The right answer is never ours.** It's Chrome's, or it's in the test's own file.
2. **A feature that CrystalGUI doesn't have is a failure.** Vertical writing is an example.
3. **A check is left out only for a reason that's printed with the score:**
   - Chrome fails it too
   - it's about something that isn't CSS, such as a form's button
   - it's for printing
   - our test player can't ask it yet. Those are named *not played yet*, and they're still to do
4. **Everybody runs the same versions:** one commit of web-platform-tests, one of Taffy, Unicode 18, and Chrome 159's answers.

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
| `layout.py`, with `layout.js` | asks Chrome where it puts each element of the grid and flexbox pages |
| `names.py` | writes down the property names in Chromium's source |
| `wpt.py`, `unicode.py` | download the tests, once for every copy of CrystalGUI on your computer |
| `unicode_tables.py` | makes CrystalGraphics' tables of characters from Unicode's files |
| `scores.py` | prints the table of scores, and takes the new lists |
| `SCORES.md` | today's scores, with everything that was left out |

The Java that plays the answers is in `core/src/test/java/com/crystalgui/conformance`, and starts at `Conformance`.
