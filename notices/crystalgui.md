# Third-party notices — `crystalgui.jar`

This file ships **inside** `crystalgui-<version>.jar` as `META-INF/NOTICE.md`, because MIT, Apache 2.0
and the SIL OFL all require the notice to travel with the distribution rather than with the source
repository. `checkSingleJar` asserts it is present.

The scripting stack — tree-sitter, ECJ, Rhino, CFR and ASM — is **not in this jar**. It ships in
`crystalgui-language-<version>.jar`, which carries [its own notice](crystalgui-language.md).

The repository-level index, with the full reasoning behind each entry, is
[`THIRD-PARTY.md`](../THIRD-PARTY.md).

| What | Where in this jar | Licence | Form |
|---|---|---|---|
| **Taffy** (`taffy-java`) | `com/crystalgui/shadow/dev/vfyjxf/taffy/` | MIT — © 2026 vfyjxf; grid layout © 2018 Visly Inc., © 2026 Taffy Authors | Vendored, **modified**, relocated. Statement of changes: `taffy/MODIFICATIONS.md` |
| **IntelliJ diff/merge algorithms** | `com/crystalgui/text/diff/` | Apache 2.0 — © 2000–2024 JetBrains s.r.o. | **Ported source, modified.** Each class names its upstream file and its modifications in its own javadoc, per § 4(b) |
| **IntelliJ Platform icons** | `assets/crystalgui/ui/icons/` | Apache 2.0 — © 2000–2026 JetBrains s.r.o. and contributors | Most of the icons, some **modified**. See `assets/crystalgui/ui/icons/ATTRIBUTION.md`, which ships beside them |
| **Android's dock and undock sounds** | `assets/crystalgui/sounds/ui/` | Apache 2.0 — © The Android Open Source Project | **Unmodified.** `pin.ogg`, `unpin.ogg` |
| **Feather icons** | `assets/crystalgui/ui/icons/` | MIT — © 2013–2023 Cole Bemis | `actions/center` and `panels/profiler`, **modified** (scaled) |
| **JetBrains Mono** | `assets/crystalgui/ui/fonts/JetBrainsMono.ttf`, `JetBrainsMono-Italic.ttf` | SIL OFL 1.1 | JetBrains' variable fonts (`JetBrainsMono[wght].ttf`, `JetBrainsMono-Italic[wght].ttf` upstream), verbatim, renamed |
| **IBM Plex Sans** | `assets/crystalgui/ui/fonts/IBMPlexSans.ttf`, `IBMPlexSans-Italic.ttf` | SIL OFL 1.1 — © 2017 IBM Corp., Reserved Font Name "Plex" | IBM's variable fonts (`IBM Plex Sans Var-Roman.ttf`, `Var-Italic.ttf` upstream), verbatim, renamed. Licence: `IBMPlexSans-OFL.txt`, beside it |
| **GrapesJS** sorter | `com/crystalgui/widget/dnd/SortPlacement`, `com/crystalgui/widget/surface/EdgePan`, `com/crystalgui/app/uibuilder/canvas/DropResolver`, `com/crystalgui/app/uibuilder/document/{TreeDropRules,TreeMoves}` | BSD-3-Clause — © 2017–current Artur Arseniev | **Ported source, modified.** Licence below |
| **Chromium (Blink)** HTML parser | `com/crystalgui/html/parser/` | BSD-2-Clause — © 2008, 2010–2011, 2014 Apple Inc., © 2009 Torch Mobile, Inc., © 2010 Google, Inc. | **Ported source, modified.** Licence below |
| **HTML standard**'s character references | `assets/crystalgui/html/entities.txt` | CC BY 4.0 — © WHATWG | The list, as text |
| **commonmark-java** 0.33.0, the parser | `com/crystalgui/markdown/` | BSD-2-Clause — © 2015 Atlassian Pty Ltd | **Ported source, modified.** Licence below |
| **cmark-gfm** bare links | `com/crystalgui/markdown/extension/autolinks/Autolinks` | BSD-2-Clause — © 2014 John MacFarlane, © GitHub, Inc. | **Ported source, modified.** The same licence |
| **IntelliJ**'s Markdown stylesheet | `assets/crystalgui/html/intellij/default.css` | MIT — © JetBrains, © Sindre Sorhus | **Unmodified.** Licence below |
| **IntelliJ**'s Markdown colouring | `com/crystalgui/markdown/syntax/MarkdownSyntax`, `com/crystalgui/widget/texteditor/part/CodeAreasPart` | Apache 2.0 — © 2000–2026 JetBrains s.r.o. and contributors | **Ported, modified**: in Java, over CrystalGUI's own parser and editor |
| **Chromium** a link's address | `com/crystalgui/html/view/LinkBubble` | BSD-3-Clause — © The Chromium Authors | **Ported, modified.** Licence below |
| **Turndown** and its GFM plugin, HTML to Markdown | `com/crystalgui/markdown/HtmlToMarkdown` | MIT — © 2017 Dom Christie | **Ported source, modified.** Licence below |
| **Octicons**, five alert icons | `assets/crystalgui/html/markdown.css` | MIT — © GitHub Inc. | **Unmodified paths.** The same licence |
| **HTML standard**'s suggested rendering | `assets/crystalgui/html/html.css`, `com/crystalgui/html/element/HtmlHints` | BSD-3-Clause — © WHATWG (Apple, Google, Mozilla, Microsoft) | **Modified.** Licence below |
| **Chromium (Blink)** list bullets and shaded borders | `com/crystalgui/widget/text/ListSymbol`, `com/crystalgui/ui/box/BoxPainter` | BSD-3-Clause — © The Chromium Authors | **Ported source, modified.** Licence below |
| **Chromium (Blink)** shadow parsing and interpolation | `com/crystalgui/style/property/visual/shadow/{ShadowParser,ShadowList}` | BSD-3-Clause — © The Chromium Authors | **Ported source, modified.** Licence below |
| **Chromium (Blink)** filter parsing and interpolation | `com/crystalgui/style/property/visual/filter/{FilterParser,FilterList}` | BSD-3-Clause — © The Chromium Authors | **Ported source, modified.** Licence below |
| **Chromium (Blink)** CSS tokenizer and variable resolution | `com/crystalgui/style/sheet/syntax/CssTokenizer`, `com/crystalgui/style/variable/{VariableResolver,VarText,DeferredValue}` | BSD-3-Clause — © The Chromium Authors | **Ported source, modified.** Licence below |
| **Chromium (Blink)** CSS selector parsing, and how far `:has()` reaches | `com/crystalgui/style/selector/{SelectorParser,HasReach}` | BSD-3-Clause — © The Chromium Authors | **Ported source, modified.** Licence below |
| **Chromium DevTools** a selector for an element, for *Copy Selector* | `com/crystalgui/app/uibuilder/document/NodeSelectors` | BSD-3-Clause — © The Chromium Authors | **Ported source, modified.** Licence below |
| **Chromium (Blink)** word movement | `com/crystalgui/text/PageWords` | BSD-3-Clause — © The Chromium Authors · BSD-2-Clause — © Apple Inc. | **Ported source, modified.** Licence below |
| **Skia** linear-sampled blur kernel | `com/crystalgui/render/LinearBlurKernel`, `assets/crystalgui/shaders/gui_blur.shader` | BSD-3-Clause — © Google LLC | **Ported source, modified.** Licence below |
| **jvmDowngrader** runtime stubs | `com/crystalgui/shadow/xyz/wagyourtail/` | MIT — © wagyourtail | Emitted by the downgrade that makes one jar load on Java 8 and Java 17 alike |

`com/crystalgui/**` outside the rows above, and every shader, stylesheet and sprite under
`assets/crystalgui/`, is CrystalGUI's own and is LGPL-3.0-or-later. The licence texts are beside this file: `META-INF/COPYING.LESSER` (LGPL-3.0) and `META-INF/COPYING` (the GPL-3.0 it builds on).

`assets/crystalgui/sources/` is this project's own Java sources, shipped so the documentation popup
can quote a real declaration. Same licence as the classes beside them.

## Chromium and Skia — BSD-3-Clause

```
Copyright The Chromium Authors (Chromium); Copyright Google LLC (Skia).
Copyright (C) 2004-2009 Apple Inc. (Chromium's word movement, on the first two conditions).
All rights reserved.

Redistribution and use in source and binary forms, with or without modification,
are permitted provided that the following conditions are met:

- Redistributions of source code must retain the above copyright notice, this
  list of conditions and the following disclaimer.
- Redistributions in binary form must reproduce the above copyright notice, this
  list of conditions and the following disclaimer in the documentation and/or
  other materials provided with the distribution.
- Neither the name of Google Inc. nor the names of its contributors may be used
  to endorse or promote products derived from this software without specific
  prior written permission.

THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS" AND
ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE IMPLIED
WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE
DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT OWNER OR CONTRIBUTORS BE LIABLE FOR
ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL DAMAGES
(INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR SERVICES;
LOSS OF USE, DATA, OR PROFITS; OR BUSINESS INTERRUPTION) HOWEVER CAUSED AND ON
ANY THEORY OF LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY, OR TORT
(INCLUDING NEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE OF THIS
SOFTWARE, EVEN IF ADVISED OF THE POSSIBILITY OF SUCH DAMAGE.
```

## Chromium's HTML parser — BSD-2-Clause

Copyright (C) 2008, 2010, 2011, 2014 Apple Inc. Copyright (C) 2009 Torch Mobile, Inc. Copyright (C) 2010 Google, Inc. All
rights reserved.

Redistribution and use in source and binary forms, with or without modification, are permitted provided that the following
conditions are met:

1. Redistributions of source code must retain the above copyright notice, this list of conditions and the following
   disclaimer.
2. Redistributions in binary form must reproduce the above copyright notice, this list of conditions and the following
   disclaimer in the documentation and/or other materials provided with the distribution.

THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS "AS IS" AND ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED
TO, THE IMPLIED WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE DISCLAIMED. IN NO EVENT SHALL THE
COPYRIGHT HOLDERS OR CONTRIBUTORS BE LIABLE FOR ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL
DAMAGES (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR SERVICES; LOSS OF USE, DATA, OR PROFITS; OR
BUSINESS INTERRUPTION) HOWEVER CAUSED AND ON ANY THEORY OF LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY, OR TORT
(INCLUDING NEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE OF THIS SOFTWARE, EVEN IF ADVISED OF THE POSSIBILITY OF
SUCH DAMAGE.

## commonmark-java and cmark-gfm — BSD-2-Clause

```
Copyright (c) 2015, Atlassian Pty Ltd
All rights reserved.

Redistribution and use in source and binary forms, with or without
modification, are permitted provided that the following conditions are met:

* Redistributions of source code must retain the above copyright notice, this
  list of conditions and the following disclaimer.

* Redistributions in binary form must reproduce the above copyright notice,
  this list of conditions and the following disclaimer in the documentation
  and/or other materials provided with the distribution.

THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS"
AND ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE
IMPLIED WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE
DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT HOLDER OR CONTRIBUTORS BE LIABLE
FOR ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL
DAMAGES (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR
SERVICES; LOSS OF USE, DATA, OR PROFITS; OR BUSINESS INTERRUPTION) HOWEVER
CAUSED AND ON ANY THEORY OF LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY,
OR TORT (INCLUDING NEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE
OF THIS SOFTWARE, EVEN IF ADVISED OF THE POSSIBILITY OF SUCH DAMAGE.
```

## IntelliJ's Markdown stylesheet and Octicons — MIT

```
Copyright (c) JetBrains
Copyright (c) Sindre Sorhus <sindresorhus@gmail.com> (sindresorhus.com)
Copyright (c) GitHub Inc.

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in
all copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN
THE SOFTWARE.
```

## Turndown — MIT

```
Copyright (c) 2017 Dom Christie

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in
all copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN
THE SOFTWARE.
```

## HTML standard — BSD-3-Clause

```
Copyright © WHATWG (Apple, Google, Mozilla, Microsoft).

Redistribution and use in source and binary forms, with or without
modification, are permitted provided that the following conditions are met:

1. Redistributions of source code must retain the above copyright notice, this
   list of conditions and the following disclaimer.

2. Redistributions in binary form must reproduce the above copyright notice,
   this list of conditions and the following disclaimer in the documentation
   and/or other materials provided with the distribution.

3. Neither the name of the copyright holder nor the names of its
   contributors may be used to endorse or promote products derived from
   this software without specific prior written permission.

THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS"
AND ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE
IMPLIED WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE
DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT HOLDER OR CONTRIBUTORS BE LIABLE
FOR ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL
DAMAGES (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR
SERVICES; LOSS OF USE, DATA, OR PROFITS; OR BUSINESS INTERRUPTION) HOWEVER
CAUSED AND ON ANY THEORY OF LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY,
OR TORT (INCLUDING NEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE
OF THIS SOFTWARE, EVEN IF ADVISED OF THE POSSIBILITY OF SUCH DAMAGE.

- - - -
```

## GrapesJS — BSD-3-Clause

```
Copyright (c) 2017-current, Artur Arseniev
All rights reserved.

Redistribution and use in source and binary forms, with or without modification,
are permitted provided that the following conditions are met:

- Redistributions of source code must retain the above copyright notice, this
  list of conditions and the following disclaimer.
- Redistributions in binary form must reproduce the above copyright notice, this
  list of conditions and the following disclaimer in the documentation and/or
  other materials provided with the distribution.
- Neither the name "GrapesJS" nor the names of its contributors may be
  used to endorse or promote products derived from this software without
  specific prior written permission.

THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS" AND
ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE IMPLIED
WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE
DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT HOLDER OR CONTRIBUTORS BE LIABLE FOR
ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL DAMAGES
(INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR SERVICES;
LOSS OF USE, DATA, OR PROFITS; OR BUSINESS INTERRUPTION) HOWEVER CAUSED AND ON
ANY THEORY OF LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY, OR TORT
(INCLUDING NEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE OF THIS
SOFTWARE, EVEN IF ADVISED OF THE POSSIBILITY OF SUCH DAMAGE.
```
