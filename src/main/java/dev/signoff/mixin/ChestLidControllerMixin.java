package dev.signoff.mixin;

import dev.signoff.config.SignOffConfig;
import net.minecraft.world.level.block.entity.ChestLidController;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ChestLidController.class)
public abstract class ChestLidControllerMixin {
	@Shadow
	private boolean shouldBeOpen;

	@Shadow
	private float openness;

	@Shadow
	private float oOpenness;

	@Inject(method = "tickLid", at = @At("HEAD"), cancellable = true)
	private void signoff$skipIdleLid(CallbackInfo callbackInfo) {
		if (SignOffConfig.skipIdleBlockEntities()
			&& !this.shouldBeOpen
			&& this.openness == 0.0F
			&& this.oOpenness == 0.0F) {
			callbackInfo.cancel();
		}
	}
}
