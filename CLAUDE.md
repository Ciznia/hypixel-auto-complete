# Hypixel Auto Complete

A client-only Fabric mod that completes Hypixel SkyBlock commands. One jar,
built for the oldest version in `minecraft-versions.json`, runs on all of them.
`README.md` says what the mod does and lists the commands to build and run it.

## Rules

- **The mod never crashes the game.** Everything Minecraft calls goes through
  `guarded(...)`, whose fallback is Minecraft's own behaviour.
- It only adds suggestions. It never sends a command for the player.
- What players type is never logged, only the command's name: it can be a
  private message.
- Every completion can be turned off, and is on by default.
- Kotlin everywhere, except mixins, which are in Java. Keep mixins to one call
  into Kotlin code.
- The owner is new to Kotlin and Java: explain what is specific to them,
  briefly.
- Never read or print anything in `~/.config/devauth`: it holds login tokens in
  plain text. DevAuth is for development only and never goes into the jar.

## Add a completion

1. Put what it suggests in `completion/`, without any Minecraft class, so that
   unit tests can cover it. `Warps.kt` is the simplest example, `SackItems.kt`
   one with a second argument. A command that takes an item filters
   `ItemCatalogue` on a `Use`; `update-items` writes its file, so never edit
   that by hand.
2. Add it to `Feature`, with its commands. Its setting, its button on the
   settings screen and the hook on its commands all come from there.
3. Add its case to `complete` in `platform/CommandTree.kt`; the compiler asks
   for it. What it needs from the game goes in `platform/`, like `FreeSpace.kt`.
4. Declare its command in `HypixelLikeServer` and test it in a game test. A new
   game test class must also be listed in the `fabric.mod.json` of `gametest`.
5. Update the two tables in `README.md`: the completions and the settings.

## How Hypixel declares commands

- Every command has the same shape, `/x <param>`, where `param` is any text. The
  server only completes it with player names. `CommandTree` recognises this
  shape, so commands of other servers are left alone.
- The list is sent when joining a server, and differs between them: `/warp` is
  missing from lobbies. Follow that list instead of detecting SkyBlock.
- As it is only sent then, read settings when the player types, not when the
  list arrives. Otherwise a change needs a reconnection.
- To see the list, run `/autocomplete loglevel commands`, then join a server.
- Don't guess what a command accepts. Have it tried on Hypixel, and say what has
  not been.

## Other mods

SkyHanni answers for `/warp` and `/gfs` before our code is asked, and Firmament
can replace `/warp` after it. When our suggestions don't show up in a game with
other mods, check their settings first. A player can turn ours off instead.

## Tests

Run these from the worktree you are working in: `nix run` starts the code of the
current folder, whatever path the flake has.

```sh
nix develop ./nix --command ktlint -F "src/**/*.kt"
nix develop ./nix --command rumdl fmt README.md CLAUDE.md
nix develop ./nix --command gradle test compileGametestKotlin
nix flake check ./nix
nix run ./nix#client-26_2-test    # then 26_3 and 26_4_1
```

- **One heavy run at a time**: never two of Minecraft, Gradle or Nix builds in
  parallel, as the owner's laptop runs out of memory. Don't start a game test
  while the owner is playing, and don't edit a worktree while a run uses it.
- `git add` new files first: Nix only sees files git knows.
- Don't pass `--offline` to Nix: when a tool was garbage collected, it compiles
  everything from source.
- A game test acts like a player, with keys and clicks, and checks the real
  result: what the server receives, or what is drawn. If the owner had to check
  something by hand, write a test for it.
- Prove that a new test can fail: run it once against a deliberate bug, in a
  temporary copy of the repository, never in the worktree.
- Game tests share one settings file. `HypixelLikeServer.start` resets it.
- Screenshots and logs of a game test are in `build/run/clientTest`.

## Pull requests

- `main` only takes rebase merges of pull requests whose `CI` check passed.
- Commits are focused, each one passing the checks, and follow Conventional
  Commits. No attribution lines, in commits or pull requests.
- Link pull requests that build on each other with `gh stack link <numbers>`,
  bottom first. Setting the base branch is not enough.
- The description has a summary, evidence (before and after, what was tested and
  what was not) and the merge danger. It says what is true now, not how the work
  went, and has no player names.
