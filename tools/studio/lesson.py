"""A page's own CSS, so no shot list has a copy: a lesson's after each step, a task page's variations, and quoted CSS.

    lesson = Lesson(page_text, shots["lesson"])
    lesson.css(7)                  # the whole stylesheet, as it is after step 7. 0 is before step 1
    lesson.answer()                # the finished stylesheet, with the Try it yourself answer put into it
    lesson.problems(example)       # what the steps or the example's files don't match

    SeriesLesson(page_text, shots["lesson"], root)   # the same, for a lesson that starts where the last one ended
    DrawingLesson(page_text, shots["lesson"], root)  # a lesson whose steps change an .svg file

A step's CSS block shows each rule it adds or changes, whole. A rule that's already there is replaced where it is (the
last one with that selector, which is the one a reader just wrote), and a new one goes at the end, unless the shot list
says where the page puts it. A rule the page deletes is listed too. So the
shot list never holds a copy of the page's CSS, and a mistake in it can't go unnoticed: the steps have to add up to the
finished file, exactly.

A step can also change a stylesheet in these ways, each from the page's own text:

    a table headed In this rule | Change this | To this     each row changes that line in the first rule it names
    an indented rule, such as `    .title { ... }`           replaces the rule with that selector inside another rule,
                                                         or, if none has it, goes at the end of the rule `in` names
    indented declarations, such as `    gap: 1px;`          replace that property in the rules `in` names for the step,
                                                         or go at the end of each one that hasn't got it

The shot list can say a step's rule is new even if its selector is there (`append`), remove the second of two
(`".title#2"`), and leave out a step's blocks that are another file's, such as a class's own stylesheet (`not_sheet`,
by their place among the step's CSS blocks, from 0). A theme's `theme { ... }` block is always another file's.

`top` lists the at-rules a page puts above the stylesheet's first comment, such as `["@mixin", "@function"]`, in the
order they're added; `@import "…";` always goes there. `lines` changes one line of a rule, for a step whose page shows
only an excerpt of the rule it fixes: `lines = { 2 = [[".note#2", "colour: red;", "color: red;"]] }`, with `""` to
delete the line. The step's excerpt is then left out with `not_sheet`.
"""
import base64
import re
from pathlib import Path

FENCE = re.compile(r"^```(\w*)\n(.*?)^```[ \t]*$", re.S | re.M)
# A reader's mod describes itself to Forge in these. No page shows them, and the build makes its own for a dev run.
DESCRIPTORS = {"src/main/resources/META-INF/mods.toml", "src/main/resources/pack.mcmeta"}
# A selector never holds a ";", so a rule can't start on an @import above it
RULE = re.compile(r"^([^\s{}/;][^{};]*?)\s*\{\n(.*?)^\}", re.S | re.M)
# An at-rule with no block, such as an @import, which is a rule of its own
STATEMENT = re.compile(r"^(@import\b[^;{}\n]*;)[ \t]*$", re.M)
# A rule inside an at-rule, shown on its own, indented as it is there
INNER = re.compile(r"^    ([^\s{}/][^{}]*?)\s*\{\n(.*?)^    \}", re.S | re.M)
# One declaration, indented as it is in its rule
DECLARATION = re.compile(r"^    ([\w-]+):.*;$", re.M)
# A table of line changes: In this rule | Change this | To this
CHANGES = re.compile(r"^\|[^\n]*Change this[^\n]*\|\n\|[-| ]+\|\n((?:\|[^\n]*\|\n?)+)", re.M)
# Another file's blocks, such as a theme's, which a lesson's stylesheet never holds
OTHER = {"theme"}


class PageError(Exception):
    """The page doesn't say what the shot list needs."""


def last(names, selector):
    """Where the last rule with this selector is: the one a reader changes is the one they wrote most recently."""
    return len(names) - 1 - names[::-1].index(selector)


def end_of(rule, text):
    """A rule with `text`, indented as it is inside the rule, put in above its closing brace."""
    return rule[:rule.rindex("}")] + text + "\n}"


def counted(sheet, selector, doing):
    """Where a rule is. ".title#2" is the second rule for .title; ".title" is the first."""
    found = re.fullmatch(r"(.*)#(\d+)", selector)
    name, which = (found[1], int(found[2])) if found else (selector, 1)
    places = [i for i, rule in enumerate(sheet) if rule[0] == name]
    if len(places) < which:
        raise PageError(f"{doing} {selector}, which isn't there")
    return places[which - 1]


def rules(css):
    """Each rule in a block, as (selector, the whole rule). An @import's selector is the whole of it."""
    found = [(m.start(), m[1].strip(), m[0]) for m in RULE.finditer(css)]
    found += [(m.start(), m[1], m[1]) for m in STATEMENT.finditer(css)]
    return [(selector, text) for _, selector, text in sorted(found)]


def joined(comment, sheet, top=("@import",)):
    """A stylesheet, from its first comment and its (selector, rule) pairs. Rules starting with one of `top` go above
    the comment, in their order."""
    head = [text for name, text in sheet if name.startswith(tuple(top))]
    rest = [text for name, text in sheet if not name.startswith(tuple(top))]
    return "\n\n".join(head + [comment] + rest) + "\n"


def read(file):
    if not file.is_file():
        raise PageError(f"{file} doesn't exist")
    return file.read_text(encoding="utf-8").replace("\r\n", "\n")


def rule(css, selector):
    """The first rule with this selector."""
    return next(text for name, text in rules(css) if name == selector)


def values(css):
    """Each rule's properties. A later rule with the same selector adds to the earlier one, as it does in the game."""
    out = {}
    for selector, text in rules(css):
        if "{" not in text:
            continue
        body = text[text.index("{") + 1:text.rindex("}")]
        out.setdefault(selector, {}).update(
            (name.strip(), value.strip()) for name, value in (line.split(":", 1) for line in body.split(";") if line.strip()))
    return out


class Lesson:
    """A lesson on its own. Its finished files are on its page."""

    def __init__(self, page, settings):
        self.page = page.replace("\r\n", "\n")
        self.settings = settings
        self.place = settings.get("place", {})
        self.remove = {int(step): names for step, names in settings.get("remove", {}).items()}
        self.top = ("@import", *settings.get("top", []))
        self.steps = self._steps()
        self._css = self._build()

    def beginning(self):
        """The stylesheet before step 1: its first comment, then its rules."""
        return self.settings["start"], []

    def _steps(self):
        steps, self.texts = {}, {}
        for m in re.finditer(r"^#{2,3} (\d+)\. .*?\n(.*?)(?=^#{2,3} |\Z)", self.page, re.S | re.M):
            number = int(m[1])
            if number in steps:
                raise PageError(f"there are two steps {number}")
            steps[number] = [body for kind, body in FENCE.findall(m[2]) if kind == "css"]
            self.texts[number] = m[2]
        if not steps or sorted(steps) != list(range(1, len(steps) + 1)):
            raise PageError(f"the steps aren't numbered from 1: {sorted(steps)}")
        for number in self.remove:
            if number not in steps:
                raise PageError(f"the shot list removes rules in step {number}, which isn't on the page")
        return steps

    def _build(self):
        comment, sheet = self.beginning()
        after, placed = {0: joined(comment, sheet, self.top)}, set()
        self._kept = {}
        for number, blocks in self.steps.items():
            other = set(self.settings.get("not_sheet", {}).get(str(number), []))
            new = set(self.settings.get("append", {}).get(str(number), []))
            for i, block in enumerate(blocks):
                found = [(selector, text) for selector, text in rules(block) if selector not in OTHER]
                if i in other or (not found and rules(block)):
                    continue
                if not found:
                    sheet = self._inside(sheet, block, number)
                    continue
                for selector, text in found:
                    names = [name for name, _ in sheet]
                    if selector in names and selector not in new:
                        sheet[last(names, selector)] = (selector, text)
                        continue
                    at = len(sheet)
                    if selector in self.place:
                        placed.add(selector)
                        before = self.place[selector]
                        if before not in names:
                            raise PageError(f"step {number} adds {selector} before {before}, which isn't there yet")
                        at = names.index(before)
                    sheet.insert(at, (selector, text))
            sheet = self._tables(sheet, number)
            sheet = self._lines(sheet, number)
            self._kept[number] = joined(comment, sheet, self.top)
            for selector in self.remove.get(number, []):
                del sheet[counted(sheet, selector, f"step {number} removes")]
            after[number] = joined(comment, sheet, self.top)
        unused = set(self.place) - placed
        if unused:
            raise PageError(f"no step adds {', '.join(sorted(unused))}, which the shot list places")
        return after

    def _inside(self, sheet, block, number):
        """A block of indented rules or declarations: what each changes inside rules that are already there."""
        inner = [(m[1].strip(), m[0]) for m in INNER.finditer(block)]
        within = self.settings.get("in", {}).get(str(number), [])
        for selector, text in inner:
            pattern = re.compile(rf"^    {re.escape(selector)}\s*\{{\n.*?^    \}}", re.S | re.M)
            holders = [i for i, (name, rule) in enumerate(sheet) if name.startswith("@") and pattern.search(rule)]
            # A nested rule, inside an ordinary one
            holders = holders or [i for i, (_, rule) in enumerate(sheet) if pattern.search(rule)]
            if len(holders) == 1:
                name, rule = sheet[holders[0]]
                sheet[holders[0]] = (name, pattern.sub(lambda _: text, rule, count=1))
            elif not holders and len(within) == 1 and within[0] in [name for name, _ in sheet]:
                # A new one, at the end of the rule the page puts it in
                i = last([name for name, _ in sheet], within[0])
                name, rule = sheet[i]
                sheet[i] = (name, end_of(rule, text))
            else:
                raise PageError(f"step {number} changes {selector} inside {len(holders)} rules, not one")
        if inner:
            return sheet
        for line in block.strip("\n").split("\n"):
            declared = DECLARATION.match(line)
            if not declared or not within:
                continue
            for selector in within:
                names = [name for name, _ in sheet]
                if selector not in names:
                    raise PageError(f"step {number} changes {declared[1]} in {selector}, which isn't there")
                i = last(names, selector)
                old = re.compile(rf"^    {re.escape(declared[1])}:.*;$", re.M)
                has = len(old.findall(sheet[i][1]))
                if has > 1:
                    raise PageError(f"step {number}'s {selector} has {has} lines for {declared[1]}, not one")
                # A property the rule hasn't got goes above its closing brace
                sheet[i] = (selector, old.sub(lambda _: line, sheet[i][1]) if has else end_of(sheet[i][1], line))
        return sheet

    def _lines(self, sheet, number):
        """The shot list's line changes for a step: in that rule, the line that is `old` becomes `new`, or goes if `new`
        is empty."""
        for selector, old, new in self.settings.get("lines", {}).get(str(number), []):
            i = counted(sheet, selector, f"step {number} changes a line in")
            name, text = sheet[i]
            found = [line for line in text.split("\n") if line.strip() == old]
            if len(found) != 1:
                raise PageError(f"step {number}'s {selector} has {len(found)} lines that are {old!r}, not one")
            indent = found[0][:len(found[0]) - len(found[0].lstrip())]
            text = text.replace(found[0] + "\n", f"{indent}{new}\n" if new else "", 1)
            sheet[i] = (name, text)
        return sheet

    def _tables(self, sheet, number):
        """Each row of the step's tables of line changes, made in the first rule it names that has the line."""
        for table in CHANGES.finditer(self.texts[number]):
            for row in table[1].strip("\n").split("\n"):
                cells = [cell.strip() for cell in row.strip("|").split("|")]
                named = re.search(r"`([^`]+)`", cells[0])
                if len(cells) != 3 or not named:
                    raise PageError(f"step {number} has a row of changes that isn't a rule, a line and a line: {row}")
                old, new = (cell.strip("`").replace("\\|", "|") for cell in cells[1:])
                places = [i for i, (name, rule) in enumerate(sheet) if name == named[1] and f"    {old}\n" in rule]
                if not places:
                    raise PageError(f"step {number} changes {old!r} in {named[1]}, which doesn't have it")
                name, rule = sheet[places[0]]
                sheet[places[0]] = (name, rule.replace(f"    {old}\n", f"    {new}\n", 1))
        return sheet

    def css(self, step, before_deleting=False):
        """The stylesheet after a step; with before_deleting, before the rules it deletes at its end, such as a test rule."""
        if step not in self._css:
            raise PageError(f"the page has no step {step}")
        return self._kept[step] if before_deleting and step in self._kept else self._css[step]

    def practice(self):
        """Try it yourself, up to its first answer or hint, then each answer as (its summary, its CSS). A hint has no CSS."""
        found = re.search(r"^## Try it yourself\n(.*?)(?=^## |\Z)", self.page, re.S | re.M)
        text = found[1] if found else ""
        answers = []
        for summary, inside in re.findall(r"<summary>(.*?)</summary>(.*?)</details>", text, re.S):
            blocks = [body for kind, body in FENCE.findall(inside) if kind == "css"]
            if blocks:
                answers.append((summary, "\n".join(blocks)))
        return text.split("<details>")[0], answers

    def answer(self, name=""):
        """The finished stylesheet with an answer's rules. With more than one answer, `name` is in the summary of the one
        to use. A rule that's already there is replaced, and a new one goes at the end. With `answers_at_end`, they all go at
        the end, below a comment with the answer's name."""
        _, answers = self.practice()
        found = [css for summary, css in answers if name in summary]
        if len(found) != 1:
            raise PageError(f"Try it yourself has {len(found)} answers with CSS{f' called {name}' if name else ''}, not one")
        sheet = self.css(max(self.steps))
        if self.settings.get("answers_at_end"):
            return f"{sheet}\n/* {name} */\n\n{found[0]}"
        tried = [(selector, text) for selector, text in self.asked() if selector in self.settings.get("tried", [])]
        for selector, text in rules(found[0]) + tried:
            old = dict(rules(sheet)).get(selector)
            sheet = sheet.replace(old, text) if old else f"{sheet}\n{text}\n"
        return sheet

    def asked(self):
        """The rules Try it yourself shows before its first answer or hint, as (selector, the whole rule)."""
        return [found for kind, body in FENCE.findall(self.practice()[0]) if kind == "css" for found in rules(body)]

    def finished(self):
        """Every finished file on the page: its path, then its text."""
        found = re.search(r"^## The finished files\n(.*?)(?=^## |\Z)", self.page, re.S | re.M)
        if not found:
            raise PageError("there's no section called The finished files")
        files = {}
        for m in re.finditer(r"<summary>(.*?)</summary>\s*\n(?:<!--[^\n]*-->\n)?```\w*\n(.*?)^```", found[1], re.S | re.M):
            files[re.sub(r"</?code>", "", m[1]).strip()] = m[2]
        return files

    def problems(self, example):
        """What doesn't match between the steps, the finished files and the example's own files."""
        out, files = [], self.finished()
        sheet = self.settings["sheet"]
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


class SeriesLesson(Lesson):
    """A lesson in a series. Its whole mod is in the repository, and its steps start from the last lesson's mod.

        mod = "docs/examples/css/introduction/04-choose-colours-and-sizes"
        after = "docs/examples/css/introduction/03-write-your-first-rules"     # the first lesson has none
        answers = "docs/examples/css/introduction/try-it-yourself/04-choose-colours-and-sizes"     # if its answer has CSS
        sheet = "src/main/resources/assets/wolfquest/ui/styles/quest.css"

    Its steps have to add up to its mod's stylesheet, exactly. Its answers' stylesheets have to be exactly what the page's
    answers make: one in `answers`, or one in a folder for each name. The example is what the game runs, so its other files
    have to be the mod's. With `last = true`, its stylesheet does too. The first lesson's page has to show all of them.
    """

    def __init__(self, page, settings, root):
        self.mod, self.root = root / settings["mod"], root
        super().__init__(page, settings)

    def beginning(self):
        # The first lesson makes its stylesheet, which its page has to show exactly as it is in its mod
        sheet = read(self.root / self.settings.get("after", self.settings["mod"]) / self.settings["sheet"])
        first, found = re.match(r"/\*.*?\*/", sheet, re.S), rules(sheet)
        comment = first[0] if first else ""
        if not first or joined(comment, found) != sheet:
            raise PageError("a series' stylesheets have to be a comment, then rules, with an empty line between them. "
                            "This lesson starts from one that isn't:\n" + difference(joined(comment, found), sheet))
        return comment, found

    def problems(self, example):
        sheet, out = self.settings["sheet"], []

        def compare(file, text, what):
            if not file.is_file():
                out.append(f"{file} doesn't exist")
            elif read(file) != text:
                out.append(f"{file} isn't the same as {what}:\n" + difference(text, read(file)))

        compare(self.mod / sheet, self.css(max(self.steps)), "what the steps add up to")
        out += whole_drawing(self.page, self.mod)
        real = {p.relative_to(example).as_posix(): read(p) for p in (Path(example) / "src").rglob("*")
                if p.is_file() and p.relative_to(example).as_posix() not in DESCRIPTORS}
        for path, text in real.items():
            if path != sheet or self.settings.get("last"):
                compare(self.mod / path, text, f"in {example}")
        for file in sorted(p for p in (self.mod / "src").rglob("*.java")):
            if file.relative_to(self.mod).as_posix() not in real:
                out.append(f"{file} isn't in {example}")
        if "after" not in self.settings:
            shown = whole_files(self.page)
            for path in sorted(set(real) | set(shown)):
                if path not in shown:
                    out.append(f"the page doesn't show {path}")
                else:
                    compare(self.mod / path, shown[path], "on the page")
        return out + self.answer_problems(compare)

    def answer_problems(self, compare):
        out, (_, answers) = [], self.practice()
        if "answers" not in self.settings:
            return ["its answer has CSS, so it needs a folder in the shot list's `answers`"] if answers else []
        home = self.root / self.settings["answers"]
        files = {p for p in home.rglob("*") if p.is_file()}
        # `cherry-grove` is Cherry Grove's
        names = (sorted(p.name.replace("-", " ").title() for p in home.iterdir()) if self.settings.get("answers_at_end")
                 else [""])
        if len(names) != len(answers):
            out.append(f"the page has {len(answers)} answers with CSS, and {home} has {len(names)}")
        for name in names:
            file = home / name.lower().replace(" ", "-") / self.settings["sheet"]
            compare(file, self.answer(name), "what the page's answer makes")
            files.discard(file)
        return out + [f"{file} isn't part of an answer" for file in sorted(files)]


class DrawingLesson(Lesson):
    """A lesson whose steps change an .svg file, which a stylesheet shows: `step` and `answer` are that stylesheet, with
    the drawing as it is then written into it.

        mod = "docs/examples/svg/introduction/03-simple-shapes"
        after = "docs/examples/svg/introduction/02-your-first-circle"
        answers = "docs/examples/svg/introduction/try-it-yourself/03-simple-shapes"
        sheet = "src/main/resources/assets/wolfquest/ui/styles/drawing.css"
        drawing = "src/main/resources/assets/wolfquest/textures/gui/potion.svg"
        steps = "tools/studio/pages/svg/introduction/03-simple-shapes"     # step-1.svg is the drawing after step 1

    A step without a file changes nothing in the drawing. Each line the page shows in a step has to be in that step's
    file, each line a step adds has to be on the page, and the last step's file has to be the mod's.
    """

    def __init__(self, page, settings, root):
        self.root, self.mod = root, root / settings["mod"]
        super().__init__(page, settings)

    def _build(self):
        before = self.root / self.settings["after"] / self.settings["drawing"] if "after" in self.settings else None
        drawn = {0: read(before) if before else ""}
        for number in self.steps:
            file = self.root / self.settings["steps"] / f"step-{number}.svg"
            drawn[number] = read(file) if file.is_file() else drawn[number - 1]
        self.drawn = drawn
        return {number: self.shown(text) for number, text in drawn.items()}

    def shown(self, drawing):
        """The stylesheet, with the drawing's address holding `drawing` itself."""
        sheet, path = read(self.mod / self.settings["sheet"]), self.settings["drawing"].split("assets/", 1)[1]
        address = path.replace("/", ":", 1)
        if sheet.count(address) != 1:
            raise PageError(f"{self.settings['sheet']} names {address} {sheet.count(address)} times, not once")
        return sheet.replace(address, "data:image/svg+xml;base64," + base64.b64encode(drawing.encode()).decode())

    def answer(self, name=""):
        return self.shown(read(self.root / self.settings["answers"] / self.settings["drawing"]))

    def problems(self, example):
        out = []

        def lines(text):
            return [line.strip() for line in text.split("\n") if line.strip()]

        # Another drawing that readers copy whole, such as a background, isn't part of this one
        others = {read(file) for file in (self.mod / "src").rglob("*.svg")} - {read(self.mod / self.settings["drawing"])}

        def compare(page, before, now, what):
            shown = [line for kind, body in FENCE.findall(page) if kind == "xml" and body not in others for line in lines(body)]
            out.extend(f"{what} shows {line!r}, which isn't in its file" for line in shown if line not in lines(now))
            out.extend(f"{what} doesn't show {line!r}, which it adds" for line in lines(now)
                       if line not in lines(before) and line not in shown)

        for number in self.steps:
            compare(self.texts[number], self.drawn[number - 1], self.drawn[number], f"step {number}")
        finished = self.drawn[max(self.steps)]
        if read(self.mod / self.settings["drawing"]) != finished:
            out.append(f"the last step's drawing isn't {self.mod.name}'s")
        practice = re.search(r"^## Try it yourself\n(.*?)(?=^## |\Z)", self.page, re.S | re.M)
        if "answers" in self.settings:
            answer = re.search(r"<details>(.*)</details>", practice[1] if practice else "", re.S)
            compare(answer[1] if answer else "", finished,
                    read(self.root / self.settings["answers"] / self.settings["drawing"]), "Try it yourself")
        out += whole_drawing(self.page, self.mod)
        # A whole file on the page is the mod's
        for path, text in whole_files(self.page).items():
            if path != self.settings["drawing"] and read(self.mod / path) != text:
                out.append(f"{path} isn't the same as on the page:\n" + difference(text, read(self.mod / path)))
        return out


class EpisodeLesson(Lesson):
    """A lesson in an encyclopedia series. Each one starts from the series' starter mod, copied fresh, and its finished
    files are on its page.

        starter = "docs/examples/css/core/starter"
        sheet = "src/main/resources/assets/wolfquest/ui/styles/quest.css"

    Its steps start from the starter's stylesheet, and have to add up to the finished one on the page. The example the game
    runs is the starter plus the page's changes: each other finished file on the page exactly, and the starter's file
    wherever the page shows none. A page that only changes CSS runs the starter itself, since its shots bring the CSS.

    A file readers download rather than copy from the page, such as a font, is listed in `fetched`: the page has to name
    its path, and the example has to have it.
    """

    def __init__(self, page, settings, root):
        self.root = root
        super().__init__(page, settings)

    def problems(self, example):
        out, files, sheet = [], self.finished(), self.settings["sheet"]
        if sheet not in files:
            out.append(f"{sheet} isn't one of the page's finished files")
        elif files[sheet] != self.css(max(self.steps)):
            out.append(f"the steps don't add up to the finished {sheet}:\n" + difference(files[sheet], self.css(max(self.steps))))
        starter, example = self.root / self.settings["starter"], Path(example)
        theirs = {p.relative_to(starter).as_posix() for p in (starter / "src").rglob("*") if p.is_file()}
        ours = {p.relative_to(example).as_posix() for p in (example / "src").rglob("*") if p.is_file()}
        for path in self.settings.get("fetched", []):
            if path not in self.page:
                out.append(f"the page never says where {path} goes")
            if not (example / path).is_file():
                out.append(f"{example / path} doesn't exist")
        for path in sorted(theirs | ours | set(files)):
            if path == sheet or path in self.settings.get("fetched", []):
                continue          # the sheet is proven by the steps above, and the shots bring it into the game
            real = example / path
            if path not in files and path in theirs and real.is_file() and real.read_bytes() == (starter / path).read_bytes():
                continue          # a picture can't be read as text
            want, what = (files[path], "on the page") if path in files else (read(starter / path), "in the starter")
            if not real.is_file():
                out.append(f"{real} doesn't exist")
            elif path not in files and path not in theirs:
                out.append(f"{real} isn't on the page, or in the starter")
            elif read(real) != want:
                out.append(f"{real} isn't the same as {what}:\n" + difference(want, read(real)))
        return out

    def beginning(self):
        sheet = read(self.root / self.settings["starter"] / self.settings["sheet"])
        first, found = re.match(r"/\*.*?\*/", sheet, re.S), rules(sheet)
        comment = first[0] if first else ""
        if not first or joined(comment, found) != sheet:
            raise PageError("the starter's stylesheet has to be a comment, then rules, with an empty line between them:\n"
                            + difference(joined(comment, found), sheet))
        return comment, found


def whole_drawing(page, mod):
    """What's wrong with `## Your whole drawing`, where a lesson shows its files as they are at its end."""
    section = re.search(r"^## Your whole drawing\n(.*?)(?=^## |\Z)", page, re.S | re.M)
    real = {read(file) for kind in ("*.svg", "*.css") for file in (mod / "src").rglob(kind)}
    return [f"Your whole drawing has a {kind} block that isn't one of {mod.name}'s files"
            for kind, body in FENCE.findall(section[1] if section else "") if body not in real]


def whole_files(text):
    """Each file that's shown whole: its path, in backticks or a collapsed file's <code>, then its text."""
    return {m[1]: m[2] for m in re.finditer(
        r"(?:`|<code>)(src/main/[^`<]+)(?:`|</code>)[^\n]*(?:\n(?!```)[^\n]*)*\n```\w*\n(.*?)^```", text, re.S | re.M)}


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
        self.files = whole_files(self.section(settings["whole"]))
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
                for p in (home / "src").rglob("*") if p.is_file() and p.relative_to(home).as_posix() not in DESCRIPTORS}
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
