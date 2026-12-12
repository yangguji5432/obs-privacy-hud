#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
: "${JAVA_HOME:?Set JAVA_HOME to JDK 25 or newer}"
runtime="$(realpath "${1:?Pass directory of pinned Mojang/Fabric runtime JARs}")"
fabricapi="$(realpath "${2:?Pass Fabric API 0.169.0 for Minecraft 26.3}")"
deps="$(realpath "${OBSPRIVACY_DEPS:-.deps}")"
mod="$(realpath "${OBSPRIVACY_JAR:-mod/obsprivacy-1.0.1-ui.2+mc26.3.jar}")"
work="$(mktemp -d)"
trap 'rm -rf -- "$work"' EXIT
cp_runtime="$deps/client-26.3.jar:$deps/loader.jar:$deps/mixin.jar:$deps/mixinextras.jar:$deps/gson.jar:$deps/brigadier.jar:$deps/joml.jar:$runtime/*"
"$JAVA_HOME/bin/javac" -proc:none --release 25 -encoding UTF-8 -cp "$cp_runtime" -d "$work" tests/KnotConsoleSmoke.java
mkdir "$work/mods"
cp "$mod" "$fabricapi" "$deps/modmenu-21.0.3.jar" "$work/mods/"
(cd "$work" && "$JAVA_HOME/bin/java" -Djava.awt.headless=true -cp "$work:$cp_runtime" KnotConsoleSmoke)
