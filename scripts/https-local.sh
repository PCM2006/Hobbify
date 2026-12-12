#!/bin/sh
set -eu
REPO=$(CDPATH= cd -- "$(dirname -- "$0")/.." && pwd)
export HOBBIFY_FRONTEND_DIST=${HOBBIFY_FRONTEND_DIST:-"$REPO/../Hobbify-Frontend-/dist"}
export HOBBIFY_BACKEND=${HOBBIFY_BACKEND:-127.0.0.1:8088}
export XDG_DATA_HOME="$REPO/.local/https/data"
export XDG_CONFIG_HOME="$REPO/.local/https/config"
if [ ! -f "$HOBBIFY_FRONTEND_DIST/index.html" ]; then
    echo 'Primero compila el frontend: npm run build:https'; exit 1
fi
exec "$REPO/.local/https/bin/caddy" run --config "$REPO/deploy/https/Caddyfile.local" --adapter caddyfile
