package com.dmzfphair.mixin;

import com.dmzfphair.FpHairConfig;
import com.dragonminez.client.gui.character.ConfigMenuScreen;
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
 * Adiciona o toggle na aba "Visuais" do menu de configuracoes do DMZ,
 * logo abaixo de "Usar modelo animado em primeira pessoa".
 * O enum Category do DMZ e privado, por isso o @Coerce + reflexao.
 */
@Mixin(value = ConfigMenuScreen.class, remap = false)
public abstract class ConfigMenuScreenMixin {

	@Unique
	private static final Logger DMZFPHAIR$LOGGER = LoggerFactory.getLogger("dmzfphair");

	@Unique
	private static Method dmzfphair$toggleMethod;

	@Inject(method = "toggle", at = @At("TAIL"))
	private void dmzfphair$addFirstPersonHairToggle(@Coerce Object category, String key, boolean value,
													 Consumer<Boolean> setter, CallbackInfo ci) {
		if (!"config.firstPersonAnimated".equals(key)) return;
		try {
			if (dmzfphair$toggleMethod == null) {
				Method method = ConfigMenuScreen.class.getDeclaredMethod("toggle",
						category.getClass(), String.class, boolean.class, Consumer.class);
				method.setAccessible(true);
				dmzfphair$toggleMethod = method;
			}
			Consumer<Boolean> ourSetter = FpHairConfig::setEnabled;
			dmzfphair$toggleMethod.invoke(this, category, FpHairConfig.MENU_KEY, FpHairConfig.isEnabled(), ourSetter);
		} catch (ReflectiveOperationException e) {
			DMZFPHAIR$LOGGER.error("Nao foi possivel adicionar a opcao no menu do DMZ", e);
		}
	}
}
