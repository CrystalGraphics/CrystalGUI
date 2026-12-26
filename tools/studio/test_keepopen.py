"""A game left open never takes a picture from stale files: `python -m unittest tools/studio/test_keepopen.py`."""
import os
import tempfile
import unittest
from pathlib import Path

import keepopen


def write(path, text):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(text, encoding="utf-8")


class KeepOpen(unittest.TestCase):
    def setUp(self):
        self.dir = tempfile.TemporaryDirectory()
        self.root = Path(self.dir.name)
        self.assets = self.root / "studio-assets"
        write(self.root / "core/src/main/Thing.java", "class Thing {}")
        write(self.root / "docs/examples/mod/Mod.java", "class Mod {}")
        write(self.assets / "mymod/materials/glow.yaml", "a: 1")
        write(self.root / "CrystalGraphics/core/src/main/resources/assets/crystalgraphics/shaders/ui/text.shader", "a")
        self.was = keepopen.take(self.root, self.assets)

    def tearDown(self):
        self.dir.cleanup()

    def bump(self, path):
        """A save always moves the modified time, even when a fast machine writes twice in one clock tick."""
        info = path.stat()
        os.utime(path, ns=(info.st_atime_ns, info.st_mtime_ns + 5_000_000))

    def what(self):
        return keepopen.compare(self.was, keepopen.take(self.root, self.assets))

    def test_nothing_changed(self):
        self.assertEqual(self.what(), ("same", []))

    def test_java_restarts(self):
        write(self.root / "core/src/main/Thing.java", "class Thing { int x; }")
        self.bump(self.root / "core/src/main/Thing.java")
        self.assertEqual(self.what()[0], "restart")

    def test_an_example_restarts(self):
        write(self.root / "docs/examples/mod/Other.java", "class Other {}")
        self.assertEqual(self.what()[0], "restart")

    def test_a_deleted_java_file_restarts(self):
        (self.root / "core/src/main/Thing.java").unlink()
        self.assertEqual(self.what()[0], "restart")

    def test_a_shader_or_yaml_reloads_those_files(self):
        write(self.assets / "mymod/materials/glow.yaml", "a: 22")
        self.bump(self.assets / "mymod/materials/glow.yaml")
        write(self.assets / "mymod/shaders/ui/glow.shader", "void main() {}")
        self.assertEqual(self.what(),
                         ("reload", ["assets/mymod/materials/glow.yaml", "assets/mymod/shaders/ui/glow.shader"]))

    def test_a_deleted_asset_is_named(self):
        (self.assets / "mymod/materials/glow.yaml").unlink()
        self.assertEqual(self.what(), ("reload", ["assets/mymod/materials/glow.yaml"]))

    SHADER = "CrystalGraphics/core/src/main/resources/assets/crystalgraphics/shaders/ui/text.shader"

    def test_an_engine_shader_reloads_by_its_id(self):
        write(self.root / self.SHADER, "b, longer")
        self.assertEqual(self.what(), ("reload", ["crystalgraphics:shaders/ui/text.shader"]))

    def test_an_engine_shader_and_a_studio_asset_reload_together(self):
        write(self.root / self.SHADER, "b, longer")
        write(self.assets / "mymod/materials/glow.yaml", "a: 3")
        self.assertEqual(self.what(), ("reload", ["crystalgraphics:shaders/ui/text.shader",
                                                  "assets/mymod/materials/glow.yaml"]))

    def test_an_engine_shader_with_java_restarts_for_the_java(self):
        write(self.root / self.SHADER, "b, longer")
        write(self.root / "core/src/main/Thing.java", "class Thing { int y; }")
        self.assertEqual(self.what(), ("restart", ["core/src/main/Thing.java"]))

    def test_a_primitive_is_code_since_the_reloader_does_not_track_it(self):
        write(self.root / "CrystalGraphics/core/src/main/resources/assets/crystalgraphics/shaders/ui/primitives/Effect.primitive", "a")
        self.was = keepopen.take(self.root, self.assets)
        write(self.root / "CrystalGraphics/core/src/main/resources/assets/crystalgraphics/shaders/ui/primitives/Effect.primitive", "ab")
        self.assertEqual(self.what()[0], "restart")

    def test_other_engine_resources_are_still_code(self):
        write(self.root / "CrystalGraphics/core/src/main/resources/assets/crystalgraphics/lang/en_us.json", "{}")
        self.was = keepopen.take(self.root, self.assets)
        write(self.root / "CrystalGraphics/core/src/main/resources/assets/crystalgraphics/lang/en_us.json", "{ }")
        self.assertEqual(self.what()[0], "restart")

    def test_code_wins_over_assets(self):
        write(self.assets / "mymod/materials/glow.yaml", "a: 3")
        write(self.root / "core/src/main/Thing.java", "class Thing { int y; }")
        self.assertEqual(self.what()[0], "restart")

    def test_what_a_run_writes_beside_the_code_is_not_code(self):
        write(self.root / "gl-debug-harness/crystalgraphics/cache/assets/asset-registry.bin", "one")
        self.was = keepopen.take(self.root, self.assets)
        write(self.root / "gl-debug-harness/crystalgraphics/cache/assets/asset-registry.bin", "two, longer")
        write(self.root / "gl-debug-harness/harness-output/x.png", "y")
        self.assertEqual(self.what(), ("same", []))

    def test_a_harness_source_file_restarts(self):
        write(self.root / "gl-debug-harness/src/Main.java", "class Main {}")
        self.was = keepopen.take(self.root, self.assets)
        write(self.root / "gl-debug-harness/src/Main.java", "class Main { int x; }")
        self.assertEqual(self.what()[0], "restart")

    def test_no_record_restarts(self):
        self.assertEqual(keepopen.compare(None, self.was)[0], "restart")
        self.assertEqual(keepopen.compare({"code": {}}, self.was)[0], "restart")


if __name__ == "__main__":
    unittest.main()
