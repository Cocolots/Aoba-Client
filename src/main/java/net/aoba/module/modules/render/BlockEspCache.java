package net.aoba.module.modules.render;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Predicate;

import net.minecraft.util.Continuation;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.blockscan.BlockStateConsumer;
import net.minecraft.world.phys.AABB;

/** Bounded render data and chunks awaiting a scan, including partially scanned chunks. */
final class BlockEspCache {
	private final Set<ChunkPos> pending = new HashSet<>();
	private final LinkedHashMap<ChunkPos, List<AABB>> boxes = new LinkedHashMap<>();
	private int size;

	boolean isEmpty() {
		return boxes.isEmpty();
	}

	void clear() {
		pending.clear();
		boxes.clear();
		size = 0;
	}

	void invalidate(ChunkPos pos) {
		// A replacement packet may arrive without an intervening unload.
		removeBoxes(pos);
		pending.add(pos);
	}

	void unload(ChunkPos pos) {
		pending.remove(pos);
		removeBoxes(pos);
	}

	void retainLoaded(Predicate<ChunkPos> loaded) {
		pending.removeIf(loaded.negate());
		boxes.entrySet().removeIf(entry -> {
			if (loaded.test(entry.getKey()))
				return false;
			size -= entry.getValue().size();
			return true;
		});
	}

	private void removeBoxes(ChunkPos pos) {
		List<AABB> removed = boxes.remove(pos);
		if (removed != null)
			size -= removed.size();
	}

	void trimTo(int limit) {
		// Keep earlier scans and revisit discarded matches if space opens up.
		while (size > limit) {
			var last = boxes.lastEntry();
			pending.add(last.getKey());
			List<AABB> hits = last.getValue();
			int excess = size - limit;
			if (hits.size() <= excess) {
				removeBoxes(last.getKey());
			} else {
				hits.subList(hits.size() - excess, hits.size()).clear();
				size = limit;
			}
		}
	}

	void scanNext(ChunkPos center, int limit, BiConsumer<ChunkPos, BlockStateConsumer> scan) {
		trimTo(limit);
		if (size >= limit || pending.isEmpty())
			return;

		ChunkPos next = null;
		int nearest = Integer.MAX_VALUE;
		for (ChunkPos pos : pending) {
			int distance = pos.distanceSquared(center);
			if (next == null || distance < nearest) {
				next = pos;
				nearest = distance;
			}
		}
		scanChunk(next, limit, scan);
	}

	private void scanChunk(ChunkPos pos, int limit, BiConsumer<ChunkPos, BlockStateConsumer> scan) {
		// Credit any previously retained prefix before calculating the new budget.
		unload(pos);
		int remaining = limit - size;
		List<AABB> hits = new ArrayList<>();
		scan.accept(pos, (block, _) -> {
			if (hits.size() == remaining) {
				pending.add(pos);
				return Continuation.ABORT;
			}
			hits.add(new AABB(block));
			return Continuation.CONTINUE;
		});
		if (!hits.isEmpty()) {
			boxes.put(pos, hits);
			size += hits.size();
		}
	}

	void forEach(Consumer<AABB> draw) {
		for (List<AABB> hits : boxes.values())
			hits.forEach(draw);
	}
}
