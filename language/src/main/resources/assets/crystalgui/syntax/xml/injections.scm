; An SVG's own styles and scripts, bare or in a CDATA section

((element
  (STag (Name) @_name)
  (content [
    (CharData) @injection.content
    (CDSect (CData) @injection.content)
  ]))
 (#match? @_name "^(svg:)?style$")
 (#set! injection.language "css"))

((element
  (STag (Name) @_name)
  (content [
    (CharData) @injection.content
    (CDSect (CData) @injection.content)
  ]))
 (#match? @_name "^(svg:)?script$")
 (#set! injection.language "javascript"))
