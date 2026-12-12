# OBS Privacy HUD · 界面预览版

**版本：1.0.1-ui.2（Minecraft 26.3 Fabric）**。此包延续新版设置界面，新增一个默认关闭的「Esc／配置」开关。Spout2 DLL、原有设置和两个入口保留。

适用于 **Minecraft Java 26.3 / Fabric** 的直播画面过滤模组。它把筛选后的游戏画面直接通过 Spout2 送给 OBS。你在游戏里照常看到 HUD；观众看到什么，由模组设置决定。没有浏览器源、帧编码服务或网络监听。

## 安装和使用

1. 需要 **Windows x64、Minecraft 26.3、Fabric Loader 0.20.1 或更新版本、Java 25 或更新版本**。Minecraft 使用 OpenGL，且 Minecraft 与 OBS 使用同一块显卡。Mod Menu 可选；Fabric API 不是本模组的硬性依赖。
2. 关闭游戏。取本次提供的 `obsprivacy-1.0.1-ui.2+mc26.3.jar`，放进当前实例的 `mods` 文件夹。若已经装了旧版 OBS Privacy HUD，先移走旧 JAR，不要同时加载。原设置会保留。
3. 安装与 OBS 版本兼容的 [Off World Live Spout2 接收插件](https://github.com/Off-World-Live/obs-spout2-plugin/releases)。**OBS 31.x** 可看[对应的旧版本发布页](https://github.com/Off-World-Live/obs-spout2-plugin/releases/tag/1.10.0)；该页的安装包文件名标为 `v1.9.0`。不要按文件名猜兼容版本。
4. 进入 Minecraft 世界。在 OBS 的独立测试场景添加 **Spout2 Capture**，手动选择准确的发送器 **`OBS Privacy HUD - Minecraft`**。不要选“第一个可用发送器”。建议只在它下面放黑色色源，不要叠游戏捕获、窗口捕获或显示器捕获。音频另外采集。
5. 游戏里打开 **Esc → OBS 设置**，或使用 **Mod Menu → OBS Privacy HUD → 配置**。先录十几秒，分别检查普通游戏、背包、箱子和退出世界时 OBS 实际拍到了什么，再开始直播。

## 新界面怎么用

- 「观众可见」放在前面：八项显示开关独立。「仅世界画面」相当于旧版「全隐藏」，打开后临时覆盖这八项，原选项仍保留。
- 大窗口并排显示观众和输出栏。小窗口切「观众可见／输出」，更矮的窗口另有「其他叠层」。用 Tab 移动焦点，用空格或回车操作；保存后才应用。
- 发送端标签仅表示 Minecraft 侧的状态，不能确认 OBS 已经接收。到 OBS 预览检查；帧率为目标、分辨率为上限。

## 可以控制什么？

- **全隐藏**：OBS 只看实时世界，不重放 GUI；此项优先于其他所有显示开关。
- **Esc／配置**（默认关）：可显示原版 Esc 暂停菜单、从 Mod Menu 的「配置」按钮直接打开的模组配置首页，以及从 Esc 进入的本模组设置。模组列表、另开的子页、聊天输入、确认和服务器页面不会因此开放。背包与容器仍各自控制。配置值及输入内容可能出现在 OBS 中；避免在直播时打开有密钥等敏感信息的页面。
- **显示模组 HUD**：只控制 OBS。默认开启，保留升级前的行为。关闭时保留识别到的原版 HUD、允许显示的原版背包/容器，过滤未识别的 GUI 元素及已识别的 Fabric HUD / 屏幕回调。
- 独立控制原版聊天、计分板、Tab 列表、F3、背包、箱子/容器，以及输出分辨率和帧率（30 / 60 FPS）。
- 建议从 720p / 30 FPS 开始，再按显卡负荷调高。容器开启后，SkyBlock 里用原版箱子界面实现的菜单、内容也可能显示。

## 已知限制

- 配置页入口以 **Mod Menu 21.0.3** 验证；其它版本只有在调用路径匹配时才支持，不兼容时不会开放其配置页。独立快捷键或命令直接打开的页面不在此范围内。第三方配置首页自身绘制的内容无法逐项识别或遮盖；原版背景模糊不重放。

- 模组 HUD 开关不是对所有模组绘制的无条件保证。画进世界里的路标、浮字，或直接混入原版渲染的模组内容，可能仍会显示。私有菜单打开时，不明元素仍按更严格的规则隐藏。如果模组替换了某个原版 HUD，关闭模组 HUD 后该元素可能整个消失。
- Spout2 使用 Windows 当前会话内的共享纹理。同一会话内的其他 Spout 接收器也可以读取；它不是访问控制或加密。隐私收紧、分辨率变化或退出世界时，发送器会尝试清黑并撤下；已经出现在 OBS、录像或直播里的帧无法撤回。OBS 或系统卡死时也不能保证已经显示的帧被擦掉。
- Windows ARM、其他系统、Vulkan 或无法建立 OpenGL/D3D11 纹理共享时，不会回退到未经筛选的游戏画面。

## 从源码构建

需要 **JDK 25+ 和 Python 3.10+**。构建器从官方分发点下载校验过的依赖，Minecraft 客户端不随本仓库或成品 JAR 分发。源码仓库不包含预编译 DLL；可从本项目已发布的 JAR 提取匹配的 DLL，也可按 [原生桥接构建说明](native/BUILD-AND-VERIFY.md) 独立从源码编译。两条路径都校验内嵌 DLL 的 SHA‑256。

Windows PowerShell，复用已发布 JAR 内的桥接：

```powershell
$env:JAVA_HOME = 'C:\Program Files\Java\jdk-25'
.\build.ps1 -NativeJar 'C:\Downloads\obsprivacy-1.0.0+mc26.3.jar' -Test
```

Linux / WSL，已下载发布 JAR 时：

```bash
export JAVA_HOME=/path/to/jdk-25
bash build.sh --native-jar /path/to/obsprivacy-1.0.0+mc26.3.jar --test
```

文件输出到 `mod/obsprivacy-1.0.1-ui.2+mc26.3.jar`。构建和测试不会安装模组、启动游戏或改动 OBS。Fabric 元数据版本是 `1.0.1-ui.2`。此预览包没有替换正式发布。

## 致谢与第三方许可

概念参考 [zziger/obs-overlay](https://github.com/zziger/obs-overlay)，本项目采用独立的 Minecraft 26.3 渲染及 Spout2 输出实现，不包含原项目的 MinHook。详见 [第三方声明](THIRD_PARTY_NOTICES.md)；各组件许可仅适用于对应组件。本版本未为项目自身声明通用开源许可证。

本项目与 Mojang、Hypixel、OBS 或 Spout2 官方无从属关系。
