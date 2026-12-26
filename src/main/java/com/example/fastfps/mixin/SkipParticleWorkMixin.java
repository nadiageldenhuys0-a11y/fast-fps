package com.example.fastfps.mixin;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * NoParticlesMixin already stops particles being shown. This stops the game building them in
 * the first place, so nothing looks or sounds different, there is just less wasted work.
 */
@Mixin(ClientLevel.class)
public class SkipParticleWorkMixin {
	@Inject(method = "addParticle(Lnet/minecraft/core/particles/ParticleOptions;DDDDDD)V", at = @At("HEAD"), cancellable = true)
	private void fastfps$skipParticle(ParticleOptions options, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed, CallbackInfo ci) {
		ci.cancel();
	}

	/** Breaking a block builds dozens of crumbs at once. The break sound is played elsewhere. */
	@Inject(method = "addDestroyBlockEffect", at = @At("HEAD"), cancellable = true)
	private void fastfps$skipCrumbs(BlockPos pos, BlockState state, CallbackInfo ci) {
		ci.cancel();
	}
}
