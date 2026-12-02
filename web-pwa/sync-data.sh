#!/bin/sh
# Copy the Android app's packed hymn data next to the PWA so GitHub
# Pages serves both from web-pwa/. Run after the pack changes (the
# pack itself is produced by tool/pack_data.py and kept fresh by CI):
#   sh web-pwa/sync-data.sh
# The copied file is committed on purpose — Pages serves the repo
# directory as-is, with no build step.
set -eu
cd "$(dirname "$0")/.."
cp app/src/main/assets/hymns-pack.json web-pwa/hymns-pack.json
echo "web-pwa/hymns-pack.json synced from app/src/main/assets/hymns-pack.json"
