package com.dmzfphair.mixin;

import com.dmzfphair.FpHairConfig;
import com.dragonminez.client.render.HeadPortraitRenderer;
import com.dragonminez.client.render.firstperson.dto.FirstPersonManager;
import com.dragonminez.client.render.hair.HairMeshBuilder;
import com.dragonminez.client.render.layer.DMZHairLayer;
import com.dragonminez.common.hair.CustomHair;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.player.Player;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Faz o cabelo ser renderizado no modo de primeira pessoa animado do DMZ,
 * mas mostrando apenas as mechas da face FRONT (as 4 mechas da frente).
 * A fisica continua a mesma, pois a simulacao do DMZ roda por entidade.
 */
@Mixin(value = DMZHairLayer.class, remap = false)
public abstract class DMZHairLayerMixin {

	@Unique
	private static final String DMZFPHAIR$EMIT = "Lcom/dragonminez/client/render/hair/HairMeshBuilder;emit("
			+ "Lcom/mojang/blaze3d/vertex/VertexConsumer;Lorg/joml/Matrix4f;Lorg/joml/Matrix3f;"
			+ "Lcom/dragonminez/client/render/hair/HairEntityState;ZIIZZIIFZ"
			+ "Lcom/dragonminez/client/render/hair/HairMeshBuilder$HighlightSource;"
			+ "Lcom/dragonminez/client/render/hair/HairMeshBuilder$VisibilityFilter;"
			+ "Lcom/dragonminez/client/render/hair/HairPickRecorder;)V";

	@Unique
	private boolean dmzfphair$firstPersonPass;

	@Unique
	private final Matrix4f dmzfphair$offsetPose = new Matrix4f();

	/**
	 * O DMZ desliga o cabelo inteiro em primeira pessoa. Com o addon ativo,
	 * deixamos passar (o filtro abaixo cuida de esconder o que nao for franja).
	 */
	@Redirect(
			method = "shouldRenderHair",
			at = @At(
					value = "INVOKE",
					target = "Lcom/dragonminez/client/render/firstperson/dto/FirstPersonManager;shouldRenderFirstPerson(Lnet/minecraft/world/entity/player/Player;)Z"
			)
	)
	private boolean dmzfphair$allowHairInFirstPerson(Player player) {
		boolean firstPerson = FirstPersonManager.shouldRenderFirstPerson(player);
		if (firstPerson && FpHairConfig.isEnabled()) return false;
		return firstPerson;
	}

	/** Descobre, a cada render, se este e o jogador local em primeira pessoa. */
	@Inject(method = "renderHair", at = @At("HEAD"))
	private void dmzfphair$captureFirstPerson(AbstractClientPlayer animatable, MultiBufferSource bufferSource,
											  float partialTick, int packedLight, int packedOverlay, CallbackInfo ci) {
		this.dmzfphair$firstPersonPass = FpHairConfig.isEnabled()
				&& !HeadPortraitRenderer.isActive()
				&& FirstPersonManager.shouldRenderFirstPerson(animatable);
	}

	/** Em primeira pessoa, esconde todas as mechas que nao sao da face FRONT. */
	@ModifyArg(method = "renderHair", at = @At(value = "INVOKE", target = DMZFPHAIR$EMIT), index = 14)
	private HairMeshBuilder.VisibilityFilter dmzfphair$onlyFrontStrands(HairMeshBuilder.VisibilityFilter original) {
		if (!this.dmzfphair$firstPersonPass) return original;
		return (face, index) -> face != CustomHair.HairFace.FRONT
				|| (original != null && original.isHidden(face, index));
	}

	/** Offset opcional (config) para afastar a franja da camera. */
	@ModifyArg(method = "renderHair", at = @At(value = "INVOKE", target = DMZFPHAIR$EMIT), index = 1)
	private Matrix4f dmzfphair$offsetFirstPersonPose(Matrix4f pose) {
		if (!this.dmzfphair$firstPersonPass || !FpHairConfig.hasOffset()) return pose;
		return this.dmzfphair$offsetPose.set(pose)
				.translate(FpHairConfig.offsetX(), FpHairConfig.offsetY(), FpHairConfig.offsetZ());
	}
}
