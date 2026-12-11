package com.dmzfphair.mixin;

import com.dmzfphair.compat.CameraIntegration;
import com.dragonminez.client.render.camera.OverShoulderCamera;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Liga/desliga a "Camera sobre o ombro" do DMZ conforme o modo de camera escolhido. */
@Mixin(value = OverShoulderCamera.class, remap = false)
public abstract class OverShoulderCameraMixin {

	@Shadow
	private static boolean previewOverride;

	@Inject(method = "isActive", at = @At("RETURN"), cancellable = true)
	private static void dmzfphair$applyCameraMode(Entity entity, boolean thirdPersonReverse, CallbackInfoReturnable<Boolean> cir) {
		// A previa do menu de configuracao do DMZ sempre manda.
		if (previewOverride) return;
		Boolean override = CameraIntegration.overrideDmzShoulder(entity, thirdPersonReverse, cir.getReturnValueZ());
		if (override != null) cir.setReturnValue(override);
	}
}
