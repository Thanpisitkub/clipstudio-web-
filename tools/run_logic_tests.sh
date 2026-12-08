#!/bin/bash
# Compile and run the pure-logic tests with plain javac (no Minecraft / Forge needed).
set -e
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
OUT="$(mktemp -d)"
javac --release 17 -encoding UTF-8 -d "$OUT" "$ROOT"/src/main/java/com/fantasyclasses/core/*.java "$ROOT"/tests/*.java 2>&1 | grep -v "^Picked up" || true
java -cp "$OUT:$ROOT/src/main/resources" CoreTests 2>&1 | grep -v "^Picked up"
