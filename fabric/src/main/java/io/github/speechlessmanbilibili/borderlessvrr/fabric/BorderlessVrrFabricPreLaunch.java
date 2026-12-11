// SPDX-License-Identifier: LGPL-3.0-or-later
package io.github.speechlessmanbilibili.borderlessvrr.fabric;

import io.github.speechlessmanbilibili.borderlessvrr.BorderlessVrrConfig;
import net.fabricmc.api.EnvType;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.entrypoint.PreLaunchEntrypoint;

/**
 * Fabric 预启动入口：在 Minecraft 构造 Window 之前即加载实例 config 目录下的 borderlessvrr.json。
 */
public final class BorderlessVrrFabricPreLaunch implements PreLaunchEntrypoint {
    @Override
    public void onPreLaunch() {
        if (FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT) {
            BorderlessVrrConfig.loadOrCreate(FabricLoader.getInstance().getConfigDir());
        }
    }
}
