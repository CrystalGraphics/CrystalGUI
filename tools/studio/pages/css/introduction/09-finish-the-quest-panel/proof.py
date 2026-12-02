"""What docs/css/introduction/09-finish-the-quest-panel.md says about its three designs."""
from lesson import rule, values

OVER, AWAY, TAB = ["point", "#accept"], ["away"], ["key", "tab"]
# An empty part of the window, so the window gets the key presses
REACH = [["click", "window", 20, 340], AWAY, TAB]
DESIGNS = ["Frozen", "Cherry Grove", "Blaze"]
# In these, the strip needs width: 100%
CENTRED = ["Cherry Grove", "Blaze"]
PARTS = ["#accept", ".item", ".bottom"]


def own(p, design):
    """The rules a design adds, without the finished panel's."""
    return p.answer(design)[len(p.finished()):]


def contrast(a, b):
    """How much two colours stand out from each other, from 1 (not at all) to 21."""
    def light(colour):
        parts = [int(colour[i:i + 2], 16) / 255 for i in (1, 3, 5)]
        parts = [c / 12.92 if c <= 0.04045 else ((c + 0.055) / 1.055) ** 2.4 for c in parts]
        return 0.2126 * parts[0] + 0.7152 * parts[1] + 0.0722 * parts[2]
    low, high = sorted((light(a), light(b)))
    return (high + 0.05) / (low + 0.05)


def shots(p):
    p.shot("finished", p.finished(), measure=PARTS)
    p.shot("square", p.finished() + "\n" + p.asked(".panel"))
    for design in DESIGNS:
        css = p.answer(design)
        # In Blaze, that's the empty part of the strip to the left of the emerald
        beside = ["point", ".bottom", 20, 35] if design == "Blaze" else ["point", ".words"]
        for name, do in (("", []), ("-hover", [OVER]), ("-press", [["press", "#accept"]]), ("-focus", REACH),
                         ("-space", REACH + [["keydown", "space"]]), ("-beside", [beside])):
            p.shot(design + name, css, do, measure=PARTS)
        p.shot(f"{design}-smooth", css, clip=(0.3, 20, [OVER]), measure=PARTS)
        # What its hints say happens when a new rule is missing
        no_active = p.swap(css, rule(own(p, design), "#accept:active"), "")
        p.shot(f"{design}-no-active", no_active, [["press", "#accept"]], measure=PARTS)
        p.shot(f"{design}-no-active-space", no_active, REACH + [["keydown", "space"]], measure=PARTS)
        p.shot(f"{design}-no-frame", p.swap(css, rule(own(p, design), ".bottom:hover .item"), ""), [["point", ".words"]],
               measure=PARTS)
        p.shot(f"{design}-old-green", p.swap(css, rule(own(p, design), ".item-name"), ""))
    for design in CENTRED:
        strip_rule = rule(own(p, design), ".bottom")
        p.shot(f"{design}-no-width", p.swap(p.answer(design), strip_rule, p.swap(strip_rule, "    width: 100%;\n", "")),
               measure=PARTS)


def claims(p):
    p.differs("square", "finished", "border-radius: 0 gives the panel square corners")
    old = values(p.finished())
    for design in DESIGNS:
        new = values(own(p, design))
        button, item, lit = new["#accept"], new[".item"], new[".bottom:hover .item"]
        p.is_colour(design, "#accept", button["background"], "Accept's colour", across=0.15)
        p.is_colour(f"{design}-hover", "#accept", new["#accept:hover"]["background"], "pointed at", across=0.15)
        p.is_colour(f"{design}-press", "#accept", new["#accept:active"]["background"], "pressed", across=0.15)
        p.is_colour(f"{design}-space", "#accept", new["#accept:active"]["background"], "Space held, after Tab", across=0.15)
        p.differs(f"{design}-focus", design, "Tab shows the line around Accept")
        p.is_colour(design, ".item", item["background"], "the emerald's circle", across=0.2)
        p.is_colour(f"{design}-beside", ".item", lit["background"], "pointing at the strip lights it up", across=0.2)
        p.is_colour(f"{design}-beside", "#accept", button["background"], "and Accept doesn't change", across=0.15)
        halfway = p.colour(f"{design}-smooth", "#accept", 0.15, frame=1)
        p.ok(halfway not in (button["background"], new["#accept:hover"]["background"]),
             f"{design}: the change is smooth ({halfway} partway)")
        p.is_colour(f"{design}-no-active", "#accept", new["#accept:hover"]["background"],
                    "with no new :active, the new :hover wins while the mouse presses it", across=0.15)
        p.is_colour(f"{design}-no-active-space", "#accept", old["#accept:active"]["background"],
                    "and Space shows the old pressed colour", across=0.15)
        p.is_colour(f"{design}-no-frame", ".item", old[".bottom:hover .item"]["background"],
                    "with no new frame rule, the old one wins while you point at the strip", across=0.2)
    tall, short = p.size("Blaze", ".bottom")[1], p.size("finished", ".bottom")[1]
    p.ok("height" not in values(p.answer("Blaze"))[".bottom"] and tall > short,
         f"Blaze: the strip has no height, and gets taller by itself ({short}px, then {tall}px)")
    for design in DESIGNS:
        p.differs(f"{design}-old-green", design, "Emeralds has its own green")
        strip = values(own(p, design))[".bottom"]["background"]
        before, after = (contrast(sheet[".item-name"]["color"], strip) for sheet in (old, values(own(p, design))))
        p.ok(before < 3 and after >= 4.5, f"{design}: on its strip, the old green's contrast is {before:.1f}, and the new "
                                          f"one's is {after:.1f}")
    for design in CENTRED:
        narrow, wide = p.size(f"{design}-no-width", ".bottom"), p.size(design, ".bottom")
        p.ok(narrow[0] < wide[0], f"{design}: without width: 100%, the strip is {narrow[0]}px wide, not {wide[0]}px")
