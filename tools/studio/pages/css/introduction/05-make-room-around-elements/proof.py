"""What docs/css/introduction/05-make-room-around-elements.md says about its practice."""
import compose

PARTS = [".panel", ".title", ".details", ".item"]


def shots(p):
    p.shot("finished", p.finished(), measure=PARTS)
    p.shot("answer", p.answer(), measure=PARTS)
    p.shot("no-padding", p.swap(p.answer(), "    padding: 8px;\n", ""), measure=PARTS)
    p.shot("no-margin", p.swap(p.answer(), "    margin: 12px;\n", ""), measure=PARTS)


def claims(p):
    def edges(shot, element):
        place = p.place(shot, element)
        return [value / compose.SCALE for value in
                (place["x"], place["y"], place["x"] + place["width"], place["y"] + place["height"])]

    p.is_colour("answer", ".details", "#c9a15a", "there's a gold line around the details", across=0.001)
    panel, details = edges("answer", ".panel"), edges("answer", ".details")
    # The panel's own border and padding come first
    spaces = (details[0] - panel[0] - 22, panel[2] - details[2] - 22, details[1] - edges("answer", ".title")[3],
              edges("answer", ".item")[1] - details[3])
    p.ok(all(abs(space - 12) <= 0.5 for space in spaces), f"there's 12px outside it on every side {spaces}")
    before, after = p.size("finished", ".panel"), p.size("answer", ".panel")
    p.ok(before[0] == after[0] == 400, f"the panel is still 400px wide ({after[0]}px)")
    p.ok(after[1] > before[1], f"and it's taller ({after[1]}px, not {before[1]}px)")
    shorter = p.size("answer", ".details")[1] - p.size("no-padding", ".details")[1]
    p.ok(shorter == 16, f"without padding, there's 8px less above and below the text ({shorter}px in all)")
    loose = edges("no-margin", ".details")
    p.ok(loose[0] - edges("no-margin", ".panel")[0] == 22, "without margin, there's no extra space outside the border")
