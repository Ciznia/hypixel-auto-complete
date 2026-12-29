# Builds the item catalogue. The variables are the downloaded files, each in an array:
# $hypixel, $bazaar, $sacks and $stocks hold one document, $repo one per item.

# Without colour codes, which are written §a or %%green%%
def plain: gsub("§.|%%[a-z_]+%%"; "") | gsub("\\s+"; " ") | ltrimstr(" ") | rtrimstr(" ");

# One item per line, so that a change shows which items it touches
def line:
  "{\"id\": \(.id | tojson), \"name\": \(.name | tojson)"
  + (if .in == [] then "" else ", \"in\": [\(.in | map(tojson) | join(", "))]" end)
  + "}";

def is_book: .displayname | plain == "Enchanted Book";

# Every book has the same name, and pets have a placeholder for their level. A book tells its enchantment in its lore.
def repo_name:
  if is_book and .lore[0:2] == ["§8Combinable in Anvil", ""] then .lore[2] | plain
  else .displayname | plain | select(contains("{") | not)
  end;

def is_craftable: has("recipe") or any(.recipes[]?; .type == "crafting");

# Hypixel keeps products it no longer sells, and /bz does not find them. Nobody can order or trade those.
def is_traded: .quick_status | any(.buyOrders, .sellOrders, .buyMovingWeek, .sellMovingWeek; . > 0);

# NotEnoughUpdates writes INK_SACK-4 for INK_SACK:4, POWER;1 for ENCHANTMENT_POWER_1, and lists its other names in $stocks
($stocks[0] | INDEX(.id) | map_values(.stock)) as $stock_ids
| def hypixel_id: $stock_ids[.] // sub("-(?<variant>[0-9]+)$"; ":\(.variant)");

[$hypixel[0].items[] | {id, name: (.name | plain)}] as $listed
| [
    $repo[]
    | {
        id: (if is_book and (.internalname | contains(";")) then "ENCHANTMENT_" + (.internalname | sub(";"; "_")) else .internalname | hypixel_id end),
        name: ([repo_name] | first),
        craft: is_craftable
      }
  ] as $described

# Hypixel's own names win
| (($described | INDEX(.id)) + ($listed | INDEX(.id)) | map_values(.name // "")) as $names

| {
    sack: [$sacks[0].sacks[].contents[] | hypixel_id],
    bazaar: [$bazaar[0].products | to_entries[] | select(.value | is_traded).key],
    craft: [$described[] | select(.craft).id]
  }
| map_values(INDEX(.)) as $uses

| [$listed[].id, ($uses[] | keys[])] | unique
| map({id: ., name: ($names[.] // ""), in: [. as $id | $uses | keys_unsorted[] | select($uses[.] | has($id))]})

| (map(select(.name == "")) | "Left out, as they have no name: \(length)\n" + (map("  \(.id) (\(.in | join(", ")))\n") | add // "") | stderr | empty),
  "{",
  "  \"sources\": [",
  "    {\"url\": \"https://api.hypixel.net\", \"for\": \"names, IDs and the bazaar\"},",
  "    {\"url\": \"https://github.com/NotEnoughUpdates/NotEnoughUpdates-REPO\", \"for\": \"sacks, recipes and missing names\", \"copyright\": \"Copyright (c) 2020 Moulberry\", \"license\": \"MIT\"}",
  "  ],",
  "  \"items\": [",
  (map(select(.name != "") | "    " + line) | join(",\n")),
  "  ]",
  "}"
