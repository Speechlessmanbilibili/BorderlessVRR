# BorderlessVRR

面向 Minecraft 26.3（NeoForge 与 Fabric 双端，纯客户端，零前置依赖）的超轻量 Mixin 模组，用于移除原版在 Windows 非独占无边框全屏下故意增加的 `+1` 像素宽度填充，使无边框全屏配合 DXGI Flip Model 交换链或 Vulkan 正常启用 G-Sync、FreeSync 等 VRR 技术。

## 技术原理

在 Minecraft 26.3 的 `com.mojang.blaze3d.platform.Window` 中，Mojang 为了规避传统 Windows OpenGL 全屏直通导致东亚输入法候选框无法显示的问题，针对 Windows 非独占全屏硬编码了 `BORDERLESS_FULLSCREEN_PADDING = 1`：

- 当系统为 Windows 且“独占全屏（`options.exclusiveFullscreen`）”关闭时，`useBorderlessFullscreenWindow()` 返回 `true`，转而调用 `applyBorderlessFullscreenWindow()` 将窗口尺寸设为 `(bounds.w() + 1, bounds.h())`（例如 4K 显示器被拉成 `3841×2160`）。
- 窗口宽度多出 1 像素后，Windows DWM 与显卡驱动将拒绝将其提升至 Independent Flip 直通翻转，强制走桌面合成输出，导致无边框模式下的 G-Sync、FreeSync 失效并增加合成延迟。

**BorderlessVRR** 通过极简 `WindowMixin` 在 Windows 非独占全屏路径上跳过该 `+1` 像素绕路，交回 MC 26.3 原生已实现的 SDL3 桌面无边框全屏路径（精确原生分辨率、零宽度填充），OpenGL 与 Vulkan 双渲染后端均直接兼容。

## 推荐搭配（NVIDIA 显卡）

在 **NVIDIA App** 或 **NVIDIA 控制面板** 中，针对 Minecraft 实际使用的 `javaw.exe`（或全局设置）：

1. 将 **Vulkan/OpenGL 现行方法** 设为**优先在 DXGI 交换链上分层**；
2. 保持**监视器技术**为 `G-SYNC Compatible` 或 `G-SYNC`（G-SYNC 开关维持**仅全屏模式**即可，精确分辨率 DXGI Flip Model 会进入 Independent Flip 正常触发 G-SYNC，无需开启容易拖低非游戏软件刷新率的“窗口和全屏模式”）；
3. 在 Minecraft 视频设置中开启**全屏**并关闭**独占全屏**。

此时 OpenGL 画面会经由现代 DXGI Flip Model 交换链输出，可同时获得精确原生分辨率无边框、真 G-Sync、低延迟、瞬时切屏与正常的 Windows 11 中文输入法候选框。

## 使用注意事项

- **纯客户端模组**：仅在客户端生效，无需服务端安装，可正常直连原版或任意模组多人服务器。
- **传统 OpenGL 兼容说明**：若使用未开启 DXGI 交换链分层的传统 OpenGL 驱动（含部分 AMD 或 Intel OpenGL 环境），移除 `+1` 像素填充后可能重新出现原版意图规避的输入法候选框被遮挡或切屏短暂黑屏现象；此时可优先尝试切换到 Vulkan 渲染后端、启用 `EXACT_WINDOW` 备选模式，或在配置文件中将 `enabled` 设为 `false` 还原原版行为。
- **配置生效时机**：修改 `config/borderlessvrr.json` 后需重启游戏生效。

## 配置文件（`config/borderlessvrr.json`）

首次启动自动生成，无需任何额外配置库：

```json
{
  "enabled": true,
  "mode": "SDL_BORDERLESS"
}
```

| 配置项 | 默认值 | 说明 |
| --- | --- | --- |
| `enabled` | `true` | 总开关，设为 `false` 可完全恢复 MC 26.3 原版行为 |
| `mode` | `"SDL_BORDERLESS"` | `"SDL_BORDERLESS"`（默认）：走原版原生 SDL3 精确无边框桌面全屏；`"EXACT_WINDOW"`（备选）：保留原版无边框窗口路径，仅剥离 `+1` 像素宽度填充与帧缓冲扣减 |

## 本地构建与测试

需安装 Java 25（例如 Azul Zulu 25）：

```powershell
# Windows (PowerShell)
$env:JAVA_HOME = '<path-to-jdk-25>'
.\gradlew.bat :common:test :neoforge:build :fabric:build --no-daemon
```

```bash
# Linux / macOS
JAVA_HOME='<path-to-jdk-25>' ./gradlew :common:test :neoforge:build :fabric:build --no-daemon
```

构建产物位于：

- NeoForge：`neoforge/build/libs/borderlessvrr-<mc_version>-<mod_version>-neoforge.jar`
- Fabric：`fabric/build/libs/borderlessvrr-<mc_version>-<mod_version>-fabric.jar`

## 开源许可

本项目采用 [GNU Lesser General Public License v3.0 or later](LICENSE) 开源许可协议。
