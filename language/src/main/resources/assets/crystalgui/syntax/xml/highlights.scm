;; XML declaration

"xml" @tag

[ "version" "encoding" "standalone" ] @tag.attribute

[
  (EncName)
  (VersionNum)
  "yes"
  "no"
] @string.attribute

;; Processing instructions

(PI) @embedded

(PI (PITarget) @tag)

;; Element declaration

(elementdecl
  "ELEMENT" @tag.declaration
  (Name) @tag)

(contentspec
  (_ (Name) @property))

"#PCDATA" @type.builtin

[ "EMPTY" "ANY" ] @string.special.symbol

[ "*" "?" "+" ] @operator

;; Entity declaration

(GEDecl
  "ENTITY" @tag.declaration
  (Name) @tag.entity)

(GEDecl (EntityValue) @string.attribute)

(NDataDecl
  "NDATA" @tag.declaration
  (Name) @label)

;; Parsed entity declaration

(PEDecl
  "ENTITY" @tag.declaration
  "%" @operator
  (Name) @tag.entity)

(PEDecl (EntityValue) @string.attribute)

;; Notation declaration

(NotationDecl
  "NOTATION" @tag.declaration
  (Name) @tag.entity)

(NotationDecl
  (ExternalID
    (SystemLiteral (URI) @string.attribute)))

;; Attlist declaration

(AttlistDecl
  "ATTLIST" @tag.declaration
  (Name) @tag)

(AttDef (Name) @tag.attribute)

(AttDef (Enumeration (Nmtoken) @string.attribute))

(DefaultDecl (AttValue) @string.attribute)

[
  (StringType)
  (TokenizedType)
] @type.builtin

(NotationType "NOTATION" @type.builtin)

[
  "#REQUIRED"
  "#IMPLIED"
  "#FIXED"
] @tag.declaration

;; Entities

[
  (EntityRef)
  (CharRef)
  (PEReference)
] @tag.entity

;; External references

[ "PUBLIC" "SYSTEM" ] @tag.declaration

(PubidLiteral) @string.attribute

(SystemLiteral (URI) @string.attribute)

;; Processing instructions

(XmlModelPI "xml-model" @tag)

(StyleSheetPI "xml-stylesheet" @tag)

(PseudoAtt (Name) @tag.attribute)

(PseudoAtt (PseudoAttValue) @string.attribute)

;; Doctype declaration

(doctypedecl "DOCTYPE" @tag.declaration)

(doctypedecl (Name) @tag.entity)

;; Tags

(STag (Name) @tag)

(ETag (Name) @tag)

(EmptyElemTag (Name) @tag)

;; Attributes

(Attribute (Name) @tag.attribute)

(Attribute (AttValue) @string.attribute)

; An attribute that holds a colour, for its swatch
((Attribute (Name) @tag.attribute (AttValue) @string.attribute.color)
 (#match? @tag.attribute "^(fill|stroke|color|stop-color|flood-color|lighting-color)$"))

;; Delimiters & punctuation

[
 "<?" "?>"
 "<!" "]]>"
 "<" ">"
 "</" "/>"
 "="
] @tag.mark

[ "(" ")" "[" "]" ] @punctuation.bracket

[ "\"" "'" ] @string.attribute

[ "," "|" ] @operator

;; Text

(CharData) @markup

(CDSect
  (CDStart) @tag.mark
  (CData) @markup
  "]]>" @tag.mark)

;; Misc

(Comment) @comment

(ERROR) @error
