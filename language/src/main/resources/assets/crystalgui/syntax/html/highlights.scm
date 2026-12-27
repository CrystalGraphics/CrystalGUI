(tag_name) @tag
(erroneous_end_tag_name) @tag.error
(doctype) @tag.entity
(attribute_name) @tag.attribute
[
  (attribute_value)
  (quoted_attribute_value)
] @string.attribute

; An attribute that holds a colour, for its swatch
((attribute
  (attribute_name) @tag.attribute
  [
    (attribute_value) @string.attribute.color
    (quoted_attribute_value (attribute_value) @string.attribute.color)
  ])
 (#match? @tag.attribute "^(fill|stroke|color|stop-color|flood-color|lighting-color|bgcolor)$"))

(entity) @tag.entity
(text) @markup
(comment) @comment

[
  "<"
  ">"
  "</"
  "/>"
  "="
] @tag.mark
