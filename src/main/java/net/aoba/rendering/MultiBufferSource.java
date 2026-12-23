/*
 * Aoba Hacked Client
 * Copyright (C) 2019-2024 coltonk9043
 *
 * Licensed under the GNU General Public License, Version 3 or later.
 * See <http://www.gnu.org/licenses/>.
 */

package net.aoba.rendering;

import com.mojang.blaze3d.vertex.VertexConsumer;

/**
 * Simple MultiBufferSource implementation for Minecraft versions without built-in MultiBufferSource.
 * This wraps the Renderer3D's buffer handling.
 */
public interface MultiBufferSource {
    VertexConsumer getBuffer(int renderType);
}