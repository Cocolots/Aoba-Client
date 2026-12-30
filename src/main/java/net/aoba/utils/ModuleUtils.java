/*
 * Aoba Hacked Client
 * Copyright (C) 2019-2024 coltonk9043
 *
 * Licensed under the GNU General Public License, Version 3 or later.
 * See <http://www.gnu.org/licenses/>.
 */

package net.aoba.utils;

import net.aoba.AobaClient;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.EnderEyeItem;
import net.minecraft.world.item.EnderpearlItem;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.LingeringPotionItem;
import net.minecraft.world.item.SplashPotionItem;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.ChunkSource;
import net.minecraft.world.level.chunk.LevelChunk;
import java.util.Objects;
import java.util.stream.Stream;

public class ModuleUtils {

	public static boolean isChargable(ItemStack stack) {
		Item item = stack.getItem();
		return item == Items.BOW || item == Items.CROSSBOW || item == Items.TRIDENT || item == Items.COPPER_SPEAR
				|| item == Items.DIAMOND_SPEAR || item == Items.GOLDEN_SPEAR || item == Items.IRON_SPEAR
				|| item == Items.NETHERITE_SPEAR || item == Items.WOODEN_SPEAR;
	}
	
	public static int getChargeDelay(ItemStack stack) {
		Item item = stack.getItem();
		if (item instanceof BowItem) 
			return 20;
		else if (item instanceof CrossbowItem) 
			return CrossbowItem.getChargeDuration(stack, Minecraft.getInstance().player);
		else if (item instanceof TridentItem) 
			return 10;
		else
			return 0;
	}
	

	public static boolean isThrowable(ItemStack stack) {
		Item item = stack.getItem();
		return item == Items.BOW || item == Items.CROSSBOW || item == Items.SNOWBALL || item == Items.EGG
				|| item == Items.FIRE_CHARGE || item == Items.TRIDENT || item instanceof EnderpearlItem
				|| item instanceof SplashPotionItem || item instanceof LingeringPotionItem
				|| item instanceof FishingRodItem || item instanceof EnderEyeItem;
	}

	public static boolean isPlantable(ItemStack stack) {
		Item item = stack.getItem();
		return item == Items.WHEAT_SEEDS || item == Items.CARROT || item == Items.POTATO || item == Items.BEETROOT_SEEDS
				|| item == Items.MELON_SEEDS || item == Items.COCOA_BEANS || item == Items.NETHER_WART;
	}

	public static Stream<BlockEntity> getTileEntities() {
		return getLoadedChunks().flatMap(chunk -> chunk.getBlockEntities().values().stream());
	}

	public static Stream<LevelChunk> getLoadedChunks() {
		Minecraft client = AobaClient.MC;
		if (client.level == null || client.player == null)
			return Stream.empty();

		int radius = Math.max(2, client.options.getEffectiveRenderDistance()) + 3;
		return getLoadedChunks(client.level.getChunkSource(), client.player.chunkPosition(), radius);
	}

	static Stream<LevelChunk> getLoadedChunks(ChunkSource source, ChunkPos center, int radius) {
		// ClientLevel.hasChunk always returns true, and getChunk can return a placeholder.
		return ChunkPos.rangeClosed(center, radius)
				.map(pos -> source.getChunkNow(pos.x(), pos.z()))
				.filter(Objects::nonNull);
	}
}
