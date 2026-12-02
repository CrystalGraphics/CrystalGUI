"""What docs/css/introduction/08-bring-the-quest-panel-to-life.md says about states and transitions, and its practice."""
from lesson import rule, values

OVER, AWAY, TAB = ["point", "#accept"], ["away"], ["key", "tab"]
# An empty part of the window, so the window gets the key presses
EMPTY = ["click", "window", 20, 340]
REACH = [EMPTY, AWAY, TAB]
# In the strip, but not over the button
BESIDE = ["point", ".bottom", 190, 44]
REST, HOVER, PRESSED = "#d9a93f", "#f0c865", "#b8862b"
PARTS = ["#accept", ".item", ".bottom"]
# Every part of the panel that the mouse can be over
SPOTS = {"details": ["point", ".details"], "emerald": ["point", ".item"], "accept": OVER, "edge": ["point", ".panel", 8, 8]}


def strip(p, name, css, do=(), **more):
    p.shot(name, css, do, crop=".bottom", around=12, measure=PARTS, **more)


def shots(p):
    # 1: :hover
    strip(p, "rest", p.css(1))
    strip(p, "hover", p.css(1), [OVER])
    strip(p, "misspelled-hover", p.swap(p.css(1), "#accept:hover", "#accept:hovr"), [OVER], warns="Dropping the rule for '#accept")

    # 2: transition
    slow, line = p.swap(p.css(2), "0.2s", "1s"), "    transition: background 1s ease-out;\n"
    only_hover = p.swap(p.swap(slow, line, ""), "#accept:hover {\n", "#accept:hover {\n" + line)
    strip(p, "in", slow, clip=(1.15, 20, [OVER]))
    strip(p, "out", slow, [OVER], clip=(1.15, 20, [AWAY]))
    strip(p, "in-and-out", slow, clip=(3.6, 20, [], [(0.5, OVER), (2.0, AWAY)]))
    strip(p, "in-and-out-at-once", p.css(1), clip=(3.6, 20, [], [(0.5, OVER), (2.0, AWAY)]))
    strip(p, "glide", p.css(1), clip=(1.0, 20, [BESIDE], [(0.2, ["glide", "#accept", 94, 24, 0.5])]))
    strip(p, "out-hover-only", only_hover, [OVER], clip=(0.5, 10, [AWAY]))
    strip(p, "wrong-property", p.swap(p.css(2), "transition: background", "transition: backgroud"), clip=(0.3, 20, [OVER]))
    for name, time in (("no-zero", ".2s"), ("space", "0.2 s")):
        strip(p, name, p.swap(p.css(2), "0.2s", time), warns="Expected a duration like '200ms' or '0.3s'")

    # 3: :active, and why it goes last
    hovered, active = rule(p.css(3), "#accept:hover"), rule(p.css(3), "#accept:active")
    reversed_css = p.css(3).replace(hovered, "@").replace(active, hovered).replace("@", active)
    strip(p, "pressed", p.css(3), [["press", "#accept"]])
    strip(p, "let-go", p.css(3), [["press", "#accept"], ["release"]])
    strip(p, "active-above-hover", reversed_css, [["press", "#accept"]])

    # 4: :focus-visible
    strip(p, "built-in-line", p.css(3), REACH)
    strip(p, "misspelled-focus", p.swap(p.css(4), "#accept:focus-visible", "#accept:focus-visble"), REACH,
          warns="Dropping the rule for '#accept")
    strip(p, "unfocused", p.css(4))
    strip(p, "focused", p.css(4), REACH)
    strip(p, "clicked", p.css(4), [["click", "#accept"], AWAY])
    strip(p, "focused-then-window", p.css(4), REACH + [EMPTY, AWAY])
    strip(p, "focused-again", p.css(4), REACH + [EMPTY, AWAY, TAB])
    for key in ("space", "enter"):
        strip(p, f"hold-{key}", p.css(4), REACH + [["keydown", key]])
        strip(p, f"after-{key}", p.css(4), REACH + [["keydown", key], ["keyup", key]])

    # 5: one element's state, another one's style
    strip(p, "strip", p.css(5), [["point", ".words"]], clip=(0.3, 10, [["point", ".words"]]))
    strip(p, "strip-accept", p.css(5), [OVER])

    # Try it yourself
    def title(name, css, do=(), **more):
        p.shot(name, css, do, measure=[".title"], **more)

    answer, line = p.answer(), "    transition: color 0.3s ease-out;\n"
    title("title", answer)
    for name, spot in SPOTS.items():
        title(f"title-{name}", answer, [spot])
    title("title-in", answer, clip=(0.5, 20, [SPOTS["details"]]))
    title("title-out", answer, [SPOTS["details"]], clip=(0.5, 20, [AWAY]))
    wrong = p.swap(p.swap(answer, line, ""), ".panel:hover .title {\n", ".panel:hover .title {\n" + line)
    title("title-out-hover-only", wrong, [SPOTS["details"]], clip=(0.5, 20, [AWAY]))
    title("title-space", p.swap(answer, ".panel:hover .title", ".panel :hover .title"), [SPOTS["details"]])
    title("title-no-space", p.swap(answer, ".panel:hover .title", ".panel:hover.title"), [SPOTS["details"]])


def ease_out(t):
    """How much of an ease-out, cubic-bezier(0, 0, 0.58, 1), has happened after `t` of its time."""
    low, high = 0.0, 1.0
    for _ in range(50):
        at = (low + high) / 2
        low, high = (at, high) if 3 * (1 - at) * at * at * 0.58 + at ** 3 < t else (low, at)
    return 3 * (1 - at) * at * at + at ** 3


def claims(p):
    print("-- 1")
    p.is_colour("rest", "#accept", REST, "the button's own gold")
    p.is_colour("hover", "#accept", HOVER, "pointing at it makes it lighter")
    p.same("misspelled-hover", "rest", "a misspelled state drops only its own rule")

    print("-- 2")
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

    print("-- 3")
    p.is_colour("pressed", "#accept", PRESSED, "pressing it makes it darker")
    p.is_colour("let-go", "#accept", HOVER, "letting go over it brings the lighter gold back")
    p.is_colour("active-above-hover", "#accept", HOVER, "with :active above :hover, it stays lighter")

    print("-- 4")
    p.differs("built-in-line", "unfocused", "one Tab reaches Accept, and shows the built-in line")
    p.same("misspelled-focus", "built-in-line", "a misspelled :focus-visible leaves the built-in line")
    p.differs("focused", "built-in-line", "the new outline replaces it")
    p.same("clicked", "unfocused", "clicking Accept shows no outline")
    p.same("focused-then-window", "unfocused", "clicking the window makes the outline disappear")
    p.same("focused-again", "focused", "Tab brings it back")
    for key in ("space", "enter"):
        p.is_colour(f"hold-{key}", "#accept", PRESSED, f"holding {key} makes it darker")
        p.is_colour(f"after-{key}", "#accept", REST, "letting go brings the gold back")

    print("-- 5")
    frame = values(p.css(5))[".bottom:hover .item"]
    p.is_colour("strip", ".item", frame["background"], "the frame lights up all at once", across=0.14, frame=0)
    p.is_colour("strip-accept", ".item", frame["background"], "pointing at Accept lights it up too", across=0.14)

    print("-- Try it yourself")
    usual, lit = (values(p.answer())[selector]["color"] for selector in (".title", ".panel:hover .title"))
    # The middle of a thick letter is the text's own colour, and only its edges are mixed with the panel's
    has = lambda shot, colour, frame=None: p.has_colour(shot, ".title", colour, frame)
    p.ok(has("title", usual) and not has("title", lit), f"the title is {usual} when the mouse isn't over the panel")
    for name in SPOTS:
        p.ok(has(f"title-{name}", lit) and not has(f"title-{name}", usual), f"it's {lit} with the mouse on the panel: {name}")
    # Twenty frames a second, so 0.3 seconds is six frames
    for shot, start, end in (("title-in", usual, lit), ("title-out", lit, usual)):
        p.ok(not any(has(shot, colour, 3) for colour in (usual, lit)), f"{shot}: halfway through, it's neither colour")
        p.ok(has(shot, start, 0) and has(shot, end, 8), f"{shot}: it goes from {start} to {end}")
    p.ok(has("title-out-hover-only", usual, 1), "a transition only in .panel:hover .title changes back all at once")
    p.same("title-space", "title", "a space before :hover stops the title changing", inside=".title")
    p.same("title-no-space", "title", "so does leaving out the one before .title", inside=".title")
