package dev.signoff.mixin;

import dev.signoff.client.DistanceCheck;
import dev.signoff.config.SignOffConfig;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.AbstractSignRenderer;
import net.minecraft.client.renderer.blockentity.state.SignRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractSignRenderer.class)
public abstract class AbstractSignRendererMixin {
	@Inject(
		method = "submit(Lnet/minecraft/client/renderer/blockentity/state/SignRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
		at = @At("HEAD"),
		cancellable = true
	)
	private void signoff$skipDistantSignText(
		SignRenderState state,
		PoseStack poseStack,
		SubmitNodeCollector submitNodeCollector,
		CameraRenderState camera,
		CallbackInfo callbackInfo
	) {
		int maxDistance = SignOffConfig.signTextDistance();
		if (maxDistance <= 0) {
			return;
		}

		if (state.frontText == null && state.backText == null) {
			return;
		}

		if (DistanceCheck.isBeyond(
			state.blockPos.getX() + 0.5,
			state.blockPos.getY() + 0.5,
			state.blockPos.getZ() + 0.5,
			camera.pos.x,
			camera.pos.y,
			camera.pos.z,
			maxDistance
		)) {
			callbackInfo.cancel();
		}
	}
}
