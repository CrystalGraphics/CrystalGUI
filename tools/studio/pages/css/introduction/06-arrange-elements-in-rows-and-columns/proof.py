"""What docs/css/introduction/06-arrange-elements-in-rows-and-columns.md says about its practice."""
import compose

PARTS = [".bottom", ".item", ".words", ".reward-label", ".item-name", "#accept"]
ROW = "    flex-direction: row;\n    align-items: center;\n    gap: 8px;\n"


def shots(p):
    p.shot("finished", p.finished(), measure=PARTS)
    p.shot("answer", p.answer(), measure=PARTS)
    # Its three lines in .bottom instead, as its hint says
    wrong = p.swap(p.finished(), "    flex-direction: row;\n    align-items: center;\n    gap: 12px;\n", ROW)
    p.shot("in-bottom", wrong, measure=PARTS)
    p.shot("400px", p.swap(p.answer(), "440px", "400px"), measure=PARTS)


def claims(p):
    left = lambda shot, element: p.place(shot, element)["x"] / compose.SCALE
    top = lambda shot, element: p.place(shot, element)["y"] / compose.SCALE
    right = lambda shot, element: left(shot, element) + p.size(shot, element)[0]
    middle = lambda shot, element: top(shot, element) + p.size(shot, element)[1] / 2

    space = left("answer", ".item-name") - right("answer", ".reward-label")
    p.ok(abs(space - 8) <= 0.5, f"Emeralds is on the right of Reward, with 8px between them ({space}px)")
    apart = abs(middle("answer", ".item-name") - middle("answer", ".reward-label"))
    p.ok(apart <= 0.5, f"their middles are level ({apart}px apart)")
    # The strip's 1px border, then its 10px padding
    room = {shot: right(shot, ".bottom") - right(shot, "#accept") for shot in ("finished", "answer", "400px")}
    p.ok(all(abs(room[shot] - 11) <= 0.5 for shot in ("finished", "answer")),
         f"the button stays on the right, inside the strip's padding {room}")
    p.ok(room["400px"] < 2, f"with 400px, there's almost no space beside the button ({room['400px']:.1f}px)")
    below = top("in-bottom", ".item-name") - top("in-bottom", ".reward-label") - p.size("in-bottom", ".reward-label")[1]
    p.ok(abs(below) <= 0.5 and left("in-bottom", ".item-name") == left("in-bottom", ".reward-label"),
         f"in .bottom, the lines leave Emeralds directly below Reward ({below:.2f}px from it)")
    moved = left("finished", ".words") - left("in-bottom", ".words")
    p.ok(abs(moved - 4) <= 0.5, f"and they change the space between the emerald and the words ({moved}px less)")
