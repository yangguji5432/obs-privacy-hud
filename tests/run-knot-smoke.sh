#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
: "${JAVA_HOME:?Set JAVA_HOME to JDK 25 or newer}"
runtime="$(realpath "${1:?Pass the Fabric JVM fixture directory with official Mojang and ASM jars}")"
deps="$(realpath "${OBSPRIVACY_DEPS:-.deps}")"
mod="$(realpath "${OBSPRIVACY_JAR:-mod/obsprivacy-1.0.1-ui.2+mc26.3.jar}")"
work="$(mktemp -d)"
trap 'rm -rf -- "$work"' EXIT
"$JAVA_HOME/bin/javac" -proc:none --release 25 -cp "$deps/*:$runtime/*" -d "$work" tests/KnotSpoutSmoke.java
deps_runtime="$deps/client-26.3.jar:$deps/loader.jar:$deps/mixin.jar:$deps/mixinextras.jar:$deps/gson.jar:$deps/brigadier.jar:$deps/joml.jar"
for legacy in fresh true false absent invalid mod-off menu-on; do
  dest="$work/$legacy"
  mkdir -p "$dest/mods"
  cp -- "$mod" "$dest/mods/"
  (cd "$dest" && "$JAVA_HOME/bin/java" -Djava.awt.headless=true -cp "$work:$deps_runtime:$runtime/*" KnotSpoutSmoke "$legacy")
done
if [[ -n "${2:-}" ]]; then
  dest="$work/with-fabric-api"
  mkdir -p "$dest/mods"
  cp -- "$mod" "$(realpath "$2")" "$dest/mods/"
  (cd "$dest" && "$JAVA_HOME/bin/java" -Djava.awt.headless=true -cp "$work:$deps_runtime:$runtime/*" KnotSpoutSmoke mod-off fabric-api)
fi
