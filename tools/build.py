"""Build the pinned obsprivacy Fabric project without redistributing the game or its dependencies."""
import argparse
import hashlib
import json
import os
from pathlib import Path
import shutil
import subprocess
import sys
import urllib.request
from zipfile import ZIP_DEFLATED, ZipFile, ZipInfo

ROOT = Path(__file__).resolve().parents[1]
NATIVE = "natives/windows-x64/obsprivacy-spout-x64.dll"
NATIVE_SHA = "38a251b6978ef9456ab9723c53950227d8735fa188d2b648a717549e3c5bd19e"
VERSION = "1.0.1-ui.2"
FIXED_DATE = (2026, 12, 10, 0, 0, 0)

def verify(path, expected):
    return path.is_file() and hashlib.sha1(path.read_bytes()).hexdigest() == expected

def obtain_dependencies(cache):
    cache.mkdir(parents=True, exist_ok=True)
    for item in json.loads((ROOT / "DEPENDENCIES.json").read_text(encoding="utf-8")):
        path = cache / item["file"]
        if not verify(path, item["sha1"]):
            temporary = path.with_suffix(".download")
            try:
                urllib.request.urlretrieve(item["url"], temporary)
                if not verify(temporary, item["sha1"]):
                    raise RuntimeError(f"Invalid upstream dependency checksum: {item['file']}")
                temporary.replace(path)
            finally:
                temporary.unlink(missing_ok=True)
    with ZipFile(cache / "loader.jar") as archive:
        mixin_data = archive.read("META-INF/jars/mixinextras-fabric-0.5.5.jar")
    (cache / "mixinextras.jar").write_bytes(mixin_data)
    print("Dependency hashes verified. Runtime and game dependencies will not be packaged.", flush=True)

def jdk_tools():
    names = [n + (".exe" if os.name == "nt" else "") for n in ("java", "javac", "javap")]
    java_home = os.environ.get("JAVA_HOME")
    tools = [str(Path(java_home) / "bin" / n) if java_home else shutil.which(n) for n in names]
    if not all(t and Path(t).is_file() for t in tools):
        raise RuntimeError("Set JAVA_HOME to a complete JDK 25 or newer.")
    return tools

def files(root, pattern):
    return sorted(root.rglob(pattern), key=lambda p: p.relative_to(root).as_posix())

def write_file(archive, name, data):
    info = ZipInfo(name, FIXED_DATE)
    info.create_system = 3
    info.external_attr = 0o100644 << 16
    archive.writestr(info, data, compress_type=ZIP_DEFLATED, compresslevel=9)

def build(options):
    cache = options.cache
    work = options.work
    if options.native_jar:
        with ZipFile(options.native_jar) as mod:
            dll = mod.read(NATIVE)
    else:
        dll_path = options.native_dll or ROOT / "build" / "native-payload" / NATIVE
        if not dll_path.is_file():
            raise RuntimeError("Supply --native-jar <previous/release JAR>, --native-dll, or build the bridge with native/build-windows-x64.sh.")
        dll = dll_path.read_bytes()
    if hashlib.sha256(dll).hexdigest() != NATIVE_SHA:
        raise RuntimeError("Native binary does not match the release-pinned SHA-256.")

    java, javac, javap = jdk_tools()
    obtain_dependencies(cache)
    classes = work / "classes"
    test_classes = work / "test"
    for build_dir in (classes, test_classes):
        if build_dir.exists():
            shutil.rmtree(build_dir)
        build_dir.mkdir(parents=True)
    javac_base = [javac, "-proc:none", "--release", "25", "-encoding", "UTF-8"]
    deps = str(cache / "*")
    subprocess.run(javac_base + ["-cp", deps, "-d", str(classes)]
                   + [str(p) for p in files(ROOT / "src/main/java", "*.java")], check=True, cwd=ROOT)
    entries = {"META-INF/MANIFEST.MF": b"Manifest-Version: 1.0\r\n\r\n",
               "META-INF/THIRD_PARTY_NOTICES.md": (ROOT / "THIRD_PARTY_NOTICES.md").read_bytes(),
               NATIVE: dll, NATIVE + ".sha256": (NATIVE_SHA + "\n").encode("ascii")}
    resources = ROOT / "src/main/resources"
    info = json.loads((resources / "fabric.mod.json").read_text(encoding="utf-8"))
    if info["version"] != VERSION:
        raise RuntimeError("Build script and Fabric metadata disagree about the release version.")
    for tree in (classes, resources):
        for p in files(tree, "*"):
            if p.is_file():
                name = p.relative_to(tree).as_posix()
                if name in entries:
                    raise RuntimeError(f"Duplicate archive entry: {name}")
                entries[name] = p.read_bytes()
    output = options.output
    output.parent.mkdir(parents=True, exist_ok=True)
    temporary = output.with_suffix(".jar.tmp")
    try:
        with ZipFile(temporary, "w") as archive:
            for name, data in sorted(entries.items()):
                write_file(archive, name, data)
        if options.test:
            tests = files(ROOT / "tests", "*Test.java")
            classpath = os.pathsep.join((deps, str(classes)))
            subprocess.run(javac_base + ["-cp", classpath, "-d", str(test_classes)]
                           + [str(p) for p in tests], check=True, cwd=ROOT)
            for source in tests:
                subprocess.run([java, "-Djava.awt.headless=true", "-cp", classpath+os.pathsep+str(test_classes),
                                "local.obsprivacy."+source.stem], check=True, cwd=ROOT)
            subprocess.run([sys.executable, str(ROOT/"tests/verify_targets.py"), str(cache/"client-26.3.jar"), javap],
                           check=True, cwd=ROOT)
        temporary.replace(output)
    finally:
        temporary.unlink(missing_ok=True)
    print(hashlib.sha256(output.read_bytes()).hexdigest(), output, flush=True)

def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--cache", type=Path, default=ROOT/".deps")
    parser.add_argument("--work", type=Path, default=ROOT/"build/java")
    parser.add_argument("--output", type=Path, default=ROOT/f"mod/obsprivacy-{VERSION}+mc26.3.jar")
    native = parser.add_mutually_exclusive_group()
    native.add_argument("--native-jar", type=Path)
    native.add_argument("--native-dll", type=Path)
    parser.add_argument("--test", action="store_true")
    options = parser.parse_args()
    for key, value in vars(options).items():
        if isinstance(value, Path):
            setattr(options, key, value.resolve())
    build(options)

if __name__ == "__main__":
    main()
