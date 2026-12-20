package dev.signoff.mixin;

import dev.signoff.client.ClientBlockEntityFilter;
import dev.signoff.client.DistanceCheck;
import dev.signoff.client.HiddenObjectCuller;
import dev.signoff.config.SignOffConfig;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Skips render state extraction and drawing for decorative block entities that
 * are farther than the configured draw distance or hidden behind solid blocks.
 */
@Mixin(BlockEntityRenderDispatcher.class)
public abstract class BlockEntityRenderDispatcherMixin {
	@Shadow
	private Vec3 cameraPos;

	@Inject(method = "tryExtractRenderState", at = @At("HEAD"), cancellable = true)
	private void signoff$skipDistantOrHiddenBlockEntity(
		final BlockEntity blockEntity,
		final float partialTicks,
		final ModelFeatureRenderer.CrumblingOverlay breakProgress,
		final boolean isGloballyRendered,
		final CallbackInfoReturnable<BlockEntityRenderState> callbackInfo
	) {
		Vec3 camera = this.cameraPos;
		if (camera == null || isGloballyRendered) {
			return;
		}

		int maxDistance = SignOffConfig.blockEntityDrawDistance();
		if (maxDistance > 0 && ClientBlockEntityFilter.isDrawDistanceLimited(blockEntity)) {
			BlockPos pos = blockEntity.getBlockPos();
			if (DistanceCheck.isBeyond(
				pos.getX() + 0.5,
				pos.getY() + 0.5,
				pos.getZ() + 0.5,
				camera.x,
				camera.y,
				camera.z,
				maxDistance
			)) {
				callbackInfo.setReturnValue(null);
				return;
			}
		}

		if (SignOffConfig.cullHiddenObjects()
			&& !ClientBlockEntityFilter.isOcclusionExcluded(blockEntity)
			&& HiddenObjectCuller.isBlockEntityHidden(blockEntity, camera)) {
			callbackInfo.setReturnValue(null);
		}
	}
}
