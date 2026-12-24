{
  description = "Dev environment for hypixel-auto-complete";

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

    # Hands every output the same pkgs and git hooks
    eachSystem = f:
      lib.genAttrs ["x86_64-linux"] (system: let
        pkgs = nixpkgs.legacyPackages.${system};
      in
        f {
          inherit pkgs;
          gitHooks = import ./git-hooks.nix {inherit lib pkgs git-hooks;};
        });
  in {
    checks = eachSystem ({gitHooks, ...}: {
      git-hooks = gitHooks;
    });

    devShells = eachSystem ({
      pkgs,
      gitHooks,
    }: {
      default = import ./devshell.nix {inherit pkgs gitHooks;};
    });

    formatter = eachSystem ({pkgs, ...}: pkgs.alejandra);
  };
}
