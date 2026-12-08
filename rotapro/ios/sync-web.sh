#!/bin/sh
set -eu
ROOT="$(CDPATH= cd -- "$(dirname -- "$0")/../.." && pwd)"
DEST="$ROOT/rotapro/ios/RotaCam/Web"
mkdir -p "$DEST"
cp "$ROOT/rotapro/app/src/main/assets/index.html" "$DEST/index.html"
echo "Interface Android compartilhada com iOS: $DEST/index.html"
