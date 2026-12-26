{
  pkgs,
  jdk,
  gradle,
  gitHooks,
}:
pkgs.mkShell {
  packages =
    [
      jdk
      gradle
    ]
    # alejandra, convco, pre-commit, ...
    ++ gitHooks.enabledPackages;

  JAVA_HOME = jdk.home;

  # Installs the git hooks on entry
  inherit (gitHooks) shellHook;
}
