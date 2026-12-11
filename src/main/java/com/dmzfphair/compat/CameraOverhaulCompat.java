package com.dmzfphair.compat;

import com.dmzfphair.DmzFpHair;
import com.dmzfphair.FpHairConfig;
import net.minecraft.client.player.LocalPlayer;
import net.minecraftforge.fml.ModList;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

/**
 * Integracao com o Camera Overhaul por reflexao (sem dependencia de compilacao).
 * O Camera Overhaul le Configuration.get().general.enabled a cada frame,
 * entao basta mudar esse campo.
 *
 * "Camera dinamica ao voar" desligada: enquanto o jogador voa com o DMZ,
 * o efeito fica desligado temporariamente (sem salvar), e volta ao pousar.
 */
public final class CameraOverhaulCompat {
	private static Boolean loaded;
	private static boolean reflectionReady;
	private static Method getConfig;
	private static Method saveConfig;
	private static Field generalField;
	private static Field enabledField;

	private static boolean overriding;
	private static boolean userEnabled = true;

	private CameraOverhaulCompat() {
	}

	public static boolean isLoaded() {
		if (loaded == null) loaded = ModList.get() != null && ModList.get().isLoaded("cameraoverhaul") && initReflection();
		return loaded;
	}

	private static boolean initReflection() {
		try {
			Class<?> configuration = Class.forName("mirsario.cameraoverhaul.configuration.Configuration");
			getConfig = configuration.getMethod("get");
			saveConfig = configuration.getMethod("saveConfig");
			Class<?> configData = Class.forName("mirsario.cameraoverhaul.configuration.ConfigData");
			generalField = configData.getField("general");
			Class<?> general = Class.forName("mirsario.cameraoverhaul.configuration.ConfigData$General");
			enabledField = general.getField("enabled");
			reflectionReady = true;
		} catch (ReflectiveOperationException | LinkageError e) {
			DmzFpHair.LOGGER.warn("Camera Overhaul encontrado, mas a integracao falhou (versao diferente?)", e);
			reflectionReady = false;
		}
		return reflectionReady;
	}

	private static Object general() throws ReflectiveOperationException {
		Object data = getConfig.invoke(null);
		return data == null ? null : generalField.get(data);
	}

	private static boolean readEnabled() {
		try {
			Object general = general();
			return general != null && enabledField.getBoolean(general);
		} catch (ReflectiveOperationException e) {
			return false;
		}
	}

	private static void writeEnabled(boolean value) {
		try {
			Object general = general();
			if (general != null) enabledField.setBoolean(general, value);
		} catch (ReflectiveOperationException e) {
			DmzFpHair.LOGGER.debug("Falha ao alterar o Camera Overhaul", e);
		}
	}

	private static void save() {
		try {
			saveConfig.invoke(null);
		} catch (ReflectiveOperationException e) {
			DmzFpHair.LOGGER.debug("Falha ao salvar a config do Camera Overhaul", e);
		}
	}

	/** O que o jogador escolheu (ignora o desligamento temporario do voo). */
	public static boolean isUserEnabled() {
		if (!isLoaded()) return false;
		return overriding ? userEnabled : readEnabled();
	}

	public static void setUserEnabled(boolean value) {
		if (!isLoaded()) return;
		if (overriding) {
			userEnabled = value;
			writeEnabled(value);
			save();
			writeEnabled(false);
		} else {
			writeEnabled(value);
			save();
		}
	}

	/** Chamado todo tick do cliente. */
	public static void tick(LocalPlayer player) {
		if (!isLoaded()) return;
		boolean disableNow = player != null && !FpHairConfig.dynamicCameraWhileFlying() && DmzFlight.isFlying(player);
		if (disableNow && !overriding) {
			userEnabled = readEnabled();
			overriding = true;
			writeEnabled(false);
		} else if (!disableNow && overriding) {
			overriding = false;
			writeEnabled(userEnabled);
		}
	}
}
