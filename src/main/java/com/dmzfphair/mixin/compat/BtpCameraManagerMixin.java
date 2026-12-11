package com.dmzfphair.mixin.compat;

import com.dmzfphair.compat.CameraIntegration;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Better Third Person (opcional): o CustomCameraManager decide a cada tick se a camera
 * livre deve existir (variavel booleana em mustHaveCustomCamera). Aqui adicionamos a
 * nossa condicao: so existe quando o modo escolhido e o Better Third Person e nao
 * estamos voando (com a opcao de ombro ao voar) nem em lock-on.
 * So e aplicado se o mod estiver instalado (ver DmzFpHairMixinPlugin).
 */
@Pseudo
@Mixin(targets = "io.socol.betterthirdperson.api.CustomCameraManager", remap = false)
public abstract class BtpCameraManagerMixin {

	@ModifyVariable(method = "mustHaveCustomCamera", at = @At(value = "STORE", ordinal = 0), ordinal = 0, require = 0)
	private boolean dmzfphair$applyCameraMode(boolean mustHave) {
		return mustHave && CameraIntegration.isBtpAllowed();
	}
}
