#!/usr/bin/env bash
# Builds an installable APK from the current code.
#
#   bash scripts/build-apk.sh
#
# Result: dist/Human-Design-<version>.apk
# Needs:  JDK 17 or newer, and the Android SDK (ANDROID_HOME, or sdk.dir in local.properties).
#
# Signing: Android only installs an update over the old app when both have the same signature.
# The key is debug.keystore in the repo root (git-ignored). It comes from, in order:
#   1. an existing debug.keystore
#   2. DEBUG_KEYSTORE_BASE64, the same file as base64 text
#   3. a new key made here
#
# Google sign-in: the app opens on a sign-in screen, which only works when the APK is built with
# app/google-services.json from Firebase. Put the file there, or put its text in
# GOOGLE_SERVICES_JSON. Firebase must also list the SHA-1 that this script prints.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."

fail() { echo "ERROR: $*" >&2; exit 1; }

command -v java >/dev/null && command -v keytool >/dev/null || fail "Install a JDK (17 or newer) first."

sdk="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}"
if [ -z "$sdk" ] && [ -f local.properties ]; then
  sdk="$(sed -n 's/^sdk\.dir=//p' local.properties)"
fi
[ -n "$sdk" ] && [ -d "$sdk" ] || fail "Android SDK not found. Set ANDROID_HOME to its folder."
export ANDROID_HOME="$sdk"

if [ -f debug.keystore ]; then
  echo "Signing with the existing debug.keystore."
elif [ -n "${DEBUG_KEYSTORE_BASE64:-}" ]; then
  (umask 077; printf '%s' "$DEBUG_KEYSTORE_BASE64" | base64 -d > debug.keystore) \
    || { rm -f debug.keystore; fail "DEBUG_KEYSTORE_BASE64 is not valid base64."; }
  echo "Signing with the key from DEBUG_KEYSTORE_BASE64."
else
  keytool -genkeypair -keystore debug.keystore -storepass android -keypass android \
    -alias androiddebugkey -keyalg RSA -keysize 2048 -validity 10000 \
    -dname "CN=Android Debug,O=Android,C=US"
  echo "Made a new debug.keystore. Keep it to install later builds as updates."
fi

services=app/google-services.json
if [ ! -f "$services" ] && [ -n "${GOOGLE_SERVICES_JSON:-}" ]; then
  printf '%s' "$GOOGLE_SERVICES_JSON" > "$services"
fi

bash gradlew --no-daemon :app:assembleDebug

apk=app/build/outputs/apk/debug/app-debug.apk
[ -f "$apk" ] || fail "Gradle finished but $apk is missing."

tools="$(ls -d "$sdk"/build-tools/*/ | sort -V | tail -1)"
"${tools}apksigner" verify "$apk" || fail "The APK signature is not valid."

version="$("${tools}aapt" dump badging "$apk" | sed -n "s/^package:.*versionName='\([^']*\)'.*/\1/p")"
[ -n "$version" ] || fail "Could not read the version from the APK."

mkdir -p dist
out="dist/Human-Design-$version.apk"
cp "$apk" "$out"
echo "APK ready: $out ($(du -h "$out" | cut -f1))"
echo "Signing SHA-1 for Firebase:"
keytool -list -v -keystore debug.keystore -storepass android -alias androiddebugkey 2>/dev/null \
  | sed -n 's/^[[:space:]]*SHA1: /  /p'

if [ ! -f "$services" ]; then
  msg="No google-services.json, so this APK installs but cannot get past the Google sign-in screen."
  echo "WARNING: $msg"
  if [ -n "${GITHUB_ACTIONS:-}" ]; then echo "::warning::$msg"; fi
fi
