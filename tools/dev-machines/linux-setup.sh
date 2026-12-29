#!/usr/bin/env bash
# Takes a fresh Ubuntu 24.04 (WSL2 or a VM) to ready for CrystalGUI. Run as root; safe to run again.
#
#   sudo bash linux-setup.sh        then, as your own user:  bash linux-clone.sh <worktree>
set -euo pipefail
export DEBIAN_FRONTEND=noninteractive

apt-get update
apt-get upgrade -y
apt-get install -y \
    git curl unzip zip build-essential python3 openssh-client openssh-server \
    openjdk-8-jdk openjdk-17-jdk openjdk-21-jdk openjdk-25-jdk \
    mesa-utils vulkan-tools mesa-vulkan-drivers libgl1-mesa-dri libglx-mesa0 libegl1 \
    libgtk-3-0t64 libxrandr2 libxinerama1 libxcursor1 libxi6 libxkbcommon0 libwayland-client0 \
    xvfb xauth xdotool x11-utils x11-apps imagemagick xclip wl-clipboard \
    fonts-dejavu fonts-noto-color-emoji

# WSL2 reaches the GPU through Mesa's d3d12 driver; without these it may fall back to software.
if grep -qi microsoft /proc/version; then
    cat > /etc/profile.d/crystal-gpu.sh <<'EOF'
export GALLIUM_DRIVER=d3d12
export MESA_D3D12_DEFAULT_ADAPTER_NAME=NVIDIA
export LD_PRELOAD=/usr/local/lib/pin-d3d12.so${LD_PRELOAD:+:$LD_PRELOAD}
EOF
    # Without it a process using OpenGL on the card segfaults as it exits.
    gcc -shared -fPIC -o /usr/local/lib/pin-d3d12.so "$(dirname "$0")/pin-d3d12.c" -ldl
fi

echo "ready: $(ls /usr/lib/jvm | grep -c openjdk) JDKs, $(git --version)"
