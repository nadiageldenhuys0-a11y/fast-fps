package com.example.fastfps.mixin;

import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * No particles at all. Every particle has to be added to the engine to be drawn, so this
 * refuses them all. Water and lava flow are block animations, not particles, so they stay.
 * Fireworks lose their bursts and burst sounds, because those are particles too.
 */
@Mixin(ParticleEngine.class)
public class NoParticlesMixin {
	@Inject(method = "add", at = @At("HEAD"), cancellable = true)
	private void fastfps$noParticles(Particle particle, CallbackInfo ci) {
		ci.cancel();
	}
}
