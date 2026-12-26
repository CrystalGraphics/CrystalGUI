"""The public tests, web-platform-tests, at the one version every score is for.

    python -I tools/conformance/wpt.py        # downloads them once, and prints where they are

They're kept in your home folder, .cache/crystalgui/wpt, so every copy of this repository shares them.
"""
import subprocess
import sys
from pathlib import Path

COMMIT = "0a65532a38716077c4d2117ac244a149beb0df71"
FOLDERS = ["css", "svg", "web-animations", "fonts", "images", "resources", "common", "acid"]
HOME = Path.home() / ".cache" / "crystalgui" / "wpt"


def git(*arguments, **options):
    return subprocess.run(["git", "-C", str(HOME), *arguments], check=True, text=True, **options)


def here():
    """The folder they're in, downloaded first where it isn't the right version yet."""
    if (HOME / ".git").is_dir():
        # Written last by a checkout, so half a download is seen as none
        done = HOME / ".git" / "crystalgui-version"
        if done.is_file() and done.read_text().strip() == COMMIT:
            return HOME
    print("Downloading web-platform-tests, once. It takes a few minutes.", file=sys.stderr)
    HOME.mkdir(parents=True, exist_ok=True)
    if not (HOME / ".git").is_dir():
        git("init", "-q")
        git("remote", "add", "origin", "https://github.com/web-platform-tests/wpt.git")
        for name, value in {"core.longpaths": "true", "core.autocrlf": "false", "remote.origin.promisor": "true",
                            "remote.origin.partialclonefilter": "blob:none"}.items():
            git("config", name, value)
    git("sparse-checkout", "set", *FOLDERS)
    git("fetch", "-q", "--depth", "1", "--filter=blob:none", "origin", COMMIT)
    git("checkout", "-q", "--detach", COMMIT)
    (HOME / ".git" / "crystalgui-version").write_text(COMMIT + "\n")
    return HOME


if __name__ == "__main__":
    print(here())
