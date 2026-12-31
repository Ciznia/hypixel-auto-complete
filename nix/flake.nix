{
  description = "Hypixel SkyBlock command completion mod";

  inputs = {
    nixpkgs.url = "github:NixOS/nixpkgs/nixos-26.11";
    git-hooks = {
      url = "github:cachix/git-hooks.nix";
      inputs.nixpkgs.follows = "nixpkgs";
    };
  };

  outputs = {
    nixpkgs,
    git-hooks,
    ...
  }: let
    inherit (nixpkgs) lib;

    minecraftVersions = lib.attrNames (lib.importJSON ../minecraft-versions.json);

    # Hands every output the same pkgs, toolchain and git hooks
    eachSystem = f:
      lib.genAttrs ["x86_64-linux"] (system: let
        pkgs = nixpkgs.legacyPackages.${system};
        # Minecraft 26.x runs on Java 25, and Gradle on the same JDK as the mod
        jdk = pkgs.jdk25;
      in
        f {
          inherit pkgs jdk;
          gradle = pkgs.gradle_9.override {java = jdk;};
          gitHooks = import ./git-hooks.nix {inherit lib pkgs git-hooks;};
        });

    packageFor = {
      pkgs,
      jdk,
      gradle,
      ...
    }:
      import ./package.nix {inherit lib pkgs jdk gradle;};
  in {
    packages = eachSystem (args: {default = packageFor args;});

    # For each version, 26_2 and so on (a dot would need quoting):
    # client-26_2       the game with the mod
    # client-26_2-auth  the same, logged in through DevAuth
    # client-26_2-test  the game test, without a window
    apps = eachSystem ({
        pkgs,
        jdk,
        gradle,
        ...
      } @ args: let
        app = drv: {
          type = "app";
          program = lib.getExe drv;
        };
        package = packageFor args;

        appsFor = version: let
          suffix = lib.replaceStrings ["."] ["_"] version;
          client = name: auth: import ./client.nix {inherit lib pkgs jdk gradle name version auth;};
        in {
          "client-${suffix}" = app (client "client-${suffix}" false);
          "client-${suffix}-auth" = app (client "client-${suffix}-auth" true);
          "client-${suffix}-test" = app (import ./client-test.nix {
            inherit lib pkgs jdk gradle version package;
            name = "client-${suffix}-test";
          });
        };
      in
        lib.mergeAttrsList (map appsFor minecraftVersions)
        // {
          # Rewrites nix/deps.json; needed after any dependency or Minecraft version change
          update-deps = app (pkgs.writeShellApplication {
            name = "update-deps";
            runtimeInputs = [pkgs.git];
            text = ''
              cd "$(git rev-parse --show-toplevel)"
              exec ${package.mitmCache.updateScript}
            '';
          });
          # Downloads the item catalogue again; needs the network, so it is not a check
          update-items = app (pkgs.writeShellApplication {
            name = "update-items";
            runtimeInputs = [pkgs.curl pkgs.findutils pkgs.git pkgs.gnutar pkgs.gzip pkgs.jq];
            runtimeEnv.PROGRAM = ./update-items.jq;
            text = lib.readFile ./update-items.sh;
          });
          # Compares the catalogue with the auctions running now, so its result changes without us: not a check either
          check-auctions = app (pkgs.writeShellApplication {
            name = "check-auctions";
            runtimeInputs = [pkgs.git pkgs.python3];
            text = ''
              cd "$(git rev-parse --show-toplevel)"
              exec python3 -I ${./check-auctions.py} "$@"
            '';
          });
        });

    checks = eachSystem ({gitHooks, ...} @ args: {
      git-hooks = gitHooks;
      # Also runs the unit tests
      package = packageFor args;
    });

    devShells = eachSystem ({
      pkgs,
      jdk,
      gradle,
      gitHooks,
    }: {
      default = import ./devshell.nix {inherit pkgs jdk gradle gitHooks;};
    });

    formatter = eachSystem ({pkgs, ...}: pkgs.alejandra);
  };
}
