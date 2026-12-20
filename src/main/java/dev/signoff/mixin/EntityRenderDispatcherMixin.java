package dev.signoff.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.signoff.client.DistanceCheck;
import dev.signoff.client.EntityRenderFilter;
import dev.signoff.client.HiddenObjectCuller;
import dev.signoff.config.SignOffConfig;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Applies the decoration draw distance, the hidden entity check, and the name
 * tag distance limit.
 */
@Mixin(EntityRenderDispatcher.class)
public abstract class EntityRenderDispatcherMixin {
	@Inject(method = "shouldRender", at = @At("HEAD"), cancellable = true)
	private void signoff$skipDistantOrHiddenEntity(
		final Entity entity,
		final Frustum frustum,
		final double camX,
		final double camY,
		final double camZ,
		final float partialTicks,
		final CallbackInfoReturnable<Boolean> callbackInfo
	) {
		int maxDistance = SignOffConfig.decorationEntityDistance();
		if (maxDistance > 0 && EntityRenderFilter.isDecoration(entity)) {
			double centerY = entity.getY() + entity.getBbHeight() * 0.5;
			if (DistanceCheck.isBeyond(
				entity.getX(),
				centerY,
				entity.getZ(),
				camX,
				camY,
				camZ,
				maxDistance
			)) {
				callbackInfo.setReturnValue(false);
				return;
			}
		}

		if (SignOffConfig.cullHiddenObjects()
			&& EntityRenderFilter.canBeOccluded(entity)
			&& HiddenObjectCuller.isEntityHidden(entity, camX, camY, camZ)) {
			callbackInfo.setReturnValue(false);
		}
	}

	@Inject(method = "submit", at = @At("HEAD"))
	private void signoff$limitNameTagDistance(
		final EntityRenderState renderState,
		final CameraRenderState camera,
		final double x,
		final double y,
		final double z,
		final PoseStack poseStack,
		final SubmitNodeCollector submitNodeCollector,
		final CallbackInfo callbackInfo
	) {
		int maxDistance = SignOffConfig.maxNameTagDistance();
		if (maxDistance <= 0 || renderState.nameTag == null) {
			return;
		}

		if (renderState.distanceToCameraSq > (double) maxDistance * (double) maxDistance) {
			renderState.nameTag = null;
		}
	}
}
