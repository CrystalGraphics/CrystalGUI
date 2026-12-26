"""What docs/css/reference/images/image-values.md says: what each image draws, what it ignores, and how it changes."""
import re

PANEL = 'sprite("mymod:textures/gui/panel.png", "0 0 16 16", "4 4 4 4"'
SCROLL = 'image("mymod:textures/gui/scroll.png"'
# Two sets of CSS that have to look exactly the same, and why
SAME = {
    "either order": ("background: #2b2118 linear-gradient(gold, transparent);",
                     "background: linear-gradient(gold, transparent) #2b2118;", "the colour can go first or last"),
    "tint reset": ("background-tint: tomato; background: linear-gradient(gold, navy);",
                   "background: linear-gradient(gold, navy);", "background sets the tint back to white"),
    "colour and tint": ("background-color: gold; background-tint: tomato;", "background-color: gold;",
                        "the tint doesn't change background-color"),
    "top to bottom": ("background-image: linear-gradient(gold, navy);",
                      "background-image: linear-gradient(to bottom, gold, navy);", "a gradient goes down by default"),
    "180deg": ("background-image: linear-gradient(180deg, gold, navy);",
               "background-image: linear-gradient(to bottom, gold, navy);", "180deg goes down"),
    "90deg": ("background-image: linear-gradient(90deg, gold, navy);",
              "background-image: linear-gradient(to right, gold, navy);", "90deg goes right"),
    "spread out": ("background-image: linear-gradient(gold, tomato, navy);",
                   "background-image: linear-gradient(gold 0%, tomato 50%, navy 100%);", "colours are spread evenly"),
    "lower position": ("background-image: linear-gradient(gold 60%, navy 20%);",
                       "background-image: linear-gradient(gold 60%, navy 60%);", "a lower position counts as the earlier one"),
    "ellipse": ("background-image: radial-gradient(gold, navy);",
                "background-image: radial-gradient(ellipse farthest-corner at center, gold, navy);",
                "a radial gradient is an oval, to the furthest corner, from the middle"),
    "one length": ("background-image: radial-gradient(40px, gold, navy);",
                   "background-image: radial-gradient(circle 40px, gold, navy);", "one length makes a circle"),
    "half an ellipse": ("background-image: radial-gradient(60px 25%, gold, navy);",
                        "background-image: radial-gradient(ellipse 60px 22.5px, gold, navy);", "25% is of the card's own height"),
    "one part": ("background-image: radial-gradient(at top, gold, navy);",
                 "background-image: radial-gradient(at center top, gold, navy);", "the other direction is in the middle"),
    "grid width": ("background-image: grid(16px, gold);", "background-image: grid(16px, gold, 1px);", "a line is 1px"),
    "grid units": ("background-image: grid(16 8, gold, 2);", "background-image: grid(16px 8px, gold, 2px);", "the unit is optional"),
    "no grid lines": ("background-image: grid(16px, gold, 0);", "background-image: none;", "0 draws no lines"),
    "whole file": (f"background-image: {SCROLL});", f'background-image: {SCROLL}, "0 0 64 64");', "without an area, it's the whole picture"),
    "real size": (f'background-image: {SCROLL}, "0 16 32 16");', f'background-image: {SCROLL}, "0 16 32 16", "64 64");',
                  "without a size, it's the real one"),
    "any order": (f'background-image: {SCROLL}, #c9a15a, "0 16 32 16");', f'background-image: {SCROLL}, "0 16 32 16", #c9a15a);',
                  "the tint can come first"),
    "stretch": (f"background-image: {PANEL});", f'background-image: {PANEL}, "stretch");', "a sprite stretches by default"),
    "sprite's own size": (f"background-image: {PANEL});", f'background-image: {PANEL}, "32 16");',
                          "a picture size that's the file's own changes nothing"),
    "a pair": (f'background-image: {PANEL}, "round space");', f'background-image: {PANEL}, "round");',
               "any other pair uses its first value both ways"),
    "shape's colour": ('color: gold; background-image: shape("plus");', 'background-image: shape("plus");',
                       "a shape in a background doesn't use color"),
    "icon's colour": ('color: gold; background-image: icon("mymod:potion");', 'background-image: icon("mymod:potion");',
                      "and neither does an icon"),
    "white tint": ('background-image: icon("mymod:potion"); background-tint: white;', 'background-image: icon("mymod:potion");',
                   "white doesn't change it"),
    "all of the first": ("background-image: cross-fade(#ffd700 100%, #008080);", "background-image: #ffd700;",
                         "100% is only the first"),
    "none of the badge": ('width: 128px; height: 128px; background-image: cross-fade(image("mymod:textures/gui/badge.png") 0%, image("mymod:textures/gui/scroll.png"));',
                          'width: 128px; height: 128px; background-image: image("mymod:textures/gui/scroll.png");', "0% shows only the map"),
    "all of the badge": ('width: 128px; height: 128px; background-image: cross-fade(image("mymod:textures/gui/badge.png") 100%, image("mymod:textures/gui/scroll.png"));',
                         'width: 128px; height: 128px; background-image: image("mymod:textures/gui/badge.png");', "100% shows only the badge"),
    "conic default": ("background-image: conic-gradient(gold, navy);",
                      "background-image: conic-gradient(from 0deg at center, gold 0%, navy 100%);",
                      "a conic gradient starts straight up, around the middle"),
    "conic angle": ("background-image: conic-gradient(gold, tomato 90deg, navy);",
                    "background-image: conic-gradient(gold, tomato 25%, navy);", "90deg is a quarter of the way around"),
    "conic lower position": ("background-image: conic-gradient(gold 60%, navy 20%);",
                             "background-image: conic-gradient(gold 60%, navy 60%);",
                             "a lower position counts as the earlier one"),
    "conic at": ("background-image: conic-gradient(at 25% 25%, gold, navy);",
                 "background-image: conic-gradient(at 35px 22.5px, gold, navy);", "the position is as in radial-gradient()"),
}
DIFFERENT = {
    "icon tint": ('background-image: icon("mymod:potion"); background-tint: tomato;', 'background-image: icon("mymod:potion");',
                  "a tint changes an icon's currentColor parts"),
    "shape tint": ('background-image: shape("plus"); background-tint: tomato;', 'background-image: shape("plus");',
                   "a tint is a shape's whole colour"),
    "order of images": ("background-image: grid(16px, #000000), linear-gradient(gold, tomato);",
                        "background-image: linear-gradient(gold, tomato), grid(16px, #000000);", "the first image is in front"),
    "conic start": ("background-image: conic-gradient(gold, navy);",
                    "background-image: conic-gradient(from 90deg, gold, navy);", "from turns it"),
    "sprite's corners": (f"background-image: {PANEL});",
                         'background-image: image("mymod:textures/gui/panel.png", "0 0 16 16");', "a sprite's corners don't stretch"),
}
SKIPPED = {
    "currentcolor": "background-color: currentcolor;", "none as a colour": "background-color: none;",
    "a tint of none": "background-tint: none;", "a px position": "background-image: linear-gradient(gold 10px, navy);",
    "a colour name": "background-image: gold;", "a url": 'background-image: url("mymod:textures/gui/scroll.png");',
    "units in an area": f'background-image: {SCROLL}, "0px 16px 32px 16px");', "a size in %": "background-image: radial-gradient(40%, gold, navy);",
    "an em position": "background-image: radial-gradient(at 1em 1em, gold, navy);", "a grid in %": "background-image: grid(10%, gold);",
    "a px conic position": "background-image: conic-gradient(gold 10px, navy);",
    "a shape": 'background-image: shape("star");',
    "no percentage": "background-image: cross-fade(linear-gradient(gold, navy), linear-gradient(navy, teal));",
    "a size of background": "background-size: cover;",
}
STAGE = {"class": "stage", "children": [{"class": "scene", "children": [{"class": "card"}]}]}
CSS = """
.stage { width: 100%; height: 100%; align-items: center; justify-content: center; }
.scene { width: 236px; height: 130px; align-items: center; justify-content: center; background: #22262d; }
.card { width: 140px; height: 90px; }
"""


def shots(p):
    def card(name, own, more="", **also):
        p.shot(name, f"{CSS}{more}.card {{ {own} }}\n", stage=STAGE, crop=".scene", around=0, measure=[".card"], **also)

    for name, (one, other, _) in {**SAME, **DIFFERENT}.items():
        card(name + " 1", one)
        card(name + " 2", other)
    for name, own in SKIPPED.items():
        card(name, own, warns="skipping declaration")
    card("missing picture in a sheet", 'background-image: asset("mymod:theme", "missing");', warns="[sprite] asset(")
    card("none", "background-image: none;")
    card("rounded", "border-radius: 45px; background: #c9482b;")
    card("rounded image", "border-radius: 45px; background-image: linear-gradient(#c9482b, #c9482b);")
    card("stripes", "background-image: paint(mymod:stripes); background-tint: #5c4526;")
    card("nobody's paint", "background-image: paint(mymod:nothing);")
    card("sharp line", "background-image: linear-gradient(to right, #ffd700 50%, #ff6347 50%);")
    for pair in ("stretch", "repeat stretch", "stretch repeat"):
        card("sides " + pair, f'background-image: {PANEL}, "{pair}");')
    card("grid", "background-image: grid(16px, #ffd700, 4px);")
    for behind in ("#000000", "#404040"):
        more = f".scene {{ background: {behind}; }}\n"
        card("mixed on " + behind, "background-image: cross-fade(#ffd700 0%, #008080);", more)
        card("plain on " + behind, "background-image: #008080;", more)
        card("half on " + behind, "background-image: cross-fade(#ffd700 50%, #008080);", more)
    card("pie", "background-image: conic-gradient(#ffd700 25%, #2b2118 25%);")
    card("turned pie", "background-image: conic-gradient(from 90deg, #ffd700 25%, #2b2118 25%);")
    change = (1.25, 4, [["point", ".card"]])
    card("fading in", "background-image: none; transition: background-image 1s linear;",
         ".scene { background: #ffffff; }\n.card:hover { background-image: linear-gradient(#000000, #000000); }\n", clip=change)
    card("gradients", "background-image: linear-gradient(#000000, #000000); transition: background-image 1s linear;",
         ".card:hover { background-image: linear-gradient(#ffffff, #ffffff); }\n", clip=change)
    card("fading out", "background-image: linear-gradient(#ffffff, #ffffff); transition: background-image 1s linear;",
         ".card:hover { background-image: none; }\n", clip=change)


def claims(p):
    print("-- values that look the same")
    for name, (one, other, why) in SAME.items():
        p.same(name + " 1", name + " 2", f"{one} looks like {other}: {why}",
               inside=".card" if name == "all of the first" else None)
    print("-- values that don't")
    for name, (one, other, why) in DIFFERENT.items():
        p.differs(name + " 1", name + " 2", why)

    print("-- what's drawn")
    for name in ("rounded", "rounded image"):
        p.is_colour(name, ".card", "#22262d", "round corners cut it off", 3 / 140, 3 / 90)
    p.is_colour("sharp line", ".card", "#ffd700", "the left half is gold", 0.48)
    p.is_colour("sharp line", ".card", "#ff6347", "the right half is orange-red", 0.52)
    p.is_colour("stripes", ".card", "#5c4526", "a stripe is 4px wide, in the tint's colour", 2 / 140)
    p.is_colour("stripes", ".card", "#22262d", "then there's a 4px gap", 6 / 140)
    p.same("nobody's paint", "none", "a paint() nobody has registered draws nothing, and the log says nothing")
    block = next(code for code in re.findall(r"```java\n(.*?)```", p.page.text, re.S) if "CgUiPainter.register(" in code)
    example = p.studio.ROOT / "docs/examples/css/reference/backgrounds-and-images/stripes/src/main/java/com/example/stripes/StripesClient.java"
    p.ok(" ".join(block.split()) in " ".join(example.read_text(encoding="utf-8").split()),
         "docs/examples/css/reference/backgrounds-and-images/stripes has the page's Java for paint()")
    sheet = re.search(r"```json\n(.*?)```", p.page.text, re.S).group(1)
    mine = (p.studio.ASSETS / "mymod/ui/sprites/theme.json").read_text(encoding="utf-8")
    p.ok(sheet.strip() == mine.strip(), "the sheet in the pictures is the page's")

    for name, at, colour, why in (("pie", (0.75, 0.25), "#ffd700", "a quarter is gold, at the top right"),
                                  ("pie", (0.25, 0.75), "#2b2118", "and the rest is dark brown"),
                                  ("turned pie", (0.75, 0.75), "#ffd700", "from 90deg turns the quarter to the bottom right"),
                                  ("turned pie", (0.75, 0.25), "#2b2118", "so the top right is brown")):
        p.is_colour(name, ".card", colour, why, *at)
    p.is_colour("grid", ".card", "#ffd700", "there's a line every 16px", 17 / 140, 8 / 90)
    p.is_colour("grid", ".card", "#22262d", "and a space between them", 8 / 140, 8 / 90)
    p.same("mixed on #404040", "plain on #404040", "0% is only the second image, whatever is behind it", inside=".card")
    p.same("half on #000000", "half on #404040", "two solid images make a solid mix", inside=".card")

    print("-- at the moment")

    def changes(shot, across):
        """How often a side's colour changes along it: often if it repeats, and rarely if it stretches."""
        along = [p.colour(shot, ".card", at / 140 if across else 1.5 / 140, 1.5 / 90 if across else at / 90)
                 for at in range(6, 134 if across else 84)]
        return sum(one != other for one, other in zip(along, along[1:]))

    stretched = changes("sides stretch", True), changes("sides stretch", False)
    for pair in ("repeat stretch", "stretch repeat"):
        both = changes("sides " + pair, True), changes("sides " + pair, False)
        p.ok(both[0] > 4 * stretched[0] and both[1] > 4 * stretched[1],
             f"{pair}: the top and left sides both repeat (they change {both} times, but {stretched} times when they stretch)")
    p.differs("sides repeat stretch", "sides stretch repeat", "but the middle is different")

    print("-- changes, in quarters of a second")
    for name, first, last in (("fading in", "#ffffff", "#000000"), ("gradients", "#000000", "#ffffff"),
                              ("fading out", "#ffffff", "#22262d")):
        middle = [p.colour(name, ".card", 0.5, 0.5, frame) for frame in range(5)]
        p.ok(middle[0] == first and middle[4] == last and len(set(middle)) == 5, f"{name}: it changes gradually ({middle})")
