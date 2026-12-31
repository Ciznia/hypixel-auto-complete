#!/usr/bin/env bash
# Opens the pull request that updates items.json, or updates the one already open.
# Takes the file with the figures of check-auctions, empty when they could not be downloaded.
set -euo pipefail

figures=$1
catalogue=src/main/resources/io/github/ciznia/hypixelautocomplete/completion/items.json
branch=feat/update-items
title="feat: update the list of items"
bot="41898282+github-actions[bot]@users.noreply.github.com"

if git diff --quiet -- "$catalogue"; then
  echo "The list of items has not changed."
  exit
fi

work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT

open=$(gh pr list --head "$branch" --base main --state open --json number --jq '.[0].number // empty')
if [ -n "$open" ]; then
  if git diff --quiet "origin/$branch" -- "$catalogue"; then
    echo "Pull request $open already has this list."
    exit
  fi
  # Replacing the branch would lose what someone added to it, such as a new sack-items.txt
  if git log --format=%ae "origin/main..origin/$branch" | grep --invert-match --line-regexp --fixed-strings "$bot" > /dev/null; then
    echo "::error title=The pull request has other commits::Merge or close pull request $open, then run this workflow again: updating it now would remove the commits people added to it."
    exit 1
  fi
fi

git show "HEAD:$catalogue" > "$work/before.json"
python3 -I .github/describe-items.py "$work/before.json" "$catalogue" "$figures" > "$work/body.md"

git switch --quiet --force-create "$branch"
git -c user.name="github-actions[bot]" -c user.email="$bot" commit --quiet --message "$title" -- "$catalogue"
git push --quiet --force origin "$branch"

if [ -n "$open" ]; then
  gh pr edit "$open" --body-file "$work/body.md"
else
  gh pr create --base main --head "$branch" --title "$title" --body-file "$work/body.md"
fi
