#!/usr/bin/env bash
# APK'yı GitHub Actions kullanmadan derler (Codespaces ya da Linux/macOS bilgisayar).
#   ./apk.sh            derler, APK'yı bu klasöre koyar
#   ./apk.sh yayinla    derler ve Releases bölümüne ekler
set -euo pipefail
cd "$(dirname "$0")"
S=$(sed -n 's/.*versionName = "\([^"]*\)".*/\1/p' app/build.gradle.kts); A="Ilmek-$S.apk"
SDK="${ANDROID_HOME:-$HOME/android-sdk}"; export ANDROID_HOME="$SDK"
if [ ! -d "$SDK/platforms/android-36" ]; then
  echo "== Android araçları indiriliyor (yalnız ilk seferde)"
  case "$(uname)" in Darwin) P=mac;; *) P=linux;; esac
  T=$(mktemp -d); curl -fL --retry 3 -o "$T/a.zip" "https://dl.google.com/android/repository/commandlinetools-$P-11076708_latest.zip"
  (cd "$T" && { unzip -q a.zip 2>/dev/null || jar xf a.zip; }); chmod +x "$T"/cmdline-tools/bin/*
  mkdir -p "$SDK"
  yes 2>/dev/null | "$T/cmdline-tools/bin/sdkmanager" --sdk_root="$SDK" --licenses > /dev/null || true
  "$T/cmdline-tools/bin/sdkmanager" --sdk_root="$SDK" "platforms;android-36" "build-tools;35.0.0" "platform-tools" > /dev/null
  rm -rf "$T"
fi
echo "== İlmek $S derleniyor (birkaç dakika sürer)"
./gradlew --no-daemon :app:assembleRelease
cp app/build/outputs/apk/release/app-release.apk "$A"
"$SDK"/build-tools/35.0.0/apksigner verify "$A"
echo "== HAZIR: $A"
if [ "${1:-}" = yayinla ]; then
  if gh release view "v$S" > /dev/null 2>&1; then echo "v$S zaten Releases bölümünde."; exit 0; fi
  N=$(mktemp); { cat SURUM.md; echo; echo "_Bu sürüm Codespaces'te derlendi, emülatörde denenmedi._"; } > "$N"
  gh release create "v$S" "$A" --target "$(git rev-parse HEAD)" --title "İlmek $S" --notes-file "$N"
  echo "== YAYINDA: Releases bölümünden indirebilirsin"
else
  echo "Releases bölümüne koymak için: ./apk.sh yayinla"
fi
