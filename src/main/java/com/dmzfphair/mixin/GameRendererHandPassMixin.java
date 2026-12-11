package com.dmzfphair.mixin;

import com.dmzfphair.client.CameraHairRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Desenha a franja no passe das maos (projecao com FOV fixo, depth limpo).
 * Funciona mesmo no modelo animado do DMZ, que cancela so o
 * ItemInHandRenderer#renderHandsWithItems, nao este metodo.
 */
@Mixin(GameRenderer.class)
public abstract class GameRendererHandPassMixin {

	@Inject(method = "renderItemInHand",
			at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;popPose()V", ordinal = 0))
	private void dmzfphair$renderCameraHair(PoseStack poseStack, Camera camera, float partialTick, CallbackInfo ci) {
		CameraHairRenderer.renderHandPass(partialTick);
	}
}
