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

def is_pet: .nbttag | contains("petInfo:");

# Every book has the same name, and tells its enchantment in its lore. Pets have their level before their name, and runes a symbol.
def repo_name:
  if is_book and .lore[0:2] == ["§8Combinable in Anvil", ""] then .lore[2] | plain
  else .displayname | plain | sub("^\\[Lvl [^]]+\\] "; "") | ltrimstr("◆ ")
  end;

# Hypixel writes DarkWolf for the Dark Wolf Skin
def hypixel_name:
  if .id | startswith("PET_SKIN_") then (.name | plain | gsub("(?<end>[a-z])(?<start>[A-Z])"; "\(.end) \(.start)")) + " Skin"
  else .name | plain
  end;

def is_soulbound: any(.lore[]; contains("Soulbound"));

def is_craftable: has("recipe") or any(.recipes[]?; .type == "crafting");

# What players auction although Hypixel's list misses it. The lore of an item ends with its rarity and its kind, unlike that
# of creatures, characters, currencies and shards. Blocks nobody can hold, like water, have nothing else in their lore.
def is_unlisted_auction:
  [.lore[] | plain | select(. != "")] as $lines
  | ($lines | last // "" | test("^(VERY )?(COMMON|UNCOMMON|RARE|EPIC|LEGENDARY|MYTHIC|DIVINE|ULTIMATE|SPECIAL)( [A-Z ]+)?$") and (endswith("CREATURE") | not))
    and (($lines | length) > 1 or is_craftable)
    and (is_book | not);

# More names in the auction house. A sold item keeps the name it had, so an old name stays there beside the new one.
# Others change their name when they are upgraded.
def other_auction_names: {
  DANTE_RING: ["Dante Ring"],
  # The journals of the dungeons. Several have a part or volume number, which is left out, as /ahs also finds the start of a name.
  DUNGEON_LORE_PAPER: [
    "Aftermath", "Grim Adversity", "Karylle's Diary", "Memories", "Murderer", "Necron's Dilemma", "The Apprentice",
    "The Expedition", "The Eye", "The Father", "The Follower", "The Orb", "The Study", "The Walls", "The Watcher",
    "Uncanny Remains", "Until we meet again"
  ],
  EMERALD_ARMOR_HELMET: ["Emerald Armor Helmet"],
  EMERALD_ARMOR_CHESTPLATE: ["Emerald Armor Chestplate"],
  EMERALD_ARMOR_LEGGINGS: ["Emerald Armor Leggings"],
  EMERALD_ARMOR_BOOTS: ["Emerald Armor Boots"],
  GOLEM: ["Golem"],
  INFINITE_SPIRIT_LEAP: ["Infinileap"],
  PUFFERFISH_HAT: ["Pufferfish Hat"],
  PULSE_RING: ["Pulse Artifact", "Pulse Relic", "Pulse Heirloom"],
  THUNDER_IN_A_BOTTLE_EMPTY: ["Thunder in a Bottle"]
}[.] // [];

# These stand for all the pets, runes and shards, which have their own names
def is_placeholder: IN("PET", "RUNE", "UNIQUE_RUNE", "ATTRIBUTE_SHARD");

# Hypixel keeps products it no longer sells, and /bz does not find them. Nobody can order or trade those.
def is_traded: .quick_status | any(.buyOrders, .sellOrders, .buyMovingWeek, .sellMovingWeek; . > 0);

# NotEnoughUpdates writes INK_SACK-4 for INK_SACK:4, POWER;1 for ENCHANTMENT_POWER_1, and lists its other names in $stocks
($stocks[0] | INDEX(.id) | map_values(.stock)) as $stock_ids
| def hypixel_id: $stock_ids[.] // sub("-(?<variant>[0-9]+)$"; ":\(.variant)");

[$hypixel[0].items[] | {id, name: hypixel_name}] as $listed
| [
    $repo[]
    | {
        id: (if is_book and (.internalname | contains(";")) then "ENCHANTMENT_" + (.internalname | sub(";"; "_")) else .internalname | hypixel_id end),
        name: ([repo_name] | first),
        craft: is_craftable,
        soulbound: is_soulbound,
        unlisted_auction: is_unlisted_auction
      }
  ] as $described

# Hypixel's own names win
| (($described | INDEX(.id)) + ($listed | INDEX(.id)) | map_values(.name // "")) as $names

| ($listed | INDEX(.id) | map_values(true)) as $is_listed

# NotEnoughUpdates copies names from the game, so it is right when Hypixel has another one, and not only a part of it
| ($described | INDEX(.id) | map_values(.name)) as $described_names
| def auction_names:
    $names[.] as $name
    | [$described_names[.] // $name | if ascii_downcase | contains($name | ascii_downcase) then $name else . end]
    + (sub(";[0-9]+$"; "") | other_auction_names)
    + (if test("^GREAT_SPOOK_(HELMET|CHESTPLATE|LEGGINGS|BOOTS|NECKLACE|CLOAK|BELT|GLOVES)$") then [$name | sub("^Great"; "Greater")] else [] end)
    # Gunpowder makes a splash potion, with the same ID
    + (if startswith("POTION_") and ($name | test("[IVX] Potion$")) then [$name | sub("Potion$"; "Splash Potion")] else [] end);
  .

| {
    sack: [$sacks[0].sacks[].contents[] | hypixel_id],
    bazaar: [$bazaar[0].products | to_entries[] | select(.value | is_traded).key],
    craft: [$described[] | select(.craft).id],
    # Hypixel tells what can't be auctioned, not what can. What the bazaar sells is not in the auction house.
    auction: (
      [
        ($hypixel[0].items[] | select((.soulbound or .can_auction == false or .can_trade == false or (.id | is_placeholder)) | not).id),
        ($described[] | select(.unlisted_auction).id | select($is_listed[.] | not))
      ]
      - [$described[] | select(.soulbound).id]
      - [$bazaar[0].products | to_entries[] | select(.value | is_traded).key]
    )
  }
| map_values(INDEX(.)) as $uses

| [$listed[].id, ($uses[] | keys[])] | unique
| map({id: ., name: ($names[.] // ""), in: [. as $id | $uses | keys_unsorted[] | select($uses[.] | has($id))]})

# One more line for each other name in the auction house. The first one keeps the uses that name is for.
| map(
    if (.in | index("auction") | not) or .name == "" then .
    else
      (.id | auction_names) as $sold_as
      | (if .name | IN($sold_as[]) then . else .in -= ["auction"] | select(.in != []) end),
        {id, name: ($sold_as - [.name])[], in: ["auction"]}
    end
  )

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
