"""The scenes behind the windows. README.md has a picture of each."""
import functools
import importlib


@functools.lru_cache(maxsize=None)
def commands(name):
    """The commands that build a scene: `moon-gate` is in moon_gate.py. They take about a second to work out."""
    return tuple(importlib.import_module(f"scenes.{name.replace('-', '_')}").build().commands())
