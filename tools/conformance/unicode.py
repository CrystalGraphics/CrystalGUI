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


def fetch(path):
    """The file at `path` under the version's ucd folder, downloaded first where it isn't there yet."""
    to = HOME / Path(path).name
    if not to.is_file():
        HOME.mkdir(parents=True, exist_ok=True)
        print("Downloading " + BASE + path, file=sys.stderr)
        request = urllib.request.Request(BASE + path, headers={"User-Agent": "conformance-tests"})
        with urllib.request.urlopen(request) as reply:
            data = reply.read()
        # Renamed into place, so half a download is seen as none
        part = to.with_suffix(".part")
        part.write_bytes(data)
        part.replace(to)
    return to


def here():
    """The folder the test files are in, each downloaded first where it isn't there yet."""
    for path in FILES:
        fetch(path)
    return HOME


if __name__ == "__main__":
    print(here())
