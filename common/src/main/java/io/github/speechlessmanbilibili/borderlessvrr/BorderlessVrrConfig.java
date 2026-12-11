// SPDX-License-Identifier: LGPL-3.0-or-later
package io.github.speechlessmanbilibili.borderlessvrr;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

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

    private static volatile BorderlessVrrConfig current = new BorderlessVrrConfig();
    private static volatile boolean loaded = false;
    private static volatile Path loadedConfigDir = null;

    /** 总开关：设为 false 时完全还原 MC 26.3 原版 Windows 无边框行为。 */
    public boolean enabled = true;

    /** 无边框精确分辨率模式：可选 SDL_BORDERLESS（默认推荐）或 EXACT_WINDOW。 */
    public String mode = MODE_SDL_BORDERLESS;

    public boolean isSdlBorderlessActive() {
        return enabled && MODE_SDL_BORDERLESS.equals(mode);
    }

    public boolean isExactWindowActive() {
        return enabled && MODE_EXACT_WINDOW.equals(mode);
    }

    public static BorderlessVrrConfig get() {
        if (!loaded) {
            loadOrCreate(Path.of("config"));
        }
        return current;
    }

    /**
     * 从指定配置目录读取或生成 borderlessvrr.json。
     * 若入口钩子晚于 Window 初始化且配置目录一致，则直接复用已加载实例；若目录更精确则重新读取。
     */
    public static BorderlessVrrConfig loadOrCreate(Path configDir) {
        Path normalized = (configDir != null ? configDir : Path.of("config")).toAbsolutePath().normalize();
        synchronized (LOCK) {
            if (loaded && normalized.equals(loadedConfigDir)) {
                return current;
            }
            Path configFile = normalized.resolve(BorderlessVrrConstants.MOD_ID + ".json");
            BorderlessVrrConfig cfg = null;
            if (Files.isRegularFile(configFile)) {
                try {
                    String json = Files.readString(configFile, StandardCharsets.UTF_8);
                    cfg = GSON.fromJson(json, BorderlessVrrConfig.class);
                } catch (IOException | JsonParseException e) {
                    BorderlessVrrConstants.LOGGER.warn("读取 {} 失败，已回退默认配置：{}", configFile, e.getMessage());
                }
            }
            if (cfg == null) {
                cfg = new BorderlessVrrConfig();
            }
            cfg.sanitize();
            current = cfg;
            loadedConfigDir = normalized;
            loaded = true;
            saveQuietly(configFile, cfg);
            return cfg;
        }
    }

    public void sanitize() {
        if (mode == null) {
            mode = MODE_SDL_BORDERLESS;
            return;
        }
        String norm = mode.trim().toUpperCase(Locale.ROOT);
        if (MODE_EXACT_WINDOW.equals(norm)) {
            mode = MODE_EXACT_WINDOW;
        } else {
            mode = MODE_SDL_BORDERLESS;
        }
    }

    static void resetForTests() {
        synchronized (LOCK) {
            current = new BorderlessVrrConfig();
            loaded = false;
            loadedConfigDir = null;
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
