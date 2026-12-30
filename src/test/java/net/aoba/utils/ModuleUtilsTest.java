package net.aoba.utils;

import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkSource;
import net.minecraft.world.level.chunk.LevelChunk;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class ModuleUtilsTest {
    @Test
    void skipsUnloadedSlotsAndIncludesBothEdgesOfTheSearchArea() {
        var source = mock(ChunkSource.class);
        var first = mock(LevelChunk.class);
        var last = mock(LevelChunk.class);
        when(source.getChunkNow(-3, -1)).thenReturn(first);
        when(source.getChunkNow(-1, 1)).thenReturn(last);

        var chunks = ModuleUtils.getLoadedChunks(source, new ChunkPos(-2, 0), 1);

        assertThat(chunks).containsExactly(first, last);
        verify(source, times(9)).getChunkNow(anyInt(), anyInt());
        verifyNoMoreInteractions(source);
    }

    @Test
    void keepsARealOriginChunkExactlyOnce() {
        var source = mock(ChunkSource.class);
        var origin = mock(LevelChunk.class);
        when(source.getChunkNow(0, 0)).thenReturn(origin);

        assertThat(ModuleUtils.getLoadedChunks(source, new ChunkPos(0, 0), 2)).containsExactly(origin);
    }
}
