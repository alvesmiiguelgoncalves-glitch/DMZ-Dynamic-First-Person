package com.dmzfphair.client;

import com.dmzfphair.DmzFpHair;
import com.dmzfphair.FpHairConfig;
import com.dmzfphair.compat.CameraIntegration;
import com.dmzfphair.compat.CameraOverhaulCompat;
import com.dragonminez.common.config.ConfigManager;
import com.dragonminez.common.config.GeneralUserConfig;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Atalhos do addon. Todos vem sem tecla definida (configure em Controles). */
public final class FpHairKeys {
	private static final String CATEGORY = "key.categories.dmzfphair";

	public static final KeyMapping TOGGLE_CAMERA_MODE = unbound("toggle_camera_mode");
	public static final KeyMapping TOGGLE_DYNAMIC_CAMERA = unbound("toggle_dynamic_camera");
	public static final KeyMapping TOGGLE_FP_MODEL = unbound("toggle_fp_model");
	public static final KeyMapping TOGGLE_FP_HAIR = unbound("toggle_fp_hair");

	private FpHairKeys() {
	}

	private static KeyMapping unbound(String name) {
		return new KeyMapping("key.dmzfphair." + name, KeyConflictContext.IN_GAME, InputConstants.UNKNOWN, CATEGORY);
	}

	@Mod.EventBusSubscriber(modid = DmzFpHair.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
	public static final class Registration {
		private Registration() {
		}

		@SubscribeEvent
		public static void onRegisterKeys(RegisterKeyMappingsEvent event) {
			event.register(TOGGLE_CAMERA_MODE);
			event.register(TOGGLE_DYNAMIC_CAMERA);
			event.register(TOGGLE_FP_MODEL);
			event.register(TOGGLE_FP_HAIR);
		}
	}

	@Mod.EventBusSubscriber(modid = DmzFpHair.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
	public static final class Handler {
		private Handler() {
		}

		@SubscribeEvent
		public static void onClientTick(TickEvent.ClientTickEvent event) {
			if (event.phase != TickEvent.Phase.END) return;
			Minecraft mc = Minecraft.getInstance();

			// Desliga/religa a camera dinamica durante o voo do DMZ, conforme a opcao.
			CameraOverhaulCompat.tick(mc.player);

			if (mc.player == null) return;

			while (TOGGLE_CAMERA_MODE.consumeClick()) {
				if (!CameraIntegration.isBtpLoaded()) {
					notify(Component.translatable("message.dmzfphair.btp_missing"));
					continue;
				}
				boolean useBtp = !FpHairConfig.useBtpCamera();
				FpHairConfig.setUseBtpCamera(useBtp);
				notify(Component.translatable("message.dmzfphair.camera_mode",
						Component.translatable(useBtp ? "message.dmzfphair.camera_btp" : "message.dmzfphair.camera_dmz")));
			}

			while (TOGGLE_DYNAMIC_CAMERA.consumeClick()) {
				if (!CameraOverhaulCompat.isLoaded()) {
					notify(Component.translatable("message.dmzfphair.co_missing"));
					continue;
				}
				boolean enabled = !CameraOverhaulCompat.isUserEnabled();
				CameraOverhaulCompat.setUserEnabled(enabled);
				notify(Component.translatable("message.dmzfphair.dynamic_camera", onOff(enabled)));
			}

			while (TOGGLE_FP_MODEL.consumeClick()) {
				GeneralUserConfig config = ConfigManager.getUserConfig();
				boolean enabled = !Boolean.TRUE.equals(config.getFirstPersonAnimated());
				config.setFirstPersonAnimated(enabled);
				ConfigManager.saveGeneralUserConfig();
				notify(Component.translatable("message.dmzfphair.fp_model", onOff(enabled)));
			}

			while (TOGGLE_FP_HAIR.consumeClick()) {
				boolean enabled = !FpHairConfig.isEnabled();
				FpHairConfig.setEnabled(enabled);
				notify(Component.translatable("message.dmzfphair.fp_hair", onOff(enabled)));
			}
		}

		private static Component onOff(boolean value) {
			return Component.translatable(value ? "message.dmzfphair.on" : "message.dmzfphair.off");
		}

		private static void notify(Component message) {
			Minecraft mc = Minecraft.getInstance();
			if (mc.player != null) mc.player.displayClientMessage(message, true);
		}
	}
}
