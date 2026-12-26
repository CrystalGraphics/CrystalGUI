"""Writes the A to Z of CSS properties in docs/css/README.md, from the headings and anchors of the
reference pages.

    python tools/docs/css_properties.py            # writes it
    python tools/docs/css_properties.py --check    # fails if it is out of date
"""
import collections
import pathlib
import re
import sys

ROOT = pathlib.Path(__file__).resolve().parents[2]
HOME = ROOT / "docs/css/README.md"
REFERENCE = ROOT / "docs/css/reference"
START, END = "<!-- properties: made by tools/docs/css_properties.py -->", "<!-- /properties -->"

NAME = re.compile(r"-?[a-z]+(?:-[a-z]+)*$")
# Pages whose headings are icons, Java or whole ideas
SKIP_PAGES = {"images/icons.md", "motion/web-animations-api.md", "motion/animated-values-and-timers.md", "element-types.md"}
# Values with a heading of their own
VALUES = {"fixed", "sticky", "precise", "from-center", "knockout", "system"}
# Pages the list sends readers to as a whole
WHOLE_PAGES = {"logical-properties.md", "web-compatibility.md"}
# Anchors that aren't properties
OTHER_ANCHORS = {"apply", "container-rule", "everything", "function", "if", "location", "marker-pseudo-element", "mixin",
                 "position-try-rule", "translate-rotate-scale"}
# One property explained for two kinds of thing
KINDS = {"images/": "pictures", "text/": "text", "borders/": "3D"}


def slug(heading):
    return re.sub(r"[^\w\- ]", "", heading.lower()).replace(" ", "-")


def entries():
    found, inside = collections.defaultdict(list), {}
    for file in sorted(REFERENCE.rglob("*.md")):
        page = file.relative_to(REFERENCE).as_posix()
        if page in SKIP_PAGES:
            continue
        code, seen, anchors = False, collections.Counter(), []
        for line in file.read_text(encoding="utf-8").splitlines():
            if line.startswith("```"):
                code = not code
            if not code and page not in WHOLE_PAGES:
                anchors += re.findall(r'<a id="([^"]+)"', line)
            heading = None if code else re.match(r"#{1,6} (.+)", line)
            if not heading:
                continue
            anchor = slug(heading[1])
            seen[anchor] += 1
            if seen[anchor] > 1:
                anchor += f"-{seen[anchor] - 1}"
            names = [n.strip(" `") for n in re.split(r", | and ", heading[1])]
            if line.startswith(("## ", "### ")) and all(NAME.match(n) and n not in VALUES for n in names):
                for name in names:
                    found[name].append((page, anchor))
        for name in anchors:
            if NAME.match(name) and name not in OTHER_ANCHORS:
                inside[name] = (page, name)
    for name, place in inside.items():
        found.setdefault(name, [place])
    return found


def listing():
    found, letters = entries(), collections.defaultdict(list)
    for name in sorted(found, key=lambda n: n.lstrip("-")):
        places = found[name]
        links = [f"[{name}](reference/{places[0][0]}#{places[0][1]})"]
        if len(places) > 1:
            links = [name + " (" + ", ".join(
                f"[{next(k for p, k in KINDS.items() if page.startswith(p))}](reference/{page}#{anchor})" for page, anchor in places) + ")"]
        letters["-webkit-" if name.startswith("-webkit-") else name[0].upper()] += links
    order = sorted(letters, key=lambda k: (k.startswith("-"), k))
    return "\n\n".join(f"**{k}** · " + " · ".join(letters[k]) for k in order), len(found)


def main():
    text = HOME.read_text(encoding="utf-8")
    before, rest = text.split(START)
    _, after = rest.split(END)
    body, count = listing()
    made = f"{before}{START}\n\n{body}\n\n{END}{after}"
    if "--check" in sys.argv:
        if made != text:
            sys.exit("docs/css/README.md: the list of properties is out of date. Run python tools/docs/css_properties.py")
    else:
        HOME.write_text(made, encoding="utf-8", newline="\n")
    print(count, "properties")


if __name__ == "__main__":
    main()
