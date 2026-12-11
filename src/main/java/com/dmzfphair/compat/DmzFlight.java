package com.dmzfphair.compat;

import com.dragonminez.common.stats.StatsCapability;
import com.dragonminez.common.stats.StatsProvider;
import com.dragonminez.common.stats.skills.Skill;
import net.minecraft.world.entity.player.Player;

/** Voo do DragonMine Z (habilidade "fly" ativa). Voo vanilla/elytra/outros mods nao contam. */
public final class DmzFlight {
	private DmzFlight() {
	}

	public static boolean isFlying(Player player) {
		if (player == null) return false;
		return StatsProvider.get(StatsCapability.INSTANCE, player)
				.map(data -> {
					Skill fly = data.getSkills().getSkill("fly");
					return fly != null && fly.isActive();
				})
				.orElse(false);
	}
}
