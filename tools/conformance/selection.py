"""Drags, clicks and copies in Chrome, and writes down what was selected, for CrystalGUI to be held to.

    python -I -X utf8 tools/conformance/selection.py                  # plays every page of selection/, about 20 seconds
    python -I -X utf8 tools/conformance/selection.py --show blocks    # one page's, printed and not kept

A point is a letter, not a pixel: [text, letter] is the letter-th character that isn't a space of the text-th piece of text that has one,
so a page laid out a pixel apart in the two is still pressed on the same letter. Empty space is [selector, x, y], as fractions of that
element's box; a page lists those in <body data-spots="selector x y; ...">. TextSelectionConformanceTest plays the same here.
"""
import argparse
import json
import random
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path[:0] = [str(HERE), str(HERE / "pictures")]
from chrome import Chrome  # noqa: E402
from record import browser, browser_version  # noqa: E402

PAGES = HERE / "selection"
OUT = HERE.parent.parent / "core/src/test/resources/conformance/selection.json"

SCRIPT = r"""
window.texts = () => {
  const out = [], walk = document.createTreeWalker(document.body, NodeFilter.SHOW_TEXT);
  while (walk.nextNode()) {
    const range = document.createRange();
    range.selectNodeContents(walk.currentNode);
    if (/\S/.test(walk.currentNode.data) && range.getClientRects().length && !walk.currentNode.parentElement.closest('button,style,script'))
      out.push(walk.currentNode);
  }
  return out;
};
window.letters = node => [...node.data.matchAll(/\S/g)].map(m => m.index);
window.point = (text, letter) => {
  const node = texts()[text], at = letters(node)[letter], range = document.createRange();
  range.setStart(node, at);
  range.setEnd(node, at + 1);
  const box = range.getClientRects()[0];
  return [box.left + box.width * .3, box.top + box.height / 2];
};
window.within = (selector, x, y) => {
  const box = document.querySelector(selector).getBoundingClientRect();
  return [box.left + box.width * x, box.top + box.height * y];
};
window.spots = () => (document.body.dataset.spots || '').split(';').filter(s => s.trim()).map(s => {
  const [selector, x, y] = s.trim().split(/\s+/);
  return [selector, +x, +y];
});
// A click on a summary closes its details, which the next drag must not inherit
const opened = [...document.querySelectorAll('details')].map(d => [d, d.open]);
window.reset = () => { opened.forEach(([d, open]) => d.open = open); getSelection().removeAllRanges(); scrollTo(0, 0); };
"""


def drags(counts, seed):
    """The same ones each time: everything, short ones, long ones, backwards ones, words, paragraphs and Shift."""
    dice = random.Random(seed)

    def spot():
        text = dice.randrange(len(counts))
        return [text, dice.randrange(counts[text])]

    yield [["press", *[0, 0]], ["move", len(counts) - 1, counts[-1] - 1], ["release"]]
    for text, count in enumerate(counts):
        yield [["press", text, 0], ["move", text, count - 1], ["release"]]
        yield [["press", text, dice.randrange(count), 2]]
        yield [["press", text, dice.randrange(count), 3]]
    for _ in range(40):
        yield [["press", *spot()], ["move", *spot()], ["release"]]
    for _ in range(12):
        yield [["press", *spot(), 2], ["move", *spot()], ["release"]]
        yield [["press", *spot(), 3], ["move", *spot()], ["release"]]
    for _ in range(12):
        yield [["press", *spot()], ["move", *spot()], ["release"], ["shift", *spot()]]


def gaps(counts, spots):
    """From each empty spot to the first letter and to the last, to it from the first, and a double and triple press."""
    first, last = [0, 0], [len(counts) - 1, counts[-1] - 1]
    for spot in spots:
        for end in (first, last):
            yield [["press", *spot], ["move", *end], ["release"]]
        yield [["press", *first], ["move", *spot], ["release"]]
        yield [["press", *spot], ["release"], ["shift", *last]]


KEYS = {"ArrowLeft": 37, "ArrowRight": 39, "ArrowUp": 38, "ArrowDown": 40, "Home": 36, "End": 35, "a": 65}
# What is held down with a key, as CDP's bits
HELD = {"shift": 8, "ctrl+shift": 10, "ctrl": 2}


def keys(counts, seed):
    """A selection, and then the keys that move its far end."""
    dice = random.Random(seed + " keys")

    def spot():
        text = dice.randrange(len(counts))
        return [text, dice.randrange(counts[text])]

    def drag():
        return [["press", *spot()], ["move", *spot()], ["release"]]

    for held, names in [("shift", ["ArrowLeft", "ArrowRight"]), ("ctrl+shift", ["ArrowLeft", "ArrowRight"]),
                        ("shift", ["ArrowUp", "ArrowDown"]), ("shift", ["Home", "End"]),
                        ("ctrl+shift", ["Home", "End"]), ("ctrl+shift", ["ArrowUp", "ArrowDown"])]:
        for name in names:
            for _ in range(5):
                yield drag() + [["key", name, held]] * dice.randrange(1, 4)
    # A word taken and extended, back over itself
    for _ in range(6):
        yield [["press", *spot(), 2], ["release"]] + [["key", "ArrowLeft", "shift"]] * 12
    yield [["press", *spot()], ["release"], ["key", "a", "ctrl"]]


def play(tab, does):
    tab.value("reset()")
    at = (0, 0)
    clicks = 1
    for what, *rest in does:
        if what == "key":
            name, held = rest
            key = {"key": name, "code": name if len(name) > 1 else "KeyA", "windowsVirtualKeyCode": KEYS[name],
                   "modifiers": HELD[held]}
            tab.call("Input.dispatchKeyEvent", {**key, "type": "rawKeyDown"})
            tab.call("Input.dispatchKeyEvent", {**key, "type": "keyUp"})
            continue
        if what != "release":
            spot = isinstance(rest[0], str)
            at = tab.value(f"within({json.dumps(rest[0])}, {rest[1]}, {rest[2]})" if spot else f"point({rest[0]}, {rest[1]})")
        mouse = {"x": at[0], "y": at[1], "button": "left"}
        if what == "press":
            clicks = rest[-1] if len(rest) > (3 if spot else 2) else 1
            for click in range(1, clicks + 1):
                if click > 1:
                    tab.call("Input.dispatchMouseEvent", {**mouse, "type": "mouseReleased", "clickCount": click - 1})
                tab.call("Input.dispatchMouseEvent", {**mouse, "type": "mousePressed", "clickCount": click})
        elif what == "move":
            tab.call("Input.dispatchMouseEvent", {**mouse, "type": "mouseMoved", "buttons": 1})
        elif what == "shift":
            tab.call("Input.dispatchMouseEvent", {**mouse, "type": "mousePressed", "clickCount": 1, "modifiers": 8})
        if what in ("release", "shift"):
            # A double press let go as a single click would put a caret where the word was
            tab.call("Input.dispatchMouseEvent", {**mouse, "type": "mouseReleased", "clickCount": 1 if what == "shift" else clicks})
    if does[-1][0] == "press":
        tab.call("Input.dispatchMouseEvent", {**mouse, "type": "mouseReleased", "clickCount": 1})
    return tab.value("getSelection().toString()")


def main():
    options = argparse.ArgumentParser()
    options.add_argument("--show", default="", help="one page, printed and not kept")
    options = options.parse_args()
    pages = {}

    def visit(tab, name):
        tab.open((PAGES / f"{name}.html").as_uri())
        tab.value(SCRIPT + "; 1")
        texts = tab.value("texts().map(t => [t.data, letters(t).length])")
        counts = [count for _, count in texts]
        spots = tab.value("spots()")
        made = gaps(counts, spots) if spots else [*drags(counts, name), *keys(counts, name)]
        cases = [[does, play(tab, does)] for does in made]
        pages[name] = {"html": (PAGES / f"{name}.html").read_text(encoding="utf-8"), "texts": [text for text, _ in texts], "cases": cases}

    names = [options.show] if options.show else sorted(each.stem for each in PAGES.glob("*.html"))
    chrome = browser()
    with Chrome(chrome, tabs=3, width=800, height=2000) as running:
        lost = running.each(names, visit)
    if lost:
        raise SystemExit(f"not played: {lost}")
    if options.show:
        for does, text in pages[options.show]["cases"]:
            print(json.dumps(does), json.dumps(text, ensure_ascii=False))
        return
    lines = [json.dumps("chrome") + ": " + json.dumps(browser_version(chrome))]
    for name in names:
        page = pages[name]
        lines.append(json.dumps(name) + ": {\n\"html\": " + json.dumps(page["html"], ensure_ascii=False) + ",\n\"texts\": "
                     + json.dumps(page["texts"], ensure_ascii=False) + ",\n\"cases\": [\n"
                     + ",\n".join(json.dumps(case, ensure_ascii=False) for case in page["cases"]) + "\n]}")
    OUT.write_text("{\n" + ",\n".join(lines) + "\n}\n", encoding="utf-8", newline="\n")
    print(f"{sum(len(page['cases']) for page in pages.values())} selections of {len(names)} pages, Chrome {browser_version(chrome)}")


if __name__ == "__main__":
    main()
