# Third-party notices — `crystalgui_language.jar`

This file ships **inside** `crystalgui-language-<version>.jar` as `META-INF/NOTICE.md`. The licences below
require the notice to reach whoever receives the binary, so it travels in the binary. `checkLanguageJar` asserts it
is present.

The engine and the workbench are **not in this jar**. They ship in `crystalgui-<version>.jar`, which
carries [its own notice](../notices/crystalgui.md).

The repository-level index, with the full reasoning behind each entry, is
[`THIRD-PARTY.md`](../THIRD-PARTY.md).

| What | Where in this jar | Licence | Form |
|---|---|---|---|
| **tree-sitter** Java binding and six grammars | `org/treesitter/`, and the JNI natives beside it | MIT | Verbatim, **never relocated** — a JNI symbol is named after the mangled package. Per-jar provenance: `lib/tree-sitter/README.md` |
| **nvim-treesitter query families** (`folds.scm`, `indents.scm`, `locals.scm`) | `assets/crystalgui/syntax/*/` | Apache 2.0 — © nvim-treesitter contributors | **Modified**: each file's upstream `; inherits:` chain is resolved by concatenation at vendoring time, and every file's header names the sources it was resolved from |
| **ASM** (`asm`, `asm-commons`, `asm-tree`) | `com/crystalgui/lang/shadow/org/objectweb/asm/` | BSD-3-Clause — © INRIA, France Télécom | Verbatim, **relocated**. Unrelocated it is a split package against ModLauncher's own copy and three of the four loaders refuse to start |
| **jvmDowngrader** runtime stubs | `com/crystalgui/lang/shadow/xyz/wagyourtail/` | MIT — © wagyourtail | Emitted by the downgrade that makes one jar load on Java 8 and Java 17 alike |

**The engines are not in this jar and are not redistributed by it.** Eclipse JDT and ECJ (EPL-2.0), Rhino
(MPL-2.0), CFR (MIT) and their closures are fetched at runtime into the user's own game directory, one band for the
running Java, from Maven Central (or this repository's `download-mirror` release), each checked against a digest
built into `crystalgui-<version>.jar`'s `assets/crystalgui/download/locations.json`. They are used whole and
unmodified.

**Minecraft's name mappings are not in this jar and are not redistributed.** They are fetched at
runtime into the user's own game directory — MCP stable from MinecraftForge for 1.7.10 and Forge
1.8–1.14.3; Mojang's `client.txt` with MinecraftForge's MCPConfig or Fabric's intermediary from 1.14.4 — from
the addresses `crystalgui-<version>.jar` carries in `assets/crystalgui/download/locations.json`.

`com/crystalgui/language/**`, `com/crystalgui/mc/v1710/lang/**` and `com/crystalgui/mc/*/lang/**` are
CrystalGUI's own and are LGPL-3.0-or-later. The licence texts are beside this file: `META-INF/COPYING.LESSER` (LGPL-3.0) and `META-INF/COPYING` (the GPL-3.0 it builds on).
