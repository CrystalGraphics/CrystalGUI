(tag_name) @tag
(erroneous_end_tag_name) @tag.error
(doctype) @tag.entity
(attribute_name) @tag.attribute
[
  (attribute_value)
  (quoted_attribute_value)
] @string.attribute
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
