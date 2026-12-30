package net.aoba.module.modules.render;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.AABB;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.fail;

class BlockEspCacheTest {
    private final ChunkPos near = new ChunkPos(0, 0);
    private final ChunkPos far = new ChunkPos(1, 0);
    private final BlockEspCache cache = new BlockEspCache();

    private void scan(ChunkPos expected, int matches, int limit) {
        List<ChunkPos> scanned = new ArrayList<>();
        cache.scanNext(near, limit, (pos, collect) -> {
            scanned.add(pos);
            var cursor = new BlockPos.MutableBlockPos();
            for (int i = 0; i < matches; i++) {
                if (collect.apply(cursor.set(pos.getMinBlockX(), i, 0), null).shouldAbort())
                    break;
            }
        });
        assertThat(scanned).containsExactly(expected);
    }

    private List<AABB> visible() {
        List<AABB> result = new ArrayList<>();
        cache.forEach(result::add);
        return result;
    }

    @Test
    void repeatedLoadsDoNotConsumeTheBudgetTwice() {
        cache.invalidate(near);
        scan(near, 4, 8);
        cache.invalidate(near);
        cache.invalidate(near);
        cache.invalidate(far);
        scan(near, 4, 8);
        scan(far, 3, 8);
        assertThat(visible()).hasSize(7).doesNotHaveDuplicates();

        cache.unload(near);
        cache.unload(far);
        assertThat(visible()).isEmpty();
        cache.invalidate(far);
        scan(far, 8, 8);
        assertThat(visible()).hasSize(8);
    }

    @Test
    void replacingAFullChunkWithAnEmptyOneReleasesAllSlots() {
        cache.invalidate(near);
        scan(near, 8, 8);
        cache.invalidate(far);
        cache.scanNext(near, 8, (_, _) -> fail("Full cache should not scan"));
        cache.invalidate(near);
        assertThat(visible()).isEmpty();
        scan(near, 0, 8);
        scan(far, 8, 8);
        assertThat(visible()).hasSize(8).allMatch(box -> box.minX == 16);
    }

    @Test
    void loweringTheLimitTrimsImmediatelyAndRaisingItRestoresTheOmittedHits() {
        cache.invalidate(near);
        scan(near, 40, 64);
        cache.trimTo(8);
        assertThat(visible()).hasSize(8).doesNotHaveDuplicates();
        cache.scanNext(near, 8, (_, _) -> fail("Do not rescan every tick"));
        scan(near, 40, 64);
        assertThat(visible()).hasSize(40).doesNotHaveDuplicates();
    }

    @Test
    void aPartialChunkCanFillSpaceFreedByAnUnload() {
        cache.invalidate(near);
        cache.invalidate(far);
        scan(near, 5, 8);
        scan(far, 12, 8);
        assertThat(visible()).hasSize(8);
        cache.unload(near);
        scan(far, 12, 8);
        assertThat(visible()).hasSize(8).doesNotHaveDuplicates();
        cache.unload(far);
        cache.scanNext(near, 16, (_, _) -> fail("Unloaded chunks must not be retried"));
        assertThat(visible()).isEmpty();
    }

    @Test
    void silentEvictionReleasesCapacityAndForgetsStaleQueuedChunks() {
        cache.invalidate(near);
        scan(near, 10, 8);
        cache.invalidate(far);
        cache.invalidate(new ChunkPos(2, 0));
        cache.retainLoaded(far::equals);
        assertThat(cache.isEmpty()).isTrue();
        scan(far, 8, 8);
        assertThat(visible()).hasSize(8);
        cache.scanNext(near, 16, (_, _) -> fail("Evicted chunks must not be revisited"));
    }

    @Test
    void truncationStopsOnTheFirstOverflowAndClearForgetsPendingWork() {
        cache.invalidate(near);
        cache.scanNext(near, 8, (_, collect) -> {
            for (int i = 0; i < 8; i++)
                assertThat(collect.apply(new BlockPos(0, i, 0), null).shouldAbort()).isFalse();
            assertThat(collect.apply(new BlockPos(0, 8, 0), null).shouldAbort()).isTrue();
        });
        assertThat(visible()).hasSize(8);
        cache.invalidate(far);
        cache.clear();
        cache.scanNext(near, 16, (_, _) -> fail("Old world data survived clear"));
        assertThat(visible()).isEmpty();
    }
}
