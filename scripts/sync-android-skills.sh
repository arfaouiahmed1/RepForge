#!/usr/bin/env bash
# Copy the skills listed in .agents/android-skills.txt into .agents/skills (tracked, read by
# Antigravity and others) and .claude/skills (ignored, read by Claude Code).
set -euo pipefail

cd "$(dirname "$0")/.."
list=.agents/android-skills.txt
mapfile -t entries < <(grep -vE '^(#|[[:space:]]*$)' "$list" | tr -d '\r')
commit=${entries[0]}

tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
curl --fail --silent --show-error --location --output "$tmp/skills.tar.gz" \
  "https://github.com/android/skills/archive/${commit}.tar.gz"
tar --extract --gzip --file "$tmp/skills.tar.gz" --directory "$tmp"
upstream="$tmp/skills-${commit}"

for path in "${entries[@]:1}"; do
  name=${path##*/}
  [[ -f "$upstream/$path/SKILL.md" ]] || { echo "no skill at $path" >&2; exit 1; }
  for target in .agents/skills .claude/skills; do
    mkdir -p "$target"
    rm -rf "${target:?}/$name"
    cp -R "$upstream/$path" "$target/$name"
  done
  cp "$upstream/LICENSE.txt" ".agents/skills/$name/LICENSE.txt" 2>/dev/null ||
    cp "$upstream/LICENSE" ".agents/skills/$name/LICENSE.txt"
  echo "synced $name"
done
