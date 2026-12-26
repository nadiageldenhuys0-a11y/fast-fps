package com.example.fastfps.test;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

import org.spongepowered.asm.mixin.MixinEnvironment;

/** Starts a world with the mod, checks its hooks and settings, then leaves again. */
public class FastFpsClientTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		int before = context.computeOnClient(client -> client.options.renderDistance().get());

		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			context.waitTicks(100);

			// Applies every hook that hasn't been used yet, so a broken one fails here.
			context.runOnClient(client -> MixinEnvironment.getCurrentEnvironment().audit());

			context.runOnClient(client -> {
				check(client.options.renderDistance().get() == 2, "render distance should be 2");
				check(!client.options.entityShadows().get(), "entity shadows should be off");
				check(!client.options.improvedFog().get(), "improved fog should be off");
				String particles = client.particleEngine.countParticles();
				check("T 0".equals(particles), "there should be no particles, count was: " + particles);
			});
			context.takeScreenshot("fast-fps-in-world");
		}

		context.waitTicks(20);
		context.runOnClient(client ->
				check(client.options.renderDistance().get() == before, "render distance should be restored"));
	}

	private static void check(boolean ok, String message) {
		if (!ok) {
			throw new AssertionError("Fast FPS: " + message);
		}
	}
}
