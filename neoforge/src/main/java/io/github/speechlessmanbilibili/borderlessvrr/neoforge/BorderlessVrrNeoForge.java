// SPDX-License-Identifier: LGPL-3.0-or-later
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
