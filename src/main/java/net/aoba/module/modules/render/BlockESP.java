/*
 * Aoba Hacked Client
 * Copyright (C) 2019-2024 coltonk9043
 *
 * Licensed under the GNU General Public License, Version 3 or later.
 * See <http://www.gnu.org/licenses/>.
 */

package net.aoba.module.modules.render;

import java.lang.ref.WeakReference;
import java.util.HashSet;
import java.util.function.Predicate;

import com.google.common.collect.Lists;
import net.aoba.Aoba;
import net.aoba.event.events.BlockStateEvent;
import net.aoba.event.events.ChunkEvent;
import net.aoba.event.events.Render3DEvent;
import net.aoba.event.events.TickEvent.Post;
import net.aoba.event.events.TickEvent.Pre;
import net.aoba.event.listeners.BlockStateListener;
import net.aoba.event.listeners.ChunkListener;
import net.aoba.event.listeners.Render3DListener;
import net.aoba.event.listeners.TickListener;
import net.aoba.gui.colors.Color;
import net.aoba.module.Category;
import net.aoba.module.Module;
import net.aoba.rendering.shaders.Shader;
import net.aoba.settings.types.BlocksSetting;
import net.aoba.settings.types.BooleanSetting;
import net.aoba.settings.types.ShaderSetting;
import net.aoba.settings.types.FloatSetting;
import net.aoba.utils.ModuleUtils;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.SectionPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.blockscan.BlockScanUtils;
import net.minecraft.world.level.blockscan.BlockStateConsumer;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.Vec3;

public class BlockESP extends Module implements TickListener, Render3DListener, ChunkListener, BlockStateListener {
	private final BlockEspCache cache = new BlockEspCache();
	private WeakReference<ClientLevel> level = new WeakReference<>(null);
	private int ticksSinceCleanup;

	private final BlocksSetting blocks = BlocksSetting.builder().id("blockesp_blocks").displayName("Blocks")
			.description("Blocks that can be seen in Block ESP")
			.defaultValue(new HashSet<Block>(Lists.newArrayList(Blocks.SPAWNER)))
			.onUpdate(_ -> {
				if (state.getValue())
					rescan();
			})
			.build();
	
	private final ShaderSetting color = ShaderSetting.builder().id("blockesp_color").displayName("Color")
			.description("Color").defaultValue(Shader.solid(new Color(0f, 1f, 1f, 0.3f))).build();

	private final FloatSetting maxBlocks = FloatSetting.builder().id("blockesp_max_blocks")
			.displayName("Max Blocks").description("The maximum allowed number of drawn blocks").defaultValue(1024f)
			.minValue(8f).maxValue(65536f).step(1.0f).build();
	
	private final BooleanSetting showTracer = BooleanSetting.builder().id("blockesp_show_tracer")
			.displayName("Show Tracers").description("Shows a tracer from the player's crosshair to the block.").defaultValue(true)
			.build();
	
	private final FloatSetting lineThickness = FloatSetting.builder().id("blockesp_linethickness")
			.displayName("Line Thickness").description("Adjust the thickness of the ESP box lines").defaultValue(2f)
			.minValue(0f).maxValue(5f).step(0.1f).build();

	public BlockESP() {
		super("BlockESP");
		setCategory(Category.of("Render"));
		setDescription("Allows the player to see blocks with an ESP.");
		addSetting(blocks);
		addSetting(color);
		addSetting(maxBlocks);
		addSetting(showTracer);
		addSetting(lineThickness);
	}

	@Override
	public void onDisable() {
		Aoba.getInstance().eventManager.RemoveListener(Render3DListener.class, this);
		Aoba.getInstance().eventManager.RemoveListener(ChunkListener.class, this);
		Aoba.getInstance().eventManager.RemoveListener(TickListener.class, this);
		Aoba.getInstance().eventManager.RemoveListener(BlockStateListener.class, this);
		cache.clear();
		level.clear();
	}

	@Override
	public void onEnable() {
		Aoba.getInstance().eventManager.AddListener(TickListener.class, this);
		Aoba.getInstance().eventManager.AddListener(ChunkListener.class, this);
		Aoba.getInstance().eventManager.AddListener(Render3DListener.class, this);
		Aoba.getInstance().eventManager.AddListener(BlockStateListener.class, this);
		rescan();
	}

	private void rescan() {
		cache.clear();
		ticksSinceCleanup = 0;
		if (MC.level == null || MC.player == null) {
			level.clear();
			return;
		}
		level = new WeakReference<>(MC.level);
		ModuleUtils.getLoadedChunks().forEach(chunk -> cache.invalidate(chunk.getPos()));
	}

	@Override
	public void onToggle() {
	}

	@Override
	public void onRender(Render3DEvent event) {
		if (cache.isEmpty() || MC.player == null || MC.level == null || !level.refersTo(MC.level))
			return;

		// The slider can change between the last tick and this frame.
		cache.trimTo(maxBlocks.getValue().intValue());
		Shader boxColor = color.getValue();
		float thickness = lineThickness.getValue();
		var renderer = event.getRenderer();
		if (showTracer.getValue()) {
			Entity camera = MC.getCameraEntity();
			if (camera == null)
				camera = MC.player;
			Vec3 start = new Vec3(0, 0, 75).xRot(-(float) Math.toRadians(camera.getXRot()))
					.yRot(-(float) Math.toRadians(camera.getYRot())).add(camera.getEyePosition());
			cache.forEach(box -> {
				renderer.drawBox(box, boxColor, thickness);
				renderer.drawLine(start, box.getCenter(), boxColor, thickness);
			});
		} else {
			cache.forEach(box -> renderer.drawBox(box, boxColor, thickness));
		}
	}

	@Override
	public void onChunkLoaded(ChunkEvent.Loaded event) {
		cache.invalidate(event.getChunk().getPos());
	}

	@Override
	public void onChunkUnloaded(ChunkEvent.Unloaded event) {
		cache.unload(event.getChunk().getPos());
	}

	@Override
	public void onBlockStateChanged(BlockStateEvent event) {
		BlockState before = event.getPreviousBlockState();
		BlockState after = event.getBlockState();
		if (before == null || after == null)
			return;

		var selected = blocks.getValue();
		if (selected.contains(before.getBlock()) != selected.contains(after.getBlock()))
			cache.invalidate(ChunkPos.containing(event.getBlockPos()));
	}

	@Override
	public void onTick(Pre event) {
		if (MC.level == null || MC.player == null)
			return;
		if (!level.refersTo(MC.level))
			rescan();

		// View distance changes and slot replacements can evict chunks without a drop event.
		if (++ticksSinceCleanup == 20) {
			ticksSinceCleanup = 0;
			var source = MC.level.getChunkSource();
			cache.retainLoaded(pos -> source.getChunkNow(pos.x(), pos.z()) != null);
		}
		cache.scanNext(MC.player.chunkPosition(), maxBlocks.getValue().intValue(), this::scanChunk);
	}

	private void scanChunk(ChunkPos pos, BlockStateConsumer collect) {
		LevelChunk chunk = MC.level.getChunkSource().getChunkNow(pos.x(), pos.z());
		if (chunk == null || chunk.isEmpty())
			return;

		// Use the same palette check as ChunkAccess.findBlocks, but stop at the first overflow.
		var selected = blocks.getValue();
		Predicate<BlockState> matches = state -> selected.contains(state.getBlock());
		for (int y = chunk.getMinSectionY(); y <= chunk.getMaxSectionY(); y++) {
			LevelChunkSection section = chunk.getSection(chunk.getSectionIndexFromSectionY(y));
			if (section.maybeHas(matches) && BlockScanUtils.findBlocksInSection(section,
					SectionPos.of(pos, y).origin(), 0, 0, 0, 15, 15, 15, matches, collect))
				return;
		}
	}

	@Override
	public void onTick(Post event) { }
}
