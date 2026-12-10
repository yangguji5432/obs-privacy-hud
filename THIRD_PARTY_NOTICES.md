# 第三方声明 / Third-party notices

本文件只说明第三方代码、参考和构建依赖，不为 OBS Privacy HUD 项目自身授予额外许可。许可文本在源码的 `src/main/resources/META-INF/licenses/`，也随发布 JAR 放在 `META-INF/licenses/`。

| 组件 | 本项目使用方式 | 通知 |
| --- | --- | --- |
| Spout2 SDK 2.007.018 | 选取上游 SpoutGL 的代码，与本项目的 Windows x64 JNI 桥接静态链接；随发布 JAR 提供，不随源码仓库提供预编译产物。 | Lynn Jarvis，BSD-2-Clause，见 `Spout2-BSD-2-Clause.txt`；[固定源码/许可证](https://github.com/leadedge/Spout2/blob/6b68a5b4fdeca6130b851e5f9366467a844860e5/LICENSE)。 |
| LLVM-MinGW 20261202 / LLVM C++ 运行时 | 跨平台编译工具链与随桥接链接的 LLVM 运行时部分。不分发工具链本身。 | 上游文本保留在 `LLVM-MinGW-runtime.txt`；[工具链发布](https://github.com/mstorsjo/llvm-mingw/releases/tag/20261202)。 |
| mingw-w64 / MinGW-w64 CRT | 用工具链的 Win64 运行时与系统导入库构建桥接；单独的 Windows 系统 DLL 不随本项目分发。 | 依 [固定运行时通知](https://github.com/mingw-w64/mingw-w64/blob/44440eafbd82db5accf0d0adb7ae07caf405a816/COPYING.MinGW-w64-runtime/COPYING.MinGW-w64-runtime.txt)，原许可证、运行时通知与贡献者名单保存在 `MinGW-w64-*.txt`。 |
| zziger/obs-overlay | 设计参考。当前 Java 实现、桥接和图标不取自其发行产物，未打包其源文件、资源或 MinHook。 | Artem Dzhemesiuk，MIT；为保持参考项目归属，保留 `obs-overlay-reference-MIT.txt`，[固定上游许可证](https://github.com/zziger/obs-overlay/blob/f0079170add6b5b4dcc3807c741ebad752314a19/LICENSE)。 |
| Mojang、Fabric Loader、Mixin/MixinExtras、Fabric API、Mod Menu 等 | 构建期从官方分发地址分别下载；运行使用游戏和用户现有实例中的依赖。与可选 API 互操作，不捆绑这些依赖。 | 地址与校验值见 `DEPENDENCIES.json`；各自权利归原权利人。 |
| Off World Live OBS Spout2 接收插件 | 用户按 OBS 版本自行安装的接收端。未包含安装包或插件源代码。 | [官方项目与各版本发布](https://github.com/Off-World-Live/obs-spout2-plugin/releases)。 |
