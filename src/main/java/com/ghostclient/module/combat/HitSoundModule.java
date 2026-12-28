package com.ghostclient.module.combat;

import com.ghostclient.GhostClient;
import com.ghostclient.event.AttackEvent;
import com.ghostclient.keybind.Keybind;
import com.ghostclient.module.Category;
import com.ghostclient.module.Module;
import com.ghostclient.setting.BoolSetting;
import com.ghostclient.setting.ModeSetting;
import com.ghostclient.setting.NumberSetting;
import com.ghostclient.sound.SoundManager;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;

/**
 * Plays a short generated sound after each confirmed hit (an attack sent to a living entity).
 */
public final class HitSoundModule extends Module {
	private final ModeSetting sound = addSetting(
			new ModeSetting("sound", "Sound", "Click", "Chime", "Click", "Pop"));
	private final NumberSetting volume = addSetting(
			new NumberSetting("volume", "Volume", 60.0, 0.0, 100.0, 5.0));
	private final BoolSetting playersOnly = addSetting(
			new BoolSetting("players_only", "Players Only", false));

	public HitSoundModule() {
		super("hit_sound", "Hit Sound", "Plays a sound after confirmed hits.", Category.COMBAT, Keybind.NONE);
	}

	@Override
	public void onAttack(AttackEvent event) {
		if (event.target() == event.attacker()) {
			return;
		}
		if (!(event.target() instanceof LivingEntity living) || !living.isAlive() || living.isRemoved()) {
			return;
		}
		if (playersOnly.getValue() && !(living instanceof PlayerEntity)) {
			return;
		}
		// Never play sounds that were not triggered by the local player.
		if (GhostClient.get() == null || event.client() == null || event.attacker() != event.client().player) {
			return;
		}
		SoundManager.playHit(sound.getValue(), volume.getValue());
	}
}
