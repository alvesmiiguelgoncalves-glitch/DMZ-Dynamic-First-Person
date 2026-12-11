package com.dmzfphair.compat;

import com.dmzfphair.FpHairConfig;
import com.dragonminez.client.events.LockOnEvent;
import com.dragonminez.client.render.camera.TechniquePreviewCamera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.fml.ModList;

/**
 * Decide qual camera de 3a pessoa manda: a "Camera sobre o ombro" do DMZ
 * ou a camera livre do Better Third Person.
 *
 * - Modo DMZ (padrao): o DMZ funciona normal e o Better Third Person fica desligado.
 * - Modo Better Third Person: o ombro do DMZ fica desligado, exceto
 *   durante o lock-on e, se a opcao estiver ligada, durante o voo do DMZ.
 */
public final class CameraIntegration {
	private static Boolean btpLoaded;

	private CameraIntegration() {
	}

	public static boolean isBtpLoaded() {
		if (btpLoaded == null) btpLoaded = ModList.get() != null && ModList.get().isLoaded("betterthirdperson");
		return btpLoaded;
	}

	/** Better Third Person ativo e escolhido como camera. */
	public static boolean isBtpMode() {
		return isBtpLoaded() && FpHairConfig.useBtpCamera();
	}

	private static boolean shoulderForcedByFlight() {
		if (!isBtpMode() || !FpHairConfig.btpShoulderWhileFlying()) return false;
		return DmzFlight.isFlying(Minecraft.getInstance().player);
	}

	private static boolean lockedOn() {
		return LockOnEvent.getLockedTarget() != null;
	}

	/** Chamado pelo mixin no Better Third Person. */
	public static boolean isBtpAllowed() {
		if (!isBtpMode()) return false;
		if (shoulderForcedByFlight()) return false;
		return !lockedOn();
	}

	/**
	 * Chamado pelo mixin no OverShoulderCamera#isActive do DMZ.
	 * @return null para manter o valor do DMZ, ou o novo valor.
	 */
	public static Boolean overrideDmzShoulder(Entity entity, boolean thirdPersonReverse, boolean original) {
		if (!isBtpMode()) return null;
		if (thirdPersonReverse || !(entity instanceof Player)) return null;
		if (shoulderForcedByFlight()) {
			if (original) return null;
			if (TechniquePreviewCamera.isActive()) return null;
			if (entity instanceof LivingEntity living && living.isSleeping()) return null;
			return Boolean.TRUE;
		}
		if (original && !lockedOn()) return Boolean.FALSE;
		return null;
	}
}
