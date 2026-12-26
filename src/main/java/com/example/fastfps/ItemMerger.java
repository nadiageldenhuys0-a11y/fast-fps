package com.example.fastfps;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;

/**
 * Merges nearby matching item drops so there are fewer entities to tick and render.
 * Vanilla already merges items that are very close; this uses a wider radius.
 * Runs on the server (including singleplayer's integrated server).
 */
public final class ItemMerger {
	private static final int MERGE_INTERVAL_TICKS = 40;
	private static final double MERGE_RADIUS = 1.5;
	private static final int MAX_SOURCES_PER_PASS = 200; // bounds the cost of one pass

	private ItemMerger() {
	}

	public static void onEndLevelTick(ServerLevel level) {
		// Game time is per level, so loading more dimensions doesn't slow merging down.
		long time = level.getGameTime();
		if (time % MERGE_INTERVAL_TICKS != 0) {
			return;
		}

		List<ItemEntity> items = new ArrayList<>();
		for (var entity : level.getAllEntities()) {
			if (entity instanceof ItemEntity item && canMerge(item)) {
				items.add(item);
			}
		}
		if (items.isEmpty()) {
			return;
		}

		// Start somewhere different each pass so every item eventually gets a turn.
		int start = (int) ((time / MERGE_INTERVAL_TICKS * MAX_SOURCES_PER_PASS) % items.size());
		int count = Math.min(items.size(), MAX_SOURCES_PER_PASS);

		for (int i = 0; i < count; i++) {
			ItemEntity first = items.get((start + i) % items.size());
			if (!canMerge(first) || isFull(first.getItem())) {
				continue;
			}

			// Only looks at items near this one, instead of comparing every pair in the world.
			for (ItemEntity second : level.getEntitiesOfClass(ItemEntity.class,
					first.getBoundingBox().inflate(MERGE_RADIUS), other -> other != first && canMerge(other))) {
				ItemStack firstStack = first.getItem();
				ItemStack secondStack = second.getItem();

				if (!ItemStack.isSameItemSameComponents(firstStack, secondStack)
						|| firstStack.getCount() + secondStack.getCount() > firstStack.getMaxStackSize()) {
					continue;
				}

				// A new stack object, so the new count is synced to players.
				ItemStack merged = firstStack.copy();
				merged.grow(secondStack.getCount());
				first.setItem(merged);
				second.discard();
			}
		}
	}

	/** Leaves freshly thrown items and never-pick-up display items alone. */
	private static boolean canMerge(ItemEntity item) {
		return item.isAlive() && !item.hasPickUpDelay();
	}

	private static boolean isFull(ItemStack stack) {
		return stack.getCount() >= stack.getMaxStackSize();
	}
}
