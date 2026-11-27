# `serialization` — style values as data

> Loads itself: Claude Code reads this file the first time an agent reads any file in this folder or below.

- **`serialization/style/`** only: `StyleValueCodecs` and `InlineStyleCodec`, what a `.cgui` file's inline styles are
  written with.
- **The engine under it is CrystalGraphics'** (`com.crystalgraphics.serialization`): `CgCodec`, `CgDynamicOps`,
  `CgCodecs`, `CgPlainOps`, `CgStateMap`, `CgContentHash`, `CgBinaryFormat`. A codec is written once, there, and serves
  files, NBT and the wire alike; nothing here writes a second one.
- What crosses between a server and its clients is CrystalGraphics' networking (`docs/NETWORKING.md` there): an
  application's state is a networked object's fields, read on the client through a `Replica`.
