; css/highlights.scm
;
; Vendored from nvim-treesitter, Apache License 2.0.
;   https://github.com/nvim-treesitter/nvim-treesitter/blob/main/runtime/queries/css/highlights.scm
;
; Not the grammar author's file, as the other languages' are: that one calls a class, an id and a property
; all a property, leaves a value's words out, and gives `slider` in `slider::part(thumb)` its part's capture.
;
; MODIFICATIONS: what a selector, a value and an at-rule are called, so a scheme can give CSS colours of its
; own; a selector's `#`, `.`, `:` and `::` and a colour's `#` go with their names; a part's or a state's name in
; brackets, a value's words and `!important`'s value are added; the spelling captures are gone.
;
; See THIRD-PARTY.md.

(comment) @comment

[
  "#"
  ","
  "."
  ":"
  "::"
  ";"
] @punctuation.delimiter

[
  "{"
  ")"
  "("
  "}"
  "["
  "]"
] @punctuation.bracket

[
  "~"
  ">"
  "+"
  "-"
  "*"
  "/"
  "="
  "^="
  "|="
  "~="
  "$="
  "*="
] @operator

; At-rules

[
  "@media"
  "@charset"
  "@namespace"
  "@supports"
  "@keyframes"
  "@import"
  "@scope"
  (at_keyword)
  (to)
  (from)
] @atrule

[
  "and"
  "or"
  "not"
  "only"
] @atrule.operator

(keyword_query) @value

(keyframes_name) @value.variable

(namespace_name) @module

; Selectors

[
  (tag_name)
  (nesting_selector)
  (universal_selector)
] @selector.tag

(class_selector
  "."
  (class_name) @selector)

(id_selector
  (id_name) @selector)

(class_selector "." @selector.mark)

(id_selector "#" @selector.mark)

(pseudo_class_selector
  ":" @selector.mark
  (class_name) @selector.pseudo)

(pseudo_element_selector
  "::" @selector.mark
  (tag_name) @selector.pseudo)

(pseudo_element_selector
  (arguments (tag_name) @selector.part))

(attribute_name) @tag.attribute

; Declarations

[
  (property_name)
  (feature_name)
] @property.name

(function_name) @value.function

(important) @value.important

(plain_value) @value

(attribute_selector
  (plain_value) @string.value)

((plain_value) @value.variable
  (#match? @value.variable "^--"))

(string_value) @string.value

(escape_sequence) @string.escape.value

(color_value) @value.color

(color_value "#" @value.color)

[
  (integer_value)
  (float_value)
] @value.number

; Inside its number
(unit) @value.unit
