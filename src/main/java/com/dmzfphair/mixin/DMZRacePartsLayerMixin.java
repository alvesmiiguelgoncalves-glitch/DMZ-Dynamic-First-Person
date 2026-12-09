package com.dmzfphair.mixin;

import com.dmzfphair.FpHairConfig;
import com.dragonminez.client.render.HeadPortraitRenderer;
import com.dragonminez.client.render.effects.CandyEffect;
import com.dragonminez.client.render.firstperson.dto.FirstPersonManager;
import com.dragonminez.client.render.layer.AuraTintTracker;
import com.dragonminez.client.render.layer.DMZRacePartsLayer;
import com.dragonminez.client.render.layer.DMZSkinLayer;
import com.dragonminez.common.config.ConfigManager;
import com.dragonminez.common.config.FormConfig;
import com.dragonminez.common.config.RaceCharacterConfig;
import com.dragonminez.common.stats.StatsCapability;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.StatsProvider;
import com.dragonminez.common.stats.character.Character;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.core.animatable.GeoAnimatable;
import software.bernie.geckolib.renderer.GeoRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

import java.util.Locale;

/**
 * Em primeira pessoa o DMZ pula todas as partes da cabeca. Aqui renderizamos
 * somente o osso "antennas1" dos namekuseijins, reaproveitando as cores e o
 * tint de aura/forma do proprio DMZ (mesma logica de renderRacePartsForAnchor).
 */
@Mixin(value = DMZRacePartsLayer.class, remap = false)
public abstract class DMZRacePartsLayerMixin<T extends AbstractClientPlayer & GeoAnimatable> extends GeoRenderLayer<T> {

	@Unique
	private static final ResourceLocation DMZFPHAIR$PARTS_MODEL = new ResourceLocation("dragonminez", "geo/entity/raceparts.geo.json");
	@Unique
	private static final ResourceLocation DMZFPHAIR$PARTS_TEXTURE = new ResourceLocation("dragonminez", "textures/entity/races/raceparts.png");
	@Unique
	private static final ResourceLocation DMZFPHAIR$PARTS_SHADOW_TEXTURE = new ResourceLocation("dragonminez", "textures/entity/races/raceparts_shadow.png");

	private DMZRacePartsLayerMixin(GeoRenderer<T> renderer) {
		super(renderer);
	}

	@Shadow
	private void renderTargetedBone(GeoBone targetBone, PoseStack poseStack, MultiBufferSource bufferSource, T animatable, RenderType renderType,
									float r, float g, float b, float alpha, float partialTick, int packedLight) {
		throw new AssertionError();
	}

	@Shadow
	private void syncTargetBoneAndParents(GeoBone destBone, BakedGeoModel sourceModel) {
		throw new AssertionError();
	}

	@Shadow
	private float[] resolveBodyColor1(StatsData stats) {
		throw new AssertionError();
	}

	@Shadow
	private float[] getTopAuraColor(StatsData stats) {
		throw new AssertionError();
	}

	@Shadow
	private float[] applyAuraTint(float r, float g, float b, float[] formTintColor, float formTintIntensity, float[] auraColor, float tintProgress) {
		throw new AssertionError();
	}

	@Shadow
	private float[] tintedShadow(float[] color, float[] formTintColor, float formTintIntensity, float[] auraColor, float tintProgress) {
		throw new AssertionError();
	}

	@Inject(method = "renderForBone", at = @At("HEAD"))
	private void dmzfphair$renderFirstPersonAntennae(PoseStack poseStack, T animatable, GeoBone playerBone, RenderType renderType,
													 MultiBufferSource bufferSource, VertexConsumer buffer, float partialTick,
													 int packedLight, int packedOverlay, CallbackInfo ci) {
		if (!FpHairConfig.showAntennae()) return;
		if (!"head".equals(playerBone.getName())) return;
		if (HeadPortraitRenderer.isActive()) return;
		if (!FirstPersonManager.shouldRenderFirstPerson(animatable)) return;
		if (animatable.isInvisible() && !animatable.isSpectator()) return;
		if (CandyEffect.isCandy(animatable)) return;

		StatsData stats = StatsProvider.get(StatsCapability.INSTANCE, animatable).orElse(null);
		if (stats == null || !stats.getStatus().isHasCreatedCharacter()) return;

		Character character = stats.getCharacter();
		if (!character.areExtraHeadBonesEnabled()) return;

		String currentForm = character.getActiveForm();
		if (currentForm != null && currentForm.toLowerCase(Locale.ROOT).contains("oozaru")) return;

		String race = character.getRaceName().toLowerCase(Locale.ROOT);
		String key = dmzfphair$resolveModelKey(character, race);
		if (key == null) return;
		if (!race.equals("namekian") && !key.equals("namekian_orange") && !key.equals("namekian_buffed")) return;

		BakedGeoModel partsModel = getGeoModel().getBakedModel(DMZFPHAIR$PARTS_MODEL);
		BakedGeoModel playerModel = getGeoModel().getBakedModel(getGeoModel().getModelResource(animatable));
		if (partsModel == null || playerModel == null) return;

		GeoBone antennaBone = partsModel.getBone("antennas1").orElse(null);
		boolean fromPlayerModel = false;
		if (antennaBone == null) {
			antennaBone = playerModel.getBone("antennas1").orElse(null);
			fromPlayerModel = true;
		}
		if (antennaBone == null) return;
		if (!fromPlayerModel) syncTargetBoneAndParents(antennaBone, playerModel);

		float alpha = animatable.isSpectator() ? 0.15f : 1.0f;
		float tintProgress = AuraTintTracker.get(animatable.getId());
		FormConfig.FormData tintForm = DMZSkinLayer.resolveTintForm(stats);
		float[] formTintColor = tintForm != null ? tintForm.getRgbTintColor() : null;
		float formTintIntensity = tintForm != null ? (float) tintForm.getTintIntensity() : 0.0f;
		float[] topAuraColor = getTopAuraColor(stats);

		float[] antennaColor = resolveBodyColor1(stats);
		float[] tinted = applyAuraTint(antennaColor[0], antennaColor[1], antennaColor[2], formTintColor, formTintIntensity, topAuraColor, tintProgress);
		float[] shadow = tintedShadow(antennaColor, formTintColor, formTintIntensity, topAuraColor, tintProgress);

		RenderType partsType = RenderType.entityTranslucent(DMZFPHAIR$PARTS_TEXTURE);
		RenderType shadowType = RenderType.entityTranslucent(DMZFPHAIR$PARTS_SHADOW_TEXTURE);

		poseStack.pushPose();
		if (FpHairConfig.hasOffset()) {
			poseStack.translate(FpHairConfig.offsetX(), FpHairConfig.offsetY(), FpHairConfig.offsetZ());
		}
		renderTargetedBone(antennaBone, poseStack, bufferSource, animatable, partsType, tinted[0], tinted[1], tinted[2], alpha, partialTick, packedLight);
		renderTargetedBone(antennaBone, poseStack, bufferSource, animatable, shadowType, shadow[0], shadow[1], shadow[2], alpha, partialTick, packedLight);
		poseStack.popPose();
	}

	/** Mesma escolha de "modelo customizado" que o DMZ faz para decidir as partes da raca. */
	@Unique
	private static String dmzfphair$resolveModelKey(Character character, String race) {
		RaceCharacterConfig raceConfig = ConfigManager.getRaceCharacter(race);
		if (raceConfig == null) return null;

		String formCustomModel = "";
		boolean hasStackForm = character.hasActiveStackForm() && character.getActiveStackFormData() != null;
		boolean hasForm = character.hasActiveForm() && character.getActiveFormData() != null;
		if (hasStackForm && Boolean.TRUE.equals(character.getActiveStackFormData().hasCustomModel())) {
			formCustomModel = character.getActiveStackFormData().getCustomModel().toLowerCase(Locale.ROOT);
		} else if (hasForm && Boolean.TRUE.equals(character.getActiveFormData().hasCustomModel())) {
			formCustomModel = character.getActiveFormData().getCustomModel().toLowerCase(Locale.ROOT);
		}

		String raceCustomModel = raceConfig.getCustomModel() != null ? raceConfig.getCustomModel().toLowerCase(Locale.ROOT) : "";
		String key = formCustomModel.isEmpty() ? raceCustomModel : formCustomModel;
		return key.isEmpty() ? race : key;
	}
}
