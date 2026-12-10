#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
: "${SPOUT_SOURCE:?Path of verified Spout2 checkout}"
: "${LLVM_MINGW:?Path to verified LLVM MinGW toolchain}"
: "${JAVA_HOME:?Path to build host JDK (JNI header files)}"
SRC="$SPOUT_SOURCE/SPOUTSDK/SpoutGL"
CXX="$LLVM_MINGW/bin/x86_64-w64-mingw32-clang++"
OUT="../build/native-payload/natives/windows-x64/obsprivacy-spout-x64.dll"
mkdir -p "$(dirname "$OUT")"
sources=(Spout SpoutCopy SpoutDirectX SpoutFrameCount SpoutGL SpoutGLextensions SpoutReceiver SpoutSender SpoutSenderNames SpoutSharedMemory SpoutUtils)
objects=()
mkdir -p ../build/win64/include/GL
# The Windows source uses case-insensitive spelling for this SDK header.
printf '#include <GL/gl.h>\n' > ../build/win64/include/GL/GL.h
compat="-I../build/win64/include"
pids=()
for name in "${sources[@]}" ; do
  "$CXX" -std=c++20 -O2 -DNDEBUG -DSPOUT_BUILD_STATIC -msse4.1 "$compat" -c "$SRC/$name.cpp" -o "../build/win64/$name.o" &
  pids+=("$!")
  objects+=("../build/win64/$name.o")
done
for job in "${pids[@]}"; do wait "$job"; done
"$CXX" -std=c++20 -O2 -DNDEBUG -DSPOUT_BUILD_STATIC "$compat" -I"$SRC" -I"$JAVA_HOME/include" -I"$JAVA_HOME/include/linux" \
  -shared -static -Wl,--no-insert-timestamp obsprivacy_spout.cpp "${objects[@]}" \
  -lopengl32 -lkernel32 -luser32 -lgdi32 -lwinspool -lcomdlg32 -lcomctl32 -ladvapi32 -lshell32 -lole32 -loleaut32 \
  -luuid -lodbc32 -lodbccp32 -ld3d9 -ld3d11 -ldxgi -lversion -lwinmm -o "$OUT"
sha256sum "$OUT"
sha256sum "$OUT" | cut -d' ' -f1 > "$OUT.sha256"
