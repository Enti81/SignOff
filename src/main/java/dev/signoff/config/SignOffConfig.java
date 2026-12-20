package dev.signoff.config;

import dev.signoff.SignOff;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import net.fabricmc.loader.api.FabricLoader;

public final class SignOffConfig {
	private static final String FILE_NAME = "signoff.properties";
	private static final String OPTIMIZE_SIGNS = "optimize-signs";
	private static final String OPTIMIZE_STATIC_DECORATIONS = "optimize-static-decorations";
	private static final String SKIP_IDLE_BLOCK_ENTITIES = "skip-idle-block-entities";
	private static final String VISUAL_TICK_DISTANCE = "visual-tick-distance";
	private static final String SIGN_TEXT_DISTANCE = "sign-text-distance";
	private static final String OPTIMIZE_IDLE_ARMOR_STANDS = "optimize-idle-armor-stands";
	private static final String OPTIMIZE_ANIMATE_TICK = "optimize-animate-tick";
	private static final String BLOCK_ENTITY_DRAW_DISTANCE = "block-entity-draw-distance";
	private static final String DECORATION_ENTITY_DISTANCE = "decoration-entity-distance";
	private static final String PARTICLE_DISTANCE = "particle-distance";
	private static final String MAX_PARTICLES_PER_TICK = "max-particles-per-tick";
	private static final String MAX_NAME_TAG_DISTANCE = "max-name-tag-distance";
	private static final String CULL_HIDDEN_OBJECTS = "cull-hidden-objects";
	private static final int DEFAULT_VISUAL_TICK_DISTANCE = 64;
	private static final int DEFAULT_SIGN_TEXT_DISTANCE = 64;
	private static final int DEFAULT_BLOCK_ENTITY_DRAW_DISTANCE = 48;
	private static final int DEFAULT_DECORATION_ENTITY_DISTANCE = 64;
	private static final int DEFAULT_PARTICLE_DISTANCE = 24;
	private static final int DEFAULT_MAX_PARTICLES_PER_TICK = 256;
	private static final int DEFAULT_MAX_NAME_TAG_DISTANCE = 48;

	private static volatile boolean optimizeSigns = true;
	private static volatile boolean optimizeStaticDecorations = true;
	private static volatile boolean skipIdleBlockEntities = true;
	private static volatile int visualTickDistance = DEFAULT_VISUAL_TICK_DISTANCE;
	private static volatile int signTextDistance = DEFAULT_SIGN_TEXT_DISTANCE;
	private static volatile boolean optimizeIdleArmorStands = true;
	private static volatile boolean optimizeAnimateTick = true;
	private static volatile int blockEntityDrawDistance = DEFAULT_BLOCK_ENTITY_DRAW_DISTANCE;
	private static volatile int decorationEntityDistance = DEFAULT_DECORATION_ENTITY_DISTANCE;
	private static volatile int particleDistance = DEFAULT_PARTICLE_DISTANCE;
	private static volatile int maxParticlesPerTick = DEFAULT_MAX_PARTICLES_PER_TICK;
	private static volatile int maxNameTagDistance = DEFAULT_MAX_NAME_TAG_DISTANCE;
	private static volatile boolean cullHiddenObjects = true;

	private SignOffConfig() {
	}

	public static boolean optimizeSigns() {
		return optimizeSigns;
	}

	public static boolean optimizeStaticDecorations() {
		return optimizeStaticDecorations;
	}

	public static boolean skipIdleBlockEntities() {
		return skipIdleBlockEntities;
	}

	public static int visualTickDistance() {
		return visualTickDistance;
	}

	public static int signTextDistance() {
		return signTextDistance;
	}

	public static boolean optimizeIdleArmorStands() {
		return optimizeIdleArmorStands;
	}

	public static boolean optimizeAnimateTick() {
		return optimizeAnimateTick;
	}

	public static int blockEntityDrawDistance() {
		return blockEntityDrawDistance;
	}

	public static int decorationEntityDistance() {
		return decorationEntityDistance;
	}

	public static int particleDistance() {
		return particleDistance;
	}

	public static int maxParticlesPerTick() {
		return maxParticlesPerTick;
	}

	public static int maxNameTagDistance() {
		return maxNameTagDistance;
	}

	public static boolean cullHiddenObjects() {
		return cullHiddenObjects;
	}

	public static void load() {
		Path path = FabricLoader.getInstance().getConfigDir().resolve(FILE_NAME);
		Properties properties = new Properties();

		if (Files.exists(path)) {
			try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
				properties.load(reader);
			} catch (IOException exception) {
				SignOff.LOGGER.warn("Could not read {}. Using the default settings.", path, exception);
			}
		} else {
			properties.setProperty(OPTIMIZE_SIGNS, "true");
			properties.setProperty(OPTIMIZE_STATIC_DECORATIONS, "true");
			properties.setProperty(SKIP_IDLE_BLOCK_ENTITIES, "true");
			properties.setProperty(VISUAL_TICK_DISTANCE, Integer.toString(DEFAULT_VISUAL_TICK_DISTANCE));
			properties.setProperty(SIGN_TEXT_DISTANCE, Integer.toString(DEFAULT_SIGN_TEXT_DISTANCE));
			properties.setProperty(OPTIMIZE_IDLE_ARMOR_STANDS, "true");
			properties.setProperty(OPTIMIZE_ANIMATE_TICK, "true");
			properties.setProperty(BLOCK_ENTITY_DRAW_DISTANCE, Integer.toString(DEFAULT_BLOCK_ENTITY_DRAW_DISTANCE));
			properties.setProperty(DECORATION_ENTITY_DISTANCE, Integer.toString(DEFAULT_DECORATION_ENTITY_DISTANCE));
			properties.setProperty(PARTICLE_DISTANCE, Integer.toString(DEFAULT_PARTICLE_DISTANCE));
			properties.setProperty(MAX_PARTICLES_PER_TICK, Integer.toString(DEFAULT_MAX_PARTICLES_PER_TICK));
			properties.setProperty(MAX_NAME_TAG_DISTANCE, Integer.toString(DEFAULT_MAX_NAME_TAG_DISTANCE));
			properties.setProperty(CULL_HIDDEN_OBJECTS, "true");
			writeDefault(path, properties);
		}

		optimizeSigns = readBoolean(properties, OPTIMIZE_SIGNS, true);
		optimizeStaticDecorations = readBoolean(properties, OPTIMIZE_STATIC_DECORATIONS, true);
		skipIdleBlockEntities = readBoolean(properties, SKIP_IDLE_BLOCK_ENTITIES, true);
		visualTickDistance = readInt(properties, VISUAL_TICK_DISTANCE, DEFAULT_VISUAL_TICK_DISTANCE);
		signTextDistance = readInt(properties, SIGN_TEXT_DISTANCE, DEFAULT_SIGN_TEXT_DISTANCE);
		optimizeIdleArmorStands = readBoolean(properties, OPTIMIZE_IDLE_ARMOR_STANDS, true);
		optimizeAnimateTick = readBoolean(properties, OPTIMIZE_ANIMATE_TICK, true);
		blockEntityDrawDistance = readInt(properties, BLOCK_ENTITY_DRAW_DISTANCE, DEFAULT_BLOCK_ENTITY_DRAW_DISTANCE);
		decorationEntityDistance = readInt(properties, DECORATION_ENTITY_DISTANCE, DEFAULT_DECORATION_ENTITY_DISTANCE);
		particleDistance = readInt(properties, PARTICLE_DISTANCE, DEFAULT_PARTICLE_DISTANCE);
		maxParticlesPerTick = readInt(properties, MAX_PARTICLES_PER_TICK, DEFAULT_MAX_PARTICLES_PER_TICK);
		maxNameTagDistance = readInt(properties, MAX_NAME_TAG_DISTANCE, DEFAULT_MAX_NAME_TAG_DISTANCE);
		cullHiddenObjects = readBoolean(properties, CULL_HIDDEN_OBJECTS, true);
	}

	private static boolean readBoolean(Properties properties, String key, boolean defaultValue) {
		String value = properties.getProperty(key);
		if (value == null) {
			return defaultValue;
		}

		return !value.trim().equalsIgnoreCase("false");
	}

	private static int readInt(Properties properties, String key, int defaultValue) {
		String value = properties.getProperty(key);
		if (value == null) {
			return defaultValue;
		}

		try {
			return Integer.parseInt(value.trim());
		} catch (NumberFormatException exception) {
			SignOff.LOGGER.warn("Invalid value for {}: {}. Using {}.", key, value, defaultValue);
			return defaultValue;
		}
	}

	private static void writeDefault(Path path, Properties properties) {
		try {
			Files.createDirectories(path.getParent());
			try (Writer writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
				properties.store(
					writer,
					"SignOff client options. Set booleans to false to disable. Distances in blocks; 0 disables the distance check. Set max-particles-per-tick to 0 to disable the particle cap."
				);
			}
		} catch (IOException exception) {
			SignOff.LOGGER.warn("Could not create {}. Using the default settings.", path, exception);
		}
	}
}
