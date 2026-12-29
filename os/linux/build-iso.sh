#!/usr/bin/env bash
# NITRO Linux experimental ISO builder.
#
# !!! SCAFFOLD ONLY — THIS SCRIPT HAS NEVER BEEN RUN BY THE NITRO RELEASE PIPELINE !!!
# It must run as root on Arch Linux with archiso (and calamares) installed.
# It overlays the NITRO live session, packages and Calamares template on top of
# Arch's stock releng profile and calls mkarchiso. No ISO is distributed from here.
set -euo pipefail

HERE="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
VERSION="${NITRO_LINUX_VERSION:-0.4.0}"
WORK="${NITRO_LINUX_WORK:-$HERE/work}"
OUT="${NITRO_LINUX_OUT:-$HERE/out}"
RELENG="${NITRO_ARCHISO_RELENG:-/usr/share/archiso/configs/releng}"
PROFILE="$WORK/profile"

if [ "$(id -u)" -ne 0 ]; then
  echo "error: run this script as root (mkarchiso needs loop mounts and root)." >&2
  echo "       sudo $0" >&2
  exit 1
fi

if ! command -v mkarchiso >/dev/null 2>&1 || [ ! -d "$RELENG" ]; then
  echo "error: archiso was not found (mkarchiso / $RELENG)." >&2
  echo "       Install it on Arch Linux first: sudo pacman -S archiso" >&2
  echo "       This builder intentionally refuses to run on non-Arch hosts." >&2
  exit 1
fi

for tool in pacman sqfs mkfs.fat xorriso; do
  case "$tool" in
    pacman) command -v pacman >/dev/null 2>&1 || { echo "error: pacman is required." >&2; exit 1; } ;;
    sqfs) command -v mksquashfs >/dev/null 2>&1 || echo "warning: mksquashfs (squashfs-tools) not found." >&2 ;;
    mkfs.fat) command -v mkfs.fat >/dev/null 2>&1 || echo "warning: mkfs.fat (dosfstools) not found." >&2 ;;
    xorriso) command -v xorriso >/dev/null 2>&1 || echo "warning: xorriso not found." >&2 ;;
  esac
done

echo "==> Preparing working profile from $RELENG"
rm -rf "$PROFILE"
mkdir -p "$WORK" "$OUT"
cp -a "$RELENG" "$PROFILE"
chmod -R u+w "$PROFILE"

echo "==> Branding the ISO as NITRO Linux $VERSION (experimental)"
# profiledef.sh is sourced by mkarchiso; these are its standard identity fields.
sed -i -E "s|^iso_name=.*|iso_name=\"nitro-linux\"|" "$PROFILE/profiledef.sh"
sed -i -E "s|^iso_label=.*|iso_label=\"NITRO_LINUX_${VERSION//./_}\"|" "$PROFILE/profiledef.sh"
sed -i -E "s|^iso_publisher=.*|iso_publisher=\"NITRO Linux (experimental scaffold)\"|" "$PROFILE/profiledef.sh"
sed -i -E "s|^iso_application=.*|iso_application=\"NITRO Linux $VERSION (unverified experimental image)\"|" "$PROFILE/profiledef.sh"
sed -i -E "s|^iso_version=.*|iso_version=\"$VERSION\"|" "$PROFILE/profiledef.sh"
sed -i -E "s|^install_dir=.*|install_dir=\"nitro\"|" "$PROFILE/profiledef.sh"

echo "==> Adding NITRO packages"
grep -v -E '^\s*(#|$)' "$HERE/profile/packages.x86_64" >> "$PROFILE/packages.x86_64"
LC_ALL=C sort -u -o "$PROFILE/packages.x86_64" "$PROFILE/packages.x86_64"

echo "==> Overlaying live session files"
cp -a "$HERE/profile/airootfs/." "$PROFILE/airootfs/"
mkdir -p "$PROFILE/airootfs/opt/nitro"
cp -a "$HERE/shell/." "$PROFILE/airootfs/opt/nitro/"
chmod 0755 "$PROFILE/airootfs/usr/local/bin/nitro-session"
chmod 0755 "$PROFILE/airootfs/usr/local/bin/nitro-install"
chmod 0644 "$PROFILE/airootfs/opt/nitro/index.html"
# Make sure the autologin shell profile is the NITRO one (overlays releng's).
chmod 0644 "$PROFILE/airootfs/root/.zprofile" "$PROFILE/airootfs/root/.bash_profile"

echo "==> Installing Calamares template"
if [ -d "$PROFILE/airootfs/etc/calamares" ]; then
  rm -rf "$PROFILE/airootfs/etc/calamares"
fi
mkdir -p "$PROFILE/airootfs/etc/calamares"
cp -a "$HERE/calamares/." "$PROFILE/airootfs/etc/calamares/"

echo "==> Running mkarchiso (this downloads packages, builds airootfs.sfs and the ISO)"
echo "    profile: $PROFILE"
echo "    work:    $WORK/iso-work"
echo "    out:     $OUT"
mkarchiso -v -w "$WORK/iso-work" -o "$OUT" "$PROFILE"

echo
echo "==> Done. Images are in $OUT"
echo "    NOT VERIFIED: boot the image in QEMU/UEFI hardware before trusting it."
echo "    This scaffold produces an Arch Linux live image with a NITRO start page;"
echo "    it is not a finished operating system or a Windows replacement."
