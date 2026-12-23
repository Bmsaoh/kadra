#!/usr/bin/env bash
# Compila o Renova sem Gradle: aapt2 + javac + d8 + zipalign + apksigner.
#
# Pré-requisitos:
#   - JDK 17 (JAVA_HOME apontando para ele, ou java/javac/keytool no PATH)
#   - Android SDK com platforms;android-34 e build-tools;34.0.0
#     (ANDROID_SDK_ROOT ou ANDROID_HOME apontando para o SDK)
#
# Variáveis opcionais:
#   JAVA_HOME, ANDROID_SDK_ROOT, ANDROID_HOME
#   BUILD_TOOLS_VERSION (padrão: 34.0.0)
#   ANDROID_PLATFORM    (padrão: android-34)
#   OUT_APK             (padrão: ./Renova.apk)
#   KEYSTORE            (padrão: ./build/debug.keystore — gerada se não existir)
set -euo pipefail

PROJECT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
BUILD_DIR="$PROJECT_DIR/build"
BUILD_TOOLS_VERSION="${BUILD_TOOLS_VERSION:-34.0.0}"
ANDROID_PLATFORM="${ANDROID_PLATFORM:-android-34}"
OUT_APK="${OUT_APK:-$PROJECT_DIR/Renova.apk}"
KEYSTORE="${KEYSTORE:-$PROJECT_DIR/.debug.keystore}"

# --- localizar JDK ---
if [ -n "${JAVA_HOME:-}" ] && [ -x "$JAVA_HOME/bin/javac" ]; then
  JAVAC="$JAVA_HOME/bin/javac"
  KEYTOOL="$JAVA_HOME/bin/keytool"
  export PATH="$JAVA_HOME/bin:$PATH"
elif command -v javac >/dev/null 2>&1; then
  JAVAC="$(command -v javac)"
  KEYTOOL="$(command -v keytool)"
else
  echo "ERRO: javac não encontrado. Instale um JDK 17 e defina JAVA_HOME." >&2
  exit 1
fi

# --- localizar Android SDK ---
SDK_ROOT="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-}}"
if [ -z "$SDK_ROOT" ]; then
  for candidate in "$HOME/Android/Sdk" "$HOME/Library/Android/sdk" "/opt/android-sdk"; do
    if [ -d "$candidate" ]; then SDK_ROOT="$candidate"; break; fi
  done
fi
if [ -z "$SDK_ROOT" ] || [ ! -d "$SDK_ROOT" ]; then
  echo "ERRO: Android SDK não encontrado. Defina ANDROID_SDK_ROOT." >&2
  exit 1
fi

ANDROID_JAR="$SDK_ROOT/platforms/$ANDROID_PLATFORM/android.jar"
BT="$SDK_ROOT/build-tools/$BUILD_TOOLS_VERSION"
for f in "$ANDROID_JAR" "$BT/aapt2" "$BT/d8" "$BT/zipalign" "$BT/apksigner"; do
  if [ ! -e "$f" ]; then
    echo "ERRO: arquivo não encontrado: $f" >&2
    echo "Instale com: sdkmanager \"platforms;$ANDROID_PLATFORM\" \"build-tools;$BUILD_TOOLS_VERSION\"" >&2
    exit 1
  fi
done

echo "==> Limpando $BUILD_DIR"
rm -rf "$BUILD_DIR"
mkdir -p "$BUILD_DIR/gen" "$BUILD_DIR/classes" "$BUILD_DIR/dex"

echo "==> Compilando recursos (aapt2 compile)"
"$BT/aapt2" compile --dir "$PROJECT_DIR/res" -o "$BUILD_DIR/res.zip"

echo "==> Ligando recursos e manifesto (aapt2 link)"
"$BT/aapt2" link \
  -o "$BUILD_DIR/app-unsigned.apk" \
  -I "$ANDROID_JAR" \
  --manifest "$PROJECT_DIR/AndroidManifest.xml" \
  --java "$BUILD_DIR/gen" \
  "$BUILD_DIR/res.zip"

echo "==> Compilando Java (javac)"
# shellcheck disable=SC2046
"$JAVAC" -encoding UTF-8 -source 8 -target 8 \
  -bootclasspath "$ANDROID_JAR:$BT/core-lambda-stubs.jar" \
  -d "$BUILD_DIR/classes" \
  $(find "$PROJECT_DIR/src" "$BUILD_DIR/gen" -name '*.java')

echo "==> Gerando classes.dex (d8)"
# shellcheck disable=SC2046
"$BT/d8" --lib "$ANDROID_JAR" --min-api 26 \
  --output "$BUILD_DIR/dex" \
  $(find "$BUILD_DIR/classes" -name '*.class')

echo "==> Inserindo classes.dex no APK"
(cd "$BUILD_DIR/dex" && zip -q "$BUILD_DIR/app-unsigned.apk" classes.dex)

echo "==> Alinhando (zipalign)"
"$BT/zipalign" -f -p 4 "$BUILD_DIR/app-unsigned.apk" "$BUILD_DIR/app-aligned.apk"

if [ ! -f "$KEYSTORE" ]; then
  echo "==> Gerando keystore de debug em $KEYSTORE"
  mkdir -p "$(dirname "$KEYSTORE")"
  "$KEYTOOL" -genkeypair -v \
    -keystore "$KEYSTORE" \
    -storepass android -keypass android \
    -alias androiddebugkey \
    -keyalg RSA -keysize 2048 -validity 10000 \
    -dname "CN=Android Debug,O=Android,C=BR" >/dev/null
fi

echo "==> Assinando (apksigner, chave de debug)"
mkdir -p "$(dirname "$OUT_APK")"
"$BT/apksigner" sign \
  --ks "$KEYSTORE" \
  --ks-pass pass:android \
  --key-pass pass:android \
  --out "$OUT_APK" \
  "$BUILD_DIR/app-aligned.apk"

echo "==> Verificando assinatura"
"$BT/apksigner" verify --verbose "$OUT_APK"

echo ""
echo "APK pronto: $OUT_APK"
ls -lh "$OUT_APK"
if command -v sha256sum >/dev/null 2>&1; then
  sha256sum "$OUT_APK"
fi
