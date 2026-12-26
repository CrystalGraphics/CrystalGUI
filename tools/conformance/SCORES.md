# Scores

web-platform-tests `0a65532a3871`.

| Suite | Right | Of | | Left out |
|---|---|---|---|---|
| block | 309 | 327 | 94.4% |  |
| css_flexbox | 940 | 1,321 | 71.1% | 35: form controls, which only a web page has; 7: frames and video, which aren't CSS; 124: needs JavaScript to run |
| flexbox | 707 | 711 | 99.4% | 11: scrollbars that take up room, as a browser's own do |
| float | 61 | 63 | 96.8% |  |
| grid | 676 | 713 | 94.8% | 1: Chrome fails it too; 3: form controls, which only a web page has; 2: needs JavaScript to run; 13: scrollbars that take up room, as a browser's own do; 2: the page can't be recorded |
| grid_lanes | 116 | 119 | 97.4% |  |
| movement | 42,046 | 53,980 | 77.8% | 3318: Chrome fails it too; 28: not a moment: the reading suite has it |
| names | 764 | 764 | 100.0% | 36: Chromium's own, which no stylesheet can use; 3: written in @page, for printing; 33: written in an at-rule, such as @font-face |
| reading | 17,082 | 26,825 | 63.6% | 1252: Chrome fails it too; 16129: not played yet: computed; 34: not played yet: forgiving-selector; 88: not played yet: inherited; 54: not played yet: invalid-rule; 957: not played yet: invalid-selector; 3: not played yet: no-interpolation; 223: not played yet: not-inherited; 454: not played yet: shorthand; 111: not played yet: valid-rule; 811: not played yet: valid-selector |
| text-bidi | 582,553 | 582,553 | 100.0% |  |
| text-bidi-java8 | 582,553 | 582,553 | 100.0% |  |
| text-characters | 853 | 853 | 100.0% |  |
| text-characters-layout | 853 | 853 | 100.0% |  |
| text-characters-layout-java8 | 853 | 853 | 100.0% |  |
| text-lines | 19,346 | 19,346 | 100.0% |  |
| text-lines-java8 | 19,346 | 19,346 | 100.0% |  |
| text-words | 1,944 | 1,944 | 100.0% |  |
