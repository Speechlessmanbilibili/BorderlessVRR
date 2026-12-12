/*
 * BorderlessVRR - Exact-resolution borderless fullscreen for Minecraft on Windows.
 * Copyright (C) 2026 Speechlessmanbilibili
 *
 * SPDX-License-Identifier: LGPL-3.0-or-later
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Lesser General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Lesser General Public License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package io.github.speechlessmanbilibili.borderlessvrr.mixin;

import com.mojang.blaze3d.platform.Window;
import io.github.speechlessmanbilibili.borderlessvrr.BorderlessVrrConfig;
import io.github.speechlessmanbilibili.borderlessvrr.BorderlessVrrConstants;
import net.minecraft.util.Util;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 移除 MC 26.3 在 Windows 非独占无边框全屏下故意增加的 +1 像素宽度填充（BORDERLESS_FULLSCREEN_PADDING = 1），
 * 使窗口严格贴合显示器原生分辨率，从而在配合 DXGI Flip Model 交换链或 Vulkan 时正常启用 Independent Flip 与 G-Sync、FreeSync 等 VRR。
 */
@Mixin(Window.class)
public abstract class WindowMixin {
    @Unique
    private static final AtomicBoolean BORDERLESSVRR$LOGGED = new AtomicBoolean(false);

    /**
     * SDL_BORDERLESS 模式：仅当原版判定将走 Windows +1 像素绕路（即非独占全屏）时介入，
     * 改由原版 Window 已实现的 SDL3 桌面无边框全屏（SDL_SetWindowFullscreenMode(null) + SDL_SetWindowFullscreen(true)）执行。
     */
    @Inject(method = "useBorderlessFullscreenWindow()Z", at = @At("RETURN"), cancellable = true)
    private void borderlessvrr$preferNativeSdlBorderless(CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ() || Util.getPlatform() != Util.OS.WINDOWS) {
            return;
        }
        if (BorderlessVrrConfig.get().isSdlBorderlessActive()) {
            if (BORDERLESSVRR$LOGGED.compareAndSet(false, true)) {
                BorderlessVrrConstants.LOGGER.info(
                        "已启用原生 SDL3 精确分辨率无边框全屏（模式：{}，零 +1 像素填充）",
                        BorderlessVrrConfig.MODE_SDL_BORDERLESS
                );
            }
            cir.setReturnValue(false);
        }
    }

    /**
     * EXACT_WINDOW 备选模式：保留原版无边框窗口设置，仅剥离传入 setWindowSizeAndPosition 的 +1 像素宽度填充。
     */
    @ModifyArg(
            method = "applyBorderlessFullscreenWindow()Z",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/mojang/blaze3d/platform/Window;setWindowSizeAndPosition(IIII)Z"
            ),
            index = 2
    )
    private int borderlessvrr$stripWidthPadding(int paddedWidth) {
        if (Util.getPlatform() != Util.OS.WINDOWS) {
            return paddedWidth;
        }
        if (BorderlessVrrConfig.get().isExactWindowActive()) {
            if (BORDERLESSVRR$LOGGED.compareAndSet(false, true)) {
                BorderlessVrrConstants.LOGGER.info(
                        "已移除 Windows 无边框窗口的 +1 像素宽度填充（模式：{}）",
                        BorderlessVrrConfig.MODE_EXACT_WINDOW
                );
            }
            return Math.max(1, paddedWidth - 1);
        }
        return paddedWidth;
    }

    /**
     * EXACT_WINDOW 备选模式：当原版返回非零宽度填充时同步归零，避免真实帧缓冲被少算 1 像素。
     */
    @Inject(method = "framebufferWidthPadding()I", at = @At("RETURN"), cancellable = true)
    private void borderlessvrr$zeroFramebufferWidthPadding(CallbackInfoReturnable<Integer> cir) {
        if (cir.getReturnValueI() == 0 || Util.getPlatform() != Util.OS.WINDOWS) {
            return;
        }
        if (BorderlessVrrConfig.get().isExactWindowActive()) {
            cir.setReturnValue(0);
        }
    }
}
