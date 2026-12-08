#!/usr/bin/env bash
# Writes firebase/hosting/.well-known/assetlinks.json, which lets Android open the links of a game
# in the app (App Links): the SHA-256 of the key of each build, read from the keystores of the
# private submodule. The file is ignored by git, as the repository describes no fingerprint, and
# Hosting refuses to deploy without it. Prints no fingerprint.
# Usage: scripts/hosting_assetlinks.sh
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
PROPERTIES="$ROOT/private/keys/keystore.properties"
OUT="$ROOT/firebase/hosting/.well-known/assetlinks.json"

if [[ ! -f "$PROPERTIES" ]]; then
  echo "No private submodule: the links of a game cannot be verified without its keys" >&2
  exit 1
fi

property() {
  grep -E "^$1=" "$PROPERTIES" | head -1 | cut -d= -f2-
}

# A path of the properties is relative to androidApp, as Gradle reads it
keystore() {
  case "$1" in
    /*) echo "$1" ;;
    *) echo "$ROOT/androidApp/$1" ;;
  esac
}

# The SHA-256 of [alias] in [keystore], its password in the environment variable STORE_PASSWORD
fingerprint() {
  keytool -J-Duser.language=en -list -v -keystore "$1" -alias "$2" -storepass:env STORE_PASSWORD 2>/dev/null |
    awk '/SHA256:/ { print $2; exit }'
}

RELEASE=$(STORE_PASSWORD="$(property passwordRelease)" fingerprint "$(keystore "$(property releaseStoreFile)")" "$(property aliasRelease)")
# The debug keystore of Android: its usual alias and password
DEBUG=$(STORE_PASSWORD="android" fingerprint "$(keystore "$(property debugStoreFile)")" "androiddebugkey")

if [[ -z "$RELEASE" || -z "$DEBUG" ]]; then
  echo "A fingerprint could not be read from the keystores" >&2
  exit 1
fi

mkdir -p "$(dirname "$OUT")"
cat > "$OUT" <<EOF
[
  {
    "relation": ["delegate_permission/common.handle_all_urls"],
    "target": { "namespace": "android_app", "package_name": "fr.skyle.escapy", "sha256_cert_fingerprints": ["$RELEASE"] }
  },
  {
    "relation": ["delegate_permission/common.handle_all_urls"],
    "target": { "namespace": "android_app", "package_name": "fr.skyle.escapy.debug", "sha256_cert_fingerprints": ["$DEBUG"] }
  }
]
EOF
echo "Wrote $OUT for the release and the debug builds"
