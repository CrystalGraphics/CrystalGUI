"""What docs/css/introduction/04-choose-colours-and-sizes.md says about its practice."""
PARTS = [".panel", ".details", ".item-name", "window"]
WIDTHS = [480, 640, 800]


def shots(p):
    p.shot("finished", p.finished(), measure=PARTS)
    p.shot("answer", p.answer(), measure=PARTS)
    p.shot("not-bold", p.swap(p.answer(), "    font-size: 16px;\n    font-weight: bold;\n", "    font-size: 16px;\n"), measure=PARTS)
    for width in WIDTHS:
        p.shot(f"window-{width}", p.answer(), window=[120, 80, width, 360], measure=PARTS)


def claims(p):
    small, usual = p.size("answer", ".details")[1], p.size("finished", ".details")[1]
    p.ok(small < usual == p.size("finished", ".item-name")[1],
         f"the details are smaller than Emeralds ({small}px tall, not {usual}px)")
    p.differs("answer", "not-bold", "font-weight makes their letters thicker", inside=".details")
    for width in WIDTHS:
        panel, window = p.size(f"window-{width}", ".panel")[0], p.size(f"window-{width}", "window")[0]
        p.ok(abs(panel - window / 2) <= 0.5, f"the panel is half as wide as the window ({panel}px of {window}px)")
