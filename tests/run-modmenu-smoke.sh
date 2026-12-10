#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
: "${JAVA_HOME:?Set JAVA_HOME to JDK 25 or newer}"
runtime="$(realpath "${1:?Pass the Fabric JVM fixture directory with official Mojang and ASM jars}")"
deps="$(realpath "${OBSPRIVACY_DEPS:-.deps}")"
mod="$(realpath "${OBSPRIVACY_JAR:-mod/obsprivacy-1.0.0+mc26.2.jar}")"
menu="$(realpath "${2:?Pass the official Mod Menu 20.0.5 JAR}")"
work="$(mktemp -d)"
trap 'rm -rf -- "$work"' EXIT
classpath="$deps/client-26.2.jar:$deps/loader.jar:$deps/mixin.jar:$deps/mixinextras.jar:$deps/gson.jar:$deps/brigadier.jar:$deps/joml.jar:$runtime/*"
"$JAVA_HOME/bin/javac" -proc:none --release 25 -cp "$classpath" -d "$work" tests/KnotModMenuSmoke.java
mkdir "$work/mods"
cp -- "$mod" "$menu" "$work/mods/"
(cd "$work" && "$JAVA_HOME/bin/java" -Djava.awt.headless=true -cp "$work:$classpath" KnotModMenuSmoke)
