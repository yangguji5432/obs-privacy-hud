"""Inspect the Java archive and byte-identical Alpha.11 PE bridge. Linux binutils and JDK 25."""
from hashlib import sha256
import json
from pathlib import Path
import re
import subprocess
import sys
import tempfile
from zipfile import ZipFile

EXPECTED_VERSION = "1.0.0"
BRIDGE_PATH = "natives/windows-x64/obsprivacy-spout-x64.dll"
BRIDGE_HASH = "38a251b6978ef9456ab9723c53950227d8735fa188d2b648a717549e3c5bd19e"
EXPECTED_RESOURCES = {
    "META-INF/MANIFEST.MF", "META-INF/licenses/LLVM-MinGW-runtime.txt",
    "META-INF/licenses/Spout2-BSD-2-Clause.txt", "assets/obsprivacy/icon.png",
    "META-INF/THIRD_PARTY_NOTICES.md", "META-INF/licenses/obs-overlay-reference-MIT.txt",
    "META-INF/licenses/MinGW-w64-runtime.txt", "META-INF/licenses/MinGW-w64-ZPL.txt",
    "META-INF/licenses/MinGW-w64-AUTHORS.txt",
    "fabric.mod.json", "obsprivacy.mixins.json", BRIDGE_PATH, BRIDGE_PATH + ".sha256",
}

jar = Path(sys.argv[1])
jdeps = sys.argv[2] if len(sys.argv) > 2 else "jdeps"
objdump = sys.argv[3] if len(sys.argv) > 3 else "objdump"
with ZipFile(jar) as archive:
    classes = [name for name in archive.namelist() if name.endswith(".class")]
    assert classes and all(name.startswith("local/obsprivacy/") for name in classes), "No bundled dependencies"
    resources = set(archive.namelist()) - set(classes)
    assert {n for n in resources if not n.endswith("/")} == EXPECTED_RESOURCES, "Unexpected archive asset"
    forbidden_refs = (
        b"com/sun/net/httpserver", b"java/net/", b"javax/imageio", b"java/awt/",
        b"javafx/", b"copyTextureToBuffer", b"obsprivacy-token", b"obsprivacy-url",
        b"Clipboard", b"GpuReadback", b"FrameJpeg", b"LatestMailbox", b"browser",
        b"javascript", b"jpegQuality", b"obsprivacy/Feed", b"obsprivacy/RawPixels",
    )
    for name in classes:
        data = archive.read(name)
        assert not any(marker in data for marker in forbidden_refs), name
    metadata = json.loads(archive.read("fabric.mod.json"))
    assert metadata["id"] == "obsprivacy" and metadata["version"] == EXPECTED_VERSION
    assert metadata["depends"]["minecraft"] == "=26.2"
    assert "Spout2" in metadata["description"] and "browser" not in metadata["description"].lower()
    dll = archive.read(BRIDGE_PATH)
    assert sha256(dll).hexdigest() == BRIDGE_HASH
    assert archive.read(BRIDGE_PATH + ".sha256").decode().strip() == BRIDGE_HASH
modules = subprocess.check_output([jdeps,"--ignore-missing-deps","--multi-release","25",
                                   "--print-module-deps",str(jar)],text=True).strip()
assert modules == "java.base", modules

with tempfile.TemporaryDirectory() as directory:
    native = Path(directory) / "bridge.dll"
    native.write_bytes(dll)
    dump = subprocess.check_output([objdump,"-p",str(native)],text=True)
    assert "pei-x86-64" in dump and "020b" in dump, "Expected Windows PE32+ x86-64"
exports = set(re.findall(r"Java_local_obsprivacy_SpoutNative_\w+",dump))
assert exports == {"Java_local_obsprivacy_SpoutNative_" + f for f in ("nAbi","nOpen","nSend","nClose")},exports
imports = {name.lower() for name in re.findall(r"DLL Name:\s+(\S+)",dump)}
windows = {"opengl32.dll","kernel32.dll","user32.dll","gdi32.dll","comctl32.dll","advapi32.dll",
           "shell32.dll","d3d11.dll","dxgi.dll","version.dll","winmm.dll"}
assert {n for n in imports if not n.startswith("api-ms-win-crt-")} == windows,imports
print(f"PASS: {len(classes)} own classes, java.base only; no listener/JPEG/readback code or embedded web resources.")
print("PASS: Exact Alpha.11 SHA-256, Windows x64 PE32+, four JNI exports and only expected Windows graphics/system imports.")
print("JAR SHA-256:",sha256(jar.read_bytes()).hexdigest())
