<div align="center">

# BorderlessVRR

**在 Windows 下为 Minecraft 26.3 无边框全屏恢复原生精确分辨率、Independent Flip 与 G-Sync、FreeSync 等 VRR 支持。**

[![CI](https://img.shields.io/github/actions/workflow/status/Speechlessmanbilibili/BorderlessVRR/ci.yml?branch=main&style=flat-square&label=CI)](https://github.com/Speechlessmanbilibili/BorderlessVRR/actions/workflows/ci.yml)
[![Release](https://img.shields.io/github/v/release/Speechlessmanbilibili/BorderlessVRR?style=flat-square&color=3fb950)](https://github.com/Speechlessmanbilibili/BorderlessVRR/releases)
[![Status](https://img.shields.io/badge/Status-Archived-lightgrey?style=flat-square)](https://github.com/Speechlessmanbilibili/BorderlessVRR)
[![License](https://img.shields.io/github/license/Speechlessmanbilibili/BorderlessVRR?style=flat-square&color=2f81f7)](LICENSE)
[![Minecraft](https://img.shields.io/badge/Minecraft-26.3-orange?style=flat-square)](https://github.com/Speechlessmanbilibili/BorderlessVRR/releases)
[![Loaders](https://img.shields.io/badge/Loaders-Fabric%20%7C%20NeoForge-blueviolet?style=flat-square)](https://github.com/Speechlessmanbilibili/BorderlessVRR/releases)

[English](README.md) | **简体中文**

</div>

---

> [!WARNING]
> **本仓库已归档，不再维护。**
>
> 经 Windows 11 与 NVIDIA OpenGL 环境实机测试（即便已开启“优先在 DXGI 交换链上分层”），移除 Mojang 为 Windows 非独占无边框设置的 `+1` 像素宽度填充后，精确分辨率的 OpenGL 窗口仍会被系统与显卡驱动直接提升为与独占全屏等同的接管状态：**切屏同样黑屏，且依然无法兼容 Windows 系统输入法候选框**。
>
> 在 OpenGL 后端下，该方案的实际体验几乎完全等同于原版自带的**独占全屏**，既未保住无边框瞬时切屏与系统输入法优势，也反向印证了 Mojang 原版 `BORDERLESS_FULLSCREEN_PADDING = 1` 绕路的必要性。若在 Windows OpenGL 下需要 G-Sync 或 FreeSync，建议直接使用原版**独占全屏**（按需配合 IMBlocker 等模组的游戏内自绘候选框）。本仓库现转为只读归档，仅作技术验证留档。

**BorderlessVRR** 是一款基于 LGPL-3.0-or-later 协议开源的超轻量 Minecraft 26.3 Mixin 模组，用于移除原版在 Windows 非独占无边框全屏下故意增加的 `+1` 像素宽度填充（`BORDERLESS_FULLSCREEN_PADDING = 1`），让无边框全屏配合 DXGI Flip Model 交换链或 Vulkan 正常进入 **Independent Flip**，从而启用 G-Sync、FreeSync 等可变刷新率技术。

- **轻量零前置依赖**：NeoForge 与 Fabric 26.3 双端均无需任何第三方依赖库，放入 `mods/` 目录即用。
- **纯客户端与多人友好**：仅在客户端生效，无需服务端安装，可正常直连单人世界、原版服务器或任意模组多人服务器。
- **双后端兼容且精准生效**：兼容 RenderPearl 的 OpenGL（DXGI Flip Model 交换链）与 Vulkan 渲染后端，在 macOS 与 Linux 上自动保持静默无副作用。

## 支持版本与下载

可直接前往 [GitHub Releases](https://github.com/Speechlessmanbilibili/BorderlessVRR/releases) 页面获取预构建产物：

| Minecraft 版本 | 支持加载器 | Java 要求 | 备注 |
| --- | --- | --- | --- |
| 26.3 | Fabric、NeoForge | Java 25 及以上 | 纯客户端，无强制第三方依赖 |

## 技术原理与工作模式

在 Minecraft 26.3 的 `com.mojang.blaze3d.platform.Window` 中，Mojang 为了规避传统 Windows OpenGL 全屏直通导致东亚输入法候选框无法显示的问题，针对 Windows 非独占全屏硬编码了 `BORDERLESS_FULLSCREEN_PADDING = 1`：

- 当系统为 Windows 且开启**全屏**、关闭**独占全屏**（`options.exclusiveFullscreen`）时，`useBorderlessFullscreenWindow()` 返回 `true`，转而调用 `applyBorderlessFullscreenWindow()` 将无边框窗口尺寸设为 `(bounds.w() + 1, bounds.h())`（例如 4K 显示器被拉成 `3841×2160`）。
- 窗口宽度超出原生分辨率 1 像素后，Windows DWM 与显卡驱动将拒绝将其提升至 **Independent Flip** 直通翻转，强制退回桌面合成输出，导致无边框模式下的 G-Sync 与 FreeSync 失效并增加显示延迟。

**BorderlessVRR** 通过极简 `WindowMixin` 仅在 Windows 非独占全屏路径介入，提供两种模式：

- **`SDL_BORDERLESS`**（默认推荐）：在原版准备走 `+1` 像素绕路时使 `useBorderlessFullscreenWindow()` 返回 `false`，交由 MC 26.3 原生已实现的 SDL3 桌面无边框全屏（`SDL_SetWindowFullscreenMode(null)` 与 `SDL_SetWindowFullscreen(true)`）按精确原生分辨率输出。
- **`EXACT_WINDOW`**（备选兼容）：保留原版无边框窗口路径，仅剥离传给 `setWindowSizeAndPosition` 的 `+1` 像素宽度填充并同步将 `framebufferWidthPadding()` 归零。

## 推荐搭配与使用注意

### NVIDIA 显卡推荐设置（OpenGL 走 DXGI Flip Model）

在 **NVIDIA App** 或 **NVIDIA 控制面板**中，针对 Minecraft 实际使用的 `javaw.exe`（或全局设置）：

1. 将 **Vulkan/OpenGL 现行方法**设为**优先在 DXGI 交换链上分层**；
2. 保持**监视器技术**为 `G-SYNC Compatible` 或 `G-SYNC`（G-SYNC 开关维持**仅全屏模式**即可，精确分辨率 DXGI Flip Model 会进入 Independent Flip 正常触发 G-SYNC，无需开启容易拖低非游戏软件刷新率的“窗口和全屏模式”）；
3. 在 Minecraft **视频设置**中开启**全屏**并关闭**独占全屏**。

按上述设置可让 OpenGL 通过 DXGI Flip Model 交换链输出；但如上方归档说明所述，在 Windows 11 OpenGL 实机测试中，精确分辨率无边框仍会触发切屏黑屏且遮挡系统输入法候选框，整体表现与原版自带独占全屏无异。

### 兼容性与排障说明

- **传统 OpenGL 兼容说明**：若使用未开启 DXGI 交换链分层的传统 OpenGL 驱动（含部分 AMD 或 Intel OpenGL 环境），移除 `+1` 像素填充后可能重新出现原版意图规避的输入法候选框被遮挡或切屏短暂黑屏现象。此时可优先尝试切换 Vulkan 渲染后端、启用 `EXACT_WINDOW` 备选模式，或在配置文件中将 `enabled` 设为 `false` 还原原版行为。
- **主流渲染模组兼容**：已在 Minecraft 26.3 下验证与 Sodium 0.9.4、Iris 1.12.3 及 Reese's Sodium Options 零 Mixin 冲突。
- **配置生效时机**：修改 `config/borderlessvrr.json` 后需重启游戏生效。

## 配置文件

首次启动自动在 `config/borderlessvrr.json` 生成默认配置，无需任何配置库前置。若手工编辑出现 JSON 语法错误或读取异常，模组会自动回退使用内存默认值且绝不覆写原文件。

| 配置项 | 默认值 | 说明 |
| --- | --- | --- |
| `enabled` | `true` | 总开关，设为 `false` 可完全恢复 MC 26.3 原版行为 |
| `mode` | `"SDL_BORDERLESS"` | `"SDL_BORDERLESS"`（默认）：走原版原生 SDL3 精确无边框桌面全屏；`"EXACT_WINDOW"`（备选）：保留原版无边框窗口路径，仅剥离 `+1` 像素宽度填充与帧缓冲扣减 |

<details>
<summary>展开查看 <code>config/borderlessvrr.json</code> 默认配置参考</summary>

```json
{
  "enabled": true,
  "mode": "SDL_BORDERLESS"
}
```

</details>

## 项目结构与本地构建

仓库将通用 Mixin 与配置逻辑同加载器薄封装清晰解耦：

- `common/`：共用 `WindowMixin`、`BorderlessVrrConfig`、`BorderlessVrrConstants`、Mixin 清单与 JUnit 5 单元测试（含基于 JDK 25 `java.lang.classfile` 的 MC 26.3 `Window.class` 字节码契约校验）。
- `neoforge/`：NeoForge 26.3 纯客户端入口（`@Mod(dist = Dist.CLIENT)`）与 `neoforge.mods.toml`。
- `fabric/`：Fabric 26.3 纯客户端 `PreLaunchEntrypoint` 入口与 `fabric.mod.json`。

构建需安装 Java 25（例如 Azul Zulu 25）：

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

## 官方下载与防伪校验

BorderlessVRR 的官方预构建产物**仅**发布于本仓库 [GitHub Releases](https://github.com/Speechlessmanbilibili/BorderlessVRR/releases)，自 `v1.0.1` 起同时提供 `SHA256SUMS.txt` 哈希表与 GitHub 官方签发的构建来源证明，可使用以下命令校验任意 JAR 是否为本仓库官方构建：

```bash
gh attestation verify borderlessvrr-<mc>-<ver>-<loader>.jar --repo Speechlessmanbilibili/BorderlessVRR
```

更多校验步骤与防伪指引见 [SECURITY.md](SECURITY.md)。

## 开源许可

本项目采用 [GNU Lesser General Public License v3.0 or later](LICENSE)（`LGPL-3.0-or-later`）开源，该协议并入 [GNU General Public License v3.0](COPYING.GPL)。各文件具体许可信息详见 [REUSE.toml](REUSE.toml) 与 `LICENSES/`。

---

*非 Minecraft 官方产品，未经 Mojang 或 Microsoft 批准或与其相关联。*
