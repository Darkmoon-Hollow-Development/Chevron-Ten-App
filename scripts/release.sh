#!/usr/bin/env bash
# Prepares a new release: bumps the version, commits and tags it. You push it afterwards.
# Usage: scripts/release.sh 1.0.1   (add a "## [1.0.1]" section to CHANGELOG.md first)
set -euo pipefail
cd "$(dirname "$0")/.."
V="${1:?Use: scripts/release.sh 1.0.1}"
[[ "$V" =~ ^[0-9]+\.[0-9]+\.[0-9]+$ ]] || { echo "Use a version like 1.0.1"; exit 1; }
grep -q "^## \[$V\]" CHANGELOG.md || { echo "CHANGELOG.md has no '## [$V]' section yet."; exit 1; }
[ -z "$(git status --porcelain -- . ':!CHANGELOG.md')" ] || { echo "Commit your other changes first."; exit 1; }
git rev-parse -q --verify "refs/tags/v$V" >/dev/null && { echo "Tag v$V already exists."; exit 1; }
CODE=$(( $(grep '^VERSION_CODE=' version.properties | cut -d= -f2 | tr -d '\r') + 1 ))
sed -i.bak -e "s/^VERSION_NAME=.*/VERSION_NAME=$V/" -e "s/^VERSION_CODE=.*/VERSION_CODE=$CODE/" version.properties && rm -f version.properties.bak
git add version.properties CHANGELOG.md
git commit -m "Release v$V"
git tag -a "v$V" -m "Chevron Ten app v$V"
echo "Ready: v$V (version code $CODE). Push it with: git push origin main --follow-tags"
