# 从源码编译 Windows x64 桥接

需要 Linux x86‑64（例如 WSL）、一套 Linux JDK 25（提供 JNI 头文件）、GNU 基础工具和事先校验的两份官方文件：

| 输入 | SHA-256 |
| --- | --- |
| [Spout2 2.007.018 源码归档](https://codeload.github.com/leadedge/Spout2/tar.gz/refs/tags/2.007.018)，Git 提交 `6b68a5b4fdeca6130b851e5f9366467a844860e5` | `8200dd90b20cc0b2acbb3879f907b62b83f596c99a4c6ba0c61c38c94cdafcc5` |
| [LLVM-MinGW 20261202，Ubuntu 22.04 x86‑64 主机 / UCRT 目标](https://github.com/mstorsjo/llvm-mingw/releases/download/20261202/llvm-mingw-20261202-ucrt-ubuntu-22.04-x86_64.tar.xz) | `a6e2251b0e80035795726afe6b8f5be7c095826ff28434188ce18c4b82f0802b` |

```bash
export JAVA_HOME=/path/to/linux-jdk-25
export SPOUT_SOURCE=/path/to/Spout2-2.007.018
export LLVM_MINGW=/path/to/llvm-mingw-20261202-ucrt-ubuntu-22.04-x86_64
bash native/build-windows-x64.sh
bash build.sh --test
```

原生输出为 `build/native-payload/natives/windows-x64/obsprivacy-spout-x64.dll`，发布版的固定 SHA‑256 是 `38a251b6978ef9456ab9723c53950227d8735fa188d2b648a717549e3c5bd19e`。构建器拒绝打包不匹配的 DLL。也可使用 `build.sh --native-dll /path/to/dll --test` 将匹配的桥接打包，或用 Windows 的 `build.ps1 -NativeDll 'C:\path\to\dll' -Test`。成品桥接有完整性校验，未做 Authenticode 签名。

v1.0.0 的工具链使用 Linux OpenJDK 25.0.5.1（Zulu25.38+201-CA）。JAR 打包固定顺序和时间戳；逐字节比较时需用匹配的 JDK、Python/zlib 和桥接。仅下载 JAR 使用模组不需要安装这些构建工具。

`--test` 会运行政策回归和精确 Minecraft 26.3 客户端字节码检查。`tests/verify_package.py` 使用 JDK `jdeps` 和 GNU `objdump` 检查成品依赖、PE 架构及打包内容。`tests/run-knot-smoke.sh` 需要准备真实 Fabric/Minecraft JVM 依赖集合，可附加官方 Fabric API 0.169.0+26.3 JAR 用无界面方式检查实际 Mixin 和回调绑定。无界面检查不等同于真实 GPU、驱动或直播验证。
