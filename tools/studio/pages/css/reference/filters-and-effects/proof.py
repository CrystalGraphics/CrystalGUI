"""What docs/css/reference/filters-and-effects.md says: what each function does, when order matters, and what's ignored."""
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
# filter: values that look exactly the same, and why
FILTER_SAME = {
    "empty grayscale": ("grayscale()", "grayscale(1)", "empty brackets have the full effect here"),
    "empty sepia": ("sepia()", "sepia(1)", "and here"),
    "empty invert": ("invert()", "invert(1)", "and here"),
    "empty brightness": ("brightness()", "none", "but these leave the element unchanged"),
    "empty contrast": ("contrast()", "none", "and this"),
    "empty saturate": ("saturate()", "none", "and this"),
    "empty opacity": ("opacity()", "none", "and this"),
    "empty blur": ("blur()", "none", "and this"),
    "empty hue-rotate": ("hue-rotate()", "none", "and this"),
    "a filter percentage": ("brightness(140%)", "brightness(1.4)", "140% is the same as 1.4"),
    "grayscale above 1": ("grayscale(4)", "grayscale(1)", "above 1 counts as 1"),
    "sepia above 1": ("sepia(4)", "sepia(1)", "and here"),
    "invert above 1": ("invert(4)", "invert(1)", "and here"),
    "opacity above 1": ("opacity(4)", "none", "and here"),
    "em": ("blur(0.2em)", "blur(4px)", "em works, at 20px"),
    "colour first": ("drop-shadow(#c9482b 4px 4px 2px)", "drop-shadow(4px 4px 2px #c9482b)", "the colour can go first or last"),
    "colour with spaces": ("drop-shadow(4px 4px rgb(201, 72, 43))", "drop-shadow(4px 4px #c9482b)", "it can have spaces in it"),
    "no blur length": ("drop-shadow(4px 4px #c9482b)", "drop-shadow(4px 4px 0 #c9482b)", "a missing blur is 0"),
    "no colour": ("drop-shadow(4px 4px)", "drop-shadow(4px 4px #ffffff)", "with no colour, it's the element's own"),
    "currentcolor": ("drop-shadow(4px 4px currentcolor)", "drop-shadow(4px 4px)", "the same as currentcolor"),
}
FILTER_DIFFERENT = {
    "filter order": ("grayscale(1) sepia(1)", "sepia(1) grayscale(1)", "the order can change the result"),
    "a lost colour": ("brightness(2) brightness(0.5)", "none", "one function might not undo another"),
}
# From and to, and what each is halfway through
FILTER_CHANGES = {
    "none to grey": ("none", "grayscale(1)"),
    "one to two": ("blur(2px)", "blur(4px) brightness(0.6)"),
    "not matching": ("blur(2px)", "brightness(0.6)"),
}
FILTER_HALFWAY = {"none to grey": "grayscale(0.5)", "one to two": "blur(3px) brightness(0.8)", "not matching": "brightness(0.6)"}
# Each makes CrystalGUI skip the whole filter
FILTER_SKIPPED = {
    "no unit": "blur(4)", "a blur percentage": "blur(10%)", "a negative blur": "blur(-2px)", "a negative amount": "brightness(-0.5)",
    "an angle with no unit": "hue-rotate(90)", "inset": "drop-shadow(4px 4px 2px #c9482b inset)", "a fourth length": "drop-shadow(4px 4px 2px 2px)",
    "commas": "drop-shadow(4px, 4px, 2px)", "a shadow percentage": "drop-shadow(10% 4px)", "a split colour": "drop-shadow(4px #c9482b 4px)",
    "an SVG filter": "url(#soft)",
    "one bad function": "grayscale(1) sparkle()",
}
CARD = {"stage": {"class": "stage", "children": [{"class": "scene", "children": [{"class": "card"}]}]}}


def base(p):
    """The glass strips' own CSS."""
    return p.page.defaults["css"] + "\n" + p.page.setups["glass"]


def glass(p, name, value, **more):
    p.shot(name, base(p) + f"\n.card {{\n    backdrop-filter: {value};\n}}\n", crop=".scene", around=0, measure=[".card"],
           **{**CARD, **more})


def filtered(p, name, value, rules="", **more):
    """The filter pictures' own card, with a filter and any other rules."""
    picture = p.page.picture("filter")
    css = picture["css"] + "\n" + p.page.setups["filtered"] + f"\n.card {{\n    filter: {value};\n}}\n" + rules
    p.shot(name, css, **{"stage": picture["stage"], "crop": ".scene", "around": 0, "measure": [".card"], **more})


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

    # filter
    for what, (a, b, _) in {**FILTER_SAME, **FILTER_DIFFERENT}.items():
        filtered(p, f"{what} 1", a)
        filtered(p, f"{what} 2", b)
    for what, value in FILTER_SKIPPED.items():
        filtered(p, f"skipped, {what}", value, warns=f"Stylesheet declaration 'filter: {value}' failed to parse — skipping")
    for name, value in (("no filter", "none"), ("half see-through", "opacity(0.5)"), ("a shadow", "drop-shadow(16px 0 #c9482b)")):
        filtered(p, name, value)
    filtered(p, "faded by opacity", "none", ".card { opacity: 0.5; }\n")
    filtered(p, "a faded shadow", "drop-shadow(16px 0 #c9482b)", ".card { opacity: 0.5; }\n")
    filtered(p, "a clipped shadow", "drop-shadow(16px 0 #c9482b)", ".card { clip-path: inset(0); }\n")
    filtered(p, "its own overflow", "drop-shadow(16px 0 #c9482b)", ".card { overflow: hidden; }\n")
    filtered(p, "turned over", "drop-shadow(0 16px #c9482b)", ".card { transform: rotate(180deg); }\n")
    # Two cards, one over the other, to see which one is in front
    for name, value in (("no stacking", "none"), ("blur(0) stacks", "blur(0)")):
        p.shot(name, ".stage { width: 100%; height: 100%; }\n.low { width: 100px; height: 60px; background: #2b2118; }\n"
               ".inside { position: absolute; left: 0; top: 0; width: 100px; height: 60px; background: #d9a93f; z-index: -1; }\n"
               f".low {{ filter: {value}; }}\n", crop=".low", around=0, measure=[".low"],
               stage={"class": "stage", "children": [{"class": "low", "children": [{"class": "inside"}]}]})
    # Glass in a filtered card, and on one
    for name, rules in (("glass behind a card", ""), ("glass in a filter", ".outer { filter: brightness(1); }\n")):
        glass(p, name, "invert(1)", stage={"class": "stage", "children": [{"class": "scene", "children": [
            {"class": "outer", "children": [{"class": "card"}]}]}]})
        p.queued[-1]["sheets"]["studio:stage"] += rules
    for name, rules in (("its own glass", ""), ("its own glass, with a filter", ".card { filter: grayscale(1); }\n")):
        glass(p, name, "blur(4px)")
        p.queued[-1]["sheets"]["studio:stage"] += rules
    # Halfway through a one-second change, as in FROM and TO
    for name, (before, after) in FILTER_CHANGES.items():
        filtered(p, name, "none", f".card {{ filter: {before}; transition: filter 1s linear; }}\n.scene:hover .card {{ filter: {after}; }}\n",
                 clip=(1.0, 2, [["point", ".scene"]]))
        filtered(p, f"{name}, halfway", FILTER_HALFWAY[name])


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

    print("-- filter: these look exactly the same")
    for what, (_, _, why) in FILTER_SAME.items():
        p.same(f"{what} 1", f"{what} 2", why)
    print("-- and these don't")
    for what, (_, _, why) in FILTER_DIFFERENT.items():
        p.differs(f"{what} 1", f"{what} 2", why)
    print("-- what a filter changes")
    p.same("skipped, one bad function", "no filter", "one bad function skips the whole filter")
    # They round at different steps, so a colour can be 1 out of 255 apart
    furthest = int(np.abs(p.picture("half see-through") - p.picture("faded by opacity")).max())
    p.ok(furthest <= 1, f"opacity() looks the same as the opacity property ({furthest} out)")
    card, plain = p.place("no filter", ".card"), p.picture("no filter")
    p.ok(all(p.place(n, ".card") == card for n in ("half see-through", "a shadow", "filter order 1")), "the card stays the same size, in the same place")
    top, right = round(card["y"] + card["height"] / 2), round(card["x"] + card["width"])

    def beside(name):
        return "#%02x%02x%02x" % tuple(int(v) for v in p.picture(name)[top, right + 16])

    p.ok(beside("a shadow") == "#c9482b" == beside("its own overflow"), "its own overflow doesn't cut off its shadow")
    # Only beside the card: inset(0) has square corners, so the card's round ones still show some shadow
    p.ok(np.array_equal(p.picture("a clipped shadow")[:, right:], plain[:, right:]), "clip-path does")
    faded, under = beside("a faded shadow"), plain[top, right + 16]
    want = [(a + b) / 2 for a, b in zip((0xc9, 0x48, 0x2b), under)]
    got = [int(faded[i:i + 2], 16) for i in (1, 3, 5)]
    p.ok(all(abs(a - b) <= 1 for a, b in zip(got, want)), f"opacity fades the shadow too ({faded})")
    across, above, below = (round(card["x"] + card["width"] / 2), round(card["y"]) - 16, round(card["y"] + card["height"]) + 16)
    turned = p.picture("turned over")
    p.ok(tuple(turned[above, across]) == (0xc9, 0x48, 0x2b) and tuple(turned[below, across]) == tuple(plain[below, across]),
         "upside down, the shadow below the card is above it")
    p.ok(p.colour("no stacking", ".low") == "#2b2118" and p.colour("blur(0) stacks", ".low") == "#d9a93f",
         "blur(0) makes the element a stacking context")

    print("-- filter and glass")
    empty = p.picture("nothing")
    p.differs("glass behind a card", "nothing", "with no filter around it, glass shows the picture behind it")
    p.ok(np.abs(p.picture("glass in a filter") - empty).max() <= 2, "inside a filter, it doesn't")
    p.same("its own glass, with a filter", "its own glass", "a filter doesn't change the element's own glass")

    print("-- filter, halfway through a change")
    for name, (before, after) in FILTER_CHANGES.items():
        a, b = p.picture(name, 1), p.picture(f"{name}, halfway")
        furthest = int(np.abs(a - b).max()) if a.shape == b.shape else None
        p.ok(furthest is not None and furthest <= 2, f"{before} to {after} is {FILTER_HALFWAY[name]} halfway ({furthest} out)")
