# Plays the game test with the released jar, on a virtual screen and with software rendering
{
  lib,
  pkgs,
  jdk,
  gradle,
  name,
  version,
  package,
}: let
  inherit (pkgs) mesa;
in
  pkgs.writeShellApplication {
    inherit name;
    runtimeInputs = [gradle pkgs.git pkgs.xvfb-run];
    text = ''
      cd "$(git rev-parse --show-toplevel)"
      export JAVA_HOME=${jdk.home}
      export LD_LIBRARY_PATH=${lib.makeLibraryPath (import ./libraries.nix pkgs ++ [mesa])}
      export LIBGL_DRIVERS_PATH=${mesa}/lib/dri
      export __GLX_VENDOR_LIBRARY_NAME=mesa
      export __EGL_VENDOR_LIBRARY_FILENAMES=${mesa}/share/glvnd/egl_vendor.d/50_mesa.json
      export VK_DRIVER_FILES=${mesa}/share/vulkan/icd.d/lvp_icd.x86_64.json
      export GALLIUM_DRIVER=llvmpipe
      # Minecraft 26.3 and later use SDL, which finds no usable GLX mode on the virtual screen
      export SDL_VIDEO_DRIVER=x11
      export SDL_VIDEO_FORCE_EGL=1
      # No sound card needed
      export ALSOFT_DRIVERS=null
      unset WAYLAND_DISPLAY
      exec xvfb-run --auto-servernum --server-args="-screen 0 1280x720x24" \
        gradle clientTest -Pminecraft_version=${version} \
        -Pmod_jar=${package}/${package.pname}-${package.version}.jar "$@"
    '';
  }
