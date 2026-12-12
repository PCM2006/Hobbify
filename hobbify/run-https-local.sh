#!/bin/sh
set -eu
cd "$(dirname "$0")"
export SPRING_PROFILES_ACTIVE=proxy
export SERVER_PORT=${SERVER_PORT:-8088}
export HOBBIFY_FRONTEND_ORIGINS=${HOBBIFY_FRONTEND_ORIGINS:-https://localhost:8443,https://localhost:5173}
exec sh ./mvnw spring-boot:run "$@"
