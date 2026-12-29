cd "$(git rev-parse --show-toplevel)"
catalogue=src/main/resources/io/github/ciznia/hypixelautocomplete/completion/items.json

# Nothing is written in the repository before everything is downloaded and checked
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
mkdir "$work/repo"

download() {
  echo "Downloading $1" >&2
  curl --fail --silent --show-error --location --compressed --retry 2 --max-time 300 --output "$2" "$1"
}

download https://api.hypixel.net/v2/resources/skyblock/items "$work/hypixel.json"
download https://api.hypixel.net/v2/skyblock/bazaar "$work/bazaar.json"
download https://github.com/NotEnoughUpdates/NotEnoughUpdates-REPO/archive/HEAD.tar.gz "$work/repo.tar.gz"
tar -xzf "$work/repo.tar.gz" -C "$work/repo" --strip-components=1
find "$work/repo/items" -name '*.json' -exec cat {} + > "$work/repo.json"

jq --null-input --raw-output \
  --slurpfile hypixel "$work/hypixel.json" \
  --slurpfile bazaar "$work/bazaar.json" \
  --slurpfile sacks "$work/repo/constants/sacks.json" \
  --slurpfile stocks "$work/repo/constants/bazaarstocks.json" \
  --slurpfile repo "$work/repo.json" \
  --from-file "$PROGRAM" > "$work/items.json"

count() {
  jq --compact-output '.items | {items: length, sack: 0, bazaar: 0, craft: 0} + (map(.in[]?) | group_by(.) | map({(first): length}) | add // {})' "$1"
}

new=$(count "$work/items.json")
if [ -e "$catalogue" ]; then
  old=$(count "$catalogue")
  # A download can succeed and still miss a part, while the game rarely removes items
  if ! jq --exit-status --null-input --argjson old "$old" --argjson new "$new" \
    'all($old | keys[]; ($new[.] // 0) >= 0.9 * $old[.])' > /dev/null; then
    echo "Too many items disappeared, so $catalogue was left as it is: $old before, $new now." >&2
    echo "If that is right, delete it and run this again." >&2
    exit 1
  fi
fi

mv "$work/items.json" "$catalogue"
echo "Wrote $catalogue: $new" >&2
