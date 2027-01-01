package com.ghostclient.module.combat;

import com.ghostclient.keybind.Keybind;
import com.ghostclient.module.Category;
import com.ghostclient.module.CompatStatus;
import com.ghostclient.module.Module;
import com.ghostclient.setting.BoolSetting;
import com.ghostclient.setting.NumberSetting;
import net.minecraft.client.network.ClientPlayerEntity;

/**
 * Holds back your own manual clicks until the vanilla attack cooldown is high enough.
 * Automatic module attacks are not affected. This keeps hit timing predictable.
 */
public final class HitSelectModule extends Module {
	private final NumberSetting minCooldown = addSetting(
			new NumberSetting("min_cooldown", "Min Cooldown", 0.9, 0.5, 1.0, 0.05));
	private final BoolSetting onlyWhenFalling = addSetting(
			new BoolSetting("only_falling", "Only While Falling", false));

	public HitSelectModule() {
		super("hit_select", "HitSelect", "Allows your manual attacks only when the attack cooldown is ready.",
				Category.COMBAT, Keybind.NONE, CompatStatus.UNTESTED);
	}

	/** True when a manual attack should be cancelled this tick. */
	public boolean shouldCancelAttack(ClientPlayerEntity player) {
		if (!isEnabled() || player == null) {
			return false;
		}
		if (player.getAttackCooldownProgress(0.0F) < minCooldown.getValue().floatValue()) {
			return true;
		}
		return onlyWhenFalling.getValue() && (player.isOnGround() || player.fallDistance <= 0.0F);
	}
}
