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

package io.github.speechlessmanbilibili.borderlessvrr.neoforge;

import io.github.speechlessmanbilibili.borderlessvrr.BorderlessVrrConfig;
import io.github.speechlessmanbilibili.borderlessvrr.BorderlessVrrConstants;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLPaths;

/**
 * NeoForge 客户端入口：在早期初始化阶段加载实例 config 目录下的 borderlessvrr.json。
 */
@Mod(value = BorderlessVrrConstants.MOD_ID, dist = Dist.CLIENT)
public final class BorderlessVrrNeoForge {
    public BorderlessVrrNeoForge() {
        BorderlessVrrConfig.loadOrCreate(FMLPaths.CONFIGDIR.get());
    }
}
