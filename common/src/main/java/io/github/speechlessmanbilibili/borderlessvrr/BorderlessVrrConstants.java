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

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * BorderlessVRR 模组基础标识常量与日志实例。
 */
public final class BorderlessVrrConstants {
    public static final String MOD_ID = "borderlessvrr";
    public static final String MOD_NAME = "BorderlessVRR";
    public static final String MOD_VERSION = "1.0.2";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_NAME);

    private BorderlessVrrConstants() {
    }
}
