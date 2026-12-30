package net.aoba.utils.player;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mockStatic;

class InteractionUtilsTest {
    @Test
    void faceRaycastReturnsNullWhenTheTargetWasMissed() {
        var target = new BlockPos(1, 2, 3);
        try (var rays = mockStatic(InteractionUtils.class)) {
            rays.when(() -> InteractionUtils.raycastBlock(target)).thenReturn(null);
            rays.when(() -> InteractionUtils.raycastBlock(target, Direction.UP)).thenCallRealMethod();

            assertThat(InteractionUtils.raycastBlock(target, Direction.UP)).isNull();
        }
    }

    @Test
    void faceRaycastOnlyReturnsTheOriginalHitForTheRequestedFace() {
        var target = new BlockPos(1, 2, 3);
        var hit = new BlockHitResult(new Vec3(1.5, 3, 3.5), Direction.UP, target, false);
        try (var rays = mockStatic(InteractionUtils.class)) {
            rays.when(() -> InteractionUtils.raycastBlock(target)).thenReturn(hit);
            rays.when(() -> InteractionUtils.raycastBlock(target, Direction.NORTH)).thenCallRealMethod();
            rays.when(() -> InteractionUtils.raycastBlock(target, Direction.UP)).thenCallRealMethod();

            assertThat(InteractionUtils.raycastBlock(target, Direction.NORTH)).isNull();
            assertThat(InteractionUtils.raycastBlock(target, Direction.UP)).isSameAs(hit);
        }
    }
}
