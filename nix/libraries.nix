# Loaded at run time by the libraries Minecraft ships
pkgs:
with pkgs; [
  alsa-lib
  flite
  libGL
  libpulseaudio
  libx11
  libxcursor
  libxext
  libxi
  libxkbcommon
  libxrandr
  libxxf86vm
  stdenv.cc.cc.lib
  udev
  vulkan-loader
  wayland
]
