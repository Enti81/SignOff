package dev.signoff.mixin;

import dev.signoff.config.SignOffConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ShulkerBoxBlockEntity.class)
public abstract class ShulkerBoxBlockEntityMixin {
	@Shadow
	private ShulkerBoxBlockEntity.AnimationStatus animationStatus;

	@Shadow
	private float progress;

	@Shadow
	private float progressOld;

	@Inject(method = "updateAnimation", at = @At("HEAD"), cancellable = true)
	private void signoff$skipIdleAnimation(
		Level level,
		BlockPos pos,
		BlockState blockState,
		CallbackInfo callbackInfo
	) {
		if (SignOffConfig.skipIdleBlockEntities()
			&& level.isClientSide()
			&& this.animationStatus == ShulkerBoxBlockEntity.AnimationStatus.CLOSED
			&& this.progress == 0.0F
			&& this.progressOld == 0.0F) {
			callbackInfo.cancel();
		}
	}
}
