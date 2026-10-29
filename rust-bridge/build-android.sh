#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
: "${ANDROID_NDK_HOME:?ANDROID_NDK_HOME must point to the Android NDK}"
HOST="$(uname -s | tr '[:upper:]' '[:lower:]')"
case "$HOST" in darwin) HOST_TAG=darwin-x86_64 ;; linux) HOST_TAG=linux-x86_64 ;; *) echo "Unsupported host: $HOST" >&2; exit 1 ;; esac
export PATH="$ANDROID_NDK_HOME/toolchains/llvm/prebuilt/$HOST_TAG/bin:$PATH"
for entry in 'aarch64-linux-android arm64-v8a aarch64-linux-android' 'armv7-linux-androideabi armeabi-v7a armv7a-linux-androideabi' 'x86_64-linux-android x86_64 x86_64-linux-android'; do
  read -r target abi clang <<< "$entry"
  rustup target add "$target"
  case "$target" in
    aarch64-linux-android) export CARGO_TARGET_AARCH64_LINUX_ANDROID_LINKER=aarch64-linux-android26-clang ;;
    armv7-linux-androideabi) export CARGO_TARGET_ARMV7_LINUX_ANDROIDEABI_LINKER=armv7a-linux-androideabi26-clang ;;
    x86_64-linux-android) export CARGO_TARGET_X86_64_LINUX_ANDROID_LINKER=x86_64-linux-android26-clang ;;
  esac
  cargo build --release --target "$target"
  mkdir -p "../app/src/main/jniLibs/$abi"
  cp "target/$target/release/libpdfcraft_android.so" "../app/src/main/jniLibs/$abi/"
done
