"""What docs/css/reference/motion/transforms.md says: how each transform moves an element."""

MOVED = {"stage": {"class": "stage", "children": [{"class": "place", "children": [{"class": "card"}]}, {"class": "next"}]},
         "crop": "window", "around": 0, "measure": [".card", ".place", ".next"]}
MOVES = {
    "none": "none", "down": "translateY(20px)", "left": "translate(-10px)", "its own width": "translateX(100%)",
    "translate scale": "translate(20px) scale(2)", "scale translate": "scale(2) translate(20px)",
    "rotate translate": "rotate(90deg) translate(20px)", "wider": "scaleX(1.5)", "taller": "scaleY(1.5)",
}


def moved(p, name, rules, **more):
    css = (".stage { width: 100%; height: 100%; align-items: center; justify-content: center; }\n"
           ".place { width: 80px; height: 40px; }\n.next { width: 80px; height: 40px; background: #3f8fd9; }\n"
           ".card { width: 80px; height: 40px; background: #d9a93f; }\n" + rules)
    p.shot(name, css, **{**MOVED, **more})


def shots(p):
    # transform
    for name, value in MOVES.items():
        moved(p, name, f".card {{ transform: {value}; }}\n")
    moved(p, "no unit", ".card { transform: rotate(30); }\n", warns="transform")
    moved(p, "top left", ".card { transform: scale(0.5); transform-origin: top left; }\n")
    moved(p, "left top", ".card { transform: scale(0.5); transform-origin: left top; }\n")
    moved(p, "only an origin", ".card { transform-origin: top left; }\n")
    moved(p, "origin and translate", ".card { transform: translate(20px); transform-origin: top left; }\n")


def claims(p):
    print("-- transform, in CSS pixels")

    def at(name):
        """How far the card's middle moved from its original place, and its size."""
        card, place = p.place(name, ".card"), p.place(name, ".place")
        middle = lambda of: (of["x"] + of["width"] / 2, of["y"] + of["height"] / 2)
        (x, y), (px, py) = middle(card), middle(place)
        return round((x - px) / 2, 1), round((y - py) / 2, 1)

    for name, want in {"none": (0, 0), "down": (0, 20), "left": (-10, 0), "its own width": (80, 0),
                       "translate scale": (20, 0), "scale translate": (40, 0), "rotate translate": (0, 20)}.items():
        got = at(name)
        p.ok(got == want, f"{MOVES[name]} moves the element by {got}" + ("" if got == want else f", not {want}"))
    p.ok(p.size("wider", ".card") == (120, 40) and p.size("taller", ".card") == (80, 60),
         f"scaleX only changes the width, and scaleY the height ({p.size('wider', '.card')}, {p.size('taller', '.card')})")
    p.ok(all(p.place(name, ".next") == p.place("none", ".next") for name in MOVES), "no element around it moves")
    corner = p.place("top left", ".card")
    p.ok((corner["x"], corner["y"]) == (p.place("top left", ".place")["x"], p.place("top left", ".place")["y"]),
         "with transform-origin: top left, that corner stays still")
    p.same("top left", "left top", "the two words can be in either order")
    p.same("only an origin", "none", "transform-origin has no effect without a transform")
    p.ok(at("origin and translate") == (20, 0), "it doesn't change how far translate moves")
