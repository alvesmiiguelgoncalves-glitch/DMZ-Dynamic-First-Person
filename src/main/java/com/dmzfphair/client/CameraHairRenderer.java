package com.dmzfphair.client;

import com.dmzfphair.DmzFpHair;
import com.dmzfphair.FpHairConfig;
import com.dragonminez.client.render.effects.CandyEffect;
import com.dragonminez.client.render.firstperson.dto.FirstPersonManager;
import com.dragonminez.client.render.hair.HairEntityState;
import com.dragonminez.client.render.hair.HairMeshBuilder;
import com.dragonminez.client.render.hair.HairSimulation;
import com.dragonminez.client.render.hair.HairStyleResolver;
import com.dragonminez.client.systems.FormVisualTransition;
import com.dragonminez.client.util.ColorUtils;
import com.dragonminez.common.config.ConfigManager;
import com.dragonminez.common.config.FormConfig;
import com.dragonminez.common.config.GeneralUserConfig;
import com.dragonminez.common.config.RaceCharacterConfig;
import com.dragonminez.common.hair.CustomHair;
import com.dragonminez.common.hair.StrandPose;
import com.dragonminez.common.stats.StatsCapability;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.StatsProvider;
import com.dragonminez.common.stats.character.Character;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import com.mojang.math.Axis;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import software.bernie.geckolib.cache.GeckoLibCache;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.cache.object.GeoCube;
import software.bernie.geckolib.cache.object.GeoQuad;
import software.bernie.geckolib.cache.object.GeoVertex;
import software.bernie.geckolib.util.RenderUtils;

import java.util.List;
import java.util.Locale;

/**
 * Modo "camera": desenha a franja (e as antenas dos namekuseijins) presa a camera.
 * E chamado pelo GameRendererHandPassMixin dentro do passe das maos do Minecraft,
 * tanto na 1a pessoa normal quanto no modelo animado do DMZ. Esse passe usa um FOV
 * fixo, entao mudar o FOV do jogo nao muda o tamanho/posicao da franja.
 * O balanco de camera do cabelo e calculado aqui (porcentagem propria), sem mexer
 * no balanco do mundo nem das maos.
 *
 * Espaco da camera: X = direita, Y = cima, -Z = frente. O espaco do modelo GeckoLib
 * do DMZ (rosto virado para -Z, +Y para cima) coincide com ele, entao a cabeca e
 * posicionada so com translacao + escala.
 */
public final class CameraHairRenderer {
	private static final ResourceLocation HAIR_TEXTURE = new ResourceLocation("dragonminez", "textures/entity/races/hair.png");
	private static final ResourceLocation PARTS_MODEL = new ResourceLocation("dragonminez", "geo/entity/raceparts.geo.json");
	private static final ResourceLocation PARTS_TEXTURE = new ResourceLocation("dragonminez", "textures/entity/races/raceparts.png");
	private static final ResourceLocation PARTS_SHADOW_TEXTURE = new ResourceLocation("dragonminez", "textures/entity/races/raceparts_shadow.png");

	/** Pivo da cabeca no modelo do DMZ (pescoco), em blocos. */
	private static final float HEAD_PIVOT_Y = 24.0f / 16.0f;
	/** Distancia aproximada dos olhos ate o pivo da cabeca, em pixels do modelo. */
	private static final float EYE_ABOVE_PIVOT_PX = 3.5f;
	/** Caixa da cabeca (cubo 8x8x8) no espaco do modelo, em blocos, para a colisao da fisica. */
	private static final float[] HEAD_BOUNDS = {-0.25f, 1.5f, -0.25f, 0.25f, 2.0f, 0.25f};
	private static final float DEFAULT_SCALE = 0.9375f;

	private static final HairStyleResolver RESOLVER = new HairStyleResolver();
	private static final HairStyleResolver.Resolved RESOLVED = new HairStyleResolver.Resolved();
	private static final HairMeshBuilder MESH = new HairMeshBuilder();
	/** Um filtro por slot: 0-3 = mechas da frente (F), 4-7 = mechas do topo T-1 a T-4. */
	private static final HairMeshBuilder.VisibilityFilter[] ONLY_STRAND = new HairMeshBuilder.VisibilityFilter[FpHairConfig.SLOTS];

	static {
		for (int i = 0; i < ONLY_STRAND.length; i++) {
			final CustomHair.HairFace slotFace = FpHairConfig.faceOf(i);
			final int slotIndex = FpHairConfig.indexOf(i);
			ONLY_STRAND[i] = (face, index) -> face != slotFace || index != slotIndex;
		}
	}

	private static HairEntityState state;
	private static int stateOwner = Integer.MIN_VALUE;

	private static final Matrix4f HEAD_LOCAL = new Matrix4f();
	private static final Matrix4f VIEW_TO_WORLD = new Matrix4f();
	private static final Matrix4f SIM_HEAD = new Matrix4f();
	private static final Matrix4f SIM_HEAD_BONE = new Matrix4f();
	private static final Matrix4f RENDER_POSE = new Matrix4f();
	private static final Matrix4f STRAND_POSE = new Matrix4f();
	private static final Matrix3f RENDER_NORMAL = new Matrix3f();

	private CameraHairRenderer() {
	}

	/**
	 * Chamado pelo mixin no GameRenderer#renderItemInHand, com a projecao das maos ja ativa
	 * e o depth buffer limpo (a franja fica por cima do mundo, como as maos).
	 */
	public static void renderHandPass(float partialTick) {
		AbstractClientPlayer player = localFirstPersonPlayer();
		if (player == null) return;
		Minecraft mc = Minecraft.getInstance();
		if (mc.options.hideGui || player.isSleeping()) return;

		PoseStack poseStack = new PoseStack();
		applyHairBobbing(poseStack, player, partialTick);

		MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
		int light = mc.getEntityRenderDispatcher().getPackedLightCoords(player, partialTick);

		mc.gameRenderer.lightTexture().turnOnLightLayer();
		renderAll(player, poseStack, buffers, light, partialTick);
		buffers.endBatch(RenderType.entityCutoutNoCull(HAIR_TEXTURE));
		buffers.endBatch(RenderType.entityTranslucent(PARTS_TEXTURE));
		buffers.endBatch(RenderType.entityTranslucent(PARTS_SHADOW_TEXTURE));
		mc.gameRenderer.lightTexture().turnOffLightLayer();
	}

	/** Mesmo calculo do GameRenderer#bobView do Minecraft, multiplicado pela porcentagem do addon. */
	private static void applyHairBobbing(PoseStack poseStack, AbstractClientPlayer player, float partialTick) {
		Minecraft mc = Minecraft.getInstance();
		if (!mc.options.bobView().get()) return;
		float factor = FpHairConfig.bobbingFactor();
		if (factor <= 0.0f) return;
		float walkDelta = player.walkDist - player.walkDistO;
		float walk = -(player.walkDist + walkDelta * partialTick);
		float bob = Mth.lerp(partialTick, player.oBob, player.bob) * factor;
		poseStack.translate(Mth.sin(walk * (float) Math.PI) * bob * 0.5F, -Math.abs(Mth.cos(walk * (float) Math.PI) * bob), 0.0F);
		poseStack.mulPose(Axis.ZP.rotationDegrees(Mth.sin(walk * (float) Math.PI) * bob * 3.0F));
		poseStack.mulPose(Axis.XP.rotationDegrees(Math.abs(Mth.cos(walk * (float) Math.PI - 0.2F) * bob) * 5.0F));
	}

	private static AbstractClientPlayer localFirstPersonPlayer() {
		if (!FpHairConfig.isEnabled()) return null;
		Minecraft mc = Minecraft.getInstance();
		if (!(mc.getCameraEntity() instanceof AbstractClientPlayer player) || player != mc.player) return null;
		if (!mc.options.getCameraType().isFirstPerson()) return null;
		if (player.isInvisible() || player.isSpectator()) return null;
		if (CandyEffect.isCandy(player)) return null;
		return player;
	}

	private static void renderAll(AbstractClientPlayer player, PoseStack poseStack, MultiBufferSource buffers,
								  int light, float partialTick) {
		StatsData stats = StatsProvider.get(StatsCapability.INSTANCE, player).orElse(null);
		if (stats == null || !stats.getStatus().isHasCreatedCharacter()) return;
		Character character = stats.getCharacter();
		String form = character.getActiveForm();
		if (form != null && form.toLowerCase(Locale.ROOT).contains("oozaru")) return;

		buildHeadLocal(stats);
		buildViewToWorld(player, partialTick);

		try {
			if (character.rendersHair() && !hairHiddenByHelmet(player)) {
				renderHair(player, stats, poseStack, buffers, light, partialTick);
			}
			if (FpHairConfig.showAntennae()) {
				renderAntennae(stats, character, poseStack, buffers, light);
			}
		} catch (RuntimeException e) {
			// Nunca derrubar o jogo por causa de um detalhe visual.
			DmzFpHair.LOGGER.debug("Falha ao desenhar cabelo em primeira pessoa", e);
		}
	}

	/** Cabeca no espaco da camera: pivo um pouco abaixo dos olhos, com a escala do modelo. */
	private static void buildHeadLocal(StatsData stats) {
		float scale = DEFAULT_SCALE;
		float[] resolved = FormVisualTransition.modelScale(stats);
		if (resolved != null && resolved.length >= 2 && resolved[1] > 0.0f) scale = resolved[1];

		HEAD_LOCAL.identity()
				.translate(FpHairConfig.offsetX(), FpHairConfig.offsetY(), FpHairConfig.offsetZ())
				.translate(0.0f, -EYE_ABOVE_PIVOT_PX / 16.0f * scale, 0.0f)
				.scale(scale);
	}

	/** Rotacao camera -> mundo (inversa da rotacao de vista do LevelRenderer). */
	private static void buildViewToWorld(AbstractClientPlayer player, float partialTick) {
		float yaw = player.getViewYRot(partialTick);
		float pitch = player.getViewXRot(partialTick);
		VIEW_TO_WORLD.identity()
				.rotateY((float) Math.toRadians(-(yaw + 180.0f)))
				.rotateX((float) Math.toRadians(-pitch));
	}

	private static void renderHair(AbstractClientPlayer player, StatsData stats, PoseStack poseStack,
								   MultiBufferSource buffers, int light, float partialTick) {
		RESOLVER.resolve(player, stats, RESOLVED);
		if ((RESOLVED.from == null || RESOLVED.from.isEmpty()) && (RESOLVED.to == null || RESOLVED.to.isEmpty())) return;

		if (state == null || stateOwner != player.getId()) {
			state = new HairEntityState();
			stateOwner = player.getId();
		}
		state.touch(Util.getMillis());
		state.updatePoses(RESOLVED.from, RESOLVED.to, RESOLVED.factor, RESOLVED.fromSlot, RESOLVED.toSlot);

		int substeps = physicsSubsteps();
		boolean useSimulation = substeps > 0;
		if (useSimulation) {
			SIM_HEAD.set(VIEW_TO_WORLD).mul(HEAD_LOCAL);
			SIM_HEAD_BONE.set(SIM_HEAD).translate(0.0f, -HEAD_PIVOT_Y, 0.0f);
			state.colliders().setHead(SIM_HEAD_BONE, HEAD_BOUNDS);
			state.colliders().setBody(SIM_HEAD_BONE, null);
			Vec3 eye = player.getEyePosition(partialTick);
			state.simulate(SIM_HEAD, eye.x, eye.y, eye.z, Util.getNanos(),
					RESOLVED.kiChargeProgress, RESOLVED.auraIntensity, substeps);
		} else {
			state.invalidateSimulation();
		}

		RENDER_POSE.set(poseStack.last().pose()).mul(HEAD_LOCAL);
		RENDER_NORMAL.set(poseStack.last().normal());

		VertexConsumer buffer = buffers.getBuffer(RenderType.entityCutoutNoCull(HAIR_TEXTURE));
		int rgbFrom = toRgb(RESOLVED.rgbFrom);
		int rgbTo = toRgb(RESOLVED.rgbTo);

		// Uma chamada por mecha, cada uma com seu proprio tamanho e posicao.
		int slots = FpHairConfig.showTopStrands() ? FpHairConfig.SLOTS : FpHairConfig.FRONT_SLOTS;
		for (int i = 0; i < slots; i++) {
			int flat = HairEntityState.flatIndex(FpHairConfig.faceOf(i), FpHairConfig.indexOf(i));
			if (!state.isPresent(flat)) continue;
			StrandPose pose = state.pose(flat);
			float scale = FpHairConfig.getStrandScale(i);

			STRAND_POSE.set(RENDER_POSE).translate(
					FpHairConfig.getStrandOffset(i, 0) / 16.0f,
					FpHairConfig.getStrandOffset(i, 1) / 16.0f,
					FpHairConfig.getStrandOffset(i, 2) / 16.0f);
			if (scale != 1.0f && pose != null) {
				// Escala a partir da raiz da mecha, para ela crescer "para fora" sem sair do lugar.
				STRAND_POSE.translate(pose.root.x, pose.root.y, pose.root.z)
						.scale(scale)
						.translate(-pose.root.x, -pose.root.y, -pose.root.z);
			}

			MESH.emit(buffer, STRAND_POSE, RENDER_NORMAL, state, useSimulation,
					rgbFrom, rgbTo, RESOLVED.forceColorFrom, RESOLVED.forceColorTo,
					light, OverlayTexture.NO_OVERLAY, 1.0f, true, null, ONLY_STRAND[i], null);
		}
	}

	private static void renderAntennae(StatsData stats, Character character, PoseStack poseStack,
									   MultiBufferSource buffers, int light) {
		if (!character.areExtraHeadBonesEnabled()) return;
		String race = character.getRaceName().toLowerCase(Locale.ROOT);
		String key = resolveModelKey(character, race);
		if (key == null) return;
		if (!race.equals("namekian") && !key.equals("namekian_orange") && !key.equals("namekian_buffed")) return;

		BakedGeoModel parts = GeckoLibCache.getBakedModels().get(PARTS_MODEL);
		if (parts == null) return;
		GeoBone antennae = parts.getBone("antennas1").orElse(null);
		if (antennae == null) return;

		float[] color = FormVisualTransition.color(stats, character.getRgbBodyColor(), FormConfig.FormData::getRgbBodyColor1);
		float[] shadow = ColorUtils.skinShadowTone(color);

		poseStack.pushPose();
		poseStack.mulPoseMatrix(HEAD_LOCAL);
		// Da origem do pivo da cabeca para a origem do modelo (os ossos do GeckoLib usam posicoes absolutas).
		poseStack.translate(0.0f, -HEAD_PIVOT_Y, 0.0f);
		renderBone(poseStack, antennae, buffers.getBuffer(RenderType.entityTranslucent(PARTS_TEXTURE)), light, color);
		renderBone(poseStack, antennae, buffers.getBuffer(RenderType.entityTranslucent(PARTS_SHADOW_TEXTURE)), light, shadow);
		poseStack.popPose();
	}

	/** Versao enxuta do GeoRenderer.renderRecursively, sem depender do renderer do jogador. */
	private static void renderBone(PoseStack poseStack, GeoBone bone, VertexConsumer buffer, int light, float[] rgb) {
		poseStack.pushPose();
		RenderUtils.prepMatrixForBone(poseStack, bone);
		for (GeoCube cube : bone.getCubes()) {
			poseStack.pushPose();
			renderCube(poseStack, cube, buffer, light, rgb);
			poseStack.popPose();
		}
		for (GeoBone child : bone.getChildBones()) {
			renderBone(poseStack, child, buffer, light, rgb);
		}
		poseStack.popPose();
	}

	private static void renderCube(PoseStack poseStack, GeoCube cube, VertexConsumer buffer, int light, float[] rgb) {
		Vec3 rotation = cube.rotation();
		if (rotation.x != 0 || rotation.y != 0 || rotation.z != 0) {
			RenderUtils.translateToPivotPoint(poseStack, cube);
			RenderUtils.rotateMatrixAroundCube(poseStack, cube);
			RenderUtils.translateAwayFromPivotPoint(poseStack, cube);
		}
		Matrix4f pose = poseStack.last().pose();
		Matrix3f normalMatrix = poseStack.last().normal();
		GeoQuad[] quads = cube.quads();
		if (quads == null) return;
		for (GeoQuad quad : quads) {
			if (quad == null) continue;
			Vector3f normal = normalMatrix.transform(new Vector3f(quad.normal()));
			for (GeoVertex vertex : quad.vertices()) {
				Vector3f p = vertex.position();
				Vector4f v = pose.transform(new Vector4f(p.x(), p.y(), p.z(), 1.0f));
				buffer.vertex(v.x(), v.y(), v.z(), rgb[0], rgb[1], rgb[2], 1.0f,
						vertex.texU(), vertex.texV(), OverlayTexture.NO_OVERLAY, light,
						normal.x(), normal.y(), normal.z());
			}
		}
	}

	private static String resolveModelKey(Character character, String race) {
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

	private static boolean hairHiddenByHelmet(AbstractClientPlayer player) {
		ItemStack head = player.getItemBySlot(EquipmentSlot.HEAD);
		if (head.isEmpty()) return false;
		ResourceLocation id = ForgeRegistries.ITEMS.getKey(head.getItem());
		if (id == null) return false;
		List<String> allowed = ConfigManager.getServerConfig().getGameplay().getHelmetsThatKeepHair();
		return allowed == null || !allowed.contains(id.toString());
	}

	private static int physicsSubsteps() {
		String quality = ConfigManager.getUserConfig().getHairPhysicsQuality();
		if (GeneralUserConfig.HAIR_PHYSICS_OFF.equals(quality)) return 0;
		if (GeneralUserConfig.HAIR_PHYSICS_LOW.equals(quality)) return HairSimulation.REDUCED_SUBSTEPS;
		return HairSimulation.FULL_SUBSTEPS;
	}

	private static int toRgb(float[] rgb) {
		if (rgb == null || rgb.length < 3) return 0;
		int r = Math.round(Math.max(0.0f, Math.min(1.0f, rgb[0])) * 255.0f);
		int g = Math.round(Math.max(0.0f, Math.min(1.0f, rgb[1])) * 255.0f);
		int b = Math.round(Math.max(0.0f, Math.min(1.0f, rgb[2])) * 255.0f);
		return (r << 16) | (g << 8) | b;
	}
}
