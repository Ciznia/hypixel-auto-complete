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
      in {
        # Rewrites nix/deps.json; needed after any dependency or Minecraft version change
        update-deps = app (pkgs.writeShellApplication {
          name = "update-deps";
          runtimeInputs = [pkgs.git];
          text = ''
            cd "$(git rev-parse --show-toplevel)"
            exec ${package.mitmCache.updateScript}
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
