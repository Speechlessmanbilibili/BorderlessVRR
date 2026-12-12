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

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.Window;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.classfile.ClassFile;
import java.lang.classfile.ClassModel;
import java.lang.classfile.CodeElement;
import java.lang.classfile.CodeModel;
import java.lang.classfile.Instruction;
import java.lang.classfile.MethodModel;
import java.lang.classfile.Opcode;
import java.lang.classfile.instruction.ConstantInstruction;
import java.lang.classfile.instruction.InvokeInstruction;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * BorderlessVRR 配置持久化、容错保护、Mixin 清单与 MC 26.3 Window 字节码契约校验测试。
 */
final class BorderlessVrrTest {

    @BeforeEach
    @AfterEach
    void resetState() {
        BorderlessVrrConfig.resetForTests();
    }

    @Test
    void loadsDefaultConfigAndPersistsJson(@TempDir Path tempDir) {
        BorderlessVrrConfig cfg = BorderlessVrrConfig.loadOrCreate(tempDir);
        assertTrue(cfg.isEnabled());
        assertEquals(BorderlessVrrConfig.MODE_SDL_BORDERLESS, cfg.getMode());
        assertTrue(cfg.isSdlBorderlessActive());
        assertFalse(cfg.isExactWindowActive());
        assertTrue(Files.isRegularFile(tempDir.resolve("borderlessvrr.json")));
    }

    @Test
    void sanitizesInvalidAndLowercaseModes(@TempDir Path tempDir) throws Exception {
        Path file = tempDir.resolve("borderlessvrr.json");
        Files.writeString(file, "{\"enabled\":true,\"mode\":\" exact_window \"}\n", StandardCharsets.UTF_8);
        BorderlessVrrConfig cfg = BorderlessVrrConfig.loadOrCreate(tempDir);
        assertEquals(BorderlessVrrConfig.MODE_EXACT_WINDOW, cfg.getMode());
        assertFalse(cfg.isSdlBorderlessActive());
        assertTrue(cfg.isExactWindowActive());

        BorderlessVrrConfig.resetForTests();
        Files.writeString(file, "{\"enabled\":true,\"mode\":\"UNKNOWN_MODE\"}\n", StandardCharsets.UTF_8);
        BorderlessVrrConfig fallback = BorderlessVrrConfig.loadOrCreate(tempDir);
        assertEquals(BorderlessVrrConfig.MODE_SDL_BORDERLESS, fallback.getMode());
        assertTrue(fallback.isSdlBorderlessActive());

        BorderlessVrrConfig.resetForTests();
        Files.writeString(file, "{\"enabled\":false,\"mode\":\"EXACT_WINDOW\"}\n", StandardCharsets.UTF_8);
        BorderlessVrrConfig disabled = BorderlessVrrConfig.loadOrCreate(tempDir);
        assertFalse(disabled.isSdlBorderlessActive());
        assertFalse(disabled.isExactWindowActive());
    }

    @Test
    void preservesCorruptOrEmptyUserFileWithoutOverwriting(@TempDir Path tempDir) throws Exception {
        Path file = tempDir.resolve("borderlessvrr.json");
        String corrupt = "{invalid json, please keep me!";
        Files.writeString(file, corrupt, StandardCharsets.UTF_8);

        BorderlessVrrConfig cfg = BorderlessVrrConfig.loadOrCreate(tempDir);
        assertTrue(cfg.isEnabled());
        assertEquals(BorderlessVrrConfig.MODE_SDL_BORDERLESS, cfg.getMode());
        assertEquals(corrupt, Files.readString(file, StandardCharsets.UTF_8), "损坏的用户配置文件绝不应被覆写");

        BorderlessVrrConfig.resetForTests();
        Files.writeString(file, "   \n", StandardCharsets.UTF_8);
        BorderlessVrrConfig emptyCfg = BorderlessVrrConfig.loadOrCreate(tempDir);
        assertTrue(emptyCfg.isEnabled());
        assertEquals(BorderlessVrrConfig.MODE_SDL_BORDERLESS, emptyCfg.getMode());
        assertEquals("   \n", Files.readString(file, StandardCharsets.UTF_8), "空白配置文件不应被强行覆写");
    }

    @Test
    void handlesPartialJsonAndDirectoryCaching(@TempDir Path dirA, @TempDir Path dirB) throws Exception {
        Path fileA = dirA.resolve("borderlessvrr.json");
        Files.writeString(fileA, "{\"enabled\":false}\n", StandardCharsets.UTF_8);
        BorderlessVrrConfig first = BorderlessVrrConfig.loadOrCreate(dirA);
        assertFalse(first.isEnabled());
        assertEquals(BorderlessVrrConfig.MODE_SDL_BORDERLESS, first.getMode());
        assertTrue(Files.readString(fileA, StandardCharsets.UTF_8).contains("\"mode\""), "缺省字段应自动补全写回");

        // 同目录再次加载直接复用缓存实例
        BorderlessVrrConfig cached = BorderlessVrrConfig.loadOrCreate(dirA);
        assertSame(first, cached);

        // 切换目录时应重新读取
        Path fileB = dirB.resolve("borderlessvrr.json");
        Files.writeString(fileB, "{\"enabled\":true,\"mode\":\"EXACT_WINDOW\"}\n", StandardCharsets.UTF_8);
        BorderlessVrrConfig second = BorderlessVrrConfig.loadOrCreate(dirB);
        assertTrue(second.isExactWindowActive());
    }

    @Test
    void uninitializedGetReturnsInMemoryDefaultWithoutCreatingCwdConfig() {
        Path cwdConfig = Path.of("config", "borderlessvrr.json").toAbsolutePath().normalize();
        boolean existedBefore = Files.exists(cwdConfig);
        BorderlessVrrConfig cfg = BorderlessVrrConfig.get();
        assertTrue(cfg.isSdlBorderlessActive());
        assertEquals(existedBefore, Files.exists(cwdConfig), "未初始化时 get() 不应向当前工作目录写盘");
    }

    @Test
    void verifiesMixinJsonAndVersionConsistency() throws Exception {
        try (InputStream in = BorderlessVrrTest.class.getResourceAsStream("/borderlessvrr.mixins.json")) {
            assertNotNull(in, "必须能在类路径找到 borderlessvrr.mixins.json");
            JsonObject root = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            assertEquals("JAVA_25", root.get("compatibilityLevel").getAsString());
            assertEquals(
                    "io.github.speechlessmanbilibili.borderlessvrr.mixin",
                    root.get("package").getAsString()
            );
            JsonArray clientMixins = root.getAsJsonArray("client");
            assertNotNull(clientMixins, "WindowMixin 必须注册在 client 数组下");
            assertEquals(1, clientMixins.size());
            assertEquals("WindowMixin", clientMixins.get(0).getAsString());
        }

        assertNotNull(
                Class.forName(
                        "io.github.speechlessmanbilibili.borderlessvrr.mixin.WindowMixin",
                        false,
                        BorderlessVrrTest.class.getClassLoader()
                ),
                "WindowMixin 类必须存在于编译产物中"
        );

        Path propsFile = Path.of("..", "gradle.properties").toAbsolutePath().normalize();
        if (Files.isRegularFile(propsFile)) {
            Properties props = new Properties();
            try (InputStream in = Files.newInputStream(propsFile)) {
                props.load(in);
            }
            assertEquals(
                    props.getProperty("mod_version"),
                    BorderlessVrrConstants.MOD_VERSION,
                    "gradle.properties 与 BorderlessVrrConstants.MOD_VERSION 必须保持一致"
            );
        }
    }

    @Test
    void verifiesVanillaWindowMixinTargetsAndPaddingContractInMc263Bytecode() throws Exception {
        String resource = Window.class.getName().replace('.', '/') + ".class";
        boolean hasUseBorderless = false;
        boolean hasFramebufferPadding = false;
        boolean hasApplyBorderless = false;
        int setWindowSizeAndPosCount = 0;
        boolean verifiedWidthPlusOneSequence = false;

        try (InputStream in = Window.class.getClassLoader().getResourceAsStream(resource)) {
            assertNotNull(in, "必须能在测试类路径找到 MC 26.3 的 Window.class");
            ClassModel model = ClassFile.of().parse(in.readAllBytes());
            for (MethodModel method : model.methods()) {
                String name = method.methodName().stringValue();
                String desc = method.methodType().stringValue();
                if ("useBorderlessFullscreenWindow".equals(name) && "()Z".equals(desc)) {
                    hasUseBorderless = true;
                } else if ("framebufferWidthPadding".equals(name) && "()I".equals(desc)) {
                    hasFramebufferPadding = true;
                } else if ("applyBorderlessFullscreenWindow".equals(name) && "()Z".equals(desc)) {
                    hasApplyBorderless = true;
                    CodeModel code = method.code().orElse(null);
                    if (code != null) {
                        List<Instruction> instructions = new ArrayList<>();
                        for (CodeElement elem : code) {
                            if (elem instanceof Instruction inst) {
                                instructions.add(inst);
                            }
                        }
                        for (int i = 0; i < instructions.size(); i++) {
                            if (instructions.get(i) instanceof InvokeInstruction inv
                                    && "com/mojang/blaze3d/platform/Window".equals(inv.owner().asInternalName())
                                    && "setWindowSizeAndPosition".equals(inv.name().stringValue())
                                    && "(IIII)Z".equals(inv.type().stringValue())) {
                                setWindowSizeAndPosCount++;
                                // 校验紧邻调用前的字节码确为 SDL_Rect.w() + 1 与 SDL_Rect.h()
                                if (i >= 5
                                        && isSdlRectGetter(instructions.get(i - 5), "w")
                                        && isIntConstOne(instructions.get(i - 4))
                                        && instructions.get(i - 3).opcode() == Opcode.IADD
                                        && isSdlRectGetter(instructions.get(i - 1), "h")) {
                                    verifiedWidthPlusOneSequence = true;
                                }
                            }
                        }
                    }
                }
            }
        }

        assertTrue(hasUseBorderless, "Window.useBorderlessFullscreenWindow()Z 目标缺失");
        assertTrue(hasFramebufferPadding, "Window.framebufferWidthPadding()I 目标缺失");
        assertTrue(hasApplyBorderless, "Window.applyBorderlessFullscreenWindow()Z 目标缺失");
        assertEquals(1, setWindowSizeAndPosCount, "applyBorderlessFullscreenWindow 中 setWindowSizeAndPosition(IIII)Z 调用次数必须恰好为 1");
        assertTrue(verifiedWidthPlusOneSequence, "applyBorderlessFullscreenWindow 第 3 实参不再符合 SDL_Rect.w() + 1 契约，请复核上游 Window 变动");
    }

    private static boolean isSdlRectGetter(Instruction inst, String methodName) {
        return inst instanceof InvokeInstruction inv
                && "org/lwjgl/sdl/SDL_Rect".equals(inv.owner().asInternalName())
                && methodName.equals(inv.name().stringValue())
                && "()I".equals(inv.type().stringValue());
    }

    private static boolean isIntConstOne(Instruction inst) {
        return inst instanceof ConstantInstruction ci && Integer.valueOf(1).equals(ci.constantValue());
    }
}
