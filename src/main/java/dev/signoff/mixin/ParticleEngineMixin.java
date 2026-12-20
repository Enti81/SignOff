package dev.signoff.mixin;

import dev.signoff.client.ParticleLimitCheck;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Drops new particles that are too far from the camera or beyond the per-tick
 * particle budget.
 */
@Mixin(ParticleEngine.class)
public abstract class ParticleEngineMixin {
	@Unique
	private int signoff$particlesAddedThisTick;

	@Inject(method = "createParticle", at = @At("HEAD"), cancellable = true)
	private void signoff$limitCreatedParticle(
		final ParticleOptions options,
		final double x,
		final double y,
		final double z,
		final double xa,
		final double ya,
		final double za,
		final CallbackInfoReturnable<Particle> callbackInfo
	) {
		if (ParticleLimitCheck.shouldSkip(x, y, z, this.signoff$particlesAddedThisTick)) {
			callbackInfo.setReturnValue(null);
		}
	}

	@Inject(method = "add", at = @At("HEAD"), cancellable = true)
	private void signoff$limitAddedParticle(final Particle particle, final CallbackInfo callbackInfo) {
		AABB box = particle.getBoundingBox();
		double x = (box.minX + box.maxX) * 0.5;
		double y = (box.minY + box.maxY) * 0.5;
		double z = (box.minZ + box.maxZ) * 0.5;
		if (ParticleLimitCheck.shouldSkip(x, y, z, this.signoff$particlesAddedThisTick)) {
			callbackInfo.cancel();
			return;
		}

		this.signoff$particlesAddedThisTick++;
	}

	@Inject(method = "tick", at = @At("HEAD"))
	private void signoff$resetParticleCounter(final CallbackInfo callbackInfo) {
		this.signoff$particlesAddedThisTick = 0;
	}

	@Inject(method = "clearParticles", at = @At("HEAD"))
	private void signoff$resetParticleCounterOnClear(final CallbackInfo callbackInfo) {
		this.signoff$particlesAddedThisTick = 0;
	}
}
