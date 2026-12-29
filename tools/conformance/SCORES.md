# Scores

web-platform-tests `0a65532a3871`.

| Suite | Right | Of | | Left out |
|---|---|---|---|---|
| block | 327 | 327 | 100.0% |  |
| computed | 14,492 | 14,492 | 100.0% | 1568: Chrome fails it too; 69: not played yet: a pseudo-element's |
| css_flexbox | 1,226 | 1,321 | 92.8% | 35: form controls, which only a web page has; 7: frames and video, which aren't CSS; 124: needs JavaScript to run |
| css_tables | 271 | 338 | 80.1% | 7: form controls, which only a web page has; 1: frames and video, which aren't CSS; 17: needs JavaScript to run; 1: the page can't be recorded |
| flexbox | 722 | 722 | 100.0% |  |
| float | 63 | 63 | 100.0% |  |
| grid | 726 | 726 | 100.0% | 1: Chrome fails it too; 3: form controls, which only a web page has; 2: needs JavaScript to run; 2: the page can't be recorded |
| grid_lanes | 118 | 119 | 99.1% |  |
| movement | 53,980 | 53,980 | 100.0% | 3318: Chrome fails it too; 28: not a moment: the reading suite has it |
| names | 764 | 764 | 100.0% | 36: Chromium's own, which no stylesheet can use; 3: written in @page, for printing; 33: written in an at-rule, such as @font-face |
| pictures-css | 4,589 | 21,032 | 21.8% | 421: for printing; 562: forms, frames or video; 2: names no reference here: judged only against Chrome's picture, which --record takes; 4359: needs JavaScript; 76: needs a web page's own address |
| pictures-smil | 73 | 74 | 98.6% | 6: holds more than SVG; 24: needs JavaScript |
| pictures-svg | 646 | 753 | 85.7% | 86: animated, scored with the animations; 220: holds more than SVG; 1076: needs JavaScript |
| reading | 29,342 (8 of them extras of ours) | 29,342 | 100.0% | 1467: Chrome fails it too; 16129: not played yet: computed; 3: not reading: the movement suite's |
| text-bidi | 582,553 | 582,553 | 100.0% |  |
| text-bidi-java8 | 582,553 | 582,553 | 100.0% |  |
| text-characters | 853 | 853 | 100.0% |  |
| text-characters-layout | 853 | 853 | 100.0% |  |
| text-characters-layout-java8 | 853 | 853 | 100.0% |  |
| text-lines | 19,346 | 19,346 | 100.0% |  |
| text-lines-java8 | 19,346 | 19,346 | 100.0% |  |
| text-words | 1,944 | 1,944 | 100.0% |  |
| webanimations | 5,420 (6 of them extras of ours) | 5,420 | 100.0% | 371: Chrome fails it too; 36: Chrome has no such property; 1: Chrome's Ahem font is not one of ours; 1: Java has no cancel event, only finished(), which the web rejects at once; 2: Java has no prototype to list an interface's members from; 4: Java has no realms or documents in frames; 1: Java's signals are heard as the call is made; 65: Java's types can't express it; 2: NaN is how auto is said here; 6: a Java TimelineTrigger is one range, given at construction; 1: a move within the document keeps the element's animations here, as moveBefore() does; 7: a pseudo-element with no content is never made here; 2: a pseudo-element with no content is not made; 1: a pseudo-element's list takes no subtree; 12: a value CSS refuses throws here; 9: an effect here always has a target; 11: an effect here animates ::before, ::after and ::marker; 3: events carry no animation object: getAnimations() and transitionProperty() give it; 1: it moves an element into an iframe; 1: keyframe values come back as written; 1: math is kept worked out, not as written; 2: nothing here is a visited link; 4: there are no frames within a document here; 1: there is no <legend> element; 2: there is no default font size for each font family; 4: there is no document without a window here; 2: there is no event object here: the signal gives the Animation |

Recorded again: `grid_lanes`, whose score isn't comparable with its earlier one.
