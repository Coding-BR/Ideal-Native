#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
base="$PWD/.tools"
sdk="$base/android-sdk"
mkdir -p "$base/downloads" "$sdk/platforms" "$sdk/build-tools"
fetch_archive() {
  local name="$1" checksum="$2" file="$base/downloads/$1"
  if ! test -f "$file"; then
    curl -fL --retry 3 "https://dl.google.com/android/repository/$name" -o "$file"
  fi
  printf '%s  %s\n' "$checksum" "$file" | sha1sum --check --status
}
if ! test -f "$sdk/platforms/android-36/android.jar"; then
  fetch_archive platform-36_r02.zip 2c1a80dd4d9f7d0e6dd336ec603d9b5c55a6f576
  tmp="$(mktemp -d "$base/platform.XXXXXX")"
  unzip -q "$base/downloads/platform-36_r02.zip" -d "$tmp"
  source="$(find "$tmp" -name android.jar -print -quit)"
  test -n "$source"
  mv "$(dirname "$source")" "$sdk/platforms/android-36"
  rmdir "$tmp"
fi
if ! test -x "$sdk/build-tools/35.0.0/aapt2"; then
  fetch_archive build-tools_r35_linux.zip 2cfaa0bbb2336e9ec18ed3ecea84fa2e2af607bc
  tmp="$(mktemp -d "$base/buildtools.XXXXXX")"
  unzip -q "$base/downloads/build-tools_r35_linux.zip" -d "$tmp"
  source="$(find "$tmp" -name aapt2 -type f -print -quit)"
  test -n "$source"
  mv "$(dirname "$source")" "$sdk/build-tools/35.0.0"
  rmdir "$tmp"
fi
printf 'SDK local pronto em %s\n' "$sdk"
