package com.example.fastfps;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.function.Function;
import java.util.function.UnaryOperator;

import net.fabricmc.loader.api.FabricLoader;

import net.minecraft.client.CloudStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.Options;
import net.minecraft.client.TextureFilteringMethod;
import net.minecraft.server.level.ParticleStatus;

/**
 * Max FPS mode: on joining a world, switches video settings to their fast values and uncaps FPS.
 * Looks worse on purpose. Your own settings are saved to a file first and put back when you
 * leave, or on the next session if the game crashed.
 */
public final class PerformanceScaler {
	private static final int RENDER_DISTANCE = 2; // the game's lowest
	private static final int UNLIMITED_FPS = 260; // the slider's "Unlimited" value

	private static final Path BACKUP = FabricLoader.getInstance().getConfigDir().resolve("fast-fps-restore.properties");

	/** Puts back one saved setting. */
	private static final List<Runnable> undo = new ArrayList<>();
	private static boolean active = false;

	private PerformanceScaler() {
	}

	public static void onClientTick(Minecraft client) {
		if (client.level == null) {
			restore(client);
			return;
		}
		if (!active) {
			boost(client.options);
		}
	}

	/** Puts your settings back. Also called when the game closes. */
	public static void restore(Minecraft client) {
		if (!active) {
			return;
		}
		undo.forEach(Runnable::run);
		undo.clear();
		client.options.save();
		active = false;
		try {
			Files.deleteIfExists(BACKUP);
		} catch (IOException e) {
			FastFps.LOGGER.warn("Fast FPS: couldn't delete {}", BACKUP, e);
		}
	}

	private static void boost(Options o) {
		// A leftover file means the last session didn't exit cleanly, so its values are the real ones.
		Properties saved = loadBackup();
		List<Runnable> changes = new ArrayList<>();

		set(saved, changes, "renderDistance", o.renderDistance(), Integer::valueOf, v -> RENDER_DISTANCE);
		set(saved, changes, "entityDistance", o.entityDistanceScaling(), Double::valueOf, v -> 0.5);
		set(saved, changes, "particles", o.particles(), ParticleStatus::valueOf, v -> ParticleStatus.MINIMAL);
		set(saved, changes, "clouds", o.cloudStatus(), CloudStatus::valueOf, v -> CloudStatus.OFF);
		set(saved, changes, "shadows", o.entityShadows(), Boolean::valueOf, v -> false);
		set(saved, changes, "biomeBlend", o.biomeBlendRadius(), Integer::valueOf, v -> 0);
		set(saved, changes, "smoothLighting", o.ambientOcclusion(), Boolean::valueOf, v -> false);
		set(saved, changes, "seeThroughLeaves", o.cutoutLeaves(), Boolean::valueOf, v -> false);
		set(saved, changes, "improvedTransparency", o.improvedTransparency(), Boolean::valueOf, v -> false);
		set(saved, changes, "weatherRadius", o.weatherRadius(), Integer::valueOf, v -> Math.min(v, 5));
		set(saved, changes, "vignette", o.vignette(), Boolean::valueOf, v -> false);
		// The first filtering method is "none".
		set(saved, changes, "textureFiltering", o.textureFiltering(), TextureFilteringMethod::valueOf,
				v -> TextureFilteringMethod.values()[0]);
		set(saved, changes, "improvedFog", o.improvedFog(), Boolean::valueOf, v -> false);
		set(saved, changes, "vsync", o.enableVsync(), Boolean::valueOf, v -> false);
		set(saved, changes, "fpsLimit", o.framerateLimit(), Integer::valueOf, v -> UNLIMITED_FPS);

		// Write the originals to disk before changing anything.
		try (Writer out = Files.newBufferedWriter(BACKUP)) {
			saved.store(out, "Your settings from before Fast FPS changed them");
		} catch (IOException e) {
			FastFps.LOGGER.warn("Fast FPS: couldn't write {}", BACKUP, e);
		}
		changes.forEach(Runnable::run);
		active = true;
		FastFps.LOGGER.info("Fast FPS: max FPS settings applied");
	}

	private static <T> void set(Properties saved, List<Runnable> changes, String key, OptionInstance<T> option,
			Function<String, T> parse, UnaryOperator<T> fast) {
		T original = option.get();
		String stored = saved.getProperty(key);
		if (stored != null) {
			try {
				original = parse.apply(stored);
			} catch (IllegalArgumentException e) {
				FastFps.LOGGER.warn("Fast FPS: ignoring bad saved value for {}", key);
			}
		}
		T value = original;
		saved.setProperty(key, value instanceof Enum<?> e ? e.name() : String.valueOf(value));
		undo.add(() -> option.set(value));
		changes.add(() -> option.set(fast.apply(value)));
	}

	private static Properties loadBackup() {
		Properties p = new Properties();
		if (Files.exists(BACKUP)) {
			try (Reader in = Files.newBufferedReader(BACKUP)) {
				p.load(in);
			} catch (IOException | IllegalArgumentException e) {
				FastFps.LOGGER.warn("Fast FPS: couldn't read {}", BACKUP, e);
			}
		}
		return p;
	}
}
