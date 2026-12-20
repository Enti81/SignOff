package dev.signoff.client;

import dev.signoff.config.SignOffConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

/**
 * Decides whether a new particle should be rejected because it is too far from
 * the camera or because the per-tick particle budget is used up.
 */
public final class ParticleLimitCheck {
	private ParticleLimitCheck() {
	}

	public static boolean shouldSkip(final double x, final double y, final double z, final int addedThisTick) {
		int maxPerTick = SignOffConfig.maxParticlesPerTick();
		if (maxPerTick > 0 && addedThisTick >= maxPerTick) {
			return true;
		}

		int maxDistance = SignOffConfig.particleDistance();
		if (maxDistance <= 0) {
			return false;
		}

		Vec3 camera = Minecraft.getInstance().gameRenderer.mainCamera().position();
		return DistanceCheck.isBeyond(x, y, z, camera.x, camera.y, camera.z, maxDistance);
	}
}
