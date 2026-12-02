"""What docs/css/introduction/03-write-your-first-rules.md says about its practice."""
TEXT = [".title", ".details", ".reward-label"]
PARTS = TEXT + [".item-name", ".panel"]


def shots(p):
    p.shot("finished", p.finished(), measure=PARTS)
    p.shot("answer", p.answer(), measure=PARTS)
    p.shot("slider", p.finished() + "\n" + p.asked("slider"), measure=PARTS)


def claims(p):
    p.is_colour("answer", ".item-name", "#8b0000", "there's a dark red strip behind Emeralds", across=0.9)
    strip, panel = p.size("answer", ".item-name"), p.size("answer", ".panel")
    p.ok(strip[0] == panel[0], f"it's as wide as the panel ({strip[0]}px and {panel[0]}px)")
    for text in TEXT:
        p.same("answer", "finished", f"there's no strip behind {text}", inside=text)
    p.same("slider", "finished", "the slider rule changes nothing, and isn't an error")
