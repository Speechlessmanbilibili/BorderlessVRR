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

package io.github.speechlessmanbilibili.borderlessvrr;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * BorderlessVRR 运行时配置（config/borderlessvrr.json）：
 * - SDL_BORDERLESS（默认）：在 Windows 上跳过原版 +1 像素宽度填充绕路，直接走 MC 26.3 原生 SDL3 无边框桌面全屏；
 * - EXACT_WINDOW（备选）：保留原版无边框窗口路径，仅移除 +1 像素宽度填充与帧缓冲宽度扣减。
 */
public final class BorderlessVrrConfig {
    public static final String MODE_SDL_BORDERLESS = "SDL_BORDERLESS";
    public static final String MODE_EXACT_WINDOW = "EXACT_WINDOW";

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Object LOCK = new Object();
    private static final AtomicBoolean WARNED_UNLOADED = new AtomicBoolean(false);

    private static volatile BorderlessVrrConfig current = new BorderlessVrrConfig();
    private static volatile boolean loaded = false;
    private static volatile Path loadedConfigDir = null;

    /** 总开关：设为 false 时完全还原 MC 26.3 原版 Windows 无边框行为。 */
    boolean enabled = true;

    /** 无边框精确分辨率模式：可选 SDL_BORDERLESS（默认推荐）或 EXACT_WINDOW。 */
    String mode = MODE_SDL_BORDERLESS;

    public boolean isEnabled() {
        return enabled;
    }

    public String getMode() {
        return mode;
    }

    public boolean isSdlBorderlessActive() {
        return enabled && MODE_SDL_BORDERLESS.equals(mode);
    }

    public boolean isExactWindowActive() {
        return enabled && MODE_EXACT_WINDOW.equals(mode);
    }

    /**
     * 获取当前生效的只读配置快照。
     * 若在非常规启动路径下早于加载器钩子被调用，则仅返回内存默认值而不盲目污染进程工作目录。
     */
    public static BorderlessVrrConfig get() {
        if (!loaded && WARNED_UNLOADED.compareAndSet(false, true)) {
            BorderlessVrrConstants.LOGGER.warn("配置尚未从游戏配置目录初始化，当前暂用内存默认配置（{}）。", MODE_SDL_BORDERLESS);
        }
        return current;
    }

    /**
     * 从指定配置目录读取或生成 borderlessvrr.json。
     * 读取或解析失败时绝不覆写用户原文件，仅在文件尚不存在或有效配置经规范化修正时落盘。
     */
    public static BorderlessVrrConfig loadOrCreate(Path configDir) {
        if (configDir == null) {
            BorderlessVrrConstants.LOGGER.warn("配置目录为空，回退使用内存默认配置。");
            return current;
        }
        Path normalized = configDir.toAbsolutePath().normalize();
        synchronized (LOCK) {
            if (loaded && normalized.equals(loadedConfigDir)) {
                return current;
            }
            Path configFile = normalized.resolve(BorderlessVrrConstants.MOD_ID + ".json");
            boolean fileExists = Files.isRegularFile(configFile);
            boolean readFailed = false;
            boolean missingFields = false;
            BorderlessVrrConfig cfg = null;

            if (fileExists) {
                try {
                    String json = Files.readString(configFile, StandardCharsets.UTF_8);
                    cfg = GSON.fromJson(json, BorderlessVrrConfig.class);
                    if (cfg == null) {
                        readFailed = true;
                        BorderlessVrrConstants.LOGGER.warn("配置文件 {} 内容为空，已暂用内存默认配置（未覆写原文件）。", configFile);
                    } else {
                        missingFields = !json.contains("\"enabled\"") || !json.contains("\"mode\"");
                    }
                } catch (IOException | JsonParseException e) {
                    readFailed = true;
                    BorderlessVrrConstants.LOGGER.warn("读取 {} 失败，已暂用内存默认配置（未覆写原文件）：{}", configFile, e.getMessage());
                }
            }

            if (cfg == null) {
                cfg = new BorderlessVrrConfig();
            }
            boolean changedBySanitize = cfg.sanitize();
            current = cfg;
            loadedConfigDir = normalized;
            loaded = true;

            if (!fileExists || (!readFailed && (changedBySanitize || missingFields))) {
                saveQuietly(configFile, cfg);
            }
            return cfg;
        }
    }

    /**
     * 规范化配置字段值。若发生修正则返回 true；遇到未知的非空 mode 值时会输出警告日志。
     */
    boolean sanitize() {
        String original = mode;
        if (original == null || original.trim().isEmpty()) {
            mode = MODE_SDL_BORDERLESS;
            return !MODE_SDL_BORDERLESS.equals(original);
        }
        String norm = original.trim().toUpperCase(Locale.ROOT);
        if (MODE_EXACT_WINDOW.equals(norm)) {
            mode = MODE_EXACT_WINDOW;
            return !MODE_EXACT_WINDOW.equals(original);
        }
        if (MODE_SDL_BORDERLESS.equals(norm)) {
            mode = MODE_SDL_BORDERLESS;
            return !MODE_SDL_BORDERLESS.equals(original);
        }
        BorderlessVrrConstants.LOGGER.warn(
                "未知配置模式 '{}'，已回退为默认模式 {}（可选值：{} 或 {}）。",
                original,
                MODE_SDL_BORDERLESS,
                MODE_SDL_BORDERLESS,
                MODE_EXACT_WINDOW
        );
        mode = MODE_SDL_BORDERLESS;
        return true;
    }

    static void resetForTests() {
        synchronized (LOCK) {
            current = new BorderlessVrrConfig();
            loaded = false;
            loadedConfigDir = null;
            WARNED_UNLOADED.set(false);
        }
    }

    private static void saveQuietly(Path configFile, BorderlessVrrConfig cfg) {
        try {
            Path parent = configFile.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Files.writeString(configFile, GSON.toJson(cfg) + "\n", StandardCharsets.UTF_8);
        } catch (IOException e) {
            BorderlessVrrConstants.LOGGER.warn("写入配置 {} 失败：{}", configFile, e.getMessage());
        }
    }
}
