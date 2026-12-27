; javascript/folds.scm
;
; Vendored from nvim-treesitter, Apache License 2.0.
;   https://github.com/nvim-treesitter/nvim-treesitter/blob/master/queries/ecma/folds.scm, jsx/folds.scm
;
; MODIFICATIONS: the upstream files are split across an `; inherits:` chain that this engine does not
; implement -- there is no query-inheritance mechanism here, and adding one to read six files would be
; machinery for a feature nobody asked for. The chain is therefore RESOLVED AT VENDORING TIME by
; concatenating the inherited files ahead of the language's own, in inheritance order, which is exactly
; what nvim-treesitter's loader does at runtime.
;
; The patterns themselves are ours: blocks, objects and arrays from their own bracket, as IntelliJ
; has them, so an `if` and its `else` fold apart and a call's arguments don't fold.
;
; See THIRD-PARTY.md.

[
  (statement_block)
  (class_body)
  (switch_body)
  (object)
  (array)
  (template_string)
  (jsx_element)
] @fold

(import_statement) @fold.run
(comment) @fold
(comment) @fold.lines
