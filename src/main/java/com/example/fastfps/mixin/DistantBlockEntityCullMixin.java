package com.example.fastfps.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Skips the special drawing of chests, signs, banners and similar past 48 blocks. The blocks
 * themselves stay and work as normal. Things meant to be seen from far away (such as beacon
 * beams) are marked "globally rendered" by the game and are left alone.
 */
@Mixin(BlockEntityRenderDispatcher.class)
public class DistantBlockEntityCullMixin {
	@Inject(method = "tryExtractRenderState", at = @At("HEAD"), cancellable = true)
	private void fastfps$cullDistantBlockEntity(BlockEntity blockEntity, float partialTicks,
			ModelFeatureRenderer.CrumblingOverlay breakProgress, boolean isGloballyRendered,
			CallbackInfoReturnable<BlockEntityRenderState> cir) {
		LocalPlayer player = Minecraft.getInstance().player;
		if (player == null || isGloballyRendered) {
			return;
		}
		BlockPos pos = blockEntity.getBlockPos();
		if (player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) > 48.0 * 48.0) {
			cir.setReturnValue(null);
		}
	}
}
