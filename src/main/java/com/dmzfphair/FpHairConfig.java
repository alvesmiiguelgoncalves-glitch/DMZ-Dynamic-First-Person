package com.dmzfphair;

import com.dragonminez.common.hair.CustomHair;
import net.minecraftforge.fml.loading.FMLPaths;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/**
 * Configuracao do cliente, salva em config/dmzfphair-client.properties.
 *
 * - enabled: liga/desliga pelo menu do DMZ (aba Visuais).
 * - bobbing: balanco de camera SO do cabelo em 1a pessoa (100 = igual ao Minecraft, 0 = parado).
 * - strandN.*  (N = 1..4): mechas da frente. topN.* (N = 1..4): mechas do topo T-1 a T-4.
 *   scale / x / y / z de cada uma.
 * - showTopStrands: mostra tambem as mechas T-1 a T-4.
 * - useBtpCamera / btpShoulderWhileFlying / dynamicCameraWhileFlying: integracoes de camera.
 *   Posicoes em pixels do modelo (1/16 de bloco), relativas a camera:
 *   X = direita, Y = cima, Z = para tras (negativo = para frente).
 * - offsetX/Y/Z: deslocamento geral de tudo (franja + antenas), mesmas unidades.
 */
public final class FpHairConfig {
	public static final String MENU_KEY = "config.fpHairAntennae";
	public static final String MENU_SETTINGS_KEY = "config.fpHairSettings";

	public static final String MENU_TOP_KEY = "config.fpHairTopStrands";

	/** Slots 0-3 = mechas da frente (face FRONT), 4-7 = mechas do topo T-1 a T-4 (face TOP). */
	public static final int FRONT_SLOTS = 4;
	public static final int SLOTS = 8;
	public static final float MIN_SCALE = 0.25f;
	public static final float MAX_SCALE = 2.0f;
	public static final float MAX_OFFSET = 8.0f;

	private static final Logger LOGGER = LoggerFactory.getLogger("dmzfphair");
	private static final String FILE_NAME = "dmzfphair-client.properties";

	private static boolean loaded = false;
	private static boolean enabled = true;
	private static boolean showAntennae = true;
	private static boolean showTopStrands = false;

	// Padroes ajustados no jogo.
	private static final int DEFAULT_BOBBING = 40;
	private static final float DEFAULT_OFFSET_X = 0.0f;
	private static final float DEFAULT_OFFSET_Y = 0.2f;
	private static final float DEFAULT_OFFSET_Z = -0.2f;
	private static final float[] DEFAULT_SCALE = {1.2f, 1.15f, 1.15f, 1.2f, 1.0f, 1.0f, 1.0f, 1.0f};
	private static final float[][] DEFAULT_OFFSET = {
			{-1.5f, 1.0f, 0.0f},
			{-1.0f, 0.8f, 0.0f},
			{1.0f, 0.8f, 0.0f},
			{1.5f, 1.0f, 0.0f},
			{0.0f, 0.0f, 0.0f},
			{0.0f, 0.0f, 0.0f},
			{0.0f, 0.0f, 0.0f},
			{0.0f, 0.0f, 0.0f}
	};

	private static int bobbing = DEFAULT_BOBBING;
	private static float offsetX = DEFAULT_OFFSET_X;
	private static float offsetY = DEFAULT_OFFSET_Y;
	private static float offsetZ = DEFAULT_OFFSET_Z;
	private static final float[] strandScale = DEFAULT_SCALE.clone();
	private static final float[][] strandOffset = new float[SLOTS][3];

	// Integracoes de camera
	private static boolean useBtpCamera = false;
	private static boolean btpShoulderWhileFlying = true;
	private static boolean dynamicCameraWhileFlying = true;

	static {
		for (int i = 0; i < SLOTS; i++) strandOffset[i] = DEFAULT_OFFSET[i].clone();
	}

	private FpHairConfig() {
	}

	// ---- geral ----

	public static boolean isEnabled() {
		ensureLoaded();
		return enabled;
	}

	public static void setEnabled(boolean value) {
		ensureLoaded();
		enabled = value;
		save();
	}

	public static boolean showAntennae() {
		ensureLoaded();
		return enabled && showAntennae;
	}

	public static boolean showTopStrands() {
		ensureLoaded();
		return showTopStrands;
	}

	public static void setShowTopStrands(boolean value) {
		ensureLoaded();
		showTopStrands = value;
		save();
	}

	// ---- integracoes de camera ----

	public static boolean useBtpCamera() { ensureLoaded(); return useBtpCamera; }
	public static void setUseBtpCamera(boolean value) { ensureLoaded(); useBtpCamera = value; save(); }

	public static boolean btpShoulderWhileFlying() { ensureLoaded(); return btpShoulderWhileFlying; }
	public static void setBtpShoulderWhileFlying(boolean value) { ensureLoaded(); btpShoulderWhileFlying = value; save(); }

	public static boolean dynamicCameraWhileFlying() { ensureLoaded(); return dynamicCameraWhileFlying; }
	public static void setDynamicCameraWhileFlying(boolean value) { ensureLoaded(); dynamicCameraWhileFlying = value; save(); }

	// ---- slots ----

	public static CustomHair.HairFace faceOf(int slot) {
		return slot < FRONT_SLOTS ? CustomHair.HairFace.FRONT : CustomHair.HairFace.TOP;
	}

	/** Indice da mecha dentro da face (T-1 = indice 0 do topo). */
	public static int indexOf(int slot) {
		return slot < FRONT_SLOTS ? slot : slot - FRONT_SLOTS;
	}

	/** Prefixo no arquivo: strand1..strand4 (frente) e top1..top4 (topo). */
	private static String keyOf(int slot) {
		return slot < FRONT_SLOTS ? "strand" + (slot + 1) + "." : "top" + (slot - FRONT_SLOTS + 1) + ".";
	}

	// ---- balanco de camera ----

	public static int getBobbingPercent() {
		ensureLoaded();
		return bobbing;
	}

	public static void setBobbingPercent(int percent) {
		ensureLoaded();
		bobbing = clamp(percent, 0, 100);
	}

	public static float bobbingFactor() {
		ensureLoaded();
		return bobbing / 100.0f;
	}

	// ---- offset geral (blocos) ----

	public static float offsetX() { ensureLoaded(); return offsetX / 16.0f; }
	public static float offsetY() { ensureLoaded(); return offsetY / 16.0f; }
	public static float offsetZ() { ensureLoaded(); return offsetZ / 16.0f; }

	// ---- mechas ----

	public static float getStrandScale(int strand) {
		ensureLoaded();
		return strandScale[strand];
	}

	public static void setStrandScale(int strand, float scale) {
		ensureLoaded();
		strandScale[strand] = clamp(scale, MIN_SCALE, MAX_SCALE);
	}

	/** axis: 0 = X, 1 = Y, 2 = Z. Valor em pixels. */
	public static float getStrandOffset(int strand, int axis) {
		ensureLoaded();
		return strandOffset[strand][axis];
	}

	public static void setStrandOffset(int strand, int axis, float pixels) {
		ensureLoaded();
		strandOffset[strand][axis] = clamp(pixels, -MAX_OFFSET, MAX_OFFSET);
	}

	/** Volta a mecha para o padrao do addon. */
	public static void resetStrand(int strand) {
		ensureLoaded();
		strandScale[strand] = DEFAULT_SCALE[strand];
		strandOffset[strand] = DEFAULT_OFFSET[strand].clone();
	}

	public static boolean isStrandDefault(int strand) {
		ensureLoaded();
		return strandScale[strand] == DEFAULT_SCALE[strand]
				&& strandOffset[strand][0] == DEFAULT_OFFSET[strand][0]
				&& strandOffset[strand][1] == DEFAULT_OFFSET[strand][1]
				&& strandOffset[strand][2] == DEFAULT_OFFSET[strand][2];
	}

	// ---- arquivo ----

	private static Path file() {
		return FMLPaths.CONFIGDIR.get().resolve(FILE_NAME);
	}

	private static synchronized void ensureLoaded() {
		if (loaded) return;
		loaded = true;
		Path path = file();
		if (!Files.exists(path)) {
			save();
			return;
		}
		Properties props = new Properties();
		try (Reader reader = Files.newBufferedReader(path)) {
			props.load(reader);
			enabled = Boolean.parseBoolean(props.getProperty("enabled", "true"));
			showAntennae = Boolean.parseBoolean(props.getProperty("showAntennae", "true"));
			showTopStrands = Boolean.parseBoolean(props.getProperty("showTopStrands", "false"));
			useBtpCamera = Boolean.parseBoolean(props.getProperty("useBtpCamera", "false"));
			btpShoulderWhileFlying = Boolean.parseBoolean(props.getProperty("btpShoulderWhileFlying", "true"));
			dynamicCameraWhileFlying = Boolean.parseBoolean(props.getProperty("dynamicCameraWhileFlying", "true"));
			bobbing = clamp(Math.round(parseFloat(props.getProperty("bobbing"), DEFAULT_BOBBING)), 0, 100);
			offsetX = parseFloat(props.getProperty("offsetX"), DEFAULT_OFFSET_X);
			offsetY = parseFloat(props.getProperty("offsetY"), DEFAULT_OFFSET_Y);
			offsetZ = parseFloat(props.getProperty("offsetZ"), DEFAULT_OFFSET_Z);
			for (int i = 0; i < SLOTS; i++) {
				String p = keyOf(i);
				strandScale[i] = clamp(parseFloat(props.getProperty(p + "scale"), DEFAULT_SCALE[i]), MIN_SCALE, MAX_SCALE);
				strandOffset[i][0] = clamp(parseFloat(props.getProperty(p + "x"), DEFAULT_OFFSET[i][0]), -MAX_OFFSET, MAX_OFFSET);
				strandOffset[i][1] = clamp(parseFloat(props.getProperty(p + "y"), DEFAULT_OFFSET[i][1]), -MAX_OFFSET, MAX_OFFSET);
				strandOffset[i][2] = clamp(parseFloat(props.getProperty(p + "z"), DEFAULT_OFFSET[i][2]), -MAX_OFFSET, MAX_OFFSET);
			}
		} catch (IOException e) {
			LOGGER.warn("Nao foi possivel ler {}", path, e);
		}
	}

	public static synchronized void save() {
		ensureLoadedNoSave();
		Properties props = new Properties();
		props.setProperty("enabled", Boolean.toString(enabled));
		props.setProperty("showAntennae", Boolean.toString(showAntennae));
		props.setProperty("showTopStrands", Boolean.toString(showTopStrands));
		props.setProperty("useBtpCamera", Boolean.toString(useBtpCamera));
		props.setProperty("btpShoulderWhileFlying", Boolean.toString(btpShoulderWhileFlying));
		props.setProperty("dynamicCameraWhileFlying", Boolean.toString(dynamicCameraWhileFlying));
		props.setProperty("bobbing", Integer.toString(bobbing));
		props.setProperty("offsetX", Float.toString(offsetX));
		props.setProperty("offsetY", Float.toString(offsetY));
		props.setProperty("offsetZ", Float.toString(offsetZ));
		for (int i = 0; i < SLOTS; i++) {
			String p = keyOf(i);
			props.setProperty(p + "scale", Float.toString(strandScale[i]));
			props.setProperty(p + "x", Float.toString(strandOffset[i][0]));
			props.setProperty(p + "y", Float.toString(strandOffset[i][1]));
			props.setProperty(p + "z", Float.toString(strandOffset[i][2]));
		}
		Path path = file();
		try {
			Files.createDirectories(path.getParent());
			try (Writer writer = Files.newBufferedWriter(path)) {
				props.store(writer, "DMZ First Person Hair & Antennae - posicoes em pixels (1/16 de bloco): X=direita, Y=cima, Z=tras (negativo=frente)");
			}
		} catch (IOException e) {
			LOGGER.warn("Nao foi possivel salvar {}", path, e);
		}
	}

	private static void ensureLoadedNoSave() {
		// save() e chamado durante o primeiro load; nesse caso "loaded" ja e true.
		if (!loaded) ensureLoaded();
	}

	private static float parseFloat(String value, float fallback) {
		if (value == null) return fallback;
		try {
			float parsed = Float.parseFloat(value.trim());
			return Float.isFinite(parsed) ? parsed : fallback;
		} catch (NumberFormatException e) {
			return fallback;
		}
	}

	private static float clamp(float v, float min, float max) {
		return Math.max(min, Math.min(max, v));
	}

	private static int clamp(int v, int min, int max) {
		return Math.max(min, Math.min(max, v));
	}
}
