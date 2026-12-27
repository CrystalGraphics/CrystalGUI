; glsl/folds.scm
;
; Vendored from nvim-treesitter, Apache License 2.0.
;   https://github.com/nvim-treesitter/nvim-treesitter/blob/master/queries/c/folds.scm
;
; MODIFICATIONS: the upstream files are split across an `; inherits:` chain that this engine does not
; implement -- there is no query-inheritance mechanism here, and adding one to read six files would be
; machinery for a feature nobody asked for. The chain is therefore RESOLVED AT VENDORING TIME by
; concatenating the inherited files ahead of the language's own, in inheritance order, which is exactly
; what nvim-treesitter's loader does at runtime.
;
; The patterns themselves are ours: blocks from their own bracket, so an `if` and its `else` fold
; apart.
;
; See THIRD-PARTY.md.

[
  (compound_statement)
  (field_declaration_list)
  (enumerator_list)
  (initializer_list)
  (preproc_if)
  (preproc_ifdef)
  (preproc_function_def)
] @fold

(preproc_include) @fold.run
(comment) @fold
(comment) @fold.lines
