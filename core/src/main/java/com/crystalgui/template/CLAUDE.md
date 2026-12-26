# `template` — the `.cgui` format

> Loads itself: Claude Code reads this file the first time an agent reads any file in this folder or below.

> **Full reference: `dev-docs/CGUI_SERVER_AND_SERIALIZATION.md`** (documents and the format).

A `.cgui` file is a tree written as data: `UiTemplate` reads and writes it, `TemplateBinder` binds what it names, and
`template/mirror/` is the codec under both.

- **`mirror/`**: `NodeMirror`, the per-tree codec seam; `UIElementMirror` over `UIElement`; `DocumentExtras`, a
  document's keys beside its tree (its sheets, its script). Five importers read them: the UI builder's `ShownTree`,
  `BuilderEdit` and `UiBuilderDocument`, `TemplateValidation` and `UiTemplate`, and an application's pages
  (`DocumentPage`, `PageValidator`).
- **A description is content-addressed.** `UIElementMirror`'s output is byte-identical for the same tree: field order is
  fixed, maps keep insertion order, an absent optional is omitted rather than written null. A file's hash is its
  identity, which a server's mount and a page's live reload both rely on.
- **It encodes** `{ tag, id?, class[]?, style{}?, flags?, focus?, state{}?, children[]? }`, skips shadow parts (a
  widget's constructor rebuilds them), and **throws on an unknown tag**: a file never decodes into something else.
- **Nothing here needs a font or a GL context**: a dedicated server reads and validates a file it never draws.
