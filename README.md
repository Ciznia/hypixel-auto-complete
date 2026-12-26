# Hypixel Auto Complete

A client-side [Fabric](https://fabricmc.net) mod that completes Hypixel SkyBlock
commands and their arguments, such as warp names and item names.

> [!NOTE]
> The project is being set up: there is no usable mod yet.

## Supported versions

The goal is to support every Minecraft version Hypixel supports for SkyBlock,
starting from 26.2.

## Principles

- It only adds suggestions: it never sends a command for you.
- If something fails, Minecraft's normal completion keeps working.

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
```

Each version in `minecraft-versions.json` has its own `client` commands. The
game test plays with the released jar, built for the oldest version. The `-auth`
ones log in through [DevAuth](https://github.com/DJtheRedstoner/DevAuth), which
keeps your login tokens unencrypted in `~/.config/devauth`: never share that
folder.

With [direnv](https://direnv.net), `direnv allow` loads the same shell when you
enter the folder.

Commit messages follow
[Conventional Commits](https://www.conventionalcommits.org); a git hook checks
them.

## License

[MIT](LICENSE)

Not affiliated with or endorsed by Hypixel or Mojang.
