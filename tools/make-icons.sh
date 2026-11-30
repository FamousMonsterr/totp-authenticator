#!/bin/sh
# Regenerates every icon asset. Needs macOS (AppKit, sips, iconutil) and python3.
set -eu
cd "$(dirname "$0")/.."
WORK=$(mktemp -d)
trap 'rm -rf "$WORK"' EXIT

swift tools/make-icons.swift tile "$WORK/tile.png"
swift tools/make-icons.swift foreground "$WORK/foreground.png"

DESKTOP=src/desktopMain/resources/icon
mkdir -p "$DESKTOP" "$WORK/AppIcon.iconset"
for s in 16 32 128 256 512; do
	sips -z $s $s "$WORK/tile.png" --out "$WORK/AppIcon.iconset/icon_${s}x${s}.png" >/dev/null
	sips -z $((s * 2)) $((s * 2)) "$WORK/tile.png" --out "$WORK/AppIcon.iconset/icon_${s}x${s}@2x.png" >/dev/null
done
iconutil -c icns "$WORK/AppIcon.iconset" -o "$DESKTOP/app.icns"
sips -z 512 512 "$WORK/tile.png" --out "$DESKTOP/app.png" >/dev/null

ICO=""
for s in 16 32 48 64 128 256; do
	sips -z $s $s "$WORK/tile.png" --out "$WORK/ico-$s.png" >/dev/null
	ICO="$ICO $WORK/ico-$s.png"
done
# shellcheck disable=SC2086
python3 tools/make-ico.py "$DESKTOP/app.ico" $ICO

# Android launcher icons are 48 dp; an adaptive-icon foreground canvas is 108 dp.
for entry in mdpi:48 hdpi:72 xhdpi:96 xxhdpi:144 xxxhdpi:192; do
	dpi=${entry%%:*}
	px=${entry##*:}
	DIR=src/androidMain/res/mipmap-$dpi
	mkdir -p "$DIR"
	sips -z $px $px "$WORK/tile.png" --out "$DIR/ic_launcher.png" >/dev/null
	sips -z $((px * 9 / 4)) $((px * 9 / 4)) "$WORK/foreground.png" --out "$DIR/ic_launcher_foreground.png" >/dev/null
done
