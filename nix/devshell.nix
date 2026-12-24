{
  pkgs,
  gitHooks,
}: let
  # Minecraft 26.x runs on Java 25
  jdk = pkgs.jdk25;
in
  pkgs.mkShell {
    packages =
      [
        jdk
        # Gradle itself runs on the same JDK as the mod
        (pkgs.gradle_9.override {java = jdk;})
      ]
      # alejandra, convco, pre-commit, ...
      ++ gitHooks.enabledPackages;

    JAVA_HOME = jdk.home;

    # Installs the git hooks on entry
    inherit (gitHooks) shellHook;
  }
