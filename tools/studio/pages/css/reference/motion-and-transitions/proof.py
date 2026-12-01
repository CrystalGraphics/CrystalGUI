"""What docs/css/reference/motion-and-transitions.md says: how each transform moves an element, and how transitions run."""
import numpy as np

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

    # transition, half a second into a one-second change, unless its name says otherwise
    def change(name, transition, before="opacity: 0.2;", after="opacity: 1;", clip=(1.0, 2), **more):
        moved(p, name, f".card {{ {before} transition: {transition}; }}\n.place:hover .card {{ {after} }}\n",
              clip=(*clip, [["point", ".place"]]), **more)

    change("linear", "opacity 1s linear")
    change("milliseconds", "opacity 1000ms linear")
    change("zero", "opacity 0s linear")
    change("delayed", "opacity 1s 0.5s linear")
    change("early", "opacity 1s -0.5s linear")
    change("first wins", "opacity 1s linear, opacity 5s linear")
    change("all last", "all 5s linear, opacity 1s linear")
    change("misspelled", "opacty 1s linear")
    change("no duration", "opacity", warns="Transition entry 'opacity' is missing a duration")
    change("not matching", "transform 1s linear", before="transform: none;", after="transform: translateX(40px);", clip=(0.8, 5))
    change("matching", "transform 1s linear", before="transform: translate(0);", after="transform: translateX(40px);", clip=(0.8, 5))
    change("no starting value", "opacity 1s linear", before="", after="opacity: 0.2;")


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

    print("-- transition, half a second in")

    def part(name, frame=1):
        return p.colour(name, ".card", 0.1, 0.5, frame)

    p.ok(part("linear") == part("milliseconds") == part("first wins") == part("all last"),
         f"1s is 1000ms, the first item that names a property wins, and all is only for the others ({part('linear')})")
    p.ok(part("delayed") == part("linear", 0), f"a 0.5s delay hasn't started changing yet ({part('delayed')})")
    p.ok(part("early", 0) == part("linear"), f"a -0.5s delay starts halfway through ({part('early', 0)})")
    p.ok(part("zero") == part("misspelled") != part("linear"),
         f"0s and a misspelled property both change all at once ({part('zero')})")
    p.ok(part("no starting value", 0) != part("linear", 0), "a property with no starting value changes all at once")

    def left(name, frame):
        """How far the card's left edge has moved, in CSS pixels."""
        place = p.place(name, ".place")
        row = p.picture(name, frame)[round(place["y"] + place["height"] / 2)]
        gold = np.where(np.all(row == (0xd9, 0xa9, 0x3f), axis=1))[0]
        return round((int(gold[0]) - place["x"]) / 2) if len(gold) else None

    # Frames are 0.2s apart, in a 1s change
    unmatched, matched = ([left(name, frame) for frame in range(4)] for name in ("not matching", "matching"))
    p.ok(unmatched == [0, 0, 0, 40], f"none to translateX(40px) switches all at once, halfway through ({unmatched})")
    p.ok(matched == [0, 8, 16, 24], f"translate(0) to translateX(40px) moves smoothly ({matched})")
