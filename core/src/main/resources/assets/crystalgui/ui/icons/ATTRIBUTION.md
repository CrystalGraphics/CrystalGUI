# Who drew these icons

`IconLibraryTest` reads this table: every file here needs a row that names it, or a JetBrains notice inside the file.

| From | Files | Licence |
|---|---|---|
| **IntelliJ Platform**, JetBrains | every file with a JetBrains notice inside, and `files/c`, `files/python`, `status/success` | Apache 2.0, © 2000–2026 JetBrains s.r.o. and contributors |
| **Feather**, Cole Bemis | `actions/center`, `panels/profiler` | MIT, © 2013–2023 Cole Bemis |
| **CrystalGUI** | `actions/captions`, `actions/info`, `actions/volume-low`, `actions/volume-medium`, `actions/duplicate`, `actions/exit-full-screen`, `actions/free-transform`, `actions/full-screen`, `actions/muted`, `actions/volume`, `actions/loop`, `actions/menu`, `actions/next-frame`, `actions/previous-frame`, `actions/speed`, `actions/skip-back`, `actions/skip-forward`, `actions/skip-back-10`, `actions/skip-forward-10`, `actions/rename`, `actions/view-cards`, `actions/view-rows`, `apps/*`, `elements/*`, `emoji/*`, `files/cgui`, `files/shadergraph`, `meshes/*`, `panels/library`, `status/failure` | CrystalGUI's own |
| **Not recorded** | `files/shader` | |

A row covers an icon's `_dark` file too.

## What was changed

Apache 2.0 § 4(b) asks for this. In IntelliJ's icons:

- **Those that use `currentColor`** had fixed greys, or a fixed green or red in `actions/play` and `actions/stop`.
- **`actions/copy-selector`, `actions/copy-attributes` and `actions/paste-attributes`** are its copy and paste with other
  marks on the page.
- **`actions/rerun-disabled` and `actions/stop-disabled`** are its rerun and stop in one colour.
- **`actions/link`** is its add-link icon without the plus.
- **`symbols/resources-root`** is its source root folder in violet.
- **`actions/add`, `actions/copy`, `actions/delete`, `actions/paste`, `actions/play`, `panels/notifications`, `status/error`,
  `status/info` and `status/warning`** look the same, but are written as lines and arcs, so people can read them.
- **Names and folders** are ours.

Everything else is as JetBrains drew it. Most files come from <https://intellij-icons.jetbrains.design/>, and those that say
*Changed for CrystalGUI* from `JetBrains/intellij-community` or that index. Feather's two are scaled from a 24-unit box to 16.

Neither licence gives rights to a trademark. The IntelliJ IDEA logo is one, so it isn't here: it's only in
`core/src/test/resources`.

## Licences

Apache 2.0: <https://www.apache.org/licenses/LICENSE-2.0>. Feather, <https://github.com/feathericons/feather>, MIT:

> Permission is hereby granted, free of charge, to any person obtaining a copy of this software and
> associated documentation files (the "Software"), to deal in the Software without restriction, including
> without limitation the rights to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
> copies of the Software, and to permit persons to whom the Software is furnished to do so, subject to the
> following conditions:
>
> The above copyright notice and this permission notice shall be included in all copies or substantial
> portions of the Software.
>
> THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED, INCLUDING BUT NOT
> LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO
> EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER
> IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR
> THE USE OR OTHER DEALINGS IN THE SOFTWARE.
