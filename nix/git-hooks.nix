{
  lib,
  pkgs,
  git-hooks,
}:
git-hooks.lib.${pkgs.stdenv.hostPlatform.system}.run {
  # The repository root, not just this folder
  src = ../.;

  hooks =
    {
      rumdl-fmt = {
        enable = true;
        name = "rumdl fmt";
        package = pkgs.rumdl;
        entry = "${lib.getExe pkgs.rumdl} fmt --check";
        types = ["markdown"];
      };
      rumdl-check = {
        enable = true;
        name = "rumdl check";
        package = pkgs.rumdl;
        entry = "${lib.getExe pkgs.rumdl} check";
        types = ["markdown"];
      };

      # Kotlin official style, configured in .editorconfig
      ktlint = {
        enable = true;
        name = "ktlint";
        package = pkgs.ktlint;
        entry = "${lib.getExe pkgs.ktlint} --relative";
        files = "\\.kts?$";
      };

      # The item catalogue is one big file, written by update-items
      check-added-large-files = {
        enable = true;
        excludes = ["/completion/items\\.json$"];
      };

      # Strips git's autosquash prefixes (lazygit fixups) so the target subject is still checked
      convco = {
        enable = true;
        entry = lib.mkForce (toString (pkgs.writeShellScript "convco-autosquash" ''
          sed -E '1s/^((fixup|squash|amend)! )+//' "$1" \
            | ${lib.getExe pkgs.convco} check --from-stdin --strip
        ''));
      };
    }
    // lib.genAttrs [
      "actionlint"
      "alejandra"
      "trim-trailing-whitespace"
      "end-of-file-fixer"
      "mixed-line-endings"
      "check-merge-conflicts"
      "check-case-conflicts"
      "check-json"
      "check-toml"
      "check-yaml"
      "detect-private-keys"
    ] (_: {enable = true;});
}
