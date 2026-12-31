# Hypixel Auto Complete

A client-side [Fabric](https://fabricmc.net) mod that completes Hypixel SkyBlock
commands and their arguments, such as warp names and item names.

It needs [Fabric API](https://modrinth.com/mod/fabric-api) and
[Fabric Language Kotlin](https://modrinth.com/mod/fabric-language-kotlin).

> [!NOTE]
> The mod is in development: there is no release yet.

## Supported versions

The goal is to support every Minecraft version Hypixel supports for SkyBlock,
starting from 26.2.

## Completions

| Command                  | Completes                                                                                                                                        |
| ------------------------ | ------------------------------------------------------------------------------------------------------------------------------------------------ |
| `/warp`, `/warps`        | the places you can warp to, including those you have not unlocked yet; other names such as `dhub` appear once you type                           |
| `/gfs`, `/getfromsacks`  | the items that fit in the sacks, found by any word of their name or by their ID, then an amount, up to what fits in your inventory               |
| `/bz`, `/bazaar`         | the items traded on the bazaar, found by any word of their name or by their ID; a level can be typed as a number, `looting 7` for `looting vii`  |
| `/ahs`, `/auctionsearch` | the items players can sell in the auction house, pets included, found by any word of their name or by their ID; a level can be typed as a number |

Commands of other servers keep their own completions.

Each row can be turned off in the [settings](#settings), for example when
another mod completes these commands better. They then complete as if this mod
was not there.

## Principles

- It only adds suggestions: it never sends a command for you.
- If something fails, Minecraft's normal completion keeps working.

## Settings

`/autocomplete` opens the settings screen. With
[Mod Menu](https://modrinth.com/mod/modmenu), which is optional, you can also
open it from the mod list. Changes apply at once and are saved.

`/autocomplete loglevel <level>` changes the log level without opening the
screen. Without a level, it shows the current one. These commands stay on your
side: the server never sees them.

The settings are in `config/hypixel-auto-complete.json`, in your game folder:

| Setting     | Default | Turns on or off                                                  |
| ----------- | ------- | ---------------------------------------------------------------- |
| `enabled`   | `true`  | all the completions at once; the settings below keep their value |
| `warps`     | `true`  | the completions of `/warp` and `/warps`                          |
| `sackItems` | `true`  | the completions of `/gfs` and `/getfromsacks`                    |
| `bazaar`    | `true`  | the completions of `/bz` and `/bazaar`                           |
| `auctions`  | `true`  | the completions of `/ahs` and `/auctionsearch`                   |

`logLevel` sets what goes into the game's log, `logs/latest.log`. Each level
includes the ones above it:

| Level            | Logs                                                                                            |
| ---------------- | ----------------------------------------------------------------------------------------------- |
| `none` (default) | one line at startup, then only warnings and errors                                              |
| `completions`    | the completions shown while you type a command                                                  |
| `commands`       | every command the server knows, each time you join one, such as a lobby, the hub or your island |

What you type is never logged, only the command's name. Completions can contain
player names, so have a look before you share a log.

## Development

You need [Nix](https://nixos.org/download) with flakes enabled. The flake is in
`nix/`, so commands take its path:

```sh
nix develop ./nix                 # JDK, Gradle, linters and git hooks
nix flake check ./nix             # every check, including the tests
nix build ./nix                   # the mod jar, in result/
nix run ./nix#client-26_2         # Minecraft 26.2 with the mod
nix run ./nix#client-26_2-auth    # the same, logged in to your account
nix run ./nix#client-26_2-test    # play the game test, without a window
nix run ./nix#update-deps         # after changing a dependency
nix run ./nix#update-items        # download the list of items again
nix run ./nix#check-auctions      # how many current auctions the list covers
```

Each version in `minecraft-versions.json` has its own `client` commands. The
game test plays with the released jar, built for the oldest version. The `-auth`
ones log in through [DevAuth](https://github.com/DJtheRedstoner/DevAuth), which
keeps your login tokens unencrypted in `~/.config/devauth`: never share that
folder.

The list of items, `items.json`, says where each item can be used: `sack`,
`bazaar`, `craft` or `auction`. Its data comes from Hypixel's public API and
from
[NotEnoughUpdates](https://github.com/NotEnoughUpdates/NotEnoughUpdates-REPO)
(MIT). `update-items` reports the items it leaves out because neither names
them, and changes nothing when a download fails or misses many items. A
product of the bazaar that nobody trades is a leftover, so it does not count as
`bazaar`.

Hypixel only says what can't be auctioned, so `auction` is worked out: an item
counts unless it is soulbound, can't be auctioned or traded, or is sold on the
bazaar. Hypixel's list misses the pets, potions, dyes, runes, most skins and
some other items, so these come from NotEnoughUpdates, which describes an item
with its rarity at the end.

`/ahs` searches the names written on the auctions. When an item is sold under
another name than its usual one, it has one more line in `items.json`, only for
`auction`. `update-items.jq` lists the few such names that neither source knows.

`check-auctions` downloads the auctions running now and compares them with the
`items.json` of the current folder, without changing it. It prints two
percentages: the auctions whose title has any name the mod suggests, and the
stricter one, those whose title has a name of the very item sold. Then come the
items it misses most. It stops with an error if a download fails. With
`-- --minimum 99.5`, it also exits with code 3 when the stricter percentage is
lower.

Two GitHub workflows keep the list up to date. Both can also be started by hand
from the Actions tab:

- `Update items` runs `update-items` every Wednesday at 4:20, Paris time, as
  SkyBlock updates come out on Tuesdays. If the list changed, it opens a pull
  request that says what changed, or updates the one already open. It never
  merges. `CI` only starts on it once you choose "Approve workflows to run".
- `Auction check` runs `check-auctions` every day at 6:37, Paris time, and fails
  under 99.5 %. Its error says whether the list is too old or the download
  failed.

GitHub turns both off after 60 days without activity in the repository. The
Actions tab has a button to turn them on again.

With [direnv](https://direnv.net), `direnv allow` loads the same shell when you
enter the folder.

Commit messages follow
[Conventional Commits](https://www.conventionalcommits.org); a git hook checks
them.

## License

[MIT](LICENSE)

Not affiliated with or endorsed by Hypixel or Mojang.
