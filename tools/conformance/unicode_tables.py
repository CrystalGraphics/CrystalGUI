"""Writes the character tables CrystalGraphics' text rules read, from Unicode's data files.

    python -I tools/conformance/unicode_tables.py

Run it after a change of unicode.py's VERSION. The tables are committed, so a build needs neither Python nor the files.
"""
import re
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import unicode  # noqa: E402

OUT = HERE.parent.parent / "CrystalGraphics/core/src/main/java/com/crystalgraphics/text/unicode"
LIMIT = 0x110000

# The order is CgBidi's constants
BIDI = ["L", "LRE", "LRO", "R", "AL", "RLE", "RLO", "PDF", "EN", "ES", "ET", "AN", "CS", "NSM", "BN", "B", "S", "WS",
        "ON", "LRI", "RLI", "FSI", "PDI"]
# DerivedBidiClass names its defaults in full
LONG = {"Left_To_Right": "L", "Right_To_Left": "R", "Arabic_Letter": "AL", "European_Terminator": "ET",
        "Boundary_Neutral": "BN"}


def lines(path):
    """Each data line of a UCD file as (first, last, fields), comments dropped."""
    for line in unicode.fetch(path).read_text(encoding="utf-8").splitlines():
        line = line.split("#")[0].strip()
        if not line:
            continue
        fields = [each.strip() for each in line.split(";")]
        first, _, last = fields[0].partition("..")
        yield int(first, 16), int(last or first, 16), fields[1:]


def bidi_classes():
    at = bytearray(LIMIT)  # L
    text = unicode.fetch("extracted/DerivedBidiClass.txt").read_text(encoding="utf-8")
    # The defaults of unassigned ranges first, then every listed character
    for first, last, name in re.findall(r"# @missing: ([0-9A-F]+)\.\.([0-9A-F]+); (\w+)", text):
        at[int(first, 16):int(last, 16) + 1] = bytes([BIDI.index(LONG[name])]) * (int(last, 16) - int(first, 16) + 1)
    for first, last, fields in lines("extracted/DerivedBidiClass.txt"):
        at[first:last + 1] = bytes([BIDI.index(fields[0])]) * (last - first + 1)
    return at


def java_string(chars):
    out = []
    for each in chars:
        # Octal below 256: a \\u000A would end the line before the compiler reads the string
        out.append("\\%03o" % each if each < 256 else "\\u%04x" % each)
    return "".join(out)


def runs(table):
    """A table as (length, value) pairs, the form CgUnicode.expand reads."""
    chars, start = [], 0
    for i in range(1, LIMIT + 1):
        if i == LIMIT or table[i] != table[start]:
            length = i - start
            while length:
                step = min(length, 0xFFFF)
                chars += [step, table[start]]
                length -= step
            start = i
    return chars


def constant(name, chars, per_line=12):
    pieces = [java_string(chars[i:i + per_line]) for i in range(0, len(chars), per_line)]
    # Joined at run time: one literal holds 65,535 bytes at most
    groups = [pieces[i:i + 400] for i in range(0, len(pieces), 400)]
    text = ",\n".join("            " + " +\n            ".join('"%s"' % p for p in group) for group in groups)
    return "    static final String[] %s = {\n%s\n    };\n" % (name, text)


def brackets():
    """Each paired bracket as (itself, its partner, 1 opening or 2 closing), sorted."""
    chars = []
    for first, _, fields in lines("BidiBrackets.txt"):
        chars += [first, int(fields[0], 16), 1 if fields[1] == "o" else 2]
    return chars


# The order is CgLineBreaks' constants. The last four are classes split by another property the rules ask about.
LINE = ["BK", "CR", "LF", "NL", "SP", "ZW", "WJ", "GL", "CM", "ZWJ", "BA", "BB", "B2", "HY", "HH", "CB", "CL", "CP",
        "EX", "IN", "NS", "OP", "QU", "IS", "NU", "PO", "PR", "SY", "AL", "EB", "EM", "H2", "H3", "HL", "ID", "JL",
        "JV", "JT", "RI", "AK", "AP", "AS", "VF", "VI", "QU_PI", "QU_PF", "DOTTED", "PICTOGRAPHIC_ID", "PICTOGRAPHIC_AL"]


def listed(path):
    """A property's value at each listed code point."""
    at = {}
    for first, last, fields in lines(path):
        for cp in range(first, last + 1):
            at.setdefault(cp, []).append(fields[0])
    return at


def line_classes():
    """Each code point's line breaking class after rule LB1, with 0x80 where its East Asian width is F, W or H."""
    lb, width = listed("LineBreak.txt"), listed("EastAsianWidth.txt")
    general = listed("extracted/DerivedGeneralCategory.txt")
    emoji = listed("emoji/emoji-data.txt")
    at = bytearray(LIMIT)
    for cp in range(LIMIT):
        name = lb.get(cp, ["XX"])[0]
        category = general.get(cp, ["Cn"])[0]
        if name == "SA":
            name = "CM" if category in ("Mn", "Mc") else "AL"
        name = {"AI": "AL", "SG": "AL", "XX": "AL", "CJ": "NS"}.get(name, name)
        if name == "QU" and category in ("Pi", "Pf"):
            name = "QU_PI" if category == "Pi" else "QU_PF"
        if cp == 0x25CC:
            name = "DOTTED"
        # Unassigned and pictographic (rule LB30b), as either of the classes such a code point has
        if name in ("ID", "AL") and category == "Cn" and "Extended_Pictographic" in emoji.get(cp, []):
            name = "PICTOGRAPHIC_" + name
        wide = width.get(cp, ["N"])[0] in ("F", "W", "H")
        at[cp] = LINE.index(name) | (0x80 if wide else 0)
    return at


# The order is CgGraphemes' constants
CLUSTER = ["Other", "CR", "LF", "Control", "Extend", "ZWJ", "Regional_Indicator", "Prepend", "SpacingMark", "L", "V",
           "T", "LV", "LVT"]


def grapheme_classes():
    """Each code point's Grapheme_Cluster_Break, with Extended_Pictographic and Indic_Conjunct_Break beside it."""
    at = bytearray(LIMIT)
    for first, last, fields in lines("auxiliary/GraphemeBreakProperty.txt"):
        at[first:last + 1] = bytes([CLUSTER.index(fields[0])]) * (last - first + 1)
    for first, last, fields in lines("emoji/emoji-data.txt"):
        if fields[0] == "Extended_Pictographic":
            for cp in range(first, last + 1):
                at[cp] |= 0x10
    conjunct = {"Consonant": 0x20, "Extend": 0x40, "Linker": 0x60}
    for first, last, fields in lines("DerivedCoreProperties.txt"):
        if fields[0] == "InCB":
            for cp in range(first, last + 1):
                at[cp] |= conjunct[fields[1]]
    return at


# The order is CgWords' constants
WORD = ["Other", "CR", "LF", "Newline", "Extend", "ZWJ", "Format", "Regional_Indicator", "Katakana", "Hebrew_Letter",
        "ALetter", "Single_Quote", "Double_Quote", "MidNumLet", "MidLetter", "MidNum", "Numeric", "ExtendNumLet",
        "WSegSpace"]


def word_classes():
    """Each code point's Word_Break, with 0x80 where it is Extended_Pictographic."""
    at = bytearray(LIMIT)
    for first, last, fields in lines("auxiliary/WordBreakProperty.txt"):
        at[first:last + 1] = bytes([WORD.index(fields[0])]) * (last - first + 1)
    for first, last, fields in lines("emoji/emoji-data.txt"):
        if fields[0] == "Extended_Pictographic":
            for cp in range(first, last + 1):
                at[cp] |= 0x80
    return at


def vertical_classes():
    """1 where a character stands upright in vertical text: Vertical_Orientation is U, Tu or Tr."""
    at = bytearray(LIMIT)  # R
    text = unicode.fetch("VerticalOrientation.txt").read_text(encoding="utf-8")
    # The defaults of unassigned ranges first, then every listed character
    for first, last, name in re.findall(r"# @missing: ([0-9A-F]+)\.\.([0-9A-F]+); (\w+)", text):
        upright = name not in ("R", "Rotated")
        at[int(first, 16):int(last, 16) + 1] = bytes([upright]) * (int(last, 16) - int(first, 16) + 1)
    for first, last, fields in lines("VerticalOrientation.txt"):
        at[first:last + 1] = bytes([fields[0] != "R"]) * (last - first + 1)
    return at


def write(name, what, constants):
    OUT.mkdir(parents=True, exist_ok=True)
    body = "\n".join(constants)
    (OUT / (name + ".java")).write_text(
        "package com.crystalgraphics.text.unicode;\n\n"
        "// Generated by CrystalGUI's tools/conformance/unicode_tables.py from Unicode %s. Do not edit.\n"
        "// Copyright (c) Unicode, Inc., Unicode License v3 (https://www.unicode.org/license.txt).\n\n"
        "/** %s */\n"
        "final class %s {\n\n%s}\n" % (unicode.VERSION, what, name, body), encoding="utf-8", newline="\n")
    print(name, (OUT / (name + ".java")).stat().st_size, "bytes of source")


if __name__ == "__main__":
    write("CgBidiData", "Each code point's Bidi_Class, and the paired brackets.",
          [constant("CLASSES", runs(bidi_classes())), constant("BRACKETS", brackets())])
    write("CgLineData", "Each code point's line breaking class, as CgLineBreaks reads it.",
          [constant("CLASSES", runs(line_classes()))])
    write("CgGraphemeData", "Each code point's cluster break properties, as CgGraphemes reads them.",
          [constant("CLASSES", runs(grapheme_classes()))])
    write("CgVerticalData", "Which characters stand upright in vertical text.",
          [constant("CLASSES", runs(vertical_classes()))])
    write("CgWordData", "Each code point's word break properties, as CgWords reads them.",
          [constant("CLASSES", runs(word_classes()))])
