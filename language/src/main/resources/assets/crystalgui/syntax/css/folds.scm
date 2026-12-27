; css/folds.scm
;
; Vendored from nvim-treesitter, Apache License 2.0.
;   https://github.com/nvim-treesitter/nvim-treesitter/blob/master/queries/css/folds.scm
;
; MODIFICATIONS: the upstream files are split across an `; inherits:` chain that this engine does not
; implement -- there is no query-inheritance mechanism here, and adding one to read six files would be
; machinery for a feature nobody asked for. The chain is therefore RESOLVED AT VENDORING TIME by
; concatenating the inherited files ahead of the language's own, in inheritance order, which is exactly
; what nvim-treesitter's loader does at runtime.
;
; The patterns themselves are ours: each block from its own bracket, as IntelliJ has them, so a
; rule whose selectors take several lines folds at the last of them.
;
; See THIRD-PARTY.md.

[
  (block)
  (keyframe_block_list)
  (comment)
] @fold

(import_statement) @fold.run
