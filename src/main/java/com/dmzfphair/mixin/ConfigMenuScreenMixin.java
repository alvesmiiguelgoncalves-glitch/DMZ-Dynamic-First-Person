package com.dmzfphair.mixin;

import com.dmzfphair.FpHairConfig;
import com.dmzfphair.client.FpHairSettingsScreen;
import com.dmzfphair.compat.CameraIntegration;
import com.dmzfphair.compat.CameraOverhaulCompat;
import com.dragonminez.client.gui.character.ConfigMenuScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.lang.reflect.Method;
import java.util.function.Consumer;

/**
 * Adiciona opcoes no menu de configuracoes do DMZ:
 *
 * Visuais (abaixo de "Usar modelo animado em primeira pessoa"):
 *  - Mostrar franja e antenas em 1a pessoa
 *  - Ajustes da franja (1a pessoa) -> abinha
 *  - Mostrar mechas do topo (T-1 a T-4)
 *
 * Jogabilidade (abaixo de "Camera sobre o ombro"), so se os mods estiverem instalados:
 *  - Usar camera livre do Better Third Person
 *  - Camera sobre o ombro ao voar (Better Third Person)
 *  - Camera dinamica (Camera Overhaul)
 *  - Camera dinamica ao voar (Camera Overhaul)
 *
 * O enum Category do DMZ e privado, por isso o @Coerce + reflexao.
 */
@Mixin(value = ConfigMenuScreen.class, remap = false)
public abstract class ConfigMenuScreenMixin {

	@Unique
	private static final Logger DMZFPHAIR$LOGGER = LoggerFactory.getLogger("dmzfphair");

	@Unique
	private static Method dmzfphair$toggleMethod;

	@Unique
	private static Method dmzfphair$actionMethod;

	@Inject(method = "toggle", at = @At("TAIL"))
	private void dmzfphair$addVisualOptions(@Coerce Object category, String key, boolean value,
											 Consumer<Boolean> setter, CallbackInfo ci) {
		if (!"config.firstPersonAnimated".equals(key)) return;
		try {
			dmzfphair$resolveMethods(category);
			dmzfphair$toggle(category, FpHairConfig.MENU_KEY, FpHairConfig.isEnabled(), FpHairConfig::setEnabled);

			Screen self = (Screen) (Object) this;
			Runnable openSettings = () -> Minecraft.getInstance().setScreen(new FpHairSettingsScreen(self));
			dmzfphair$actionMethod.invoke(this, category, FpHairConfig.MENU_SETTINGS_KEY, "gui.dragonminez.config.open", openSettings);

			dmzfphair$toggle(category, FpHairConfig.MENU_TOP_KEY, FpHairConfig.showTopStrands(), FpHairConfig::setShowTopStrands);
		} catch (ReflectiveOperationException e) {
			DMZFPHAIR$LOGGER.error("Nao foi possivel adicionar as opcoes visuais no menu do DMZ", e);
		}
	}

	@Inject(method = "action", at = @At("TAIL"))
	private void dmzfphair$addCameraOptions(@Coerce Object category, String key, String labelKey,
											 Runnable action, CallbackInfo ci) {
		if (!"config.overShoulderCamera".equals(key)) return;
		try {
			dmzfphair$resolveMethods(category);
			if (CameraIntegration.isBtpLoaded()) {
				dmzfphair$toggle(category, "config.fpUseBtpCamera", FpHairConfig.useBtpCamera(), FpHairConfig::setUseBtpCamera);
				dmzfphair$toggle(category, "config.fpBtpShoulderWhileFlying", FpHairConfig.btpShoulderWhileFlying(), FpHairConfig::setBtpShoulderWhileFlying);
			}
			if (CameraOverhaulCompat.isLoaded()) {
				dmzfphair$toggle(category, "config.fpDynamicCamera", CameraOverhaulCompat.isUserEnabled(), CameraOverhaulCompat::setUserEnabled);
				dmzfphair$toggle(category, "config.fpDynamicCameraWhileFlying", FpHairConfig.dynamicCameraWhileFlying(), FpHairConfig::setDynamicCameraWhileFlying);
			}
		} catch (ReflectiveOperationException e) {
			DMZFPHAIR$LOGGER.error("Nao foi possivel adicionar as opcoes de camera no menu do DMZ", e);
		}
	}

	@Unique
	private void dmzfphair$toggle(Object category, String key, boolean value, Consumer<Boolean> setter) throws ReflectiveOperationException {
		dmzfphair$toggleMethod.invoke(this, category, key, value, setter);
	}

	@Unique
	private static void dmzfphair$resolveMethods(Object category) throws NoSuchMethodException {
		Class<?> categoryClass = category.getClass();
		if (dmzfphair$toggleMethod == null) {
			Method method = ConfigMenuScreen.class.getDeclaredMethod("toggle",
					categoryClass, String.class, boolean.class, Consumer.class);
			method.setAccessible(true);
			dmzfphair$toggleMethod = method;
		}
		if (dmzfphair$actionMethod == null) {
			Method method = ConfigMenuScreen.class.getDeclaredMethod("action",
					categoryClass, String.class, String.class, Runnable.class);
			method.setAccessible(true);
			dmzfphair$actionMethod = method;
		}
	}
}
