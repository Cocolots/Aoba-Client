/*
 * Aoba Hacked Client
 * Copyright (C) 2019-2024 coltonk9043
 *
 * Licensed under the GNU General Public License, Version 3 or later.
 * See <http://www.gnu.org/licenses/>.
 */

package net.aoba.rendering;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.MultiBufferSource;

public class WorldRenderContext {
    private final PoseStack poseStack;
    private final MultiBufferSource bufferSource;
    private final Camera camera;

    public WorldRenderContext(PoseStack poseStack, MultiBufferSource bufferSource, Camera camera) {
        this.poseStack = poseStack;
        this.bufferSource = bufferSource;
        this.camera = camera;
    }

    public PoseStack getPoseStack() {
        return poseStack;
    }

    public MultiBufferSource getBufferSource() {
        return bufferSource;
    }

    public Camera getCamera() {
        return camera;
    }

    public VertexConsumer getBuffer(int renderType) {
        return bufferSource.getBuffer(renderType);
    }
}