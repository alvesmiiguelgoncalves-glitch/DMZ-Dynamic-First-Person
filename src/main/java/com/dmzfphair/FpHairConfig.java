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
 * O "enabled" e alterado pelo menu de configuracoes do DMZ (aba Visuais).
 * Os offsets (em pixels do modelo, 1/16 de bloco, relativos a camera:
 * X = direita, Y = cima, Z = para tras / negativo = para frente) so podem ser
 * editados no arquivo e servem para ajustar onde a franja/antenas aparecem na tela.
 */
public final class FpHairConfig {
	public static final String MENU_KEY = "config.fpHairAntennae";

	private static final Logger LOGGER = LoggerFactory.getLogger("dmzfphair");
	private static final String FILE_NAME = "dmzfphair-client.properties";

	private static boolean loaded = false;
	private static boolean enabled = true;
	private static boolean showAntennae = true;
	private static float offsetX = 0.0f;
	private static float offsetY = 0.0f;
	private static float offsetZ = 0.0f;

	private FpHairConfig() {
	}

	public static boolean isEnabled() {
		ensureLoaded();
		return enabled;
	}

	public static boolean showAntennae() {
		ensureLoaded();
		return enabled && showAntennae;
	}

	public static void setEnabled(boolean value) {
		ensureLoaded();
		enabled = value;
		save();
	}

	public static boolean hasOffset() {
		ensureLoaded();
		return offsetX != 0.0f || offsetY != 0.0f || offsetZ != 0.0f;
	}

	/** Offsets ja convertidos para unidades do modelo (pixel / 16). */
	public static float offsetX() { ensureLoaded(); return offsetX / 16.0f; }
	public static float offsetY() { ensureLoaded(); return offsetY / 16.0f; }
	public static float offsetZ() { ensureLoaded(); return offsetZ / 16.0f; }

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
			offsetX = parseFloat(props.getProperty("offsetX"));
			offsetY = parseFloat(props.getProperty("offsetY"));
			offsetZ = parseFloat(props.getProperty("offsetZ"));
		} catch (IOException e) {
			LOGGER.warn("Nao foi possivel ler {}", path, e);
		}
	}

	private static float parseFloat(String value) {
		if (value == null) return 0.0f;
		try {
			return Float.parseFloat(value.trim());
		} catch (NumberFormatException e) {
			return 0.0f;
		}
	}

	private static synchronized void save() {
		Properties props = new Properties();
		props.setProperty("enabled", Boolean.toString(enabled));
		props.setProperty("showAntennae", Boolean.toString(showAntennae));
		props.setProperty("offsetX", Float.toString(offsetX));
		props.setProperty("offsetY", Float.toString(offsetY));
		props.setProperty("offsetZ", Float.toString(offsetZ));
		Path path = file();
		try {
			Files.createDirectories(path.getParent());
			try (Writer writer = Files.newBufferedWriter(path)) {
				props.store(writer, "DMZ First Person Hair & Antennae - offsets em pixels (1/16 de bloco): X=direita, Y=cima, Z=tras (negativo=frente)");
			}
		} catch (IOException e) {
			LOGGER.warn("Nao foi possivel salvar {}", path, e);
		}
	}
}
