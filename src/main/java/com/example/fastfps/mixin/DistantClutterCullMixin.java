package com.example.fastfps.mixin;

import com.example.fastfps.ItemPiles;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Skips drawing far-away clutter. Only drawing is skipped: the entities still exist and work.
 * Players are never affected.
 */
@Mixin(EntityRenderer.class)
public class DistantClutterCullMixin {
	@Inject(method = "shouldRender", at = @At("HEAD"), cancellable = true)
	private void fastfps$cullDistantClutter(Entity entity, Frustum culler, double camX, double camY, double camZ,
			float partialTicks, CallbackInfoReturnable<Boolean> cir) {
		double range;
		if (entity instanceof ItemEntity || entity instanceof ExperienceOrb) {
			// Drops and XP stay visible at any distance; piles of them draw as one.
			if (ItemPiles.isHidden(entity)) {
				cir.setReturnValue(false);
			}
			return;
		} else if (entity instanceof Mob && entity.getBbHeight() < 2.5F && !entity.hasCustomName()) {
			range = 64.0; // very tall mobs and named mobs stay visible
		} else if (entity instanceof ItemFrame) {
			range = 64.0; // servers use frames for signs and map art
		} else if (entity instanceof ArmorStand stand && !stand.isInvisible() && !stand.hasCustomName()) {
			range = 48.0; // invisible or named stands are often holograms, so those stay
		} else {
			return;
		}

		if (!Minecraft.getInstance().shouldEntityAppearGlowing(entity) && entity.distanceToSqr(camX, camY, camZ) > range * range) {
			cir.setReturnValue(false);
		}
	}
}
