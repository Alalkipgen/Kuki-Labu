#!/bin/sh
# Generate the public/release-scoped hymn data next to the PWA so
# GitHub Pages never serves unsettled books. Run after data changes:
#   sh web-pwa/sync-data.sh
# The generated file is committed on purpose — Pages serves the repo
# directory as-is, with no build step. Android development packs may
# contain unsettled books; the public pack must not.
set -eu
cd "$(dirname "$0")/.."
python3 tool/pack_data.py --release --output web-pwa/hymns-pack.json
python3 tool/check_public_pack.py web-pwa/hymns-pack.json
