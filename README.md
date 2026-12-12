<div align="center">

# BorderlessVRR

**Enable true G-Sync, FreeSync, and Independent Flip in Minecraft 26.3 borderless fullscreen on Windows.**

[![CI](https://img.shields.io/github/actions/workflow/status/Speechlessmanbilibili/BorderlessVRR/ci.yml?branch=main&style=flat-square&label=CI)](https://github.com/Speechlessmanbilibili/BorderlessVRR/actions/workflows/ci.yml)
[![Release](https://img.shields.io/github/v/release/Speechlessmanbilibili/BorderlessVRR?style=flat-square&color=3fb950)](https://github.com/Speechlessmanbilibili/BorderlessVRR/releases)
[![Status](https://img.shields.io/badge/Status-Archived-lightgrey?style=flat-square)](https://github.com/Speechlessmanbilibili/BorderlessVRR)
[![License](https://img.shields.io/github/license/Speechlessmanbilibili/BorderlessVRR?style=flat-square&color=2f81f7)](LICENSE)
[![Minecraft](https://img.shields.io/badge/Minecraft-26.3-orange?style=flat-square)](https://github.com/Speechlessmanbilibili/BorderlessVRR/releases)
[![Loaders](https://img.shields.io/badge/Loaders-Fabric%20%7C%20NeoForge-blueviolet?style=flat-square)](https://github.com/Speechlessmanbilibili/BorderlessVRR/releases)

**English** | [简体中文](README.zh-CN.md)

</div>

---

> [!WARNING]
> **This repository is archived and no longer maintained.**
>
> Real-world testing on Windows 11 with NVIDIA OpenGL (including with *Prefer layered on DXGI Swapchain* enabled) showed that removing Mojang's `+1` pixel borderless width padding causes Windows and the GPU driver to promote the exact-resolution OpenGL window into exclusive-fullscreen-equivalent behavior: **Alt-Tab triggers a mode-switch black screen, and the Windows system IME candidate window is still occluded**.
>
> In practice, this offers no advantage over Minecraft's built-in **Exclusive Fullscreen** on OpenGL while forfeiting the instant Alt-Tab and IME compatibility that Mojang's `BORDERLESS_FULLSCREEN_PADDING = 1` workaround was designed to preserve. If you need G-Sync or FreeSync on Windows OpenGL, use vanilla **Exclusive Fullscreen** (optionally paired with an in-game IME renderer such as IMBlocker) instead. This repository is kept read-only for technical reference.

**BorderlessVRR** is an ultra-lightweight, LGPL-3.0-or-later Mixin mod for Minecraft 26.3 that removes Mojang's Windows-only `+1` pixel width padding (`BORDERLESS_FULLSCREEN_PADDING = 1`) in non-exclusive borderless fullscreen, restoring native monitor resolution so DXGI Flip Model and Vulkan can enter **Independent Flip** with working G-Sync, FreeSync, and VRR.

- **Zero required third-party dependencies** on both NeoForge and Fabric 26.3.
- **Pure client-side & multiplayer friendly**: works on singleplayer, vanilla servers, and any modded multiplayer server with no server-side installation required.
- **OpenGL & Vulkan ready, Windows-targeted**: compatible with both RenderPearl OpenGL (via DXGI Flip Model) and Vulkan backends, and completely inactive on macOS and Linux.

## Supported Versions & Downloads

Download prebuilt JARs from the [GitHub Releases](https://github.com/Speechlessmanbilibili/BorderlessVRR/releases) page:

| Minecraft Version | Loaders | Java Requirement | Notes |
| --- | --- | --- | --- |
| 26.3 | Fabric, NeoForge | Java 25+ | Pure client-side, zero required dependencies |

## Why & How It Works

In Minecraft 26.3 (`com.mojang.blaze3d.platform.Window`), Mojang intentionally adds `BORDERLESS_FULLSCREEN_PADDING = 1` to the window width on Windows when **Fullscreen** is enabled and **Exclusive Fullscreen** (`options.exclusiveFullscreen`) is disabled, working around legacy Windows OpenGL fullscreen hiding East Asian IME candidate windows:

- `useBorderlessFullscreenWindow()` returns `true` on Windows non-exclusive fullscreen, delegating to `applyBorderlessFullscreenWindow()`, which resizes the borderless window to `(bounds.w() + 1, bounds.h())` (for example, `3841×2160` on a 4K display).
- Because the window exceeds native display bounds by 1 pixel, Windows DWM and GPU drivers refuse to promote it to **Independent Flip**, forcing desktop composition, breaking borderless G-Sync / FreeSync, and adding presentation latency.

**BorderlessVRR** uses a minimal `WindowMixin` on Windows non-exclusive fullscreen to bypass that `+1` pixel workaround:

- **`SDL_BORDERLESS` (default)**: returns `false` from `useBorderlessFullscreenWindow()` when vanilla would take the padded path, letting MC 26.3 use its own native SDL3 borderless desktop fullscreen (`SDL_SetWindowFullscreenMode(null)` + `SDL_SetWindowFullscreen(true)`) at exact native resolution.
- **`EXACT_WINDOW` (fallback)**: keeps vanilla's borderless window path while stripping the `+1` width argument passed to `setWindowSizeAndPosition` and zeroing `framebufferWidthPadding()`.

## Recommended Setup & Notes

### NVIDIA GPUs (OpenGL via DXGI Flip Model)

In **NVIDIA App** or **NVIDIA Control Panel**, configure the profile for the `javaw.exe` used by Minecraft (or globally):

1. Set **Vulkan/OpenGL present method** to **Prefer layered on DXGI Swapchain**.
2. Keep **Monitor Technology** set to `G-SYNC Compatible` or `G-SYNC` (G-SYNC can remain on **Fullscreen mode only**; an exact-resolution DXGI Flip Model swapchain enters Independent Flip and activates G-SYNC without enabling "Windowed and Fullscreen mode", avoiding refresh-rate drops in desktop apps).
3. In Minecraft **Video Settings**, turn **Fullscreen** ON and **Exclusive Fullscreen** OFF.

With this setup, OpenGL presents through a modern DXGI Flip Model swapchain. However, as noted in the archival notice above, real-world Windows 11 OpenGL testing showed that exact-resolution fullscreen still triggers Alt-Tab black screens and hides Windows system IME candidate windows, behaving practically identically to built-in Exclusive Fullscreen.

### Compatibility Notes

- **Legacy OpenGL without DXGI Swapchain layering** (including some AMD or Intel OpenGL setups): removing the `+1` pixel padding may reintroduce the legacy OpenGL IME occlusion or brief Alt-Tab flicker that Mojang worked around. If encountered, switch to the Vulkan backend, try `"mode": "EXACT_WINDOW"`, or set `"enabled": false` to restore vanilla behavior.
- **Popular rendering mods**: verified zero Mixin conflicts with Sodium 0.9.4, Iris 1.12.3, and Reese's Sodium Options on Minecraft 26.3.
- **Restart required**: changes to `config/borderlessvrr.json` take effect after restarting Minecraft.

## Configuration

Generated automatically at `config/borderlessvrr.json` on first launch with zero config-library dependencies. Invalid or unreadable JSON files fall back safely to in-memory defaults without overwriting your file on disk.

| Key | Default | Description |
| --- | --- | --- |
| `enabled` | `true` | Master toggle. Set to `false` to fully restore vanilla MC 26.3 behavior |
| `mode` | `"SDL_BORDERLESS"` | `"SDL_BORDERLESS"` (default): native SDL3 exact-resolution borderless desktop fullscreen; `"EXACT_WINDOW"` (fallback): vanilla borderless window with `+1` width padding and framebuffer deduction stripped |

<details>
<summary>Default <code>config/borderlessvrr.json</code> reference</summary>

```json
{
  "enabled": true,
  "mode": "SDL_BORDERLESS"
}
```

</details>

## Project Structure & Building from Source

BorderlessVRR keeps shared Mixin and config logic cleanly separated from loader entrypoints:

- `common/` — Shared `WindowMixin`, `BorderlessVrrConfig`, `BorderlessVrrConstants`, Mixin descriptor, and JUnit 5 unit tests (including JDK 25 `java.lang.classfile` bytecode contract checks against MC 26.3 `Window.class`).
- `neoforge/` — NeoForge 26.3 client-only entrypoint (`@Mod(dist = Dist.CLIENT)`) and `neoforge.mods.toml`.
- `fabric/` — Fabric 26.3 client-only `PreLaunchEntrypoint` and `fabric.mod.json`.

Requires Java 25 (such as Azul Zulu 25):

```powershell
# Windows (PowerShell)
$env:JAVA_HOME = '<path-to-jdk-25>'
.\gradlew.bat :common:test :neoforge:build :fabric:build --no-daemon
```

```bash
# Linux / macOS
JAVA_HOME='<path-to-jdk-25>' ./gradlew :common:test :neoforge:build :fabric:build --no-daemon
```

Built artifacts are placed in:

- NeoForge: `neoforge/build/libs/borderlessvrr-<mc_version>-<mod_version>-neoforge.jar`
- Fabric: `fabric/build/libs/borderlessvrr-<mc_version>-<mod_version>-fabric.jar`

## Official Downloads & Authenticity

Official builds are published **only** on [GitHub Releases](https://github.com/Speechlessmanbilibili/BorderlessVRR/releases), accompanied by `SHA256SUMS.txt` and GitHub Build Provenance Attestations (starting from `v1.0.1`). You can verify any downloaded JAR with:

```bash
gh attestation verify borderlessvrr-<mc>-<ver>-<loader>.jar --repo Speechlessmanbilibili/BorderlessVRR
```

See [SECURITY.md](SECURITY.md) for checksum verification instructions and authenticity guidance.

## License

This project is licensed under the [GNU Lesser General Public License v3.0 or later](LICENSE) (`LGPL-3.0-or-later`), incorporating the [GNU General Public License v3.0](COPYING.GPL). Per-file licensing metadata is listed in [REUSE.toml](REUSE.toml) and `LICENSES/`.

---

*Not an official Minecraft product. Not approved by or associated with Mojang or Microsoft.*
