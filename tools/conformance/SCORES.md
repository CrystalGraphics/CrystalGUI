# Scores

web-platform-tests `0a65532a3871`.

| Suite | Right | Of | | Left out |
|---|---|---|---|---|
| block | 309 | 327 | 94.4% |  |
| computed | 14,492 | 14,492 | 100.0% | 1568: Chrome fails it too; 69: not played yet: a pseudo-element's |
| css_flexbox | 1,132 | 1,321 | 85.6% | 35: form controls, which only a web page has; 7: frames and video, which aren't CSS; 124: needs JavaScript to run |
| css_tables | 172 | 338 | 50.8% | 7: form controls, which only a web page has; 1: frames and video, which aren't CSS; 17: needs JavaScript to run; 1: the page can't be recorded |
| flexbox | 711 | 711 | 100.0% | 11: scrollbars that take up room, as a browser's own do |
| float | 61 | 63 | 96.8% |  |
| grid | 713 | 713 | 100.0% | 1: Chrome fails it too; 3: form controls, which only a web page has; 2: needs JavaScript to run; 13: scrollbars that take up room, as a browser's own do; 2: the page can't be recorded |
| grid_lanes | 48 | 119 | 40.3% |  |
| movement | 53,980 | 53,980 | 100.0% | 3318: Chrome fails it too; 28: not a moment: the reading suite has it |
| names | 764 | 764 | 100.0% | 36: Chromium's own, which no stylesheet can use; 3: written in @page, for printing; 33: written in an at-rule, such as @font-face |
| pictures-css | 4,589 | 21,032 | 21.8% | 421: for printing; 562: forms, frames or video; 2: names no reference here: judged only against Chrome's picture, which --record takes; 4359: needs JavaScript; 76: needs a web page's own address |
| pictures-smil | 73 | 74 | 98.6% | 6: holds more than SVG; 24: needs JavaScript |
| pictures-svg | 634 | 753 | 84.1% | 86: animated, scored with the animations; 220: holds more than SVG; 1076: needs JavaScript |
| reading | 29,342 (8 of them extras of ours) | 29,342 | 100.0% | 1467: Chrome fails it too; 16129: not played yet: computed; 3: not reading: the movement suite's |
| text-bidi | 582,553 | 582,553 | 100.0% |  |
| text-bidi-java8 | 582,553 | 582,553 | 100.0% |  |
| text-characters | 853 | 853 | 100.0% |  |
| text-characters-layout | 853 | 853 | 100.0% |  |
| text-characters-layout-java8 | 853 | 853 | 100.0% |  |
| text-lines | 19,346 | 19,346 | 100.0% |  |
| text-lines-java8 | 19,346 | 19,346 | 100.0% |  |
| text-words | 1,944 | 1,944 | 100.0% |  |

Recorded again: `grid_lanes`, whose score isn't comparable with its earlier one.
