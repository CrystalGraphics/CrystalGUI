# Taking pictures

**Give `studio.py take` every page you need in ONE command. Never loop it, and never call it once per page.** One take
shares one game and batches its shots, so it gets through thousands of shots in 20 minutes or less. A loop restarts the
game for every page: 62 pages that way took hours.

```bash
python tools/studio/studio.py take css/core css/introduction css/reference   # whole folders
python tools/studio/studio.py take css/core/07-... css/reference/text/fonts  # or a list of pages

for p in $pages; do python tools/studio/studio.py take $p; done              # NEVER
```

A retake after an engine or font change is the same: one command with all the affected pages. If some shots fail, fix
them and take those pages again, together.

Everything else is in [README.md](README.md). Read it before changing a shot list or the studio.
