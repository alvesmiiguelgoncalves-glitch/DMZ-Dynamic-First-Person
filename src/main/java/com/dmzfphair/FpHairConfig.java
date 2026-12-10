package com.dmzfphair;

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
 * - bobbing: porcentagem do balanco de camera em 1a pessoa (100 = Minecraft, 0 = desligado).
 * - strandN.scale / strandN.x / strandN.y / strandN.z: ajuste de cada uma das 4 mechas da frente.
 *   Posicoes em pixels do modelo (1/16 de bloco), relativas a camera:
 *   X = direita, Y = cima, Z = para tras (negativo = para frente).
 * - offsetX/Y/Z: deslocamento geral de tudo (franja + antenas), mesmas unidades.
 */
public final class FpHairConfig {
	public static final String MENU_KEY = "config.fpHairAntennae";
	public static final String MENU_SETTINGS_KEY = "config.fpHairSettings";

	public static final int STRANDS = 4;
	public static final float MIN_SCALE = 0.25f;
	public static final float MAX_SCALE = 2.0f;
	public static final float MAX_OFFSET = 8.0f;

	private static final Logger LOGGER = LoggerFactory.getLogger("dmzfphair");
	private static final String FILE_NAME = "dmzfphair-client.properties";

	private static boolean loaded = false;
	private static boolean enabled = true;
	private static boolean showAntennae = true;
	private static int bobbing = 100;
	private static float offsetX = 0.0f;
	private static float offsetY = 0.0f;
	private static float offsetZ = 0.0f;
	private static final float[] strandScale = {1.0f, 1.0f, 1.0f, 1.0f};
	private static final float[][] strandOffset = new float[STRANDS][3];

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

	public static void resetStrand(int strand) {
		ensureLoaded();
		strandScale[strand] = 1.0f;
		strandOffset[strand][0] = 0.0f;
		strandOffset[strand][1] = 0.0f;
		strandOffset[strand][2] = 0.0f;
	}

	public static boolean isStrandDefault(int strand) {
		ensureLoaded();
		return strandScale[strand] == 1.0f && strandOffset[strand][0] == 0.0f
				&& strandOffset[strand][1] == 0.0f && strandOffset[strand][2] == 0.0f;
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
			bobbing = clamp(Math.round(parseFloat(props.getProperty("bobbing"), 100.0f)), 0, 100);
			offsetX = parseFloat(props.getProperty("offsetX"), 0.0f);
			offsetY = parseFloat(props.getProperty("offsetY"), 0.0f);
			offsetZ = parseFloat(props.getProperty("offsetZ"), 0.0f);
			for (int i = 0; i < STRANDS; i++) {
				String p = "strand" + (i + 1) + ".";
				strandScale[i] = clamp(parseFloat(props.getProperty(p + "scale"), 1.0f), MIN_SCALE, MAX_SCALE);
				strandOffset[i][0] = clamp(parseFloat(props.getProperty(p + "x"), 0.0f), -MAX_OFFSET, MAX_OFFSET);
				strandOffset[i][1] = clamp(parseFloat(props.getProperty(p + "y"), 0.0f), -MAX_OFFSET, MAX_OFFSET);
				strandOffset[i][2] = clamp(parseFloat(props.getProperty(p + "z"), 0.0f), -MAX_OFFSET, MAX_OFFSET);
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
		props.setProperty("bobbing", Integer.toString(bobbing));
		props.setProperty("offsetX", Float.toString(offsetX));
		props.setProperty("offsetY", Float.toString(offsetY));
		props.setProperty("offsetZ", Float.toString(offsetZ));
		for (int i = 0; i < STRANDS; i++) {
			String p = "strand" + (i + 1) + ".";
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
