// SPDX-License-Identifier: LGPL-3.0-or-later
package io.github.speechlessmanbilibili.borderlessvrr;

import com.mojang.blaze3d.platform.Window;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.InputStream;
import java.lang.classfile.ClassFile;
import java.lang.classfile.ClassModel;
import java.lang.classfile.CodeModel;
import java.lang.classfile.MethodModel;
import java.lang.classfile.instruction.InvokeInstruction;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * BorderlessVRR 配置持久化与 MC 26.3 Window Mixin 目标字节码契约校验测试。
 */
final class BorderlessVrrTest {

    @BeforeEach
    void resetState() {
        BorderlessVrrConfig.resetForTests();
    }

    @Test
    void loadsDefaultConfigAndPersistsJson(@TempDir Path tempDir) {
        BorderlessVrrConfig cfg = BorderlessVrrConfig.loadOrCreate(tempDir);
        assertTrue(cfg.enabled);
        assertEquals(BorderlessVrrConfig.MODE_SDL_BORDERLESS, cfg.mode);
        assertTrue(cfg.isSdlBorderlessActive());
        assertFalse(cfg.isExactWindowActive());
        assertTrue(Files.isRegularFile(tempDir.resolve("borderlessvrr.json")));
    }

    @Test
    void sanitizesInvalidAndLowercaseModes(@TempDir Path tempDir) throws Exception {
        Path file = tempDir.resolve("borderlessvrr.json");
        Files.writeString(file, "{\"enabled\":true,\"mode\":\" exact_window \"}\n", StandardCharsets.UTF_8);
        BorderlessVrrConfig cfg = BorderlessVrrConfig.loadOrCreate(tempDir);
        assertEquals(BorderlessVrrConfig.MODE_EXACT_WINDOW, cfg.mode);
        assertFalse(cfg.isSdlBorderlessActive());
        assertTrue(cfg.isExactWindowActive());

        BorderlessVrrConfig.resetForTests();
        Files.writeString(file, "{\"enabled\":true,\"mode\":\"UNKNOWN_MODE\"}\n", StandardCharsets.UTF_8);
        BorderlessVrrConfig fallback = BorderlessVrrConfig.loadOrCreate(tempDir);
        assertEquals(BorderlessVrrConfig.MODE_SDL_BORDERLESS, fallback.mode);
        assertTrue(fallback.isSdlBorderlessActive());

        BorderlessVrrConfig.resetForTests();
        Files.writeString(file, "{\"enabled\":false,\"mode\":\"EXACT_WINDOW\"}\n", StandardCharsets.UTF_8);
        BorderlessVrrConfig disabled = BorderlessVrrConfig.loadOrCreate(tempDir);
        assertFalse(disabled.isSdlBorderlessActive());
        assertFalse(disabled.isExactWindowActive());
    }

    @Test
    void verifiesVanillaWindowMixinTargetsExistInMc263Bytecode() throws Exception {
        String resource = Window.class.getName().replace('.', '/') + ".class";
        boolean hasUseBorderless = false;
        boolean hasFramebufferPadding = false;
        boolean hasApplyBorderless = false;
        boolean invokesSetWindowSizeAndPos = false;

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
                        for (var elem : code) {
                            if (elem instanceof InvokeInstruction inv
                                    && "com/mojang/blaze3d/platform/Window".equals(inv.owner().asInternalName())
                                    && "setWindowSizeAndPosition".equals(inv.name().stringValue())
                                    && "(IIII)Z".equals(inv.type().stringValue())) {
                                invokesSetWindowSizeAndPos = true;
                            }
                        }
                    }
                }
            }
        }

        assertTrue(hasUseBorderless, "Window.useBorderlessFullscreenWindow()Z 目标缺失");
        assertTrue(hasFramebufferPadding, "Window.framebufferWidthPadding()I 目标缺失");
        assertTrue(hasApplyBorderless, "Window.applyBorderlessFullscreenWindow()Z 目标缺失");
        assertTrue(invokesSetWindowSizeAndPos, "applyBorderlessFullscreenWindow 内 setWindowSizeAndPosition(IIII)Z 调用点缺失");
    }
}
