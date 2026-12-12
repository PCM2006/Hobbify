#!/bin/sh
set -eu
REPO=$(CDPATH= cd -- "$(dirname -- "$0")/.." && pwd)
BIN="$REPO/.local/https/bin"
mkdir -p "$BIN"
case "$(uname -s)" in Darwin) OS=darwin ;; Linux) OS=linux ;; *) echo 'Instala Caddy para tu sistema desde https://caddyserver.com/docs/install'; exit 1 ;; esac
case "$(uname -m)" in arm64|aarch64) ARCH=arm64 ;; x86_64) ARCH=amd64 ;; *) echo 'Arquitectura no soportada por este instalador'; exit 1 ;; esac
curl --fail --location --proto '=https' --tlsv1.2 "https://caddyserver.com/api/download?os=$OS&arch=$ARCH&version=v2.11.9" -o "$BIN/caddy.download"
chmod 755 "$BIN/caddy.download"
"$BIN/caddy.download" version
mv "$BIN/caddy.download" "$BIN/caddy"
printf 'Caddy instalado en %s\n' "$BIN/caddy"
