package com.dmzfphair;

import net.minecraftforge.fml.common.Mod;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Addon visual para o DragonMine Z.
 * O desenho fica em {@link com.dmzfphair.client.CameraHairRenderer}; o toggle do menu
 * em {@link com.dmzfphair.mixin.ConfigMenuScreenMixin}.
 */
@Mod(DmzFpHair.MOD_ID)
public class DmzFpHair {
	public static final String MOD_ID = "dmzfphair";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	public DmzFpHair() {
	}
}
