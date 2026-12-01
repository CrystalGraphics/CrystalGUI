"""What docs/css/introduction.md says about states, transitions and its three designs."""
from lesson import rules

OVER, AWAY, TAB = ["point", "#accept"], ["away"], ["key", "tab"]
# In the strip, but not over the button
BESIDE = ["point", ".bottom", 190, 44]
# An empty part of the window, so the window gets the key presses
EMPTY = ["click", "window", 20, 340]
REACH = [EMPTY, AWAY, TAB]
REST, HOVER, PRESSED = "#d9a93f", "#f0c865", "#b8862b"
DESIGNS = ["Frozen", "Royal", "Nether"]
PARTS = ["#accept", ".item", ".bottom"]


def values(css):
    """Each rule's properties. A later rule with the same selector adds to the earlier one, as it does in the game."""
    out = {}
    for selector, text in rules(css):
        body = text[text.index("{") + 1:text.rindex("}")]
        out.setdefault(selector, {}).update(
            (name.strip(), value.strip()) for name, value in (line.split(":", 1) for line in body.split(";") if line.strip()))
    return out


def rule(css, selector):
    return next(text for name, text in rules(css) if name == selector)


def own(p, design):
    """The rules a design adds, without the finished panel's."""
    return p.answer(f"The {design} answer")[len(p.css(max(p.page.lesson.steps))):]


def strip(p, name, css, do=(), **more):
    p.shot(name, css, do, crop=".bottom", around=12, measure=PARTS, **more)


def shots(p):
    last = max(p.page.lesson.steps)
    # 19: :hover
    strip(p, "rest", p.css(19))
    strip(p, "hover", p.css(19), [OVER])
    strip(p, "misspelled-hover", p.swap(p.css(19), "#accept:hover", "#accept:hovr"), [OVER], warns="Dropping the rule for '#accept")

    # 20: transition
    slow, line = p.swap(p.css(20), "0.2s", "1s"), "    transition: background 1s ease-out;\n"
    only_hover = p.swap(p.swap(slow, line, ""), "#accept:hover {\n", "#accept:hover {\n" + line)
    strip(p, "in", slow, clip=(1.15, 20, [OVER]))
    strip(p, "out", slow, [OVER], clip=(1.15, 20, [AWAY]))
    strip(p, "in-and-out", slow, clip=(3.6, 20, [], [(0.5, OVER), (2.0, AWAY)]))
    strip(p, "in-and-out-at-once", p.css(19), clip=(3.6, 20, [], [(0.5, OVER), (2.0, AWAY)]))
    strip(p, "glide", p.css(19), clip=(1.0, 20, [BESIDE], [(0.2, ["glide", "#accept", 94, 24, 0.5])]))
    strip(p, "out-hover-only", only_hover, [OVER], clip=(0.5, 10, [AWAY]))
    strip(p, "wrong-property", p.swap(p.css(20), "transition: background", "transition: backgroud"), clip=(0.3, 20, [OVER]))
    for name, time in (("no-zero", ".2s"), ("space", "0.2 s")):
        strip(p, name, p.swap(p.css(20), "0.2s", time), warns="Expected a duration like '200ms' or '0.3s'")

    # 21: :active, and why it goes last
    hovered, active = rule(p.css(21), "#accept:hover"), rule(p.css(21), "#accept:active")
    reversed_css = p.css(21).replace(hovered, "@").replace(active, hovered).replace("@", active)
    strip(p, "pressed", p.css(21), [["press", "#accept"]])
    strip(p, "let-go", p.css(21), [["press", "#accept"], ["release"]])
    strip(p, "active-above-hover", reversed_css, [["press", "#accept"]])

    # 22: :focus-visible
    strip(p, "built-in-line", p.css(21), REACH)
    strip(p, "misspelled-focus", p.swap(p.css(22), "#accept:focus-visible", "#accept:focus-visble"), REACH,
          warns="Dropping the rule for '#accept")
    strip(p, "unfocused", p.css(22))
    strip(p, "focused", p.css(22), REACH)
    strip(p, "clicked", p.css(22), [["click", "#accept"], AWAY])
    strip(p, "focused-then-window", p.css(22), REACH + [EMPTY, AWAY])
    strip(p, "focused-again", p.css(22), REACH + [EMPTY, AWAY, TAB])
    for key in ("space", "enter"):
        strip(p, f"hold-{key}", p.css(22), REACH + [["keydown", key]])
        strip(p, f"after-{key}", p.css(22), REACH + [["keydown", key], ["keyup", key]])

    # 23: one element's state, another one's style
    strip(p, "strip", p.css(23), [["point", ".words"]], clip=(0.3, 10, [["point", ".words"]]))
    strip(p, "strip-accept", p.css(23), [OVER])

    # Try it yourself
    p.shot("finished", p.css(last))
    p.shot("square", p.css(last) + "\n.panel {\n    border-radius: 0;\n}\n")
    for design in DESIGNS:
        css = p.answer(f"The {design} answer")
        # In Nether, that's the empty part of the strip nobody can see, beside the emerald
        beside = ["point", ".bottom", 20, 35] if design == "Nether" else ["point", ".words"]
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
    for design in ("Royal", "Nether"):
        strip_rule = rule(own(p, design), ".bottom")
        p.shot(f"{design}-no-width", p.swap(p.answer(f"The {design} answer"), strip_rule,
                                            p.swap(strip_rule, "    width: 100%;\n", "")), measure=PARTS)


def ease_out(t):
    """How much of an ease-out, cubic-bezier(0, 0, 0.58, 1), has happened after `t` of its time."""
    low, high = 0.0, 1.0
    for _ in range(50):
        at = (low + high) / 2
        low, high = (at, high) if 3 * (1 - at) * at * at * 0.58 + at ** 3 < t else (low, at)
    return 3 * (1 - at) * at * at + at ** 3


def claims(p):
    print("-- 19")
    p.is_colour("rest", "#accept", REST, "the button's own gold")
    p.is_colour("hover", "#accept", HOVER, "pointing at it makes it lighter")
    p.same("misspelled-hover", "rest", "a misspelled state drops only its own rule")

    print("-- 20")
    channels = lambda colour: [int(colour[i:i + 2], 16) for i in (1, 3, 5)]
    for shot, start, end in (("in", REST, HOVER), ("out", HOVER, REST)):
        furthest = 0
        for frame in range(p.results[shot].get("frames", 0)):
            part = ease_out(min(1, frame / 20))
            got = channels(p.colour(shot, "#accept", frame=frame))
            furthest = max([furthest] + [abs(g - (a + (b - a) * part)) for g, a, b in zip(got, channels(start), channels(end))])
        p.ok(p.results[shot].get("frames") and furthest <= 1, f"{shot}: every frame follows ease-out (furthest {furthest:.1f} of 255)")
    # Twenty frames a second: the mouse arrives at frame 10, and leaves at frame 40
    part = lambda shot, frame: p.colour(shot, "#accept", frame=frame)
    for frame, want in ((9, REST), (31, HOVER), (39, HOVER), (61, REST)):
        p.is_colour("in-and-out", "#accept", want, f"{frame / 20} seconds into the clip", frame=frame)
    p.ok(all(part("in-and-out", frame) not in (REST, HOVER) for frame in (15, 45)), "it's gradual both ways "
         f"({part('in-and-out', 15)}, then {part('in-and-out', 45)})")
    for frame, want in ((9, REST), (11, HOVER), (39, HOVER), (41, REST)):
        p.is_colour("in-and-out-at-once", "#accept", want, f"without a transition, {frame / 20} seconds in", frame=frame)
    # The cursor is drawn where the pointer was, so both have to reach the button in the same frame
    place, pointers = p.place("glide", "#accept"), p.results["glide"]["pointers"]
    over = [place["x"] <= at["x"] < place["x"] + place["width"] and place["y"] <= at["y"] < place["y"] + place["height"]
            for at in pointers]
    p.ok(not over[0] and over[-1] and all((part("glide", i) == HOVER) == each for i, each in enumerate(over)),
         f"the button changes in the frame where the cursor reaches it (frame {over.index(True) if True in over else 'none'})")
    print("       cursors:", *sorted({at["cursor"] for at in pointers}))
    p.is_colour("out-hover-only", "#accept", REST, "a transition only in :hover changes back all at once", frame=1)
    p.is_colour("wrong-property", "#accept", HOVER, "a misspelled property changes all at once, and logs nothing", frame=1)

    print("-- 21")
    p.is_colour("pressed", "#accept", PRESSED, "pressing it makes it darker")
    p.is_colour("let-go", "#accept", HOVER, "letting go over it brings the lighter gold back")
    p.is_colour("active-above-hover", "#accept", HOVER, "with :active above :hover, it stays lighter")

    print("-- 22")
    p.differs("built-in-line", "unfocused", "one Tab reaches Accept, and shows the built-in line")
    p.same("misspelled-focus", "built-in-line", "a misspelled :focus-visible leaves the built-in line")
    p.differs("focused", "built-in-line", "the new outline replaces it")
    p.same("clicked", "unfocused", "clicking Accept shows no outline")
    p.same("focused-then-window", "unfocused", "clicking the window makes the outline disappear")
    p.same("focused-again", "focused", "Tab brings it back")
    for key in ("space", "enter"):
        p.is_colour(f"hold-{key}", "#accept", PRESSED, f"holding {key} makes it darker")
        p.is_colour(f"after-{key}", "#accept", REST, "letting go brings the gold back")

    print("-- 23")
    frame = values(p.css(23))[".bottom:hover .item"]
    p.is_colour("strip", ".item", frame["background"], "the frame lights up all at once", across=0.14, frame=0)
    p.is_colour("strip-accept", ".item", frame["background"], "pointing at Accept lights it up too", across=0.14)

    print("-- Try it yourself")
    p.differs("square", "finished", "border-radius: 0 gives the panel square corners")
    for design in DESIGNS:
        new, old = values(own(p, design)), values(p.css(max(p.page.lesson.steps)))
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
    for design in ("Royal", "Nether"):
        narrow, wide = p.size(f"{design}-no-width", ".bottom"), p.size(design, ".bottom")
        p.ok(narrow[0] < wide[0], f"{design}: without width: 100%, the strip is {narrow[0]}px wide, not {wide[0]}px")
