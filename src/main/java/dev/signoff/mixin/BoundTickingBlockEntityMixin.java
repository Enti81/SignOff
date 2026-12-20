package dev.signoff.mixin;

import dev.signoff.client.ClientBlockEntityFilter;
import dev.signoff.client.DistanceCheck;
import dev.signoff.config.SignOffConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Skips client ticks for visual block entities far from the local player.
 * Those block entities are outside the normal block-entity render distance,
 * so their animations cannot be seen.
 */
@Mixin(targets = "net.minecraft.world.level.chunk.LevelChunk$BoundTickingBlockEntity")
public abstract class BoundTickingBlockEntityMixin {
	@Shadow
	private BlockEntity blockEntity;

	@Inject(method = "tick", at = @At("HEAD"), cancellable = true)
	private void signoff$skipDistantVisualTick(CallbackInfo callbackInfo) {
		double maxDistance = SignOffConfig.visualTickDistance();
		if (maxDistance <= 0.0) {
			return;
		}

		Level level = this.blockEntity.getLevel();
		if (level == null || !level.isClientSide()) {
			return;
		}

		if (!ClientBlockEntityFilter.isDistantVisual(this.blockEntity)) {
			return;
		}

		LocalPlayer player = Minecraft.getInstance().player;
		if (player == null) {
			return;
		}

		BlockPos pos = this.blockEntity.getBlockPos();
		if (DistanceCheck.isBeyond(
			pos.getX() + 0.5,
			pos.getY() + 0.5,
			pos.getZ() + 0.5,
			player.getX(),
			player.getY(),
			player.getZ(),
			maxDistance
		)) {
			callbackInfo.cancel();
		}
	}
}
