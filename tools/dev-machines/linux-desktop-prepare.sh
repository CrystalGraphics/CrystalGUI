#!/usr/bin/env bash
# Run in WSL: turns Ubuntu's cloud image into a Hyper-V disk, and writes the seed cloud-init reads on first boot.
#
#   bash linux-desktop-prepare.sh /mnt/x/vm/linux/desk
#
# The folder holds download/noble-server-cloudimg-amd64.img (checked against SHA256SUMS) and an SSH key pair, key and
# key.pub. It gets desk.vhdx, seed.iso and the signed-in user's password.txt. Then linux-desktop-create.ps1.
set -euo pipefail
desk=${1:?the folder for the machine, as a /mnt path}
sudo DEBIAN_FRONTEND=noninteractive apt-get install -y -qq qemu-utils genisoimage > /dev/null

[ -f $desk/password.txt ] || head -c 9 /dev/urandom | base64 | tr '+/' 'xy' > $desk/password.txt
hash=$(openssl passwd -6 "$(cat $desk/password.txt)")
work=$(mktemp -d)

cat > $work/meta-data <<EOF
instance-id: crystal-desk-1
local-hostname: crystal-desk
EOF

cat > $work/user-data <<EOF
#cloud-config
users:
  - name: dev
    groups: [sudo]
    shell: /bin/bash
    sudo: "ALL=(ALL) NOPASSWD:ALL"
    lock_passwd: false
    passwd: "$hash"
    ssh_authorized_keys: ["$(cat $desk/key.pub)"]
ssh_pwauth: false
package_update: true
package_upgrade: true
packages:
  - linux-generic
  - openssh-server
  - ubuntu-desktop-minimal
  - xdotool
  - x11-utils
  - imagemagick
  - xclip
  - git
  - openjdk-25-jdk
runcmd:
  # Signed in on boot, on Xorg so a session over SSH can screenshot and click it, and never locking.
  - [sh, -c, "printf '[daemon]\nAutomaticLoginEnable=true\nAutomaticLogin=dev\nWaylandEnable=false\n' > /etc/gdm3/custom.conf"]
  - [sh, -c, "mkdir -p /etc/dconf/db/local.d /etc/dconf/profile && printf 'user-db:user\nsystem-db:local\n' > /etc/dconf/profile/user"]
  - [sh, -c, "printf '[org/gnome/desktop/session]\nidle-delay=uint32 0\n[org/gnome/desktop/screensaver]\nlock-enabled=false\n' > /etc/dconf/db/local.d/00-desk && dconf update"]
  - [apt-get, purge, -y, gnome-initial-setup]
  - [systemctl, set-default, graphical.target]
  - [touch, /var/lib/crystal-desk-ready]
power_state:
  mode: reboot
EOF

genisoimage -quiet -output $desk/seed.iso -volid cidata -joliet -rock $work/user-data $work/meta-data
if [ ! -f $desk/desk.vhdx ]; then
    cp $desk/download/noble-server-cloudimg-amd64.img $work/disk.qcow2
    qemu-img resize -q $work/disk.qcow2 80G
    qemu-img convert -O vhdx -o subformat=dynamic $work/disk.qcow2 $desk/desk.vhdx
fi
rm -rf $work
ls -la $desk
qemu-img info $desk/desk.vhdx | head -4
