# Runs the mod from the working tree in Loom's development client
{
  lib,
  pkgs,
  jdk,
  gradle,
  name,
  version,
  auth,
}:
pkgs.writeShellApplication {
  inherit name;
  runtimeInputs = [gradle pkgs.git];
  text = ''
    cd "$(git rev-parse --show-toplevel)"
    # The folder this is run from decides, not the one the flake is in
    branch=$(git branch --show-current)
    echo "Starting $PWD (''${branch:-no branch})"
    export JAVA_HOME=${jdk.home}
    export LD_LIBRARY_PATH=${lib.makeLibraryPath (import ./libraries.nix pkgs)}''${LD_LIBRARY_PATH:+:$LD_LIBRARY_PATH}
    # WSL: lets Vulkan reach the Windows GPU, which 26.4 and later can use. OpenGL, for
    # older versions, stays on the CPU: Mesa's driver for that GPU (d3d12, its default
    # here) freezes while Minecraft loads its textures.
    if [ -e /dev/dxg ]; then
      export GALLIUM_DRIVER=''${GALLIUM_DRIVER:-llvmpipe}
      export LD_LIBRARY_PATH=$LD_LIBRARY_PATH:/run/opengl-driver/lib:/usr/lib/wsl/lib
    fi
    exec gradle runClient -Pminecraft_version=${version} ${lib.optionalString auth "-Pdevauth"} "$@"
  '';
}
