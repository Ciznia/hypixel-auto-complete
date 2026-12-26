{
  lib,
  pkgs,
  jdk,
  gradle,
}: let
  # The `version=` line of gradle.properties, so the version is written only once
  version = lib.head (builtins.match ".*\nversion=([^\n]*)\n.*" (builtins.readFile ../gradle.properties));
in
  pkgs.stdenv.mkDerivation (finalAttrs: {
    pname = "hypixel-auto-complete";
    inherit version;

    src = lib.fileset.toSource {
      root = ../.;
      fileset = lib.fileset.unions [
        ../LICENSE
        ../build.gradle.kts
        ../gradle.properties
        ../gradle/libs.versions.toml
        ../minecraft-versions.json
        ../settings.gradle.kts
        ../src
      ];
    };

    nativeBuildInputs = [gradle];

    # Every file Gradle and Loom download, so the build can run offline
    mitmCache = gradle.fetchDeps {
      pkg = finalAttrs.finalPackage;
      data = ./deps.json;
    };

    env.JAVA_HOME = jdk.home;

    gradleBuildTask = "assemble";
    # Everything the build and the tests resolve
    gradleUpdateTask = "build";
    doCheck = true;

    installPhase = ''
      runHook preInstall
      install -Dm644 -t $out build/libs/${finalAttrs.pname}-${finalAttrs.version}.jar
      runHook postInstall
    '';

    meta = {
      description = "Fabric mod that completes Hypixel SkyBlock commands";
      license = lib.licenses.mit;
      maintainers = [lib.maintainers.cizniarova];
      sourceProvenance = with lib.sourceTypes; [fromSource binaryBytecode];
    };
  })
