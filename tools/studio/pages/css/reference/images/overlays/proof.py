"""What docs/css/reference/images/overlays.md says: what's drawn in front, what a mask hides and what clip-path cuts off."""

BADGE = 'overlay: image("mymod:textures/gui/badge.png");'
HEART = 'overflow: hidden; mask: image("mymod:textures/gui/heart.png");'
# Two sets of CSS that have to look exactly the same, and why
SAME = {
    "either order": (f"{BADGE} overlay-size: none; overlay-position: top right;",
                     f"{BADGE} overlay-size: none; overlay-position: right top;", "the words can be in either order"),
    "percentages": (f"{BADGE} overlay-size: none; overlay-position: 100% 0%;",
                    f"{BADGE} overlay-size: none; overlay-position: top right;", "100% 0% is the top right"),
    "one word": (f"{BADGE} overlay-size: none; overlay-position: left;",
                 f"{BADGE} overlay-size: none; overlay-position: left center;", "the other direction is center"),
    "a filled position": (f"{BADGE} overlay-position: top left;", BADGE, "a position has no effect with fill"),
    "a gradient's size": ("overlay: linear-gradient(gold, navy); overlay-size: contain;",
                          "overlay: linear-gradient(gold, navy);", "a gradient always fills the area"),
    "a colour's tint": ("overlay: #ffd70080; overlay-tint: #000000;", "overlay: #ffd70080;", "a tint doesn't change a colour"),
    "a shape's tint": ('overlay: shape("plus"); overlay-tint: #000000;', 'overlay: shape("plus");', "or a shape"),
    "an icon's own colour": ('color: gold; overlay: icon("crystalgui:actions/delete", #87ceeb);',
                             'overlay: icon("crystalgui:actions/delete", #87ceeb);', "an icon's own colour is used instead of color"),
    "a listed shape": ('color: gold; overlay: shape("plus"), linear-gradient(transparent, transparent);',
                       'overlay: shape("plus"), linear-gradient(transparent, transparent);', "in a list, a shape is white"),
    "visible": ('mask: image("mymod:textures/gui/heart.png");', "mask: none;", "a mask needs an overflow that isn't visible"),
    "a gradient mask": ("overflow: hidden; mask: linear-gradient(transparent, transparent);", "overflow: hidden; mask: none;",
                        "a gradient doesn't mask anything"),
    "an icon mask": ('overflow: hidden; mask: icon("crystalgui:actions/delete");', "overflow: hidden; mask: none;", "or an icon"),
    "a see-through colour": ("overflow: hidden; mask: #ffffff00;", "overflow: hidden; mask: none;",
                             "a completely see-through colour doesn't hide anything"),
    "a filled mask position": (f"{HEART} mask-position: left;", HEART, "a position has no effect with 100% 100%"),
    "part of a picture": ('overflow: hidden; mask: image("mymod:textures/gui/heart.png", "0 0 24 24");', HEART,
                          "a mask always uses the whole file"),
    "border-box": (f"padding: 14px; border: 10px solid #5c4526; {HEART} mask-origin: border-box;",
                   f"padding: 14px; border: 10px solid #5c4526; {HEART} mask-origin: padding-box;",
                   "at the moment, a picture that fills the area only fits what shows"),
    "a bigger area": (f"{HEART} mask-offset: 20px;", HEART, "so a positive offset has no effect on it either"),
    "one distance": ("clip-path: inset(10px);", "clip-path: inset(10px 10px 10px 10px);", "one distance is for every side"),
    "a circle": ("clip-path: inset(10px 35px round 50%);", "clip-path: inset(10px 35px 10px 35px round 50%);", "two are repeated"),
}
DIFFERENT = {
    "a picture's tint": (f"{BADGE} overlay-tint: #888888;", BADGE, "a tint changes a picture"),
    "a shape's colour": ('color: gold; overlay: shape("plus");', 'overlay: shape("plus");', "on its own, a shape uses color"),
    "an icon's colour": ('color: gold; overlay: icon("mymod:potion");', 'overlay: icon("mymod:potion");', "and so does an icon"),
    "a mask that works": (HEART, "overflow: hidden; mask: none;", "a picture does mask the elements inside"),
    "content-box": (f"padding: 14px; border: 10px solid #5c4526; {HEART} mask-origin: content-box;",
                    f"padding: 14px; border: 10px solid #5c4526; {HEART} mask-origin: padding-box;", "content-box is smaller"),
    "a negative offset": (f"{HEART} mask-offset: -20px;", HEART, "an offset changes the mask's area"),
}
SKIPPED = {
    "a colour name": "overlay: gold;", "a tint of none": "overlay-tint: none;", "a position length": "overlay-position: 10px 10px;",
    "25%": "overlay-position: 25% 25%;", "a mask size": "mask-size: 50px;", "a mask in em": "mask-offset: 1em;",
    "commas": "clip-path: inset(4px, 4px);", "a clip in em": "clip-path: inset(1em);", "a circle()": "clip-path: circle(10px);",
    "two corners": "clip-path: inset(4px round 4px 8px);", "a mask's colour name": "mask: white;",
}
STAGE = {"class": "stage", "children": [{"class": "scene", "children": [
    {"class": "card", "children": [{"class": "inside"}, {"class": "corner"}]}]}]}
CSS = """
.stage { width: 100%; height: 100%; align-items: center; justify-content: center; }
.scene { width: 236px; height: 130px; align-items: center; justify-content: center; background: #22262d; }
.card { width: 150px; height: 100px; background: #5c4526; }
.inside { width: 100%; height: 100%; background: #3f8fd9; }
.corner { width: 0; height: 0; }
"""
# An element with position: absolute, in the card's top right corner
CORNER = ".corner { position: absolute; right: 0; top: 0; width: 20px; height: 20px; background: #ffd700; }\n"


def shots(p):
    def card(name, own, more="", **also):
        p.shot(name, f"{CSS}{more}.card {{ {own} }}\n", stage=STAGE, crop=".scene", around=0,
               measure=[".card", ".scene"], **also)

    for name, (one, other, _) in {**SAME, **DIFFERENT}.items():
        card(name + " 1", one)
        card(name + " 2", other)
    for name, own in SKIPPED.items():
        card(name, own, warns="skipping declaration")
    card("overlay", "overlay: #000000;", CORNER)
    card("overlay isolated", "overlay: #000000; isolation: isolate;", CORNER)
    card("rounded overlay", "border-radius: 40px; overflow: hidden; overlay: #c9482b;")
    card("rounded and clipped", "border-radius: 40px; overlay: #c9482b; clip-path: inset(0 round 40px);")
    card("masked", HEART)
    card("masked text", "overflow: hidden; mask: #ffffff80;")
    card("halved", "clip-path: inset(0 0 50%);")
    card("clipped", "clip-path: inset(30px);", CORNER)
    card("clipped isolated", "clip-path: inset(30px); isolation: isolate;", CORNER)
    card("too much", "clip-path: inset(60px);")
    card("rounded first", "border-radius: 40px; clip-path: inset(0 0 50%);")
    change = (1.25, 4, [["point", ".scene", 5, 5]])
    card("fading in", "overlay: none; transition: overlay 1s linear;",
         ".scene:hover .card { overlay: linear-gradient(#000000, #000000); }\n", clip=change)
    card("darkening", "overlay: #00000000; transition: overlay 1s linear;", ".scene:hover .card { overlay: #000000cc; }\n",
         clip=change)
    for name, start in {"smooth": "inset(0)", "from none": "none", "mixed units": "inset(10px)"}.items():
        card(name, f"clip-path: {start}; transition: clip-path 1s linear;", ".scene:hover .card { clip-path: inset(0 0 50%); }\n",
             clip=change)
    card("opening", "overflow: hidden; mask: #ffffff; mask-offset: -50%; transition: mask-offset 1s linear;",
         ".scene:hover .card { mask-offset: 0%; }\n", clip=change)


def claims(p):
    print("-- values that look the same")
    for name, (one, other, why) in SAME.items():
        p.same(name + " 1", name + " 2", f"{one} looks like {other}: {why}")
    print("-- values that don't")
    for name, (one, other, why) in DIFFERENT.items():
        p.differs(name + " 1", name + " 2", why)

    print("-- in front, and behind")
    p.is_colour("overlay", ".card", "#000000", "an overlay is in front of the contents", 0.3)
    p.is_colour("overlay", ".card", "#ffd700", "but an absolute element is in front of it", 0.95, 0.1)
    p.is_colour("overlay isolated", ".card", "#000000", "isolation puts it in front of that too", 0.95, 0.1)
    p.is_colour("rounded overlay", ".card", "#c9482b", "round corners and overflow don't cut it off", 0.02, 0.03)
    p.is_colour("rounded and clipped", ".card", "#22262d", "clip-path does", 0.02, 0.03)

    print("-- masks")
    p.is_colour("masked", ".card", "#3f8fd9", "the elements inside show where the picture is solid", 0.5, 0.4)
    p.is_colour("masked", ".card", "#5c4526", "where it's see-through, you only see the card's own background", 0.02, 0.95)
    p.ok(p.colour("masked text", ".card", 0.5) not in ("#3f8fd9", "#5c4526"),
         f"a see-through colour fades them ({p.colour('masked text', '.card', 0.5)})")

    print("-- clip-path")
    p.is_colour("halved", ".card", "#3f8fd9", "the top half is left", 0.5, 0.45)
    p.is_colour("halved", ".card", "#22262d", "the bottom half is cut off", 0.5, 0.55)
    p.ok(p.size("halved", ".card") == (150, 100), "but the card takes up the same space")
    p.is_colour("clipped", ".card", "#ffd700", "an absolute element isn't cut off", 0.95, 0.1)
    p.is_colour("clipped isolated", ".card", "#22262d", "with isolation, it is", 0.95, 0.1)
    p.is_colour("too much", ".card", "#22262d", "if the distances are too big, nothing's left", 0.5, 0.5)
    p.is_colour("rounded first", ".card", "#3f8fd9", "border-radius doesn't round the rectangle's new corners", 0.02, 0.48)

    print("-- changes, in quarters of a second")

    def low(name):
        return [p.colour(name, ".card", 0.5, 0.8, frame) for frame in range(5)]

    p.ok(low("smooth")[0] == "#3f8fd9" and low("smooth")[2] == "#22262d" and
         p.colour("smooth", ".card", 0.5, 0.6, 1) == "#3f8fd9", f"inset(0) moves up smoothly ({low('smooth')})")
    dark = [p.colour("fading in", ".card", 0.5, 0.5, frame) for frame in range(5)]
    p.ok(dark[0] == "#3f8fd9" and dark[4] == "#000000" and len(set(dark)) == 5,
         f"a black overlay fades in gradually ({dark})")
    shade = [p.colour("darkening", ".card", 0.5, 0.5, frame) for frame in range(5)]
    p.ok(len(set(shade)) == 5, f"and so does a see-through colour ({shade})")
    for name in ("from none", "mixed units"):
        p.ok(low(name)[1] == "#3f8fd9" and low(name)[3] == "#22262d", f"{name}: it changes all at once, halfway ({low(name)})")
    side = [p.colour("opening", ".card", 0.15, 0.5, frame) for frame in range(5)]
    p.ok(side[0] == "#5c4526" and side[2] == "#5c4526" and side[4] == "#3f8fd9", f"mask-offset opens smoothly ({side})")
