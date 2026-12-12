#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
: "${JAVA_HOME:?Set JAVA_HOME to JDK 25 or newer}"
runtime="$(realpath "${1:?Pass the Fabric JVM fixture directory with official Mojang and ASM jars}")"
fabric="$(realpath "${2:?Pass the official complete Fabric API JAR}")"
deps="$(realpath "${OBSPRIVACY_DEPS:-.deps}")"
mod="$(realpath "${OBSPRIVACY_JAR:-mod/obsprivacy-1.0.1-ui.2+mc26.3.jar}")"
work="$(mktemp -d)"
trap 'rm -rf -- "$work"' EXIT
mkdir -p "$work/classes" "$work/mods"
cp_runtime="$deps/client-26.3.jar:$deps/loader.jar:$deps/mixin.jar:$deps/mixinextras.jar:$deps/gson.jar:$deps/brigadier.jar:$deps/joml.jar:$runtime/*"
"$JAVA_HOME/bin/javac" -proc:none --release 25 -cp "$cp_runtime" -d "$work/classes" tests/fixtures/menu/HeadlessGuiSwitchMixin.java
"$JAVA_HOME/bin/jar" --create --file "$work/mods/fixture.jar" -C "$work/classes" . \
  -C tests/fixtures/menu fabric.mod.json -C tests/fixtures/menu obsprivacy.fixture.menu.mixins.json
"$JAVA_HOME/bin/javac" -proc:none --release 25 -encoding UTF-8 -cp "$cp_runtime" -d "$work" tests/KnotMenuSmoke.java
cp -- "$mod" "$fabric" "$deps/modmenu-21.0.3.jar" "$work/mods/"
(cd "$work" && "$JAVA_HOME/bin/java" -Djava.awt.headless=true --sun-misc-unsafe-memory-access=allow -cp "$work:$cp_runtime" KnotMenuSmoke)
