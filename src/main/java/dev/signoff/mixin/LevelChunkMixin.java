package dev.signoff.mixin;

import dev.signoff.config.SignOffConfig;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelChunk.class)
public abstract class LevelChunkMixin {
	@Shadow
	@Final
	private Level level;

	@Inject(method = "updateBlockEntityTicker", at = @At("HEAD"), cancellable = true)
	private void signoff$skipSignTicker(BlockEntity blockEntity, CallbackInfo callbackInfo) {
		if (this.level.isClientSide() && SignOffConfig.optimizeSigns() && blockEntity instanceof SignBlockEntity) {
			callbackInfo.cancel();
		}
	}
}
