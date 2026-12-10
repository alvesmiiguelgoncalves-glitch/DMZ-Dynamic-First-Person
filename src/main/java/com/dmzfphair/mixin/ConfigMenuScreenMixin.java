package com.dmzfphair.mixin;

import com.dmzfphair.FpHairConfig;
import com.dmzfphair.client.FpHairSettingsScreen;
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
 * Adiciona na aba "Visuais" do menu de configuracoes do DMZ, logo abaixo de
 * "Usar modelo animado em primeira pessoa":
 *  - o toggle "Mostrar franja e antenas em 1a pessoa";
 *  - a abinha "Ajustes da franja (1a pessoa)", igual a "Layout do HUD" / "Camera sobre o ombro".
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
	private void dmzfphair$addFirstPersonHairOptions(@Coerce Object category, String key, boolean value,
													  Consumer<Boolean> setter, CallbackInfo ci) {
		if (!"config.firstPersonAnimated".equals(key)) return;
		try {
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

			Consumer<Boolean> ourSetter = FpHairConfig::setEnabled;
			dmzfphair$toggleMethod.invoke(this, category, FpHairConfig.MENU_KEY, FpHairConfig.isEnabled(), ourSetter);

			Screen self = (Screen) (Object) this;
			Runnable openSettings = () -> Minecraft.getInstance().setScreen(new FpHairSettingsScreen(self));
			dmzfphair$actionMethod.invoke(this, category, FpHairConfig.MENU_SETTINGS_KEY, "gui.dragonminez.config.open", openSettings);
		} catch (ReflectiveOperationException e) {
			DMZFPHAIR$LOGGER.error("Nao foi possivel adicionar as opcoes no menu do DMZ", e);
		}
	}
}
