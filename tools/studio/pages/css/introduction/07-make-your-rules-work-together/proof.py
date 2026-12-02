"""What docs/css/introduction/07-make-your-rules-work-together.md says about its practice."""
WORDS = [".reward-label", ".item-name"]
PARTS = WORDS + [".details", "#accept"]
BOLD = "    font-weight: bold;\n"


def shots(p):
    css = p.finished()
    p.shot("finished", css, measure=PARTS)
    p.shot("button-rule", css + "\n" + p.asked("button"), measure=PARTS)
    p.shot("answer", p.answer(), measure=PARTS)
    p.shot("no-hash", p.swap(css, "#accept {", "accept {") + "\n" + p.asked("button"), measure=[".details"])
    for where in (".bottom", ".panel"):
        p.shot(f"bold-in{where}", p.swap(css, where + " {\n", where + " {\n" + BOLD), measure=PARTS)


def claims(p):
    p.same("button-rule", "finished", "the button rule comes last, and the button stays gold")
    p.differs("no-hash", "finished", "without its hash, the #accept rule doesn't choose the button")
    for word in WORDS:
        p.differs("answer", "finished", f"{word} has thicker letters", inside=word)
    p.same("answer", "finished", "the details don't", inside=".details")
    p.same("bold-in.bottom", "answer", "bold in .bottom looks the same as in .words")
    for word in WORDS:
        p.same("bold-in.panel", "answer", f"bold in .panel makes {word} bold too", inside=word)
    p.differs("bold-in.panel", "finished", "and the details", inside=".details")
