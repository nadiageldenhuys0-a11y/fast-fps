package com.example.fastfps.mixin;

import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Mobs with no player within 32 blocks re-pick their goals and targets a quarter as often.
 * Goals that are already running, pathfinding and movement are left alone.
 * Mobs that use "brain" AI (villagers, piglins and so on) are not affected.
 */
@Mixin(Mob.class)
public abstract class DistantMobAiThrottleMixin {
	@Redirect(method = "serverAiStep", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/entity/ai/goal/GoalSelector;tick()V"))
	private void fastfps$throttleDistantGoals(GoalSelector selector) {
		Mob self = (Mob) (Object) this;

		// Vanilla does a full goal tick when (tickCount + id) is even; this keeps 1 in 4 of those.
		if ((self.tickCount + self.getId()) % 8 == 0
				|| self.tickCount <= 1
				|| self.level().getNearestPlayer(self, 32.0) != null) {
			selector.tick();
		}
	}
}
