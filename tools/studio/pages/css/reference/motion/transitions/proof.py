"""What docs/css/reference/motion/transitions.md says: how transitions run."""
import numpy as np

MOVED = {"stage": {"class": "stage", "children": [{"class": "place", "children": [{"class": "card"}]}, {"class": "next"}]},
         "crop": "window", "around": 0, "measure": [".card", ".place", ".next"]}


def moved(p, name, rules, **more):
    css = (".stage { width: 100%; height: 100%; align-items: center; justify-content: center; }\n"
           ".place { width: 80px; height: 40px; }\n.next { width: 80px; height: 40px; background: #3f8fd9; }\n"
           ".card { width: 80px; height: 40px; background: #d9a93f; }\n" + rules)
    p.shot(name, css, **{**MOVED, **more})


def shots(p):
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
