package dev.signoff.mixin;

import dev.signoff.config.SignOffConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BellBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BellBlockEntity.class)
public abstract class BellBlockEntityMixin {
	@Inject(method = "clientTick", at = @At("HEAD"), cancellable = true)
	private static void signoff$skipIdleBell(
		Level level,
		BlockPos pos,
		BlockState state,
		BellBlockEntity entity,
		CallbackInfo callbackInfo
	) {
		if (SignOffConfig.skipIdleBlockEntities()
			&& level.isClientSide()
			&& !entity.shaking
			&& entity.ticks == 0
			&& !((BellBlockEntityAccessor) entity).isResonating()) {
			callbackInfo.cancel();
		}
	}
}
