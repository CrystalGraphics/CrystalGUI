"""Writes docs/css/MAP.md: everything you can write in CSS, sorted by what it's for, then every property A to Z.

    python tools/docs/css_map.py            # writes it
    python tools/docs/css_map.py --check    # fails if it is out of date

Properties come from the headings and anchors of the reference pages (css_properties.py). One that is on no row stops
the script, so a new property on a page needs a row here only where its page has none that takes it. Everything else
(selectors, rules, functions, units) is written on its row by hand, and has to be named on the page its row links to.
"""
import collections
import pathlib
import re
import sys

sys.path.insert(0, str(pathlib.Path(__file__).resolve().parent))
import css_properties as properties  # noqa: E402

CSS = properties.ROOT / "docs/css"
MAP = CSS / "MAP.md"
SVG = properties.ROOT / "docs/svg/reference"
REFERENCE = properties.REFERENCE

places = collections.OrderedDict()   # (page, property) -> anchor
for name, found in properties.entries().items():
    for page, anchor in found:
        places[page, name] = anchor
left = dict(places)                  # what no row has taken yet
used = []                            # what was put in by hand, with the page that has to name it


def P(what, page, *patterns):
    """A row of the properties on `page` that match, or all that are left. What follows the | isn't part of the link."""
    got = [(n, a) for (p, n), a in places.items()
           if p == page + ".md" and (p, n) in left and (not patterns or any(re.fullmatch(x, n) for x in patterns))]
    for n, _ in got:
        del left[page + ".md", n]
    if not got:
        sys.exit(f"css_map.py: the row {what!r} has nothing on it")
    return what, page, " · ".join(f"[{n}](reference/{page}.md#{a})" for n, a in got), [n for n, _ in got]


def K(what, page, *codes):
    """A row of selectors, rules, functions or units, whose name opens `page`."""
    used.extend((x, page) for x in codes)
    return what, page, " · ".join(f"`{x}`" for x in codes), []


LOGICAL = re.findall(r'<a id="([^"]+)"', (REFERENCE / "logical-properties.md").read_text(encoding="utf-8"))


def G(what, pattern):
    """A row of the names on the logical properties page that match."""
    got = [i for i in dict.fromkeys(LOGICAL) if re.fullmatch(pattern, i)]
    return what, "logical-properties", " · ".join(f"[{i}](reference/logical-properties.md#{i})" for i in got), got


def drawing_anchors():
    found = {}
    for file in sorted(SVG.glob("*.md")):
        code, text = False, file.read_text(encoding="utf-8")
        for line in text.splitlines():
            if line.startswith("```"):
                code = not code
            heading = None if code else re.match(r"#{2,4} (.+)", line)
            for name in re.split(r", | and ", heading[1]) if heading else []:
                found.setdefault(name.strip(" `"), (file.stem, properties.slug(heading[1])))
        for name in re.findall(r'<a id="([^"]+)"', text):
            found.setdefault(name, (file.stem, name))
    return found


DRAWING = drawing_anchors()


def Z(what, page, names):
    """A row of properties that only change a drawing, from the SVG reference."""
    got = names.split()
    return what, page, " · ".join(f"[{n}](../svg/reference/{DRAWING[n][0]}.md#{DRAWING[n][1]})" for n in got), got


F, L, X, T, B, M, S, V, A = "images/filters", "layout/", "images/", "text/", "borders/", "motion/", "selectors/", "values/", "at-rules/"
W, GR, CS, SD = "text/lines-and-wrapping", "layout/basics/gap-rules", "borders/corner-shapes", "motion/scroll-driven-animations"
UNIT_ROWS = {"Lengths|", "Shares of the window|", "Shares of a panel|", "Shares of a grid|", "Angles and times|"}

secs = [
('Choose elements', 'What goes before the `{`: which elements a rule is for.', 'Selector', [
 K('By type, class or id|', S+'selectors#the-four-basic-selectors', 'button', '.card', '#shop', '*'),
 K('By what they\'re inside or after|', S+'selectors#combinators', 'a b', 'a > b', 'a + b', 'a ~ b'),
 K('By their order|', S+'selectors#by-position', ':first-child', ':last-child', ':only-child', ':nth-child()', ':nth-last-child()', ':first-of-type', ':last-of-type', ':only-of-type', ':nth-of-type()', ':nth-last-of-type()', ':empty'),
 K('By what they have, or don\'t|', S+'selectors#has', ':has()', ':not()', ':is()', ':where()'),
 K('By an attribute|', S+'attributes-and-slots', '[rank]', '[rank="1"]', '^=', '$=', '*=', '~='),
 K('Under the pointer, pressed or focused|', S+'states#what-the-player-is-doing', ':hover', ':active', ':focus', ':focus-visible', ':focus-within'),
 K('By what a control holds|', S+'states#what-the-element-holds', ':checked', ':indeterminate', ':placeholder-shown', ':default', ':required', ':optional', ':valid', ':invalid'),
 K('By whether it can be used|', S+'states#whether-it-can-be-used', ':enabled', ':disabled', ':read-only', ':read-write'),
 K('Open or closed|', S+'states#open-and-closed', ':open', ':popover-open', ':modal'),
 K('States of your own, and the start of the app|', S+'states#states-your-java-sets', ':state()', ':root', ':target', ':link', ':any-link', ':defined'),
 K('By language|', S+'states#language-and-direction', ':lang()', ':dir()'),
 K('The pieces of a control|', S+'parts', '::part()'),
 K('Pieces that aren\'t in your Java|', S+'pseudo-elements#before-and-after', '::before', '::after'),
 K('Hints, selected words and what\'s behind a dialog|', S+'pseudo-elements', '::placeholder', '::selection', '::highlight()', '::backdrop'),
 K('A list\'s bullets and numbers|', L+'flow/lists#marker', '::marker'),
 K('A carousel\'s dots and buttons|', L+'scrolling/carousels', '::scroll-marker', '::scroll-marker-group', '::scroll-button()', ':target-current', ':target-before', ':target-after'),
 K('Inside elements you made yourself|', 'core/12-scoped-styles', ':host', ':host()', '::slotted()'),
 K('Slots that have something in them|', S+'attributes-and-slots#has-slotted', ':has-slotted'),
 K('Where a scope starts|', A+'scope', ':scope'),
 K('While one view turns into another|', M+'view-transitions', '::view-transition', '::view-transition-group()', '::view-transition-image-pair()', '::view-transition-old()', '::view-transition-new()', ':active-view-transition', ':active-view-transition-type()'),
]),
('Rules that start with @', 'They decide when styles are used, keep a stylesheet tidy, or describe something for the rest of it.', 'Rule', [
 K('Only at some sizes|', A+'media-and-container-queries', '@media', '@container', '@custom-media'),
 K('While a panel is scrolled, stuck or snapped|', A+'media-and-container-queries', 'scroll-state()'),
 K('Only on one page of your app|', A+'navigation-queries', '@navigation', '@location', 'url-pattern()'),
 K('Only if CrystalGUI understands it|', A+'supports', '@supports'),
 K('Which group of rules wins|', A+'layers', '@layer'),
 K('Only inside one element|', A+'scope', '@scope'),
 K('Rules inside rules|', A+'nesting', '&'),
 K('Other stylesheets|', A+'import', '@import'),
 K('Styles and sums to use again|', A+'functions-and-mixins', '@mixin', '@apply', '@contents', '@function'),
 K('Variables with a type|', V+'registered-variables', '@property'),
 K('Your own fonts|', T+'fonts#font-face', '@font-face'),
 K('A font\'s own extras|', T+'font-variants', '@font-feature-values'),
 K('A colour font\'s colours|', T+'emoji', '@font-palette-values'),
 K('Your own numbering|', A+'counter-styles', '@counter-style'),
 K('The steps of an animation|', M+'animations#keyframes', '@keyframes'),
 K('What something looks like before it arrives|', M+'transitions#starting-style', '@starting-style'),
 K('Between the pages of an app|', M+'view-transitions#view-transition', '@view-transition'),
 K('Another place for a menu that doesn\'t fit|', L+'positioning/anchor-positioning#position-try-rule', '@position-try'),
]),
('Values', 'What you can write after the colon.', 'Value', [
 K('Lengths|', V+'units#lengths', 'px', '%', 'em', 'rem', 'ex', 'ch', 'cap', 'ic', 'lh', 'rlh', 'in', 'cm', 'mm', 'pt', 'pc', 'q'),
 K('Shares of the window|', V+'units#sizes-from-the-window', 'vw', 'vh', 'vmin', 'vmax', 'vi', 'vb', 'svw', 'svh', 'lvw', 'lvh', 'dvw', 'dvh', 'svmin', 'svmax', 'lvmin', 'lvmax', 'dvmin', 'dvmax', 'svi', 'svb', 'lvi', 'lvb', 'dvi', 'dvb'),
 K('Shares of a panel|', V+'units#sizes-from-a-panel', 'cqw', 'cqh', 'cqi', 'cqb', 'cqmin', 'cqmax'),
 K('Shares of a grid|', V+'units#shares-of-a-grids-space', 'fr'),
 K('Angles and times|', V+'units#angles', 'deg', 'turn', 'rad', 'grad', 's', 'ms'),
 K('Sums|', V+'units#sums-calc-min-max-and-clamp', 'calc()', 'min()', 'max()', 'clamp()'),
 K('An element\'s place among the others|', V+'units#an-elements-place-sibling-index-and-sibling-count', 'sibling-index()', 'sibling-count()'),
 K('Sums with auto|', M+'transitions#calc-size', 'calc-size()'),
 K('An edge or a size of another element|', L+'positioning/anchor-positioning#anchor', 'anchor()', 'anchor-size()'),
 K('Colours|, and all 148 names', V+'colours', '#d9a93f', 'rgb()', 'rgba()', 'hsl()', 'hwb()', 'lab()', 'lch()', 'oklab()', 'oklch()', 'color()', 'color-mix()', 'light-dark()', 'currentcolor'),
 K('Files|', V+'url', 'url()'),
 K('Variables|', 'core/13-variables', '--name', 'var()'),
 K('Theme variables|: the colours, sizes and motion every theme sets', V+'theme-variables', '--accent'),
 K('One value or another|', A+'functions-and-mixins#if', 'if()', 'style()', 'media()', 'supports()'),
 K('An attribute\'s value|', S+'pseudo-elements#show-an-attributes-value', 'attr()'),
 K('Start again|', V+'inherit-initial-unset-revert', 'inherit', 'initial', 'unset', 'revert', 'all'),
]),
('Layout', 'Where everything goes, and how big it is.', 'Property', [
 P('Show, hide and arrange|', L+'basics/display-and-visibility'),
 P('Flexbox|: things in a line', L+'basics/flexbox'),
 P('Grid|: rows and columns together', L+'basics/grid'),
 K('Ways to write a grid\'s columns|', L+'basics/grid', 'repeat()', 'minmax()', 'fit-content()', 'subgrid'),
 P('Grid lanes|: cards of different heights', L+'basics/grid-lanes'),
 P('Size|', L+'basics/size'),
 P('Space inside and around|', L+'basics/spacing'),
 P('Lines between columns|', GR, 'column-rule.*'),
 P('Lines between rows|', GR, 'row-rule.*'),
 P('Lines between both|', GR),
 P('Exact places|', L+'positioning/position'),
 P('What\'s in front|', L+'positioning/stacking'),
 P('Beside another element|: menus and tips', L+'positioning/anchor-positioning'),
 P('Scrolling|', L+'scrolling/scrolling'),
 P('Stopping neatly on each item|', L+'scrolling/scroll-snapping'),
 P('Carousels|', L+'scrolling/carousels'),
 P('Text in columns|', L+'flow/columns'),
 P('Text round a picture|', L+'flow/inline-and-floats'),
 P('Lists|', L+'flow/lists'),
 P('Tables|', L+'flow/tables'),
]),
('Text', 'Fonts, lines, and letters that glow or burn.', 'Property', [
 P('Fonts|: which one, how big, how bold', T+'fonts'),
 K('Where a font comes from|', T+'fonts#font-face', 'local()', 'format()'),
 P('Capitals, figures and ligatures|', T+'font-variants', 'font-variant.*', 'font-feature.*', 'font-kerning', 'font-language.*'),
 P('Variable fonts, and what a font is missing|', T+'font-variants'),
 P('Lines under, over and through|', W, 'text-decoration.*', 'text-underline.*'),
 P('Wrapping, and cutting off what doesn\'t fit|', W, 'white-space.*', 'text-wrap.*', 'overflow-wrap', 'word-wrap', 'word-break', 'line-break', 'hyphen.*', 'text-overflow', '.*line-clamp', 'max-lines', '-webkit-box.*'),
 P('Lining up and spacing|', W),
 P('Where letters sit in their line|', T+'line-boxes'),
 P('Fill, outline and shadow|', T+'effects'),
 P('Raised, glossy and carved letters|', T+'effects-2'),
 P('Emoji|', T+'emoji'),
 P('Where people type|', T+'text-boxes'),
 P('Chinese and Japanese|', T+'chinese-and-japanese'),
 P('Up or down the side|', T+'vertical-text'),
]),
('Pictures and effects', 'Backgrounds, glass, and shaders of your own.', 'Property or value', [
 P('Backgrounds|', X+'backgrounds'),
 P('How a picture is smoothed, and whether it plays|', X+'image-values'),
 K('Pictures you can use as a value|', X+'image-values', 'url()', 'image()', 'image-set()', 'sprite()', 'asset()', 'pattern()', 'icon()', 'shape()', 'grid()', 'paint()', 'cross-fade()'),
 K('Your own shaders|', X+'image-values#material', 'material()'),
 K('Gradients|', X+'gradients', 'linear-gradient()', 'radial-gradient()', 'conic-gradient()', 'reflected-gradient()', 'diamond-gradient()', 'distance-gradient()'),
 P('Filters and glass|', F),
 K('Filters for anything|', F+'#functions-that-blur-recolour-or-fade', 'blur()', 'brightness()', 'contrast()', 'saturate()', 'grayscale()', 'sepia()', 'invert()', 'hue-rotate()', 'opacity()', 'drop-shadow()'),
 K('Filters for glass|', F+'#bezel-light-and-grain-functions', 'tint()', 'luminosity()', 'bezel()', 'ior()', 'chromatic()', 'specular()', 'glow()', 'edge()', 'edge-width()', 'rim-ambient()', 'noise()', 'fallback()'),
 P('Fill, outline and shadow of a picture|', X+'effects'),
 P('Raised, glossy and carved pictures|', X+'effects-2'),
 K('Ways to shape those effects|', X+'effects-2', 'contour()', 'range()', 'jitter()', 'light()', 'noise()', 'gloss()', 'soften()', 'highlight()', 'shadow()'),
 P('In front of an element|', X+'overlays'),
 P('Cut to a shape, or faded out|', X+'masks-and-clipping'),
 K('Shapes to cut to|', X+'masks-and-clipping#clip-path', 'inset()', 'rect()', 'xywh()', 'circle()', 'ellipse()', 'polygon()', 'path()'),
 P('Mixed with what\'s behind|', X+'blend-modes'),
]),
('Borders and shadows', 'Edges, corners, and what falls behind them.', 'Property', [
 P('Borders|', B+'borders-and-corners', r'border(-(width|style|color))?'),
 P('Borders on one side|', B+'borders-and-corners', r'border-(top|right|bottom|left)(-(width|style|color))?'),
 P('Round corners|', B+'borders-and-corners', r'border.*radius'),
 P('Lines in a 3D view|', B+'borders-and-corners'),
 P('Scooped, notched and cut corners|', CS, r'corner(-shape)?', r'corner-(top|bottom|left|right)(-(left|right))?(-shape)?', 'border-shape'),
 K('How far a corner curves|', CS, 'superellipse()'),
 P('The same corners, named by the way text runs|', CS),
 P('Outlines|', B+'outlines'),
 P('Pictures as borders|', B+'border-images'),
 P('Pictures as outlines|', B+'outline-images'),
 P('Shadows|', B+'box-shadow'),
]),
('Movement', 'Everything that changes over time.', 'Property or value', [
 P('Gliding from one look to another|', M+'transitions'),
 K('How it feels|', M+'transitions', 'cubic-bezier()', 'linear()', 'steps()', 'spring()'),
 P('Moved, turned and bigger|', M+'transforms'),
 K('Several moves in one|', M+'transforms', 'translate()', 'scale()', 'rotate()', 'skew()', 'matrix()', 'translate3d()', 'scale3d()', 'rotate3d()', 'matrix3d()', 'perspective()'),
 P('By itself|', M+'animations'),
 P('As people scroll|', SD),
 K('What it follows|', SD, 'scroll()', 'view()'),
 P('One view into another|', M+'view-transitions'),
 P('Along a line|', M+'motion-paths'),
 K('Lines to follow|', M+'motion-paths', 'path()', 'ray()'),
 P('Tips|', M+'tooltips'),
]),
('Pointer, colours and the rest', 'What people can do with an element, and what doesn\'t fit anywhere else.', 'Property', [
 P('What the pointer can do|', 'player-interaction'),
 P('The cursor|', V+'cursors'),
 P('Light or dark, and the colour of controls|', V+'colours'),
 P('Counters and quotes|', S+'counters-and-quotes'),
 K('Showing a number|', S+'counters-and-quotes', 'counter()', 'counters()'),
 P('What ::before and ::after show|', S+'pseudo-elements'),
 P('Which panel @container measures|', A+'media-and-container-queries'),
 P('Every property at once|', V+'inherit-initial-unset-revert'),
 P('More shorthands|: one property that sets several', 'shorthands'),
 P('Which way text runs|', 'logical-properties'),
]),
]
secs += [
('Sides named by the way text runs', '`block` is down the page and `inline` is along the line, so these follow the text when it runs from right to left.', 'Property', [
 G('Margin and padding|', '(margin|padding)-.*'),
 G('Place|', 'inset-.*'),
 G('Size|', '.*(block|inline)-size'),
 G('Borders|', r'border-(block|inline)(-(start|end))?(-(width|style|color))?'),
 G('Round corners|', 'border-.*radius'),
 G('Scrolling|', '(scroll|over).*'),
]),
('Drawings', 'These only change shapes in an [SVG](../svg/README.md). Fills and outlines share their names with the ones for text and pictures.', 'Property', [
 Z('Where a shape is, and how big', '../svg/reference/shapes',
   'cx cy d path-length r rx ry x y'),
 Z('Lines, dashes and arrowheads', '../svg/reference/fill-and-stroke',
   'fill-rule marker marker-end marker-mid marker-start stroke-dasharray stroke-dashoffset stroke-linecap stroke-miterlimit vector-effect'),
 Z('Colours in gradients and filters', '../svg/reference/gradients-and-patterns',
   'color-interpolation color-interpolation-filters flood-color flood-opacity lighting-color stop-color stop-opacity'),
 Z('Words in a drawing', '../svg/reference/text',
   'alignment-baseline baseline-shift dominant-baseline text-anchor unicode-bidi'),
 Z('Everything else', '../svg/reference/elements',
   'clip-rule mask-type shape-rendering'),
]),
]


def row(r):
    what, page, cells, _ = r
    title, _, rest = what.partition("|")
    href = page if page.startswith(("core/", "../")) else "reference/" + page
    href = href.replace("#", ".md#") if "#" in href else href + ".md"
    return f"| **[{title}]({href})**{rest} | {cells} |"


def check():
    wrong = [f"{name} on {page} is on no row" for page, name in left]
    for name, page in used:
        file = (CSS if page.startswith("core/") else REFERENCE) / (page.split("#")[0] + ".md")
        if name not in EXAMPLES and name.replace("()", "(") not in file.read_text(encoding="utf-8"):
            wrong.append(f"{name} isn't named on {page}")
    if wrong:
        sys.exit("css_map.py: " + "\n            ".join(wrong))


# Written for the map: what the pages use has other names in it
EXAMPLES = {".card", "#shop", "a b", "a > b", "a + b", "a ~ b", "[rank]", '[rank="1"]', "--name"}


def made():
    names = {x for x, _ in used}
    count = len({n for _, _, _, rows in secs for r in rows for n in r[3]})
    selectors = sum(x[0] == ":" for x in names)
    rules = sum(x[0] == "@" for x in names)
    functions = sum(x.endswith("()") and x[0] != ":" for x in names)
    units = sum(len(r[2].split(" · ")) for _, _, _, rows in secs for r in rows if r[0] in UNIT_ROWS)
    return f"""---
title: The map of CSS
description: Every property, selector, rule, function and unit you can use in CSS here, sorted by what it's for, then every property from A to Z.
sidebar_position: 2
kind: reference
---

# The map of CSS

<!-- made by tools/docs/css_map.py -->

This is all the CSS you can write in CrystalGUI, on one page, sorted by **what it's for**: {count} properties, {selectors} selectors,
{rules} rules that start with `@`, {functions} functions and {units} units.

- **Know what you want, but not what it's called?** Find the part below, then the row.
- **Every property opens its own entry,** with pictures of what it does. For everything else, open the name of its row.
- **Know its name already?** [Every property, A to Z](#every-property-a-to-z) at the end is quicker.

| Part | What's in it |
|---|---|
""" + "\n".join(f"| [{n}](#{properties.slug(n)}) | {line} |" for n, line, _, _ in secs) + "\n| [Every property, A to Z](#every-property-a-to-z) | For when you know its name. |\n\n" + "\n\n".join(
 f"---\n\n## {n}\n\n{line}\n\n| What it's for | {col} |\n|---|---|\n" + "\n".join(row(r) for r in rows) for n, line, col, rows in secs) + """

---

## What isn't here

CrystalGUI also accepts some names from websites that have nothing to do in it, such as the ones for printing, and older spellings of names on
this page. [Stylesheets written for a browser](reference/web-compatibility.md) lists every one of them, and says what happens to it.

---

## Every property, A to Z

Know its name? Go straight to it. Two kinds are in parts of their own instead: names with `block` or `inline` in them, such as
`margin-block-start`, are under [Sides named by the way text runs](#sides-named-by-the-way-text-runs), and the ones that only change a drawing,
such as `stroke-dasharray`, are under [Drawings](#drawings).

""" + properties.listing()[0] + "\n"


def main():
    check()
    text = made()
    if "--check" not in sys.argv:
        MAP.write_text(text, encoding="utf-8", newline="\n")
    elif MAP.read_text(encoding="utf-8") != text:
        sys.exit("docs/css/MAP.md is out of date. Run python tools/docs/css_map.py")
    print(re.search(r"\d+ properties", text)[0])


if __name__ == "__main__":
    main()
