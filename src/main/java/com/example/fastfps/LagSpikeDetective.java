package com.example.fastfps;

import java.lang.management.GarbageCollectorMXBean;
import java.lang.management.ManagementFactory;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;

/**
 * Writes a line to latest.log for each stutter, with what was going on at the time. Nothing is
 * sent anywhere.
 *
 * "memory cleanup" is how long Java paused the game to free memory. If it is close to the
 * stutter length, memory is the cause. If it is near zero, look elsewhere.
 */
public final class LagSpikeDetective {
	private static final long SPIKE_NANOS = 100_000_000L; // 100 ms
	private static final int COOLDOWN_TICKS = 40; // about 2 s

	private static long lastTickNanos = 0;
	private static long lastCleanupMillis = 0;
	private static int cooldown = 0;

	private LagSpikeDetective() {
	}

	public static void onClientTick(Minecraft client) {
		long now = System.nanoTime();
		long gap = lastTickNanos == 0 ? 0 : now - lastTickNanos;
		lastTickNanos = now;

		long cleanupTotal = cleanupMillis();
		long cleanup = cleanupTotal - lastCleanupMillis;
		lastCleanupMillis = cleanupTotal;

		if (cooldown > 0) {
			cooldown--;
		}
		if (client.level == null || gap < SPIKE_NANOS || cooldown > 0) {
			return;
		}
		cooldown = COOLDOWN_TICKS;

		int entities = 0;
		for (Entity ignored : client.level.entitiesForRendering()) {
			entities++;
		}
		Runtime java = Runtime.getRuntime();
		long usedMb = (java.totalMemory() - java.freeMemory()) / (1024 * 1024);
		long maxMb = java.maxMemory() / (1024 * 1024);

		FastFps.LOGGER.info("Fast FPS: {} ms stutter. memory cleanup {} ms, memory {} of {} MB, {} entities, {}",
				gap / 1_000_000L, cleanup, usedMb, maxMb, entities,
				client.hasSingleplayerServer() ? "singleplayer" : "multiplayer");
	}

	/** Total time the game has been paused for memory cleanup. Background work isn't counted. */
	private static long cleanupMillis() {
		long total = 0;
		for (GarbageCollectorMXBean bean : ManagementFactory.getGarbageCollectorMXBeans()) {
			String name = bean.getName();
			if (!name.contains("Cycles") && !name.contains("Concurrent")) {
				total += Math.max(0, bean.getCollectionTime());
			}
		}
		return total;
	}
}
