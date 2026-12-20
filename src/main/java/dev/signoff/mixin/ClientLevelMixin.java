package dev.signoff.mixin;

import dev.signoff.config.SignOffConfig;
import it.unimi.dsi.fastutil.objects.Reference2ByteOpenHashMap;
import java.util.List;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.util.RandomSource;
import net.minecraft.world.attribute.AmbientParticle;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Reduces the fixed cost of ClientLevel's random ambient animation samples.
 * The block state is reused for the fluid lookup, air blocks skip their empty
 * animateTick call, and biomes with no ambient particles skip the attribute
 * lookup and collision-shape check. The visible result is unchanged.
 */
@Mixin(ClientLevel.class)
public abstract class ClientLevelMixin {
	@Unique
	private Reference2ByteOpenHashMap<Holder<Biome>> signoff$ambientParticleCache = new Reference2ByteOpenHashMap<>();

	@Unique
	private BlockState signoff$animateState;

	@Redirect(
		method = "doAnimateTick",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/client/multiplayer/ClientLevel;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;",
			ordinal = 0
		)
	)
	private BlockState signoff$captureAnimateState(final ClientLevel level, final BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		this.signoff$animateState = state;
		return state;
	}

	@Redirect(
		method = "doAnimateTick",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/client/multiplayer/ClientLevel;getFluidState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/material/FluidState;"
		)
	)
	private FluidState signoff$reuseAnimateFluidState(final ClientLevel level, final BlockPos pos) {
		if (SignOffConfig.optimizeAnimateTick()) {
			return this.signoff$animateState.getFluidState();
		}

		return level.getFluidState(pos);
	}

	@Redirect(
		method = "doAnimateTick",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/world/level/block/Block;animateTick(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/util/RandomSource;)V"
		)
	)
	private void signoff$skipAirAnimateTick(
		final Block block,
		final BlockState state,
		final Level level,
		final BlockPos pos,
		final RandomSource random
	) {
		if (SignOffConfig.optimizeAnimateTick() && state.isAir()) {
			return;
		}

		block.animateTick(state, level, pos, random);
	}

	@Redirect(
		method = "doAnimateTick",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/world/level/block/state/BlockState;isCollisionShapeFullBlock(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;)Z"
		)
	)
	private boolean signoff$skipEmptyAmbientParticles(
		final BlockState state,
		final BlockGetter blockGetter,
		final BlockPos pos
	) {
		if (SignOffConfig.optimizeAnimateTick() && this.signoff$hasNoAmbientParticles(pos)) {
			return true;
		}

		return state.isCollisionShapeFullBlock(blockGetter, pos);
	}

	@Unique
	private boolean signoff$hasNoAmbientParticles(final BlockPos pos) {
		ClientLevel level = (ClientLevel) (Object) this;
		Holder<Biome> biome = level.getBiome(pos);
		byte state = this.signoff$ambientParticleCache.getByte(biome);

		if (state == 0) {
			List<AmbientParticle> particles = level.environmentAttributes().getValue(EnvironmentAttributes.AMBIENT_PARTICLES, pos);
			state = particles.isEmpty() ? (byte) 1 : (byte) 2;
			this.signoff$ambientParticleCache.put(biome, state);
		}

		return state == 1;
	}
}
