"""What docs/css/reference/borders-corners-and-outlines.md says: what each border and outline looks like, and how it changes."""

# Two sets of CSS that have to look exactly the same, and why
SAME = {
    "default width": ("border: solid gold;", "border: 3px solid gold;", "a border with no width is 3px"),
    "default style": ("border: 2px gold;", "border: 2px solid gold;", "its style is solid"),
    "default colour": ("border: 2px solid;", "border: 2px solid currentcolor;", "its colour is currentcolor"),
    "any order": ("border: gold solid 2px;", "border: 2px solid gold;", "the parts can be in any order"),
    "medium": ("border: medium gold;", "border: 3px gold;", "medium is 3px"),
    "zero": ("border: 0;", "border: none;", "0 removes it too"),
    "only a width": ("border-width: 4px;", "border: 4px solid currentcolor;", "a width is enough to draw a border"),
    "only a style": ("border-style: solid;", "border: none;", "a style doesn't give it a width"),
    "only a colour": ("border-color: gold;", "border: none;", "and neither does a colour"),
    "hidden": ("border: 4px solid gold; border-style: hidden;", "border: none;", "hidden removes it"),
    "dashed": ("border: 4px dashed gold;", "border: 4px solid gold;", "dashed looks like solid"),
    "double": ("border: 6px double gold;", "border: 6px solid gold;", "and so does double"),
    "below 0": ("border-width: -4px;", "border: none;", "a width below 0 counts as 0"),
    "too late": ("border: 4px solid gold; border: none;", "border: none;", "border always sets all three"),
    "four sides": ("border: 4px solid; border-color: gold tomato;",
                   "border: 4px solid; border-color: gold tomato gold tomato;", "two values are repeated"),
    "one size": ("border-radius: 12px;", "border-radius: 12px / 12px;", "one set of sizes goes both ways"),
    "corner space": ("border-top-left-radius: 20px 8px;", "border-radius: 20px 0 0 0 / 8px 0 0 0;",
                     "a corner's second value is how far down it goes"),
    "built-in offset": ("outline: 2px solid gold;", "outline: 2px solid gold; outline-offset: -2px;",
                        "without your own, outline-offset is -2px"),
    "outline first": ("outline-offset: 6px; outline: 2px solid gold;", "outline: 2px solid gold; outline-offset: 6px;",
                      "outline doesn't change outline-offset"),
    "outline auto": ("outline: 4px solid gold; outline-style: auto;", "outline: 4px solid gold;", "auto looks like solid"),
    "picture width": ("outline: radial-gradient(transparent 60%, gold); outline-width: 9px;",
                      "outline: radial-gradient(transparent 60%, gold);", "a gradient doesn't use the width"),
    "picture style": ("outline: radial-gradient(transparent 60%, gold); outline-style: none;",
                      "outline: radial-gradient(transparent 60%, gold);", "or the style"),
}
DIFFERENT = {
    "late border": ("border-top: 8px solid tomato; border: 2px solid gold;",
                    "border: 2px solid gold; border-top: 8px solid tomato;", "border replaces a side's border above it"),
    "an outline's place": ("outline: 2px solid gold; outline-offset: 0;", "outline: 2px solid gold;", "0 puts it outside"),
}
# CrystalGUI skips each of these
SKIPPED = {
    "width word": "border-width: thick;", "corner em": "border-radius: 1em;", "offset em": "outline-offset: 1em;",
    "outline em": "outline-width: 1em;", "outline word": "outline-width: thin;", "outline hidden": "outline-style: hidden;",
    "one side's offset": "outline-offset-top: 4px;", "one direction": "border-top-left-radius-x: 4px;",
}
STAGE = {"class": "stage", "children": [{"class": "scene", "children": [{"class": "card", "children": [{"class": "inside"}]}]}]}
CSS = """
.stage { width: 100%; height: 100%; align-items: center; justify-content: center; }
.scene { width: 236px; height: 130px; align-items: center; justify-content: center; background: #22262d; }
.card { width: 140px; height: 80px; color: #f4e9d8; background: #5c4526; }
.inside { width: 100%; height: 100%; }
"""


def shots(p):
    def card(name, own, more="", **also):
        p.shot(name, f"{CSS}{more}.card {{ {own} }}\n", stage=STAGE, crop=".scene", around=0,
               measure=[".card", ".inside", ".scene"], **also)

    for name, (one, other, _) in {**SAME, **DIFFERENT}.items():
        card(name + " 1", one)
        card(name + " 2", other)
    for name, own in SKIPPED.items():
        card(name, own, warns="is not written directly" if name.startswith("one ") else "skipping declaration")
    card("plain", "")
    card("bordered", "border: 10px solid gold;")
    card("outlined", "outline: 10px solid gold; outline-offset: 0;")
    card("transparent", "border: 10px solid transparent;")
    card("see-through", "border: 10px solid #ffffff80;")
    card("percentage", "border-width: 5%; border-color: gold;")
    card("small inner corner", "border-radius: 20px; border: 20px solid gold;")
    # Each changes to what's after it, over one second. The frames are a quarter of a second apart
    change = (1.25, 4, [["point", ".card"]])
    card("colour", "border: 4px solid #000000; transition: border-color 1s linear;", ".card:hover { border-color: #ffffff; }\n",
         clip=change)
    card("width", "border: 0 solid gold; transition: border-width 1s linear;", ".card:hover { border-width: 20px; }\n", clip=change)
    card("units", "border-radius: 0%; transition: border-radius 1s linear;", ".card:hover { border-radius: 40px; }\n", clip=change)
    card("matching units", "border-radius: 0%; transition: border-radius 1s linear;", ".card:hover { border-radius: 50%; }\n",
         clip=change)


def claims(p):
    print("-- values that look the same")
    for name, (one, other, why) in SAME.items():
        p.same(name + " 1", name + " 2", f"{one} looks like {other}: {why}")
    print("-- values that don't")
    for name, (one, other, why) in DIFFERENT.items():
        p.differs(name + " 1", name + " 2", why)

    print("-- how much space each line takes up")
    p.ok(p.size("bordered", ".card") == (140, 80) and p.size("bordered", ".inside") == (120, 60),
         f"a 10px border is part of the card's size, and leaves less inside ({p.size('bordered', '.inside')})")
    p.ok(p.size("outlined", ".inside") == (140, 80), "an outline doesn't take up any")
    p.is_colour("outlined", ".card", "#5c4526", "its own edge is still brown", 0.02)
    p.ok(p.size("transparent", ".inside") == (120, 60), "a transparent border still takes up its space")
    p.ok(p.size("percentage", ".inside")[0] == round(140 - 2 * 236 * 0.05, 1),
         f"a percentage uses the container's width ({p.size('percentage', '.inside')})")

    print("-- a see-through border")
    p.is_colour("transparent", ".card", "#22262d", "you see what's behind the card, not its brown background", 0.03)
    p.ok(p.colour("see-through", ".card", 0.03) not in ("#5c4526", "#22262d") and p.colour("see-through", ".card", 0.5) == "#5c4526",
         f"it's mixed with what's behind the card ({p.colour('see-through', '.card', 0.03)})")
    p.is_colour("small inner corner", ".card", "#5c4526", "the inner corner is square when the border is as thick as the curve",
                22 / 140, 22 / 80)

    print("-- changes, in quarters of a second")
    edge = [p.colour("colour", ".card", 0.01, 0.5, frame) for frame in range(5)]
    p.ok(edge[0] == "#000000" and edge[4] == "#ffffff" and len(set(edge)) == 5, f"a border's colour changes gradually ({edge})")
    # 10 CSS pixels in: brown until the border gets there
    inside = [p.colour("width", ".card", 11 / 140, 0.5, frame) for frame in range(5)]
    p.ok(inside[1] == "#5c4526" and inside[3] == "#ffd700", f"a border gets wider gradually ({inside})")
    corner = [p.colour("units", ".card", 2 / 140, 2 / 80, frame) for frame in range(5)]
    p.ok(corner[1] == "#5c4526" and corner[3] == "#22262d", f"from 0% to 40px, the corner changes all at once, halfway ({corner})")
    p.ok(p.changed("matching units", "units", 1) not in (None, 0), "from 0% to 50%, it's already rounder a quarter of the way through")
