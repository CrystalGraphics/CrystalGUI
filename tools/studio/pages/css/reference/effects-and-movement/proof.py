"""What docs/css/reference/effects-and-movement.md says: what each function needs, when order matters, and what's ignored."""
import numpy as np

from lesson import quoted

PRESETS = ["Default", "Clear", "Frosted", "Liquid", "Acrylic", "Mica", "Prism"]
# Two filters that have to look exactly the same, and why
SAME = {
    "opacity": ("blur(8px) opacity(0.3)", "blur(8px)", "opacity() has no effect on the glass"),
    "ior alone": ("ior(1.5)", "none", "ior needs bezel"),
    "ior of 1": ("bezel(12px) ior(1)", "bezel(12px) ior(0.5)", "an ior below 1 counts as 1"),
    "chromatic without ior": ("bezel(12px) chromatic(1)", "bezel(12px)", "chromatic needs an ior above 1"),
    "chromatic without bezel": ("ior(1.5) chromatic(1)", "none", "and a bezel"),
    "edge without specular": ("edge(0.5) edge-width(2px)", "none", "edge needs specular"),
    "specular of 0": ("specular(0) edge(0.5) edge-width(2px)", "none", "at 0, you can't see the edge line"),
    "specular alone": ("specular(1)", "none", "specular needs something to light"),
    "glow without bezel": ("specular(1) glow(0.4)", "none", "glow needs bezel"),
    "glow without specular": ("bezel(12px) glow(0.4)", "bezel(12px)", "and specular"),
    "edge-width alone": ("specular(1) edge-width(4px)", "none", "edge-width needs edge"),
    "rim-ambient alone": ("specular(1) rim-ambient(1)", "none", "rim-ambient needs edge"),
    "no blur": ("blur(-4px)", "none", "a blur of 0 or less doesn't blur"),
    "a percentage": ("saturate(140%)", "saturate(1.4)", "140% is the same as 1.4"),
    "below 0": ("brightness(-1)", "brightness(0)", "an amount below 0 counts as 0"),
    "above 1": ("grayscale(4)", "grayscale(1)", "above 1 counts as 1, where the function stops there"),
    "where blur is": ("saturate(1.4) blur(8px)", "blur(8px) saturate(1.4)", "a blur gives the same result wherever it is"),
    "where the edge is": ("edge-width(2px) edge(0.5) specular(1)", "specular(1) edge(0.5) edge-width(2px)",
                          "the order of the bezel, light and grain functions doesn't matter"),
    "written twice": ("noise(0.4) noise(0.1)", "noise(0.1)", "CrystalGUI uses the last one"),
    "two blurs": ("blur(3px) blur(4px)", "blur(5px)", "two blurs make one bigger blur"),
    "a tint with spaces": ("blur(8px) tint(rgba(255, 0, 0, 0.5))", "blur(8px)", "a colour with spaces is ignored"),
    "turns": ("hue-rotate(0.25turn)", "hue-rotate(90deg)", "a quarter turn is 90 degrees"),
    "no unit": ("hue-rotate(90)", "hue-rotate(90deg)", "an angle with no unit is in degrees"),
}
DIFFERENT = {
    "tint order": ("grayscale(1) tint(#ffd25780)", "tint(#ffd25780) grayscale(1)", "the order of colour functions matters"),
    "a tint without spaces": ("blur(8px) tint(rgba(255,0,0,0.5))", "blur(8px)", "without spaces, the colour works"),
    "both tints": ("tint(#ff000040) tint(#0000ff40)", "tint(#0000ff40)", "CrystalGUI draws every tint"),
    "last tint": ("luminosity(1) tint(#000000)", "luminosity(1) tint(#ffffff)", "luminosity uses the last tint, even one after it"),
}
FLAT = {"brightness(0)": "#000000", "contrast(0)": "", "invert(0.5)": ""}
CARD = {"stage": {"class": "stage", "children": [{"class": "scene", "children": [{"class": "card"}]}]}}
MOVED = {"stage": {"class": "stage", "children": [{"class": "place", "children": [{"class": "card"}]}, {"class": "next"}]},
         "crop": "window", "around": 0, "measure": [".card", ".place", ".next"]}
MOVES = {
    "none": "none", "down": "translateY(20px)", "left": "translate(-10px)", "its own width": "translateX(100%)",
    "translate scale": "translate(20px) scale(2)", "scale translate": "scale(2) translate(20px)",
    "rotate translate": "rotate(90deg) translate(20px)", "wider": "scaleX(1.5)", "taller": "scaleY(1.5)",
}


def base(p):
    """The glass strips' own CSS."""
    return p.page.defaults["css"] + "\n" + p.page.setups["glass"]


def glass(p, name, value, **more):
    p.shot(name, base(p) + f"\n.card {{\n    backdrop-filter: {value};\n}}\n", crop=".scene", around=0, measure=[".card"],
           **{**CARD, **more})


def moved(p, name, rules, **more):
    css = (".stage { width: 100%; height: 100%; align-items: center; justify-content: center; }\n"
           ".place { width: 80px; height: 40px; }\n.next { width: 80px; height: 40px; background: #3f8fd9; }\n"
           ".card { width: 80px; height: 40px; background: #d9a93f; }\n" + rules)
    p.shot(name, css, **{**MOVED, **more})


def shots(p):
    for what, (a, b, _) in {**SAME, **DIFFERENT}.items():
        glass(p, f"{what} 1", a)
        glass(p, f"{what} 2", b)
    for value in FLAT:
        glass(p, value, value)
    for preset in PRESETS:
        css = quoted(p.page.text, f"*{preset}* has").strip().removeprefix("backdrop-filter:").rstrip(";")
        glass(p, preset, css)
    frosted = quoted(p.page.text, "*Frosted* has").strip().removeprefix("backdrop-filter:").rstrip(";").strip()
    glass(p, "Frosted without three", p.swap(p.swap(p.swap(frosted, " ior(1.5)", ""), " glow(0.1)", ""), " chromatic(0.2)", ""))

    # What the log says, and what's left of the filter
    glass(p, "unknown", "blur(8px) sparkle()", warns="Unknown backdrop-filter function sparkle() — ignored")
    glass(p, "blur", "blur(8px)")
    for name, value in (("two luminosities", "luminosity(0.5) luminosity(0.5)"), ("blur after luminosity", "luminosity(0.5) blur(8px)")):
        glass(p, name, value, warns="backdrop-filter")
    glass(p, "nothing", "none")

    # opacity
    inner = {"stage": {"class": "stage", "children": [{"class": "scene", "children": [{"class": "outer", "children": [
        {"class": "card"}]}]}]}}
    for name, outer, card in (("half of half", 0.5, 0.5), ("a quarter", 1, 0.25), ("over one", 1, 4), ("one", 1, 1)):
        p.shot(name, p.page.defaults["css"] + f".outer {{ opacity: {outer}; }}\n"
               f".card {{ width: 90px; height: 60px; background: #2b2118; opacity: {card}; }}\n", crop=".scene", around=0,
               measure=[".card"], **inner)

    # transform
    for name, value in MOVES.items():
        moved(p, name, f".card {{ transform: {value}; }}\n")
    moved(p, "no unit", ".card { transform: rotate(30); }\n", warns="transform")
    moved(p, "top left", ".card { transform: scale(0.5); transform-origin: top left; }\n")
    moved(p, "left top", ".card { transform: scale(0.5); transform-origin: left top; }\n")
    moved(p, "only an origin", ".card { transform-origin: top left; }\n")
    moved(p, "origin and translate", ".card { transform: translate(20px); transform-origin: top left; }\n")

    # transition, half a second into a one-second change, unless its name says otherwise
    def change(name, transition, before="opacity: 0.2;", after="opacity: 1;", clip=(1.0, 2), **more):
        moved(p, name, f".card {{ {before} transition: {transition}; }}\n.place:hover .card {{ {after} }}\n",
              clip=(*clip, [["point", ".place"]]), **more)

    change("linear", "opacity 1s linear")
    change("milliseconds", "opacity 1000ms linear")
    change("zero", "opacity 0s linear")
    change("delayed", "opacity 1s 0.5s linear")
    change("early", "opacity 1s -0.5s linear")
    change("first wins", "opacity 1s linear, opacity 5s linear")
    change("all last", "all 5s linear, opacity 1s linear")
    change("misspelled", "opacty 1s linear")
    change("no duration", "opacity", warns="Transition entry 'opacity' is missing a duration")
    change("not matching", "transform 1s linear", before="transform: none;", after="transform: translateX(40px);", clip=(0.8, 5))
    change("matching", "transform 1s linear", before="transform: translate(0);", after="transform: translateX(40px);", clip=(0.8, 5))
    change("no starting value", "opacity 1s linear", before="", after="opacity: 0.2;")


def claims(p):
    print("-- backdrop-filter: these look exactly the same")
    for what, (_, _, why) in SAME.items():
        p.same(f"{what} 1", f"{what} 2", why)
    print("-- and these don't")
    for what, (_, _, why) in DIFFERENT.items():
        p.differs(f"{what} 1", f"{what} 2", why)
    for value, colour in FLAT.items():
        place, pixels = p.place(value, ".card"), p.picture(value)
        x, y = round(place["x"]), round(place["y"])
        middle = pixels[y + 60:y + 120, x + 60:x + 220].reshape(-1, 3)
        got = "#%02x%02x%02x" % tuple(int(v) for v in middle[0])
        p.ok(len(np.unique(middle, axis=0)) == 1 and (not colour or got == colour), f"{value} makes the whole backdrop {got}")
    print("-- presets")
    for i, preset in enumerate(PRESETS):
        p.differs(preset, PRESETS[i - 1], "each preset looks different")
    p.same("Frosted", "Frosted without three", "Frosted's ior, glow and chromatic have no effect")
    print("-- what's ignored")
    p.same("unknown", "blur", "an unknown function is ignored, and the rest is used")
    p.same("two luminosities", "nothing", "using luminosity twice skips the whole filter")
    p.same("blur after luminosity", "nothing", "so does a blur after luminosity")

    print("-- opacity")
    quarter, half = (p.colour(name, ".card", 0.5, 0.5) for name in ("a quarter", "half of half"))
    p.ok(all(abs(int(quarter[i:i + 2], 16) - int(half[i:i + 2], 16)) <= 1 for i in (1, 3, 5)),
         f"0.5 inside 0.5 looks like 0.25 ({half} and {quarter})")
    p.same("over one", "one", "a number above 1 counts as 1")

    print("-- transform, in CSS pixels")

    def at(name):
        """How far the card's middle moved from its original place, and its size."""
        card, place = p.place(name, ".card"), p.place(name, ".place")
        middle = lambda of: (of["x"] + of["width"] / 2, of["y"] + of["height"] / 2)
        (x, y), (px, py) = middle(card), middle(place)
        return round((x - px) / 2, 1), round((y - py) / 2, 1)

    for name, want in {"none": (0, 0), "down": (0, 20), "left": (-10, 0), "its own width": (80, 0),
                       "translate scale": (20, 0), "scale translate": (40, 0), "rotate translate": (0, 20)}.items():
        got = at(name)
        p.ok(got == want, f"{MOVES[name]} moves the element by {got}" + ("" if got == want else f", not {want}"))
    p.ok(p.size("wider", ".card") == (120, 40) and p.size("taller", ".card") == (80, 60),
         f"scaleX only changes the width, and scaleY the height ({p.size('wider', '.card')}, {p.size('taller', '.card')})")
    p.ok(all(p.place(name, ".next") == p.place("none", ".next") for name in MOVES), "no element around it moves")
    corner = p.place("top left", ".card")
    p.ok((corner["x"], corner["y"]) == (p.place("top left", ".place")["x"], p.place("top left", ".place")["y"]),
         "with transform-origin: top left, that corner stays still")
    p.same("top left", "left top", "the two words can be in either order")
    p.same("only an origin", "none", "transform-origin has no effect without a transform")
    p.ok(at("origin and translate") == (20, 0), "it doesn't change how far translate moves")

    print("-- transition, half a second in")

    def part(name, frame=1):
        return p.colour(name, ".card", 0.1, 0.5, frame)

    p.ok(part("linear") == part("milliseconds") == part("first wins") == part("all last"),
         f"1s is 1000ms, the first item that names a property wins, and all is only for the others ({part('linear')})")
    p.ok(part("delayed") == part("linear", 0), f"a 0.5s delay hasn't started changing yet ({part('delayed')})")
    p.ok(part("early", 0) == part("linear"), f"a -0.5s delay starts halfway through ({part('early', 0)})")
    p.ok(part("zero") == part("misspelled") != part("linear"),
         f"0s and a misspelled property both change all at once ({part('zero')})")
    p.ok(part("no starting value", 0) != part("linear", 0), "a property with no starting value changes all at once")

    def left(name, frame):
        """How far the card's left edge has moved, in CSS pixels."""
        place = p.place(name, ".place")
        row = p.picture(name, frame)[round(place["y"] + place["height"] / 2)]
        gold = np.where(np.all(row == (0xd9, 0xa9, 0x3f), axis=1))[0]
        return round((int(gold[0]) - place["x"]) / 2) if len(gold) else None

    # Frames are 0.2s apart, in a 1s change
    unmatched, matched = ([left(name, frame) for frame in range(4)] for name in ("not matching", "matching"))
    p.ok(unmatched == [0, 0, 0, 40], f"none to translateX(40px) switches all at once, halfway through ({unmatched})")
    p.ok(matched == [0, 8, 16, 24], f"translate(0) to translateX(40px) moves smoothly ({matched})")
