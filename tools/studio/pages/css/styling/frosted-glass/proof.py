"""What docs/css/styling/frosted-glass.md says the game shows, with the mistakes it warns about."""
import numpy as np

PANEL = "Put glass on a panel"
BEZEL = "Make it bend and shine like real glass"
GLASS = "    backdrop-filter: blur(8px) saturate(1.25);      /* the frosted glass */\n"
PARTS = [".tip-page", ".title"]


def shots(p):
    css = p.section()
    glassless = p.swap(css, GLASS, "")
    p.shot("glass", css, measure=PARTS)
    p.shot("no-glass", glassless, measure=PARTS)
    p.shot("more-blur", p.swap(css, "blur(8px)", "blur(16px)"), measure=PARTS)

    # What hides the glass
    for name, value in (("solid", "#161a23"), ("solid-gradient", "linear-gradient(90deg, #161a23, #2b2118)")):
        p.shot(name, p.swap(css, "#161a2399", value), measure=PARTS)
        p.shot(f"{name}-no-glass", p.swap(glassless, "#161a2399", value), measure=PARTS)
    narrow = p.swap(css, "    width: 100%;\n", "    width: 80%;\n")
    p.shot("narrow", narrow, measure=PARTS)
    p.shot("narrow-no-glass", p.swap(narrow, GLASS, ""))
    # The built-in styles make a page as tall as its window, whatever its height is
    p.shot("short", p.swap(css, "    height: 100%;\n", "    height: 80%;\n"), measure=PARTS)
    p.shot("inverted", p.swap(css, "blur(8px) saturate(1.25)", "invert(1)"), measure=PARTS)
    p.shot("more-padding", p.swap(css, "padding: 24px", "padding: 48px"), measure=PARTS)

    # Variations
    p.shot("preset", p.section("Use one of the seven presets"))
    p.shot("bezel", p.section(BEZEL))
    p.shot("no-specular", p.swap(p.section(BEZEL), " specular(1)", ""))
    p.shot("no-specular-or-edge", p.swap(p.swap(p.section(BEZEL), " specular(1)", ""), " edge(0.3)", ""))
    p.shot("no-bezel", p.swap(p.section(BEZEL), " bezel(12px)", ""))
    p.shot("no-bezel-or-ior", p.swap(p.section(BEZEL), " bezel(12px) ior(1.5)", ""))

    panel = p.section(PANEL)
    inside = [".colours", ".panel"]
    p.shot("panel", panel, app="tipvariations:panel", measure=inside)
    p.shot("panel-no-glass", p.swap(panel, "    backdrop-filter: blur(8px);             /* the panel's own glass */\n", ""),
           app="tipvariations:panel", measure=inside)
    # With nothing of the page's own behind the panel, its filter has nothing to blur
    bare = p.swap(panel, "    background: linear-gradient(90deg, #e84a5f 50%, #ffd257 50%);\n", "")
    p.shot("bare-panel", bare, app="tipvariations:panel", measure=inside)
    p.shot("bare-panel-no-glass", p.swap(bare, "    backdrop-filter: blur(8px);             /* the panel's own glass */\n", ""),
           app="tipvariations:panel", measure=inside)

    whole = {"crop": "screen", "around": 0, "presents": "screen"}
    for name, app in (("screen", "screen"), ("bright-screen", "bright-screen"), ("not-filled", "not-filled")):
        p.shot(name, css, app=f"tipvariations:{app}", **whole)
        p.shot(f"{name}-no-glass", glassless, app=f"tipvariations:{app}", **whole)

    p.shot("content", css, app="tipvariations:content", measure=PARTS)
    p.shot("built-in-glass", glassless, app="tipvariations:built-in-glass")
    preview = {"do": [["until", "desktop .taskbar-entry"], ["point", "desktop .taskbar-entry"], ["wait", "2"], ["away"], ["wait", "1"],
                      ["point", "desktop .taskbar-entry"], ["wait", "2"], ["until", "desktop .window-preview"]],
               "crop": "desktop .window-preview", "around": 0, "measure": ["desktop .window-thumbnail"]}
    p.shot("preview", css, **preview)
    p.shot("preview-fallback", p.section("Choose the flat colour used instead of glass"), **preview)
    p.shot("preview-green", p.swap(css, GLASS, "    backdrop-filter: blur(8px) fallback(#00ff00);\n"), **preview)


def colours_across(p, shot, row):
    """How many different colours there are across the middle of the red and yellow background, at a part of its height."""
    place = p.place(shot, ".colours")
    middle = round(place["x"] + place["width"] / 2)
    line = p.picture(shot)[round(place["y"] + place["height"] * row), middle - 24:middle + 24]
    return len(np.unique(line, axis=0))


def white(p, shot):
    return int(np.all(p.picture(shot) == 255, axis=2).sum())


def flat(p, shot, element, across, down):
    """Whether a small area is all one colour."""
    place = p.place(shot, element)
    x, y = round(place["x"] + place["width"] * across), round(place["y"] + place["height"] * down)
    return len(np.unique(p.picture(shot)[y:y + 30, x:x + 30].reshape(-1, 3), axis=0)) == 1


def claims(p):
    print("-- the example")
    p.differs("glass", "no-glass", "the filter changes the game behind the window")
    p.differs("glass", "more-blur", "so does a bigger blur")
    p.ok(white(p, "glass") == white(p, "more-blur") > 500, f"the text stays as sharp ({white(p, 'glass')} white pixels both times)")
    p.ok(p.size("glass", ".title")[1] > 30, f"the title is bigger ({p.size('glass', '.title')[1]}px tall)")

    print("-- what hides the glass")
    p.same("solid", "solid-no-glass", "a solid background hides it completely", inside=".tip-page")
    # A gradient is dithered, so more than a few of its pixels can differ, but only by one step
    page = p.place("solid-gradient", ".tip-page")
    left, top = round(page["x"]) + 2, round(page["y"]) + 2
    right, bottom = round(page["x"] + page["width"]) - 2, round(page["y"] + page["height"]) - 2
    most = int(np.abs(p.picture("solid-gradient") - p.picture("solid-gradient-no-glass"))[top:bottom, left:right].max())
    p.ok(most <= 1, f"so does a solid gradient (no pixel differs by more than {most} out of 255)")
    p.same("narrow", "narrow-no-glass", "with a smaller width, the window doesn't draw the page's filter")
    p.ok(flat(p, "narrow", ".tip-page", 0.4, 0.7), "narrow: you can't see the game through the page")
    p.same("short", "glass", "a smaller height has no effect, because CrystalGUI makes the page as tall as the window")
    print("-- the title bar")
    for name in ("glass", "inverted"):
        page, pixels, usual = p.place(name, ".tip-page"), p.picture(name), p.picture("no-glass")
        left, right, top = round(page["x"]) + 2, round(page["x"] + page["width"]) - 2, round(page["y"])
        bar = np.abs(pixels[top - 76:top - 4, left:right] - usual[top - 76:top - 4, left:right])
        print(f"       {name}: its title bar differs from usual by {bar.mean():.1f} out of 255, and up to {bar.max()}")
    p.ok(p.size("more-padding", ".tip-page") == p.size("glass", ".tip-page"),
         f"more padding doesn't make the page bigger ({p.size('more-padding', '.tip-page')})")

    print("-- the variations")
    p.differs("preset", "glass", "Frosted looks different")
    p.differs("bezel", "glass", "the bezel and edge line show")
    p.same("no-specular", "no-specular-or-edge", "you can't see the edge line without specular")
    p.same("no-bezel", "no-bezel-or-ior", "ior has no effect without bezel")

    above, through = colours_across(p, "panel", 0.06), colours_across(p, "panel", 0.5)
    below = colours_across(p, "panel", 0.94)
    p.ok(above <= 3 and below <= 3, f"above and below the panel, red meets yellow in a sharp line ({above} and {below} colours across it)")
    p.ok(through > 10, f"through the panel, that line is blurred ({through} colours across it)")
    p.differs("panel", "panel-no-glass", "the panel's own glass does that")
    p.ok(abs(white(p, "panel") - white(p, "panel-no-glass")) < 20, "the tip stays sharp in front of it")
    p.same("bare-panel", "bare-panel-no-glass", "with no background behind it, the panel's filter doesn't add more blur to the game")

    print("-- game screens")
    p.differs("screen", "screen-no-glass", "the page's glass covers the game")
    dark, bright = (float(p.picture(name).mean()) for name in ("screen", "bright-screen"))
    p.ok(dark < bright, f"CrystalGUI makes the game darker first, unless it's told not to ({dark:.0f} and {bright:.0f} out of 255)")
    p.same("not-filled", "not-filled-no-glass", "without fills(), the page's filter can't blur the game")

    print("-- and the rest")
    p.ok(p.size("content", ".title")[1] < p.size("glass", ".title")[1],
         f"content() doesn't load the stylesheet: the title is {p.size('content', '.title')[1]}px tall, "
         f"not {p.size('glass', '.title')[1]}px")
    p.differs("built-in-glass", "no-glass", "glass() puts CrystalGUI's glass behind the page")
    p.differs("preview", "preview-fallback", "fallback() changes the taskbar preview")
    # #161a2399 over #00ff00: 60% of one, 40% of the other
    green = p.colour("preview-green", "desktop .window-thumbnail", 0.5, 0.85)
    red, level, blue = (int(green[i:i + 2], 16) for i in (1, 3, 5))
    p.ok(abs(red - 13) <= 2 and abs(level - 118) <= 2 and abs(blue - 21) <= 2,
         f"the page's background is drawn over the fallback colour ({green})")
