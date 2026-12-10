# OBS Privacy HUD

这是 **`mc26.2` 分支**，只支持 **Minecraft Java 26.2 正式版 / Fabric**。

这是一个直播画面过滤模组。它把筛选后的游戏画面直接通过 Spout2 送给 OBS。你在游戏里照常看到 HUD；观众看到什么，由模组设置决定。没有浏览器源、帧编码服务或网络监听。

## 安装和使用

1. 需要 **Windows x64、Minecraft 26.2、Fabric Loader 0.20.1 或更新版本、Java 25 或更新版本**。Minecraft 使用 OpenGL，且 Minecraft 与 OBS 使用同一块显卡。Mod Menu 可选；Fabric API 不是本模组的硬性依赖。
2. 关闭游戏。在 [v1.0.0 的 Assets](https://github.com/yangguji5432/obs-privacy-hud/releases/tag/v1.0.0) 中选 `obsprivacy-1.0.0+mc26.2.jar`，放进当前实例的 `mods` 文件夹。若已经装了旧版 OBS Privacy HUD，先移走旧 JAR，不要同时加载。原设置会保留。26.3 玩家请选同一个发布页的 `+mc26.3.jar`，两份不能混用。
3. 安装与 OBS 版本兼容的 [Off World Live Spout2 接收插件](https://github.com/Off-World-Live/obs-spout2-plugin/releases)。**OBS 31.x** 可看[对应的旧版本发布页](https://github.com/Off-World-Live/obs-spout2-plugin/releases/tag/1.10.0)；该页的安装包文件名标为 `v1.9.0`。不要按文件名猜兼容版本。
4. 进入 Minecraft 世界。在 OBS 的独立测试场景添加 **Spout2 Capture**，手动选择准确的发送器 **`OBS Privacy HUD - Minecraft`**。不要选“第一个可用发送器”。建议只在它下面放黑色色源，不要叠游戏捕获、窗口捕获或显示器捕获。音频另外采集。
5. 游戏里打开 **Esc → OBS 设置**，或使用 **Mod Menu → OBS Privacy HUD → 配置**。先录十几秒，分别检查普通游戏、背包、箱子和退出世界时 OBS 实际拍到了什么，再开始直播。

## 可以控制什么？

- **全隐藏**：OBS 只看实时世界，不重放 GUI；此项优先于其他所有 HUD、背包和容器开关。
- **显示模组 HUD**：只控制 OBS。默认开启，保留升级前的行为。关闭时保留识别到的原版 HUD、允许显示的原版背包/容器，过滤未识别的 GUI 元素及已识别的 Fabric HUD / 屏幕回调。
- 独立控制原版聊天、计分板、Tab 列表、F3、背包、箱子/容器，以及输出分辨率和帧率（30 / 60 FPS）。
- 建议从 720p / 30 FPS 开始，再按显卡负荷调高。容器开启后，SkyBlock 里用原版箱子界面实现的菜单、内容也可能显示。

## 已知限制

- 模组 HUD 开关不是对所有模组绘制的无条件保证。画进世界里的路标、浮字，或直接混入原版渲染的模组内容，可能仍会显示。私有菜单打开时，不明元素仍按更严格的规则隐藏。如果模组替换了某个原版 HUD，关闭模组 HUD 后该元素可能整个消失。
- Spout2 使用 Windows 当前会话内的共享纹理。同一会话内的其他 Spout 接收器也可以读取；它不是访问控制或加密。隐私收紧、分辨率变化或退出世界时，发送器会尝试清黑并撤下；已经出现在 OBS、录像或直播里的帧无法撤回。OBS 或系统卡死时也不能保证已经显示的帧被擦掉。
- Windows ARM、其他系统、Vulkan 或无法建立 OpenGL/D3D11 纹理共享时，不会回退到未经筛选的游戏画面。

## 从源码构建

需要 **JDK 25+ 和 Python 3.10+**。构建器从官方分发点下载校验过的依赖，Minecraft 客户端不随本仓库或成品 JAR 分发。源码仓库不包含预编译 DLL；可从本项目已发布的 JAR 提取匹配的 DLL，也可按 [原生桥接构建说明](native/BUILD-AND-VERIFY.md) 独立从源码编译。两条路径都校验内嵌 DLL 的 SHA‑256。

Windows PowerShell，复用已发布 JAR 内的桥接：

```powershell
$env:JAVA_HOME = 'C:\Program Files\Java\jdk-25'
.\build.ps1 -NativeJar 'C:\Downloads\obsprivacy-1.0.0+mc26.2.jar' -Test
```

Linux / WSL，已下载发布 JAR 时：

```bash
export JAVA_HOME=/path/to/jdk-25
bash build.sh --native-jar /path/to/obsprivacy-1.0.0+mc26.2.jar --test
```

文件输出到 `mod/obsprivacy-1.0.0+mc26.2.jar`。构建和测试不会安装模组、启动游戏或改动 OBS。Fabric 元数据版本是 `1.0.0`。

**26.2 源码在 [`mc26.2` 分支](https://github.com/yangguji5432/obs-privacy-hud/tree/mc26.2)**。发布页自动生成的 “Source code” ZIP/TAR 来自 `v1.0.0` 标签所指的 26.3 写法，不能用来构建 26.2；请下载本分支。

## 致谢与第三方许可

概念参考 [zziger/obs-overlay](https://github.com/zziger/obs-overlay)，本项目采用独立的 Minecraft 26.2 渲染及 Spout2 输出实现，不包含原项目的 MinHook。详见 [第三方声明](THIRD_PARTY_NOTICES.md)；各组件许可仅适用于对应组件。本版本未为项目自身声明通用开源许可证。

本项目与 Mojang、Hypixel、OBS 或 Spout2 官方无从属关系。
