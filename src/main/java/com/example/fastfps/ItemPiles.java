package com.example.fastfps;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Draws one dropped item for each pile of identical items, and one XP orb for each cluster. Client side only: nothing is merged
 * or removed, so picking up works as normal.
 */
public final class ItemPiles {
	private static final double CELL_SIZE = 3.0; // blocks

	private record Pile(int x, int y, int z, Item item, DataComponentPatch components) {
	}

	private static Set<Integer> hidden = Set.of();

	private ItemPiles() {
	}

	public static void onClientTick(Minecraft client) {
		if (client.level == null) {
			hidden = Set.of();
			return;
		}

		// The lowest id in each pile is the one drawn, so it doesn't flicker between items.
		Map<Pile, Integer> shown = new HashMap<>();
		Set<Integer> extras = new HashSet<>();

		for (Entity entity : client.level.entitiesForRendering()) {
			Item item = null;
			DataComponentPatch components = null; // both stay null for XP orbs
			if (entity instanceof ItemEntity itemEntity) {
				ItemStack stack = itemEntity.getItem();
				item = stack.getItem();
				components = stack.getComponentsPatch();
			} else if (!(entity instanceof ExperienceOrb)) {
				continue;
			}
			if (client.shouldEntityAppearGlowing(entity)) {
				continue;
			}
			Pile pile = new Pile(
					(int) Math.floor(entity.getX() / CELL_SIZE),
					(int) Math.floor(entity.getY() / CELL_SIZE),
					(int) Math.floor(entity.getZ() / CELL_SIZE),
					item, components);

			Integer current = shown.get(pile);
			if (current == null) {
				shown.put(pile, entity.getId());
			} else if (entity.getId() < current) {
				shown.put(pile, entity.getId());
				extras.add(current);
			} else {
				extras.add(entity.getId());
			}
		}
		hidden = extras;
	}

	public static boolean isHidden(Entity entity) {
		return hidden.contains(entity.getId());
	}
}
