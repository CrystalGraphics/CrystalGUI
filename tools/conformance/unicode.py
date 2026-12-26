"""Unicode's own test files for text, at the one version every score is for.

    python -I tools/conformance/unicode.py    # downloads them once, and prints where they are

They're kept in your home folder, .cache/crystalgui/unicode, so every copy of this repository shares them.
"""
import sys
import urllib.request
from pathlib import Path

VERSION = "18.0.0"
BASE = "https://www.unicode.org/Public/" + VERSION + "/ucd/"
FILES = ["BidiCharacterTest.txt", "BidiTest.txt", "auxiliary/LineBreakTest.txt",
         "auxiliary/WordBreakTest.txt", "auxiliary/GraphemeBreakTest.txt"]
HOME = Path.home() / ".cache" / "crystalgui" / "unicode" / VERSION


def here():
    """The folder they're in, each file downloaded first where it isn't there yet."""
    HOME.mkdir(parents=True, exist_ok=True)
    for path in FILES:
        to = HOME / Path(path).name
        if to.is_file():
            continue
        print("Downloading " + BASE + path, file=sys.stderr)
        request = urllib.request.Request(BASE + path, headers={"User-Agent": "conformance-tests"})
        with urllib.request.urlopen(request) as reply:
            data = reply.read()
        # Renamed into place, so half a download is seen as none
        part = to.with_suffix(".part")
        part.write_bytes(data)
        part.replace(to)
    return HOME


if __name__ == "__main__":
    print(here())
