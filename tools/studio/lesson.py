"""A page's own CSS, so no shot list has a copy: a lesson's after each step, a task page's variations, and quoted CSS.

    lesson = Lesson(page_text, shots["lesson"])
    lesson.css(7)                  # the whole stylesheet, as it is after step 7
    lesson.problems(example)       # what the steps or the example's files don't match

A step's CSS block shows each rule it adds or changes, whole. A rule that's already there is replaced where it is, and a
new one goes at the end, unless the shot list says where the page puts it. A rule the page deletes is listed too. So the
shot list never holds a copy of the page's CSS, and a mistake in it can't go unnoticed: the steps have to add up to the
finished file, exactly.
"""
import re
from pathlib import Path

FENCE = re.compile(r"^```(\w*)\n(.*?)^```[ \t]*$", re.S | re.M)
RULE = re.compile(r"^([^\s{}/][^{}]*?)\s*\{\n(.*?)^\}", re.S | re.M)


class PageError(Exception):
    """The page doesn't say what the shot list needs."""


def rules(css):
    """Each rule in a block, as (selector, the whole rule)."""
    return [(m[1].strip(), m[0]) for m in RULE.finditer(css)]


class Lesson:
    def __init__(self, page, settings):
        self.page = page.replace("\r\n", "\n")
        self.settings = settings
        self.start = settings["start"]
        self.place = settings.get("place", {})
        self.remove = {int(step): names for step, names in settings.get("remove", {}).items()}
        self.steps = self._steps()
        self._css = self._build()

    def _steps(self):
        steps = {}
        for m in re.finditer(r"^### (\d+)\. .*?\n(.*?)(?=^#{2,3} |\Z)", self.page, re.S | re.M):
            number = int(m[1])
            if number in steps:
                raise PageError(f"there are two steps {number}")
            steps[number] = [body for kind, body in FENCE.findall(m[2]) if kind == "css"]
        if not steps or sorted(steps) != list(range(1, len(steps) + 1)):
            raise PageError(f"the steps aren't numbered from 1: {sorted(steps)}")
        for number in self.remove:
            if number not in steps:
                raise PageError(f"the shot list removes rules in step {number}, which isn't on the page")
        return steps

    def _build(self):
        sheet, after, placed = [], {}, set()
        for number, blocks in self.steps.items():
            for block in blocks:
                for selector, text in rules(block):
                    names = [name for name, _ in sheet]
                    if selector in names:
                        sheet[names.index(selector)] = (selector, text)
                        continue
                    at = len(sheet)
                    if selector in self.place:
                        placed.add(selector)
                        before = self.place[selector]
                        if before not in names:
                            raise PageError(f"step {number} adds {selector} before {before}, which isn't there yet")
                        at = names.index(before)
                    sheet.insert(at, (selector, text))
            for selector in self.remove.get(number, []):
                if selector not in [name for name, _ in sheet]:
                    raise PageError(f"step {number} removes {selector}, which isn't there")
                sheet = [rule for rule in sheet if rule[0] != selector]
            after[number] = "\n\n".join([self.start] + [text for _, text in sheet]) + "\n"
        unused = set(self.place) - placed
        if unused:
            raise PageError(f"no step adds {', '.join(sorted(unused))}, which the shot list places")
        return after

    def css(self, step):
        if step not in self._css:
            raise PageError(f"the page has no step {step}")
        return self._css[step]

    def answer(self, step, name=""):
        """The stylesheet after a step, then the rules in a Try it yourself answer, at its end. With more than one answer,
        `name` is in the summary of the one to use."""
        found = re.search(r"^## Try it yourself\n(.*?)(?=^## |\Z)", self.page, re.S | re.M)
        answers = []
        for summary, inside in re.findall(r"<summary>(.*?)</summary>(.*?)</details>", found[1] if found else "", re.S):
            blocks = [body for kind, body in FENCE.findall(inside) if kind == "css"]
            # A hint has no CSS
            if blocks and name in summary:
                answers.append("\n".join(blocks))
        if len(answers) != 1:
            raise PageError(f"Try it yourself has {len(answers)} answers with CSS{f' called {name}' if name else ''}, not one")
        return self.css(step) + "\n" + answers[0]

    def finished(self):
        """Every finished file on the page: its path, then its text."""
        found = re.search(r"^## The finished files\n(.*?)(?=^## |\Z)", self.page, re.S | re.M)
        if not found:
            raise PageError("there's no section called The finished files")
        files = {}
        for m in re.finditer(r"<summary>(.*?)</summary>\s*\n```\w*\n(.*?)^```", found[1], re.S | re.M):
            files[m[1].strip()] = m[2]
        return files

    def problems(self, example):
        """What doesn't match between the steps, the finished files and the example's own files."""
        out, files = [], self.finished()
        sheet = self.settings["finished"]
        if sheet not in files:
            out.append(f"{sheet} isn't one of the page's finished files")
        elif files[sheet] != self.css(max(self.steps)):
            out.append(f"the steps don't add up to the finished {sheet}:\n" + difference(files[sheet], self.css(max(self.steps))))
        for path, text in files.items():
            real = Path(example) / path
            if not real.is_file():
                out.append(f"{real} doesn't exist")
            elif real.read_text(encoding="utf-8").replace("\r\n", "\n") != text:
                out.append(f"{real} isn't the same as on the page:\n"
                           + difference(text, real.read_text(encoding="utf-8").replace("\r\n", "\n")))
        listed = {str(Path(example) / path) for path in files}
        for real in sorted(p for p in (Path(example) / "src").rglob("*") if p.is_file()):
            if str(real) not in listed:
                out.append(f"{real} isn't on the page")
        return out


class Guide:
    """A task page's CSS and code. Its whole example is copied from the page, and each variation changes it as a reader would.

        guide = Guide(page_text, {"whole": "The whole example", "sheet": "src/…/tips.css", "example": "tips"})
        guide.css()                                # the whole example's stylesheet
        guide.css("Put glass on a panel")          # with that section's CSS blocks put into it

    A property in a variation replaces that property in the rule with the same selector, or joins that rule's end. A rule
    that isn't there yet goes at the end of the stylesheet. Every other file under the whole example has to be in
    `example`, exactly, and each Java block after it has to be in one of `variations`, exactly.
    """

    def __init__(self, page, settings):
        self.page = page.replace("\r\n", "\n")
        self.settings = settings
        whole = self.section(settings["whole"])
        self.files = {m[1]: m[2] for m in re.finditer(
            r"`(src/main/[^`]+)`[^\n]*(?:\n(?!```)[^\n]*)*\n```\w*\n(.*?)^```", whole, re.S | re.M)}
        if settings["sheet"] not in self.files:
            raise PageError(f"{settings['whole']} doesn't show {settings['sheet']}")

    def section(self, heading):
        found = re.search(rf"^(#{{2,4}}) {re.escape(heading)}\n(.*?)(?=^#{{2,4}} |\Z)", self.page, re.S | re.M)
        if not found:
            raise PageError(f"the page has no section called {heading}")
        return found[2]

    def css(self, heading=""):
        sheet = self.files[self.settings["sheet"]]
        if not heading:
            return sheet
        blocks = [body for kind, body in FENCE.findall(self.section(heading)) if kind == "css"]
        if not blocks:
            raise PageError(f"{heading} has no CSS")
        for block in blocks:
            for selector, text in rules(block):
                sheet = changed(sheet, selector, text)
        return sheet

    def problems(self, examples):
        out = []
        home = examples / self.settings["example"]
        real = {p.relative_to(home).as_posix(): p.read_text(encoding="utf-8").replace("\r\n", "\n")
                for p in (home / "src").rglob("*") if p.is_file()}
        for path in sorted(set(self.files) | set(real)):
            if path not in real:
                out.append(f"{home / path} doesn't exist")
            elif path not in self.files:
                out.append(f"{home / path} isn't on the page")
            elif real[path] != self.files[path]:
                out.append(f"{home / path} isn't the same as on the page:\n" + difference(self.files[path], real[path]))
        java = [p.read_text(encoding="utf-8").replace("\r\n", "\n") for name in self.settings.get("variations", [])
                for p in (examples / name / "src").rglob("*.java")]
        whole = set(self.files.values())
        for kind, body in FENCE.findall(self.page):
            if kind == "java" and body not in whole and not any(body in text for text in java):
                out.append("none of the variations has this Java from the page:\n" + body)
        return out


def changed(sheet, selector, text):
    """`sheet` with a rule's properties put into the rule it already has, or the whole rule at the end."""
    old = next((rule for name, rule in rules(sheet) if name == selector), None)
    if old is None:
        return sheet.rstrip("\n") + "\n\n" + text + "\n"
    lines = old.split("\n")
    for line in text.split("\n")[1:-1]:
        name = line.split(":")[0].strip()
        at = next((i for i, had in enumerate(lines) if ":" in had and had.split(":")[0].strip() == name), None)
        if at is None:
            lines.insert(len(lines) - 1, line)
        else:
            lines[at] = line
    return sheet.replace(old, "\n".join(lines))


def quoted(page, start):
    """The first CSS block after the line that starts with `start`, such as the preset it describes."""
    found = re.search(rf"^{re.escape(start)}.*?^```css\n(.*?)^```", page.replace("\r\n", "\n"), re.S | re.M)
    if not found:
        raise PageError(f"the page has no CSS after a line that starts with {start}")
    return found[1]


def difference(page, other):
    import difflib
    return "\n".join(list(difflib.unified_diff(page.splitlines(), other.splitlines(), "page", "other", lineterm="", n=1))[:24])
