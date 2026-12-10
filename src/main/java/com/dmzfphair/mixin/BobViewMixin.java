package com.dmzfphair.mixin;

import com.dmzfphair.FpHairConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Escala o balanco de camera (view bobbing) em 1a pessoa.
 * No GameRenderer#bobView, o unico Mth.lerp calcula a intensidade do balanco
 * (lerp entre oBob e bob); multiplicar esse valor escala o efeito inteiro.
 * 100% = igual ao Minecraft, 0% = sem balanco. Vale tanto para o mundo quanto para as maos.
 * So funciona com a opcao "Balanco de visao" do Minecraft ligada.
 */
@Mixin(GameRenderer.class)
public abstract class BobViewMixin {

	@Redirect(method = "bobView", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/Mth;lerp(FFF)F"))
	private float dmzfphair$scaleBobbing(float delta, float start, float end) {
		float bob = Mth.lerp(delta, start, end);
		Minecraft mc = Minecraft.getInstance();
		if (mc.options.getCameraType().isFirstPerson()) {
			bob *= FpHairConfig.bobbingFactor();
		}
		return bob;
	}
}
