package dev.signoff.mixin;

import dev.signoff.config.SignOffConfig;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.BlockAttachedEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Block-attached entities (item frames, glow item frames, paintings, leash
 * knots) only do work on the server side of their tick. On the client the tick
 * is a no-op, so it can be skipped.
 */
@Mixin(BlockAttachedEntity.class)
public abstract class BlockAttachedEntityMixin {
	@Inject(method = "tick", at = @At("HEAD"), cancellable = true)
	private void signoff$skipClientTick(CallbackInfo callbackInfo) {
		Entity self = (Entity) (Object) this;
		if (SignOffConfig.optimizeStaticDecorations() && self.level().isClientSide()) {
			callbackInfo.cancel();
		}
	}
}
