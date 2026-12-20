package dev.signoff.mixin;

import dev.signoff.config.SignOffConfig;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Skips client-side ticks for static marker armor stands, which are commonly
 * used for holograms. The normal entity common tick still runs, so position
 * interpolation and tick counters stay correct.
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
	@Inject(method = "tick", at = @At("HEAD"), cancellable = true)
	private void signoff$skipIdleArmorStandTick(CallbackInfo callbackInfo) {
		LivingEntity self = (LivingEntity) (Object) this;
		if (!(self instanceof ArmorStand armorStand)) {
			return;
		}

		if (!SignOffConfig.optimizeIdleArmorStands() || !armorStand.level().isClientSide()) {
			return;
		}

		if (isIdleMarker(armorStand)) {
			callbackInfo.cancel();
		}
	}

	private static boolean isIdleMarker(final ArmorStand armorStand) {
		if (!armorStand.isMarker()
			|| !armorStand.isNoGravity()
			|| armorStand.isPassenger()
			|| armorStand.getVehicle() != null
			|| armorStand.isDeadOrDying()
			|| armorStand.isOnFire()
			|| armorStand.isInWater()
			|| armorStand.isInLava()
			|| armorStand.isFreezing()
			|| armorStand.wasHurtRecently()
			|| !armorStand.getActiveEffects().isEmpty()
			|| armorStand.getDeltaMovement().lengthSqr() >= 1.0E-7) {
			return false;
		}

		BlockState state = armorStand.level().getBlockState(armorStand.blockPosition());
		return state.getFluidState().isEmpty() && !state.is(Blocks.POWDER_SNOW);
	}
}
