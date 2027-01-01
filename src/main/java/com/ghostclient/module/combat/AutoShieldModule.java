package com.ghostclient.module.combat;

import com.ghostclient.compat.ActionType;
import com.ghostclient.compat.CompatMonitor;
import com.ghostclient.keybind.Keybind;
import com.ghostclient.module.Category;
import com.ghostclient.module.CompatStatus;
import com.ghostclient.module.Module;
import com.ghostclient.setting.BoolSetting;
import com.ghostclient.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Vec3d;

/**
 * Raises a shield while a living target is close or a projectile flies toward you, and
 * lowers it when the threat is gone. It uses the normal item use path, so the server
 * sees a regular shield raise, and it respects the active compatibility profile.
 */
public final class AutoShieldModule extends Module {
	private final NumberSetting range = addSetting(
			new NumberSetting("range", "Target Range", 4.5, 1.0, 8.0, 0.5));
	private final NumberSetting projectileRange = addSetting(
			new NumberSetting("projectile_range", "Projectile Range", 8.0, 2.0, 16.0, 1.0));
	private final BoolSetting projectiles = addSetting(
			new BoolSetting("projectiles", "Block Projectiles", true));
	private final BoolSetting playersOnly = addSetting(
			new BoolSetting("players_only", "Players Only", false));

	public AutoShieldModule() {
		super("auto_shield", "AutoShield", "Raises your shield when a target or projectile is close.",
				Category.COMBAT, Keybind.NONE, CompatStatus.UNTESTED);
	}

	@Override
	public void onTick(MinecraftClient client) {
		if (!CombatHelper.canAct(client)) {
			return;
		}
		ClientPlayerEntity player = client.player;
		ClientWorld world = client.world;
		boolean threat = CombatHelper.findTarget(player, world, range.getValue(), playersOnly.getValue()) != null;
		if (!threat && projectiles.getValue()) {
			threat = incomingProjectile(player, world);
		}
		boolean shieldRaised = player.isUsingItem() && player.getActiveItem().isOf(Items.SHIELD);
		if (threat) {
			if (shieldRaised) {
				return;
			}
			Hand hand = CombatHelper.handHolding(player, Items.SHIELD, true);
			if (hand == null) {
				hand = CombatHelper.selectItem(player, stack -> stack.isOf(Items.SHIELD));
			}
			if (hand == null) {
				return;
			}
			if (!CompatMonitor.allowAction(ActionType.ITEM_USE, 0.0)) {
				return;
			}
			client.interactionManager.interactItem(player, hand);
		} else if (shieldRaised && !client.options.useKey.isPressed()) {
			client.interactionManager.stopUsingItem(player);
		}
	}

	private boolean incomingProjectile(ClientPlayerEntity player, ClientWorld world) {
		double maxSq = projectileRange.getValue() * projectileRange.getValue();
		Vec3d center = player.getBoundingBox().getCenter();
		for (Entity entity : world.getEntities()) {
			if (!(entity instanceof ProjectileEntity projectile) || !projectile.isAlive() || projectile.isRemoved()) {
				continue;
			}
			if (projectile.squaredDistanceTo(center) > maxSq) {
				continue;
			}
			Vec3d velocity = projectile.getVelocity();
			double speed = velocity.length();
			if (speed < 0.05) {
				continue;
			}
			Vec3d toPlayer = center.subtract(projectile.getX(), projectile.getY(), projectile.getZ());
			double length = toPlayer.length();
			if (length > 0.1 && toPlayer.dotProduct(velocity) / (length * speed) > 0.96) {
				return true;
			}
		}
		return false;
	}
}
