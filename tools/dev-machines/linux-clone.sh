#!/usr/bin/env bash
# Clones a Windows worktree and its submodules onto WSL's own disk, at the commits it has checked out.
# Uncommitted work is not carried. Run again to bring the clone up to date.
#
#   bash linux-clone.sh /mnt/x/projects/CrystalGUI/.claude/worktrees/rhi [~/crystal]
set -euo pipefail
source_tree=${1:?the Windows worktree, as a /mnt path}
target=${2:-$HOME/crystal}
# Git cannot run inside a Windows worktree, whose .git names a path Linux lacks.
cd "$HOME"

# The git directory behind a checkout: a .git folder, or a .git file that may hold a Windows path.
git_dir() {
    if [ -d "$1/.git" ]; then echo "$1/.git"; return; fi
    local dir
    dir=$(sed -n 's/^gitdir: //p' "$1/.git" | tr -d '\r')
    if [[ $dir =~ ^([A-Za-z]):(.*)$ ]]; then
        # Git Bash reads X:/ as it is; only WSL needs it under /mnt.
        [ -d "/mnt/${BASH_REMATCH[1],,}" ] && dir="/mnt/${BASH_REMATCH[1],,}${BASH_REMATCH[2]//\\//}"
    else
        dir="$1/$dir"
    fi
    realpath "$dir"
}

trust() {
    git config --global --get-all safe.directory | grep -qxF "$1" || git config --global --add safe.directory "$1"
}

# Parents first: a submodule is cloned into its parent's checkout. docs is left out.
for path in . CrystalGraphics CrystalGraphics/natives gl-debug-harness taffy; do
    dir=$(git_dir "$source_tree/$path")
    # A linked worktree keeps its objects in the common directory.
    common=$dir
    [ -f "$dir/commondir" ] && common=$(realpath "$dir/$(tr -d '\r' < "$dir/commondir")")
    trust "$dir"
    trust "$common"
    commit=$(git --git-dir="$dir" rev-parse HEAD)
    into=$target
    [ "$path" = . ] || into=$target/$path
    if [ ! -e "$into/.git" ]; then
        git clone --no-checkout "$common" "$into"
    fi
    git -C "$into" fetch -q origin
    git -C "$into" fetch -q origin "$commit"
    git -C "$into" checkout -q --detach "$commit"
    echo "$path at $(git -C "$into" log --oneline -1)"
done
