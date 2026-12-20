package dev.signoff.client;

import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Checks whether every view ray from the camera to a target passes through a
 * solid full block. Results are cached and checks are shared fairly between
 * all targets with a small time budget, so the check never costs more than the
 * drawing work it removes. Hidden results are rechecked after a short time so
 * a removed wall gives the object back. All work runs on the client thread.
 */
public final class HiddenObjectCuller {
	private static final long RATE_WINDOW_NANOS = 1_000_000_000L;
	private static final int TARGET_CHECKS_PER_SECOND = 8_000;
	private static final long MAX_CHECK_NANOS_PER_SECOND = 40_000_000L;
	private static final long HIDDEN_TTL_NANOS = 400_000_000L;
	private static final int RESULT_CLEAR = 0;
	private static final int RESULT_HIDDEN = 1;
	private static final int RESULT_BLOCKED = 2;
	private static final int RESULT_UNKNOWN = -1;
	private static final double CAMERA_MOVE_SQR = 1.0E-4;
	private static final double BOX_MOVE_SQR = 1.0E-4;
	private static final double MIN_DISTANCE_SQR = 16.0;
	private static final double INSET = 0.05;
	private static final int BLOCK_ENTITY_CACHE_LIMIT = 65_536;
	private static final int ENTITY_CACHE_LIMIT = 16_384;

	private static final Long2ObjectOpenHashMap<Entry> BLOCK_ENTITY_CACHE = new Long2ObjectOpenHashMap<>();
	private static final Int2ObjectOpenHashMap<Entry> ENTITY_CACHE = new Int2ObjectOpenHashMap<>();
	private static final BlockPos.MutableBlockPos SCRATCH_POS = new BlockPos.MutableBlockPos();
	private static ClientLevel cachedLevel;
	private static long windowStartNanos;
	private static long spentNanos;
	private static int checksUsed;
	private static int callsThisWindow;
	private static double callRate;
	private static long rngState;

	private HiddenObjectCuller() {
	}

	public static boolean isBlockEntityHidden(final BlockEntity blockEntity, final Vec3 camera) {
		if (camera == null) {
			return false;
		}

		Minecraft minecraft = Minecraft.getInstance();
		ClientLevel level = minecraft.level;
		if (level == null || blockEntity.getLevel() != level) {
			return false;
		}

		ensureLevel(level);
		BlockPos pos = blockEntity.getBlockPos();
		double minX = pos.getX();
		double minY = pos.getY();
		double minZ = pos.getZ();
		double maxX = minX + 1.0;
		double maxY = minY + 1.0;
		double maxZ = minZ + 1.0;
		double camX = camera.x;
		double camY = camera.y;
		double camZ = camera.z;
		if (distanceSqr(camX, camY, camZ, minX + 0.5, minY + 0.5, minZ + 0.5) < MIN_DISTANCE_SQR) {
			return false;
		}

		long now = System.nanoTime();
		long key = pos.asLong();
		Entry entry = BLOCK_ENTITY_CACHE.get(key);
		boolean sameView = entry != null && entry.matches(camX, camY, camZ, minX, minY, minZ, maxX, maxY, maxZ);
		if (sameView && (!entry.hidden || now - entry.testedAtNanos <= HIDDEN_TTL_NANOS)) {
			return entry.hidden;
		}

		if (!tryStartCheck(now)) {
			return sameView && entry.hidden;
		}

		long checkStart = System.nanoTime();
		int result = isFullyOccluded(level, camX, camY, camZ, minX, minY, minZ, maxX, maxY, maxZ);
		long elapsed = System.nanoTime() - checkStart;
		spentNanos += elapsed;
		if (result == RESULT_UNKNOWN) {
			BLOCK_ENTITY_CACHE.remove(key);
			return false;
		}

		boolean hidden = result == RESULT_HIDDEN;
		store(
			BLOCK_ENTITY_CACHE,
			key,
			hidden,
			now,
			camX,
			camY,
			camZ,
			minX,
			minY,
			minZ,
			maxX,
			maxY,
			maxZ,
			BLOCK_ENTITY_CACHE_LIMIT
		);
		return hidden;
	}

	public static boolean isEntityHidden(final Entity entity, final double camX, final double camY, final double camZ) {
		if (!(entity.level() instanceof ClientLevel level)) {
			return false;
		}

		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft.level != level) {
			return false;
		}

		ensureLevel(level);
		AABB box = entity.getBoundingBox();
		double targetX = (box.minX + box.maxX) * 0.5;
		double targetY = (box.minY + box.maxY) * 0.5;
		double targetZ = (box.minZ + box.maxZ) * 0.5;
		if (distanceSqr(camX, camY, camZ, targetX, targetY, targetZ) < MIN_DISTANCE_SQR) {
			return false;
		}

		long now = System.nanoTime();
		int key = entity.getId();
		Entry entry = ENTITY_CACHE.get(key);
		boolean sameView = entry != null && entry.matches(camX, camY, camZ, box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ);
		if (sameView && (!entry.hidden || now - entry.testedAtNanos <= HIDDEN_TTL_NANOS)) {
			return entry.hidden;
		}

		if (!tryStartCheck(now)) {
			return sameView && entry.hidden;
		}

		long checkStart = System.nanoTime();
		int result = isFullyOccluded(
			level,
			camX,
			camY,
			camZ,
			box.minX,
			box.minY,
			box.minZ,
			box.maxX,
			box.maxY,
			box.maxZ
		);
		long elapsed = System.nanoTime() - checkStart;
		spentNanos += elapsed;
		if (result == RESULT_UNKNOWN) {
			ENTITY_CACHE.remove(key);
			return false;
		}

		boolean hidden = result == RESULT_HIDDEN;
		store(
			ENTITY_CACHE,
			key,
			hidden,
			now,
			camX,
			camY,
			camZ,
			box.minX,
			box.minY,
			box.minZ,
			box.maxX,
			box.maxY,
			box.maxZ,
			ENTITY_CACHE_LIMIT
		);
		return hidden;
	}

	private static void ensureLevel(final ClientLevel level) {
		if (cachedLevel != level) {
			cachedLevel = level;
			BLOCK_ENTITY_CACHE.clear();
			ENTITY_CACHE.clear();
			windowStartNanos = 0L;
			spentNanos = 0L;
			checksUsed = 0;
			callsThisWindow = 0;
			callRate = 0.0;
			rngState = 0x5EED5EED5EED5EEDL;
		}
	}

	private static boolean tryStartCheck(final long now) {
		if (windowStartNanos == 0L || now - windowStartNanos >= RATE_WINDOW_NANOS) {
			if (windowStartNanos != 0L) {
				double seconds = (now - windowStartNanos) / 1_000_000_000.0;
				double observed = callsThisWindow / seconds;
				callRate = callRate == 0.0 ? observed : callRate * 0.5 + observed * 0.5;
			}

			windowStartNanos = now;
			checksUsed = 0;
			spentNanos = 0L;
			callsThisWindow = 0;
		}

		callsThisWindow++;
		if (checksUsed >= TARGET_CHECKS_PER_SECOND || spentNanos >= MAX_CHECK_NANOS_PER_SECOND) {
			return false;
		}

		if (callRate > TARGET_CHECKS_PER_SECOND) {
			rngState += 0x9E3779B97F4A7C15L;
			long value = rngState;
			value = (value ^ (value >>> 30)) * 0xBF58476D1CE4E5B9L;
			value = (value ^ (value >>> 27)) * 0x94D049BB133111EBL;
			value ^= value >>> 31;
			if ((value >>> 11) * 0x1.0p-53 >= TARGET_CHECKS_PER_SECOND / callRate) {
				return false;
			}
		}

		checksUsed++;
		return true;
	}

	private static int isFullyOccluded(
		final ClientLevel level,
		final double camX,
		final double camY,
		final double camZ,
		final double minX,
		final double minY,
		final double minZ,
		final double maxX,
		final double maxY,
		final double maxZ
	) {
		double midX = (minX + maxX) * 0.5;
		double midY = (minY + maxY) * 0.5;
		double midZ = (minZ + maxZ) * 0.5;

		int result = isRayBlocked(level, camX, camY, camZ, midX, midY, midZ);
		if (result != RESULT_BLOCKED) {
			return result;
		}

		double insetX = Math.min(INSET, (maxX - minX) * 0.25);
		double insetY = Math.min(INSET, (maxY - minY) * 0.25);
		double insetZ = Math.min(INSET, (maxZ - minZ) * 0.25);
		double x0 = minX + insetX;
		double x1 = maxX - insetX;
		double y0 = minY + insetY;
		double y1 = maxY - insetY;
		double z0 = minZ + insetZ;
		double z1 = maxZ - insetZ;
		boolean unknown = false;

		for (int corner = 0; corner < 8; corner++) {
			double x = (corner & 1) == 0 ? x0 : x1;
			double y = (corner & 2) == 0 ? y0 : y1;
			double z = (corner & 4) == 0 ? z0 : z1;
			result = isRayBlocked(level, camX, camY, camZ, x, y, z);
			if (result == RESULT_CLEAR) {
				return RESULT_CLEAR;
			}

			if (result == RESULT_UNKNOWN) {
				unknown = true;
			}
		}

		result = isRayBlocked(level, camX, camY, camZ, x0, midY, midZ);
		if (result == RESULT_CLEAR) {
			return RESULT_CLEAR;
		}

		if (result == RESULT_UNKNOWN) {
			unknown = true;
		}

		result = isRayBlocked(level, camX, camY, camZ, x1, midY, midZ);
		if (result == RESULT_CLEAR) {
			return RESULT_CLEAR;
		}

		if (result == RESULT_UNKNOWN) {
			unknown = true;
		}

		result = isRayBlocked(level, camX, camY, camZ, midX, y0, midZ);
		if (result == RESULT_CLEAR) {
			return RESULT_CLEAR;
		}

		if (result == RESULT_UNKNOWN) {
			unknown = true;
		}

		result = isRayBlocked(level, camX, camY, camZ, midX, y1, midZ);
		if (result == RESULT_CLEAR) {
			return RESULT_CLEAR;
		}

		if (result == RESULT_UNKNOWN) {
			unknown = true;
		}

		result = isRayBlocked(level, camX, camY, camZ, midX, midY, z0);
		if (result == RESULT_CLEAR) {
			return RESULT_CLEAR;
		}

		if (result == RESULT_UNKNOWN) {
			unknown = true;
		}

		result = isRayBlocked(level, camX, camY, camZ, midX, midY, z1);
		if (result == RESULT_CLEAR) {
			return RESULT_CLEAR;
		}

		if (result == RESULT_UNKNOWN) {
			unknown = true;
		}

		return unknown ? RESULT_UNKNOWN : RESULT_HIDDEN;
	}

	/**
	 * Walks the blocks between the camera and the target. Only full solid
	 * render blocks count as occluders, so glass, water, leaves, fences, and
	 * other partial or clear blocks never hide a target.
	 */
	private static int isRayBlocked(
		final ClientLevel level,
		final double startX,
		final double startY,
		final double startZ,
		final double endX,
		final double endY,
		final double endZ
	) {
		double dx = endX - startX;
		double dy = endY - startY;
		double dz = endZ - startZ;

		if (dx * dx + dy * dy + dz * dz < 1.0E-6) {
			return RESULT_CLEAR;
		}

		int x = Mth.floor(startX);
		int y = Mth.floor(startY);
		int z = Mth.floor(startZ);
		int endBlockX = Mth.floor(endX);
		int endBlockY = Mth.floor(endY);
		int endBlockZ = Mth.floor(endZ);

		if (x == endBlockX && y == endBlockY && z == endBlockZ) {
			return RESULT_CLEAR;
		}

		int chunkX = x >> 4;
		int chunkZ = z >> 4;
		if (!level.getChunkSource().hasChunk(chunkX, chunkZ)) {
			return RESULT_UNKNOWN;
		}

		int stepX = dx > 0.0 ? 1 : (dx < 0.0 ? -1 : 0);
		int stepY = dy > 0.0 ? 1 : (dy < 0.0 ? -1 : 0);
		int stepZ = dz > 0.0 ? 1 : (dz < 0.0 ? -1 : 0);
		double tDeltaX = stepX != 0 ? Math.abs(1.0 / dx) : Double.POSITIVE_INFINITY;
		double tDeltaY = stepY != 0 ? Math.abs(1.0 / dy) : Double.POSITIVE_INFINITY;
		double tDeltaZ = stepZ != 0 ? Math.abs(1.0 / dz) : Double.POSITIVE_INFINITY;
		double tMaxX = stepX > 0 ? (x + 1 - startX) * tDeltaX : (stepX < 0 ? (startX - x) * tDeltaX : Double.POSITIVE_INFINITY);
		double tMaxY = stepY > 0 ? (y + 1 - startY) * tDeltaY : (stepY < 0 ? (startY - y) * tDeltaY : Double.POSITIVE_INFINITY);
		double tMaxZ = stepZ > 0 ? (z + 1 - startZ) * tDeltaZ : (stepZ < 0 ? (startZ - z) * tDeltaZ : Double.POSITIVE_INFINITY);

		while (x != endBlockX || y != endBlockY || z != endBlockZ) {
			double t;
			if (tMaxX <= tMaxY && tMaxX <= tMaxZ) {
				x += stepX;
				t = tMaxX;
				tMaxX += tDeltaX;
			} else if (tMaxY <= tMaxZ) {
				y += stepY;
				t = tMaxY;
				tMaxY += tDeltaY;
			} else {
				z += stepZ;
				t = tMaxZ;
				tMaxZ += tDeltaZ;
			}

			if (t > 1.0 || (x == endBlockX && y == endBlockY && z == endBlockZ)) {
				break;
			}

			int nextChunkX = x >> 4;
			int nextChunkZ = z >> 4;
			if (nextChunkX != chunkX || nextChunkZ != chunkZ) {
				chunkX = nextChunkX;
				chunkZ = nextChunkZ;
				if (!level.getChunkSource().hasChunk(chunkX, chunkZ)) {
					return RESULT_UNKNOWN;
				}
			}

			SCRATCH_POS.set(x, y, z);
			if (level.getBlockState(SCRATCH_POS).isSolidRender()) {
				return RESULT_BLOCKED;
			}
		}

		return RESULT_CLEAR;
	}

	private static double distanceSqr(
		final double x,
		final double y,
		final double z,
		final double otherX,
		final double otherY,
		final double otherZ
	) {
		double dx = x - otherX;
		double dy = y - otherY;
		double dz = z - otherZ;
		return dx * dx + dy * dy + dz * dz;
	}

	private static void store(
		final Long2ObjectOpenHashMap<Entry> cache,
		final long key,
		final boolean hidden,
		final long now,
		final double camX,
		final double camY,
		final double camZ,
		final double minX,
		final double minY,
		final double minZ,
		final double maxX,
		final double maxY,
		final double maxZ,
		final int limit
	) {
		if (cache.size() >= limit) {
			cache.clear();
		}

		Entry entry = cache.get(key);
		if (entry == null) {
			entry = new Entry();
			cache.put(key, entry);
		}

		entry.set(hidden, now, camX, camY, camZ, minX, minY, minZ, maxX, maxY, maxZ);
	}

	private static void store(
		final Int2ObjectOpenHashMap<Entry> cache,
		final int key,
		final boolean hidden,
		final long now,
		final double camX,
		final double camY,
		final double camZ,
		final double minX,
		final double minY,
		final double minZ,
		final double maxX,
		final double maxY,
		final double maxZ,
		final int limit
	) {
		if (cache.size() >= limit) {
			cache.clear();
		}

		Entry entry = cache.get(key);
		if (entry == null) {
			entry = new Entry();
			cache.put(key, entry);
		}

		entry.set(hidden, now, camX, camY, camZ, minX, minY, minZ, maxX, maxY, maxZ);
	}

	private static final class Entry {
		private boolean hidden;
		private long testedAtNanos;
		private double cameraX;
		private double cameraY;
		private double cameraZ;
		private double minX;
		private double minY;
		private double minZ;
		private double maxX;
		private double maxY;
		private double maxZ;

		private void set(
			final boolean hidden,
			final long now,
			final double camX,
			final double camY,
			final double camZ,
			final double minX,
			final double minY,
			final double minZ,
			final double maxX,
			final double maxY,
			final double maxZ
		) {
			this.hidden = hidden;
			this.testedAtNanos = now;
			this.cameraX = camX;
			this.cameraY = camY;
			this.cameraZ = camZ;
			this.minX = minX;
			this.minY = minY;
			this.minZ = minZ;
			this.maxX = maxX;
			this.maxY = maxY;
			this.maxZ = maxZ;
		}

		private boolean matches(
			final double camX,
			final double camY,
			final double camZ,
			final double minX,
			final double minY,
			final double minZ,
			final double maxX,
			final double maxY,
			final double maxZ
		) {
			if (distanceSqr(camX, camY, camZ, this.cameraX, this.cameraY, this.cameraZ) > CAMERA_MOVE_SQR) {
				return false;
			}

			return distanceSqr(minX, minY, minZ, this.minX, this.minY, this.minZ) <= BOX_MOVE_SQR
				&& distanceSqr(maxX, maxY, maxZ, this.maxX, this.maxY, this.maxZ) <= BOX_MOVE_SQR;
		}
	}
}
