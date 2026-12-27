; java/folds.scm
;
; Vendored from nvim-treesitter, Apache License 2.0.
;   https://github.com/nvim-treesitter/nvim-treesitter/blob/master/queries/java/folds.scm
;
; MODIFICATIONS: the upstream files are split across an `; inherits:` chain that this engine does not
; implement -- there is no query-inheritance mechanism here, and adding one to read six files would be
; machinery for a feature nobody asked for. The chain is therefore RESOLVED AT VENDORING TIME by
; concatenating the inherited files ahead of the language's own, in inheritance order, which is exactly
; what nvim-treesitter's loader does at runtime.
;
; The patterns themselves are ours: what IntelliJ folds in a Java file, and nothing else, so a field
; written over several lines and a file's only class have no arrow.
;
; See THIRD-PARTY.md.

; Methods, lambdas and every block of statements
[
  (block)
  (constructor_body)
  (switch_block)
  (module_body)
] @fold

; A class inside another, inside a method, or beside another in the file: never the only one
(class_body (_ body: [(class_body) (interface_body) (enum_body) (annotation_type_body)] @fold))
(interface_body (_ body: [(class_body) (interface_body) (enum_body) (annotation_type_body)] @fold))
(enum_body_declarations (_ body: [(class_body) (interface_body) (enum_body) (annotation_type_body)] @fold))
(annotation_type_body (_ body: [(class_body) (interface_body) (enum_body) (annotation_type_body)] @fold))
(block (_ body: [(class_body) (interface_body) (enum_body) (annotation_type_body)] @fold))
(program (_ body: [(class_body) (interface_body) (enum_body) (annotation_type_body)]) (_ body: [(class_body) (interface_body) (enum_body) (annotation_type_body)] @fold))
(program (_ body: [(class_body) (interface_body) (enum_body) (annotation_type_body)] @fold) (_ body: [(class_body) (interface_body) (enum_body) (annotation_type_body)]))

; An anonymous class, and an enum constant's own
(object_creation_expression (class_body) @fold)
(enum_constant body: (class_body) @fold)

(record_declaration parameters: (formal_parameters) @fold)
(annotation_argument_list) @fold
(block_comment) @fold
(string_literal) @fold

(import_declaration) @fold.run
(line_comment) @fold.lines
